package com.dssc.test;

import com.dssc.dao.impl.AdminDAOImpl;
import com.dssc.dao.impl.ReservationDAOImpl;
import com.dssc.dao.impl.ReservationItemDAOImpl;
import com.dssc.database.DatabaseConnection;
import com.dssc.model.OperationResult;
import com.dssc.model.Reservation;
import com.dssc.model.ReservationItem;
import com.dssc.model.reservation.ReservationBooking;
import com.dssc.service.AdminReservationService;
import com.dssc.service.ReservationService;
import com.dssc.service.impl.AdminReservationServiceImpl;
import com.dssc.service.impl.ReservationServiceImpl;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/**
 * Concurrency test for the two rules that protect a classroom and an equipment
 * item:
 *
 *   1. Two customers submitting at the same moment cannot both get the same
 *      classroom slot, and cannot both take more equipment than the stock.
 *   2. When an item already has an Approved reservation, no new overlapping
 *      reservation is stored, and two overlapping records can never both be
 *      approved.
 *
 * It runs real threads against a real MySQL 8.0 database, driving the same
 * services the JavaFX controllers use. Each phase works on its own date, so the
 * checks cannot interfere with each other, and the test creates and removes its
 * own classroom, equipment item and accounts (codes start with {@link #PREFIX}).
 *
 * Run it against a seeded test database:
 *
 *   java -Ddssc.db.url="jdbc:mysql://127.0.0.1:3306/dssc_reservation_db?useSSL=false" \
 *        -Ddssc.db.user=root -Ddssc.db.password= \
 *        -cp "out:out-test:libs/*" com.dssc.test.ReservationConflictConcurrencyTest
 *
 * It prints PASS or FAIL per check and exits non-zero on any failure.
 */
public final class ReservationConflictConcurrencyTest {

    private static final String PREFIX =
            "CFT" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();

    private static final LocalDate SEQUENTIAL_DAY = LocalDate.now().plusDays(5);
    private static final LocalDate CLASSROOM_RACE_DAY = SEQUENTIAL_DAY.plusDays(1);
    private static final LocalDate EQUIPMENT_RACE_DAY = SEQUENTIAL_DAY.plusDays(2);
    private static final LocalDate APPROVAL_RACE_DAY = SEQUENTIAL_DAY.plusDays(3);

    private static final int CLASSROOM_ROUNDS = 10;
    private static final int EQUIPMENT_ROUNDS = 6;
    private static final int APPROVAL_ROUNDS = 4;
    private static final long TIMEOUT_SECONDS = 90;

    private static int passed;
    private static int failed;
    private static final List<String> failures = new ArrayList<>();

    private static ReservationService reservationService;
    private static AdminReservationService adminReservationService;

    private static int adminId;
    private static int customerA;
    private static int customerB;
    private static int roomId;
    private static int equipmentId;
    private static int equipmentStock;

    private ReservationConflictConcurrencyTest() {
    }

    public static void main(String[] args) throws Exception {

        System.out.println("== Reservation conflict concurrency test ==");
        System.out.println("Target : " + DatabaseConnection.describeTarget());

        boolean started = false;
        try {
            setUp();
            started = true;

            sequentialRules();
            concurrentBookings();
            concurrentApprovals();

        } catch (SQLException exception) {
            System.out.println("FATAL: " + exception.getMessage());
            exception.printStackTrace();
            failed++;
            failures.add("test could not run: " + exception.getMessage());

        } finally {
            if (started) {
                cleanUp();
            }
        }

        System.out.println();
        System.out.println("PASSED: " + passed + "   FAILED: " + failed);
        for (String failure : failures) {
            System.out.println("  - " + failure);
        }
        if (failed > 0) {
            System.exit(1);
        }
    }

    // =========================================================
    // FIXTURES
    // =========================================================

    private static void setUp() throws SQLException {

        reservationService = new ReservationServiceImpl(
                new ReservationDAOImpl(), new ReservationItemDAOImpl());
        adminReservationService = new AdminReservationServiceImpl(
                new ReservationDAOImpl(), new ReservationItemDAOImpl(), new AdminDAOImpl());

        try (Connection connection = DatabaseConnection.getConnection()) {

            adminId = queryId(connection,
                    "SELECT user_id FROM user WHERE role_id = 3 ORDER BY user_id LIMIT 1");

            customerA = createCustomer(connection, PREFIX + "-A");
            customerB = createCustomer(connection, PREFIX + "-B");

            roomId = createClassroom(connection);
            equipmentStock = 4;
            equipmentId = createEquipment(connection, equipmentStock);
        }

        check("fixtures ready (2 customers, 1 classroom, 1 equipment item)",
                adminId > 0 && customerA > 0 && customerB > 0 && roomId > 0 && equipmentId > 0);
    }

    private static int createCustomer(Connection connection, String suffix) throws SQLException {
        String schoolId = suffix;
        String email = PREFIX.toLowerCase() + "-" + suffix.toLowerCase() + "@dssc.test";
        String sql = """
                INSERT INTO user (full_name, school_id, email, password, role_id, status)
                VALUES (?, ?, ?, 'pbkdf2$1$test$hash', 1, 'Active')
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, "Conflict Test " + suffix);
            statement.setString(2, schoolId);
            statement.setString(3, email);
            statement.executeUpdate();
        }
        return queryId(connection, "SELECT user_id FROM user WHERE school_id = '" + schoolId + "'");
    }

    private static int createClassroom(Connection connection) throws SQLException {
        String sql = """
                INSERT INTO classroom
                    (classroom_code, classroom_name, category_id, building_id, capacity, status)
                SELECT ?, ?,
                       (SELECT MIN(category_id) FROM classroomcategory),
                       (SELECT MIN(building_id) FROM building),
                       30, 'Active'
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, PREFIX + "-ROOM");
            statement.setString(2, "Conflict Test Room");
            statement.executeUpdate();
        }
        return queryId(connection,
                "SELECT classroom_id FROM classroom WHERE classroom_code = '" + PREFIX + "-ROOM'");
    }

    private static int createEquipment(Connection connection, int totalQuantity) throws SQLException {
        String sql = """
                INSERT INTO equipment
                    (equipment_code, equipment_name, category_id, total_quantity, status)
                SELECT ?, ?, (SELECT MIN(category_id) FROM equipmentcategory), ?, 'Active'
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, PREFIX + "-EQP");
            statement.setString(2, "Conflict Test Projector");
            statement.setInt(3, totalQuantity);
            statement.executeUpdate();
        }
        return queryId(connection,
                "SELECT equipment_id FROM equipment WHERE equipment_code = '" + PREFIX + "-EQP'");
    }

    private static int queryId(Connection connection, String sql) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(sql)) {
            return resultSet.next() ? resultSet.getInt(1) : 0;
        }
    }

    private static void cleanUp() {
        try (Connection connection = DatabaseConnection.getConnection()) {

            try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM reservation WHERE reservation_code LIKE ?")) {
                statement.setString(1, PREFIX + "%");
                statement.executeUpdate();
            }

            try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM classroom WHERE classroom_code = ?")) {
                statement.setString(1, PREFIX + "-ROOM");
                statement.executeUpdate();
            }

            try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM equipment WHERE equipment_code = ?")) {
                statement.setString(1, PREFIX + "-EQP");
                statement.executeUpdate();
            }

            try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM user WHERE school_id LIKE ?")) {
                statement.setString(1, PREFIX + "-%");
                statement.executeUpdate();
            }

        } catch (SQLException exception) {
            System.out.println("WARN: cleanup incomplete: " + exception.getMessage());
        }
    }

    // =========================================================
    // 1. SEQUENTIAL RULES
    // =========================================================

    private static void sequentialRules() throws SQLException {

        System.out.println();
        System.out.println("== sequential rules ==");

        check("customer A books the classroom",
                bookClassroom(customerA, roomId, SEQUENTIAL_DAY,
                        LocalTime.of(8, 0), LocalTime.of(10, 0), PREFIX + "-SEQ-A"));

        check("customer B cannot take the same overlapping slot",
                !bookClassroom(customerB, roomId, SEQUENTIAL_DAY,
                        LocalTime.of(9, 0), LocalTime.of(11, 0), PREFIX + "-SEQ-B"));

        check("the same customer cannot submit an exact duplicate",
                !bookClassroom(customerA, roomId, SEQUENTIAL_DAY,
                        LocalTime.of(8, 0), LocalTime.of(10, 0), PREFIX + "-SEQ-A2"));

        check("an approved classroom blocks every new overlapping request",
                approvedRoomBlocksNewRequests());

        check("equipment stock is enforced sequentially",
                equipmentStockIsEnforced());
    }

    private static boolean approvedRoomBlocksNewRequests() throws SQLException {

        String code = PREFIX + "-APR-OK";
        if (!bookClassroom(customerA, roomId, SEQUENTIAL_DAY,
                LocalTime.of(13, 0), LocalTime.of(15, 0), code)) {
            return false;
        }

        OperationResult approved =
                adminReservationService.approve(reservationId(code), adminId, null);
        if (!approved.isSuccess()) {
            System.out.println("   approve failed: " + approved.getMessage());
            return false;
        }

        return !bookClassroom(customerB, roomId, SEQUENTIAL_DAY,
                LocalTime.of(14, 0), LocalTime.of(16, 0), PREFIX + "-APR-BLOCKED");
    }

    private static boolean equipmentStockIsEnforced() throws SQLException {

        if (!bookEquipment(customerA, SEQUENTIAL_DAY,
                LocalTime.of(8, 0), LocalTime.of(12, 0),
                PREFIX + "-EQ-OK", equipmentStock)) {
            return false;
        }

        return !bookEquipment(customerB, SEQUENTIAL_DAY,
                LocalTime.of(8, 0), LocalTime.of(12, 0),
                PREFIX + "-EQ-OVER", equipmentStock);
    }

    // =========================================================
    // 2. CONCURRENT BOOKINGS
    // =========================================================

    private static void concurrentBookings() throws Exception {

        System.out.println();
        System.out.println("== two customers booking at the same moment ==");

        List<String> doubleBooked = new ArrayList<>();
        for (int round = 1; round <= CLASSROOM_ROUNDS; round++) {

            LocalTime start = LocalTime.of(7, 0).plusMinutes(40L * round);
            LocalTime end = start.plusMinutes(30);
            String prefix = PREFIX + "-CC" + round + "-";

            int accepted = concurrently(
                    () -> bookClassroom(customerA, roomId, CLASSROOM_RACE_DAY,
                            start, end, prefix + "A"),
                    () -> bookClassroom(customerB, roomId, CLASSROOM_RACE_DAY,
                            start, end, prefix + "B"));

            int stored = countActiveClassroomReservations(
                    CLASSROOM_RACE_DAY, roomId, start, end);
            if (accepted != 1 || stored != 1) {
                doubleBooked.add("round " + round + " accepted=" + accepted + " stored=" + stored);
            }
            deleteReservations(prefix + "%");
        }
        check("exactly one of two simultaneous classroom bookings is stored",
                doubleBooked.isEmpty(), String.join("; ", doubleBooked));

        List<String> overBooked = new ArrayList<>();
        for (int round = 1; round <= EQUIPMENT_ROUNDS; round++) {

            LocalTime start = LocalTime.of(7, 0).plusMinutes(40L * round);
            LocalTime end = start.plusMinutes(30);
            String prefix = PREFIX + "-EQ" + round + "-";

            int accepted = concurrently(
                    () -> bookEquipment(customerA, EQUIPMENT_RACE_DAY,
                            start, end, prefix + "A", equipmentStock),
                    () -> bookEquipment(customerB, EQUIPMENT_RACE_DAY,
                            start, end, prefix + "B", equipmentStock));

            int committed = committedQuantity(EQUIPMENT_RACE_DAY, equipmentId, start, end);
            if (accepted != 1 || committed > equipmentStock) {
                overBooked.add("round " + round + " accepted=" + accepted
                        + " committed=" + committed + "/" + equipmentStock);
            }
            deleteReservations(prefix + "%");
        }
        check("simultaneous equipment requests never exceed the stock",
                overBooked.isEmpty(), String.join("; ", overBooked));
    }

    // =========================================================
    // 3. CONCURRENT APPROVALS
    // =========================================================

    private static void concurrentApprovals() throws Exception {

        System.out.println();
        System.out.println("== two overlapping pending rows approved at the same moment ==");

        List<String> doubleApproved = new ArrayList<>();
        for (int round = 1; round <= APPROVAL_ROUNDS; round++) {

            String prefix = PREFIX + "-CA" + round + "-";

            // Two overlapping Pending rows can only exist in old / imported
            // data now that booking is serialised, so they are seeded directly.
            int first = insertPendingClassroom(customerA, APPROVAL_RACE_DAY,
                    LocalTime.of(8, 0), LocalTime.of(10, 0), prefix + "A");
            int second = insertPendingClassroom(customerB, APPROVAL_RACE_DAY,
                    LocalTime.of(9, 0), LocalTime.of(11, 0), prefix + "B");

            int approvals = concurrently(
                    () -> adminReservationService.approve(first, adminId, null).isSuccess(),
                    () -> adminReservationService.approve(second, adminId, null).isSuccess());

            if (approvals > 1) {
                doubleApproved.add("round " + round + " approvals=" + approvals);
            }
            deleteReservations(prefix + "%");
        }
        check("two overlapping records are never both approved",
                doubleApproved.isEmpty(), String.join("; ", doubleApproved));
    }

    // =========================================================
    // BOOKING HELPERS
    // =========================================================

    private static boolean bookClassroom(int userId, int classroomId, LocalDate date,
            LocalTime start, LocalTime end, String code) {
        Reservation reservation = new Reservation(code, userId, classroomId, date, start, end);
        reservation.setPurpose("Conflict test classroom booking.");
        return reservationService.createBookings(List.of(
                new ReservationBooking(ReservationBooking.Kind.CLASSROOM, reservation, List.of())));
    }

    private static boolean bookEquipment(int userId, LocalDate date, LocalTime start,
            LocalTime end, String code, int quantity) {
        Reservation reservation = new Reservation();
        reservation.setReservationCode(code);
        reservation.setUserId(userId);
        reservation.setPurpose("Conflict test equipment booking.");
        reservation.setEquipmentBorrowDate(date);
        reservation.setEquipmentBorrowTime(start);
        reservation.setReturnDate(date);
        reservation.setReturnTime(end);
        return reservationService.createBookings(List.of(
                new ReservationBooking(ReservationBooking.Kind.EQUIPMENT, reservation,
                        List.of(new ReservationItem(equipmentId, quantity)))));
    }

    private static int insertPendingClassroom(int userId, LocalDate date, LocalTime start,
            LocalTime end, String code) throws SQLException {

        try (Connection connection = DatabaseConnection.getConnection()) {

            connection.setAutoCommit(false);
            try {
                int reservationId;
                try (PreparedStatement statement = connection.prepareStatement(
                        "INSERT INTO reservation "
                      + "(reservation_code, user_id, reservation_type, purpose, status) "
                      + "VALUES (?, ?, 'Classroom', 'Conflict test seeded pending', 'Pending')",
                        Statement.RETURN_GENERATED_KEYS)) {
                    statement.setString(1, code);
                    statement.setInt(2, userId);
                    statement.executeUpdate();
                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        keys.next();
                        reservationId = keys.getInt(1);
                    }
                }

                try (PreparedStatement statement = connection.prepareStatement(
                        "INSERT INTO classroom_reservation "
                      + "(reservation_id, classroom_id, reservation_date, start_time, end_time) "
                      + "VALUES (?, ?, ?, ?, ?)")) {
                    statement.setInt(1, reservationId);
                    statement.setInt(2, roomId);
                    statement.setDate(3, Date.valueOf(date));
                    statement.setTime(4, Time.valueOf(start));
                    statement.setTime(5, Time.valueOf(end));
                    statement.executeUpdate();
                }

                connection.commit();
                return reservationId;

            } catch (SQLException exception) {
                connection.rollback();
                throw exception;
            }
        }
    }

    // =========================================================
    // SQL HELPERS
    // =========================================================

    private static int reservationId(String code) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT reservation_id FROM reservation WHERE reservation_code = ?")) {
            statement.setString(1, code);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? resultSet.getInt(1) : 0;
            }
        }
    }

    private static void deleteReservations(String codePattern) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "DELETE FROM reservation WHERE reservation_code LIKE ?")) {
            statement.setString(1, codePattern);
            statement.executeUpdate();
        }
    }

    private static int countActiveClassroomReservations(LocalDate date, int classroomId,
            LocalTime start, LocalTime end) throws SQLException {
        String sql = """
                SELECT COUNT(*)
                FROM classroom_reservation cr
                JOIN reservation r ON r.reservation_id = cr.reservation_id
                WHERE cr.classroom_id = ?
                  AND cr.reservation_date = ?
                  AND r.reservation_status IN ('Pending', 'Approved')
                  AND cr.start_time < ?
                  AND cr.end_time > ?
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, classroomId);
            statement.setDate(2, Date.valueOf(date));
            statement.setTime(3, Time.valueOf(end));
            statement.setTime(4, Time.valueOf(start));
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getInt(1);
            }
        }
    }

    private static int committedQuantity(LocalDate date, int equipmentIdToCheck,
            LocalTime start, LocalTime end) throws SQLException {
        String sql = """
                SELECT COALESCE(SUM(ri.quantity), 0)
                FROM reservationitem ri
                JOIN equipment_reservation er ON er.reservation_id = ri.equipment_reservation_id
                JOIN reservation r ON r.reservation_id = er.reservation_id
                WHERE ri.equipment_id = ?
                  AND r.reservation_status IN ('Pending', 'Approved')
                  AND TIMESTAMP(er.borrow_date, er.borrow_time) < TIMESTAMP(?, ?)
                  AND TIMESTAMP(er.return_date, er.return_time) > TIMESTAMP(?, ?)
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, equipmentIdToCheck);
            statement.setDate(2, Date.valueOf(date));
            statement.setTime(3, Time.valueOf(end));
            statement.setDate(4, Date.valueOf(date));
            statement.setTime(5, Time.valueOf(start));
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getInt(1);
            }
        }
    }

    // =========================================================
    // RUNNING AND ASSERTIONS
    // =========================================================

    @SafeVarargs
    private static int concurrently(Callable<Boolean>... tasks) throws Exception {

        ExecutorService pool = Executors.newFixedThreadPool(tasks.length);
        CountDownLatch startLine = new CountDownLatch(1);
        List<Future<Boolean>> futures = new ArrayList<>();

        for (Callable<Boolean> task : tasks) {
            futures.add(pool.submit(() -> {
                startLine.await();
                return task.call();
            }));
        }

        startLine.countDown();

        int successes = 0;
        for (Future<Boolean> future : futures) {
            try {
                if (Boolean.TRUE.equals(future.get(TIMEOUT_SECONDS, TimeUnit.SECONDS))) {
                    successes++;
                }
            } catch (Exception exception) {
                System.out.println("   worker failed: " + exception.getCause());
            }
        }

        pool.shutdown();
        return successes;
    }

    private static void check(String name, boolean condition) {
        check(name, condition, "");
    }

    private static void check(String name, boolean condition, String detail) {
        if (condition) {
            passed++;
            System.out.println("PASS  " + name);
        } else {
            failed++;
            failures.add(name);
            System.out.println("FAIL  " + name + (detail.isBlank() ? "" : "   -> " + detail));
        }
    }
}

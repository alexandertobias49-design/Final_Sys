package com.dssc.test;

import com.dssc.dao.AdminDAO;
import com.dssc.dao.ClassroomDAO;
import com.dssc.dao.EquipmentDAO;
import com.dssc.dao.ReservationDAO;
import com.dssc.dao.ReservationItemDAO;
import com.dssc.dao.UserDAO;
import com.dssc.dao.impl.AdminDAOImpl;
import com.dssc.dao.impl.ClassroomDAOImpl;
import com.dssc.dao.impl.EquipmentDAOImpl;
import com.dssc.dao.impl.ReservationDAOImpl;
import com.dssc.dao.impl.ReservationItemDAOImpl;
import com.dssc.dao.impl.UserDAOImpl;
import com.dssc.database.DatabaseConnection;
import com.dssc.model.Classroom;
import com.dssc.model.DashboardStatistics;
import com.dssc.model.Equipment;
import com.dssc.model.OperationResult;
import com.dssc.model.Reservation;
import com.dssc.model.ReservationItem;
import com.dssc.model.User;
import com.dssc.model.reservation.ReservationBooking;
import com.dssc.service.AdminCatalogService;
import com.dssc.service.AdminReservationService;
import com.dssc.service.AdminUserService;
import com.dssc.service.ImageStorageService;
import com.dssc.service.ReservationService;
import com.dssc.service.impl.AdminCatalogServiceImpl;
import com.dssc.service.impl.AdminReservationServiceImpl;
import com.dssc.service.impl.AdminUserServiceImpl;
import com.dssc.service.impl.ImageStorageServiceImpl;
import com.dssc.service.impl.LoginServiceImpl;
import com.dssc.service.impl.RegistrationServiceImpl;
import com.dssc.service.impl.ReservationItemServiceImpl;
import com.dssc.service.impl.ReservationServiceImpl;
import com.dssc.validation.LoginValidator;
import com.dssc.validation.RegistrationValidator;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * End-to-end integration test for the DSSC reservation system.
 *
 * It is not a unit test: it applies the real SQL files to a real MySQL 8.0
 * server, then drives the production DAOs and services exactly as the JavaFX
 * controllers do. Run it with:
 *
 *   java -cp <classes>:<test-classes>:<jars> com.dssc.test.DatabaseIntegrationTest \
 *        -Ddssc.db.url=jdbc:mysql://127.0.0.1:3307/dssc_reservation_db?...
 *
 * Every check prints PASS or FAIL; the process exits non-zero on any failure.
 */
public final class DatabaseIntegrationTest {

    private static int passed;
    private static int failed;
    private static final List<String> failures = new ArrayList<>();

    private static final LocalDate TOMORROW = LocalDate.now().plusDays(1);

    private static UserDAO userDAO;
    private static ClassroomDAO classroomDAO;
    private static EquipmentDAO equipmentDAO;
    private static ReservationDAO reservationDAO;
    private static ReservationItemDAO reservationItemDAO;
    private static AdminDAO adminDAO;
    private static ImageStorageService imageStorageService;
    private static ImageStorageServiceImpl imageStorage;

    private static AdminCatalogService catalogService;
    private static AdminReservationService adminReservationService;
    private static AdminUserService adminUserService;
    private static ReservationService reservationService;

    private static int studentId;
    private static int adminId;

    public static void main(String[] args) throws Exception {

        Path projectRoot = args.length > 0 ? Path.of(args[0]) : Path.of(".");
        String baseUrl = System.getProperty("dssc.db.url",
                "jdbc:mysql://127.0.0.1:3307/dssc_reservation_db");
        String serverUrl = baseUrl.replaceAll("/[^/?]+(\\?.*)?$", "/");
        String user = System.getProperty("dssc.db.user", "root");
        String password = System.getProperty("dssc.db.password", "");
        File imageRoot = Files.createTempDirectory("dssc-images-").toFile();
        System.setProperty("dssc.images.dir", imageRoot.getAbsolutePath());

        System.out.println("== DSSC integration test ==");
        System.out.println("Server      : " + serverUrl);
        System.out.println("Image root  : " + imageRoot.getAbsolutePath());

        // --------------------------------------------------------------
        // 1. Legacy database, then the migration, then the seed data.
        // --------------------------------------------------------------
        try (Connection connection = DriverManager.getConnection(serverUrl, user, password);
             Statement statement = connection.createStatement()) {
            statement.execute("DROP DATABASE IF EXISTS dssc_reservation_db");
        }

        List<Path> legacy = List.of(
                Path.of("database/legacy/dssc_reservation_db_role.sql"),
                Path.of("database/legacy/dssc_reservation_db_building.sql"),
                Path.of("database/legacy/dssc_reservation_db_classroomcategory.sql"),
                Path.of("database/legacy/dssc_reservation_db_classroom.sql"),
                Path.of("database/legacy/dssc_reservation_db_equipmentcategory.sql"),
                Path.of("database/legacy/dssc_reservation_db_equipment.sql"),
                Path.of("database/legacy/dssc_reservation_db_user.sql"),
                Path.of("database/legacy/dssc_reservation_db_reservation.sql"),
                Path.of("database/legacy/dssc_reservation_db_reservationitem.sql"));

        try (Connection connection = DriverManager.getConnection(serverUrl, user, password)) {
            for (Path file : legacy) {
                SqlScriptRunner.run(connection, projectRoot.resolve(file));
            }
            SqlScriptRunner.run(connection,
                    projectRoot.resolve("database/02_migrate_from_legacy.sql"));
            SqlScriptRunner.run(connection,
                    projectRoot.resolve("database/03_seed_reference_data.sql"));
            check("legacy database migrated and seeded", true);
        } catch (Exception exception) {
            System.out.println("FATAL: migration failed: " + exception.getMessage());
            exception.printStackTrace();
            System.exit(2);
        }

        // Now the application points at the migrated database.
        userDAO = new UserDAOImpl();
        classroomDAO = new ClassroomDAOImpl();
        equipmentDAO = new EquipmentDAOImpl();
        reservationDAO = new ReservationDAOImpl();
        reservationItemDAO = new ReservationItemDAOImpl();
        adminDAO = new AdminDAOImpl();
        imageStorage = new ImageStorageServiceImpl();
        imageStorageService = imageStorage;

        catalogService = new AdminCatalogServiceImpl(
                classroomDAO, equipmentDAO, adminDAO, imageStorageService);
        adminReservationService = new AdminReservationServiceImpl(
                reservationDAO, reservationItemDAO, adminDAO);
        adminUserService = new AdminUserServiceImpl(userDAO);
        reservationService = new ReservationServiceImpl(reservationDAO, reservationItemDAO);

        check("JDBC connection available", DatabaseConnection.testConnection());

        // --------------------------------------------------------------
        // 2. Schema normalization checks
        // --------------------------------------------------------------
        check("legacy column reservation.classroom_id removed",
                !columnExists("reservation", "classroom_id"));
        check("legacy column reservation.reservation_date removed",
                !columnExists("reservation", "reservation_date"));
        check("legacy column reservation.equipment_borrow_date removed",
                !columnExists("reservation", "equipment_borrow_date"));
        check("reservationitem.equipment_reservation_id exists",
                columnExists("reservationitem", "equipment_reservation_id"));
        check("reservationitem.reservation_id removed",
                !columnExists("reservationitem", "reservation_id"));
        check("classroom_reservation table exists", tableExists("classroom_reservation"));
        check("equipment_reservation table exists", tableExists("equipment_reservation"));
        check("reservation.reservation_type is NOT NULL",
                "NO".equals(columnNullable("reservation", "reservation_type")));
        check("all legacy reservations preserved",
                scalarInt("SELECT COUNT(*) FROM reservation")
                        == scalarInt("SELECT COUNT(*) FROM reservation_legacy_backup"));
        check("legacy classroom schedules copied",
                scalarInt("SELECT COUNT(*) FROM classroom_reservation") > 0);
        check("legacy equipment items preserved",
                scalarInt("SELECT COUNT(*) FROM reservationitem") == 15);

        // --------------------------------------------------------------
        // 3. Registration, hashing and login
        // --------------------------------------------------------------
        RegistrationServiceImpl registrationService =
                new RegistrationServiceImpl(userDAO, new RegistrationValidator());
        String studentSchoolId = "TEST-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        String studentEmail = "student" + UUID.randomUUID().toString().substring(0, 5) + "@dssc.edu.ph";

        String registrationMessage = registrationService.register(
                "Test Student", studentSchoolId, studentEmail, "Test@12345", "Test@12345", 1);
        check("student registration succeeds", registrationMessage.toLowerCase().contains("successful"));

        String storedPassword = scalarString(
                "SELECT password FROM user WHERE school_id = '" + studentSchoolId + "'");
        check("stored password is a PBKDF2 hash", storedPassword.startsWith("pbkdf2$"));
        check("stored password is not plain text", !storedPassword.contains("Test@12345"));

        LoginServiceImpl loginService = new LoginServiceImpl(userDAO, new LoginValidator());
        User student = loginService.login(studentSchoolId, "Test@12345");
        check("login with correct password works", student != null);
        check("login with wrong password is rejected",
                loginService.login(studentSchoolId, "WrongPassword") == null);
        studentId = student == null ? 0 : student.getUserId();

        User admin = loginService.login("admin@dssc.edu.ph", "Admin@123");
        check("seeded administrator can sign in", admin != null && admin.getRoleId() == 3);
        adminId = admin == null ? 0 : admin.getUserId();
        check("administrator name loaded from database",
                admin != null && "DSSC Administrator".equals(admin.getFullName()));

        // Legacy plain-text row must be upgraded on first login.
        execute("INSERT INTO user (full_name, school_id, email, password, role_id, status) "
                + "VALUES ('Legacy User', 'LEGACY-1', 'legacy1@dssc.edu.ph', 'Legacy123', 1, 'Active')");
        User legacyUser = loginService.login("LEGACY-1", "Legacy123");
        check("legacy plain-text account still signs in", legacyUser != null);
        check("legacy password upgraded to a hash on login",
                scalarString("SELECT password FROM user WHERE school_id = 'LEGACY-1'")
                        .startsWith("pbkdf2$"));

        execute("UPDATE user SET account_status = 'Inactive' WHERE school_id = 'LEGACY-1'");
        check("inactive account is rejected", loginService.login("LEGACY-1", "Legacy123") == null);
        execute("UPDATE user SET account_status = 'Active' WHERE school_id = 'LEGACY-1'");

        // --------------------------------------------------------------
        // 4. Classroom management + image handling
        // --------------------------------------------------------------
        Classroom classroom = new Classroom();
        classroom.setClassroomCode("TST-" + UUID.randomUUID().toString().substring(0, 4));
        classroom.setClassroomName("Integration Test Room");
        classroom.setCategoryId(1);
        classroom.setBuildingId(3);
        classroom.setCapacity(25);
        classroom.setDescription("Room created by the integration test.");
        classroom.setClassroomStatus("Active");

        OperationResult createRoom = catalogService.saveClassroom(classroom, null, false);
        check("classroom created: " + createRoom.getMessage(), createRoom.isSuccess());

        Classroom savedRoom = classroomDAO.findByCode(classroom.getClassroomCode());
        check("classroom code is unique", savedRoom != null);
        int roomId = savedRoom == null ? 0 : savedRoom.getClassroomId();

        check("duplicate classroom code rejected",
                !catalogService.saveClassroom(classroom, null, false).isSuccess());

        // Oversized image is proportionally resized, never cropped.
        File png = createImage("room.png", 2400, 1200, "png");
        OperationResult upload = catalogService.saveClassroom(savedRoom, png, false);
        check("classroom image uploaded", upload.isSuccess());

        savedRoom = classroomDAO.findById(roomId);
        String firstImagePath = savedRoom == null ? null : savedRoom.getImagePath();
        check("image path stored in classroom.image_path",
                firstImagePath != null && firstImagePath.startsWith("images/classrooms/"));
        File stored = imageStorage.resolveImageFile(firstImagePath);
        check("image file exists on disk", stored != null && stored.isFile());
        BufferedImage storedImage = stored == null ? null : ImageIO.read(stored);
        check("oversized image resized proportionally to 1600x800",
                storedImage != null && storedImage.getWidth() == 1600
                        && storedImage.getHeight() == 800);

        // Editing an unrelated field keeps the image.
        savedRoom.setCapacity(30);
        check("classroom update without a new image succeeds",
                catalogService.saveClassroom(savedRoom, null, false).isSuccess());
        savedRoom = classroomDAO.findById(roomId);
        check("image preserved when editing other fields",
                firstImagePath.equals(savedRoom.getImagePath()));
        check("image file still on disk after edit",
                imageStorage.resolveImageFile(savedRoom.getImagePath()) != null);

        // Replacement removes the previous file only after the update.
        File jpg = createImage("room2.jpg", 640, 480, "jpg");
        check("classroom image replaced",
                catalogService.saveClassroom(savedRoom, jpg, false).isSuccess());
        savedRoom = classroomDAO.findById(roomId);
        String secondImagePath = savedRoom.getImagePath();
        check("new image path differs from the old one",
                secondImagePath != null && !secondImagePath.equals(firstImagePath));
        check("previous image file deleted after replacement",
                imageStorage.resolveImageFile(firstImagePath) == null);
        check("replacement image exists",
                imageStorage.resolveImageFile(secondImagePath) != null);

        // Removal clears both the column and the file.
        check("classroom image removed",
                catalogService.saveClassroom(savedRoom, null, true).isSuccess());
        savedRoom = classroomDAO.findById(roomId);
        check("image_path cleared after removal", savedRoom.getImagePath() == null);
        check("image file deleted after removal",
                imageStorage.resolveImageFile(secondImagePath) == null);

        // JPEG is one of the three supported formats.
        File jpeg = createImage("room3.jpeg", 800, 600, "jpeg");
        check("JPEG image uploaded",
                catalogService.saveClassroom(savedRoom, jpeg, false).isSuccess());
        savedRoom = classroomDAO.findById(roomId);
        String jpegPath = savedRoom.getImagePath();
        check("JPEG image stored on disk",
                imageStorage.resolveImageFile(jpegPath) != null);
        check("JPEG stored with a jpg/jpeg extension",
                jpegPath != null && (jpegPath.endsWith(".jpg") || jpegPath.endsWith(".jpeg")));

        // Unsupported file is rejected with an English message.
        File textFile = Files.createTempFile("not-an-image", ".txt").toFile();
        Files.writeString(textFile.toPath(), "this is not an image");
        try {
            imageStorage.saveImage(textFile, "classrooms");
            check("non-image upload rejected", false);
        } catch (ImageStorageService.ImageStorageException exception) {
            check("non-image upload rejected: " + exception.getMessage(),
                    exception.getMessage().toLowerCase().contains("unsupported"));
        }

        // Only actual PNG/JPEG content is accepted; other formats are rejected
        // even when the file name looks supported.
        checkImageRejected(createImage("room.bmp", 40, 40, "bmp"), "BMP upload");
        checkImageRejected(createImage("room.gif", 40, 40, "gif"), "GIF upload");
        checkImageRejected(createImage("room.tiff", 40, 40, "tiff"), "TIFF upload");
        checkImageRejected(createImage("looks-like.png", 40, 40, "bmp"),
                "BMP disguised as .png");

        // --------------------------------------------------------------
        // 5. Equipment management and availability
        // --------------------------------------------------------------
        Equipment equipment = new Equipment();
        equipment.setEquipmentCode("TST-" + UUID.randomUUID().toString().substring(0, 4));
        equipment.setEquipmentName("Integration Test Projector");
        equipment.setCategoryId(3);
        equipment.setDescription("Created by the integration test.");
        equipment.setTotalQuantity(5);
        equipment.setEquipmentStatus("Active");

        OperationResult createEquipment = catalogService.saveEquipment(equipment, null, false);
        check("equipment created: " + createEquipment.getMessage(), createEquipment.isSuccess());
        Equipment savedEquipment = equipmentDAO.findByCode(equipment.getEquipmentCode());
        int testEquipmentId = savedEquipment == null ? 0 : savedEquipment.getEquipmentId();
        check("available stock equals total when nothing is reserved",
                catalogService.getAvailableQuantity(testEquipmentId) == 5);

        // --------------------------------------------------------------
        // 6. Classroom reservation workflow
        // --------------------------------------------------------------
        Reservation classroomReservation = new Reservation();
        classroomReservation.setReservationCode("TSTC-" + shortId());
        classroomReservation.setUserId(studentId);
        classroomReservation.setClassroomId(roomId);
        classroomReservation.setReservationDate(TOMORROW);
        classroomReservation.setStartTime(LocalTime.of(9, 0));
        classroomReservation.setEndTime(LocalTime.of(11, 0));
        classroomReservation.setPurpose("Integration test classroom reservation.");

        boolean classroomSaved = reservationService.createBookings(List.of(
                new ReservationBooking(ReservationBooking.Kind.CLASSROOM,
                        classroomReservation, List.of())));
        check("classroom-only reservation submitted", classroomSaved);

        String classroomType = scalarString("SELECT reservation_type FROM reservation "
                + "WHERE reservation_code = '" + classroomReservation.getReservationCode() + "'");
        check("stored as reservation_type Classroom", "Classroom".equals(classroomType));
        check("classroom_reservation child row created",
                scalarInt("SELECT COUNT(*) FROM classroom_reservation cr "
                        + "JOIN reservation r ON r.reservation_id = cr.reservation_id "
                        + "WHERE r.reservation_code = '"
                        + classroomReservation.getReservationCode() + "'") == 1);
        check("no equipment_reservation row for classroom booking",
                scalarInt("SELECT COUNT(*) FROM equipment_reservation er "
                        + "JOIN reservation r ON r.reservation_id = er.reservation_id "
                        + "WHERE r.reservation_code = '"
                        + classroomReservation.getReservationCode() + "'") == 0);

        Reservation overlappingClassroom = new Reservation();
        overlappingClassroom.setReservationCode("TSTO-" + shortId());
        overlappingClassroom.setUserId(studentId);
        overlappingClassroom.setClassroomId(roomId);
        overlappingClassroom.setReservationDate(TOMORROW);
        overlappingClassroom.setStartTime(LocalTime.of(10, 0));
        overlappingClassroom.setEndTime(LocalTime.of(12, 0));
        overlappingClassroom.setPurpose("Overlapping classroom request.");
        check("overlapping classroom reservation rejected",
                !reservationService.createBookings(List.of(
                        new ReservationBooking(ReservationBooking.Kind.CLASSROOM,
                                overlappingClassroom, List.of()))));

        Reservation pastClassroom = new Reservation();
        pastClassroom.setReservationCode("TSTP-" + shortId());
        pastClassroom.setUserId(studentId);
        pastClassroom.setClassroomId(roomId);
        pastClassroom.setReservationDate(LocalDate.now().minusDays(1));
        pastClassroom.setStartTime(LocalTime.of(9, 0));
        pastClassroom.setEndTime(LocalTime.of(10, 0));
        pastClassroom.setPurpose("Past classroom request.");
        check("classroom reservation in the past rejected",
                !reservationService.createBookings(List.of(
                        new ReservationBooking(ReservationBooking.Kind.CLASSROOM,
                                pastClassroom, List.of()))));

        // --------------------------------------------------------------
        // 6b. A classroom and equipment are never reserved together
        // --------------------------------------------------------------
        Reservation mixedClassroom = new Reservation();
        mixedClassroom.setReservationCode("TSTM-" + shortId());
        mixedClassroom.setUserId(studentId);
        mixedClassroom.setClassroomId(roomId);
        mixedClassroom.setReservationDate(TOMORROW);
        mixedClassroom.setStartTime(LocalTime.of(15, 0));
        mixedClassroom.setEndTime(LocalTime.of(17, 0));
        mixedClassroom.setPurpose("Classroom and equipment in one transaction.");

        Reservation mixedEquipment = new Reservation();
        mixedEquipment.setReservationCode("TSTM-E-" + shortId());
        mixedEquipment.setUserId(studentId);
        mixedEquipment.setPurpose("Classroom and equipment in one transaction.");
        mixedEquipment.setEquipmentBorrowDate(TOMORROW);
        mixedEquipment.setEquipmentBorrowTime(LocalTime.of(15, 0));
        mixedEquipment.setReturnDate(TOMORROW);
        mixedEquipment.setReturnTime(LocalTime.of(17, 0));

        check("classroom + equipment in one transaction rejected",
                !reservationService.createBookings(List.of(
                        new ReservationBooking(ReservationBooking.Kind.CLASSROOM,
                                mixedClassroom, List.of()),
                        new ReservationBooking(ReservationBooking.Kind.EQUIPMENT,
                                mixedEquipment, List.of(new ReservationItem(1, 1))))));
        check("no record stored for the mixed request",
                scalarInt("SELECT COUNT(*) FROM reservation WHERE reservation_code IN ('"
                        + mixedClassroom.getReservationCode() + "', '"
                        + mixedEquipment.getReservationCode() + "')") == 0);

        // --------------------------------------------------------------
        // 7. Equipment-only workflow (no classroom, no event schedule)
        // --------------------------------------------------------------
        Reservation equipmentReservation = new Reservation();
        equipmentReservation.setReservationCode("TSTE-" + shortId());
        equipmentReservation.setUserId(studentId);
        equipmentReservation.setPurpose("Integration test equipment reservation.");
        equipmentReservation.setEquipmentBorrowDate(TOMORROW);
        equipmentReservation.setEquipmentBorrowTime(LocalTime.of(8, 0));
        equipmentReservation.setReturnDate(TOMORROW);
        equipmentReservation.setReturnTime(LocalTime.of(17, 0));

        List<ReservationItem> items = List.of(
                new ReservationItem(testEquipmentId, 2),
                new ReservationItem(1, 1));

        boolean equipmentSaved = reservationService.createBookings(List.of(
                new ReservationBooking(ReservationBooking.Kind.EQUIPMENT,
                        equipmentReservation, items)));
        check("equipment-only reservation submitted without a classroom", equipmentSaved);

        String equipmentType = scalarString("SELECT reservation_type FROM reservation "
                + "WHERE reservation_code = '" + equipmentReservation.getReservationCode() + "'");
        check("stored as reservation_type Equipment", "Equipment".equals(equipmentType));
        check("equipment_reservation child row created",
                scalarInt("SELECT COUNT(*) FROM equipment_reservation er "
                        + "JOIN reservation r ON r.reservation_id = er.reservation_id "
                        + "WHERE r.reservation_code = '"
                        + equipmentReservation.getReservationCode() + "'") == 1);
        check("no classroom_reservation row for equipment booking",
                scalarInt("SELECT COUNT(*) FROM classroom_reservation cr "
                        + "JOIN reservation r ON r.reservation_id = cr.reservation_id "
                        + "WHERE r.reservation_code = '"
                        + equipmentReservation.getReservationCode() + "'") == 0);

        int equipmentReservationId = scalarInt("SELECT reservation_id FROM reservation "
                + "WHERE reservation_code = '" + equipmentReservation.getReservationCode() + "'");
        List<ReservationItem> savedItems =
                new ReservationItemServiceImpl(reservationItemDAO)
                        .getItemsByReservationId(equipmentReservationId);
        check("both equipment lines saved", savedItems.size() == 2);
        check("available stock reduced by the committed quantity",
                catalogService.getAvailableQuantity(testEquipmentId) == 3);

        Reservation tooMany = new Reservation();
        tooMany.setReservationCode("TSTQ-" + shortId());
        tooMany.setUserId(studentId);
        tooMany.setPurpose("Over-booked equipment request.");
        tooMany.setEquipmentBorrowDate(TOMORROW);
        tooMany.setEquipmentBorrowTime(LocalTime.of(9, 0));
        tooMany.setReturnDate(TOMORROW);
        tooMany.setReturnTime(LocalTime.of(10, 0));
        check("request exceeding remaining stock rejected",
                !reservationService.createBookings(List.of(
                        new ReservationBooking(ReservationBooking.Kind.EQUIPMENT, tooMany,
                                List.of(new ReservationItem(testEquipmentId, 4))))));

        Reservation invalidPeriod = new Reservation();
        invalidPeriod.setReservationCode("TSTI-" + shortId());
        invalidPeriod.setUserId(studentId);
        invalidPeriod.setPurpose("Invalid borrow period.");
        invalidPeriod.setEquipmentBorrowDate(TOMORROW);
        invalidPeriod.setEquipmentBorrowTime(LocalTime.of(17, 0));
        invalidPeriod.setReturnDate(TOMORROW);
        invalidPeriod.setReturnTime(LocalTime.of(9, 0));
        check("return before borrow rejected",
                !reservationService.createBookings(List.of(
                        new ReservationBooking(ReservationBooking.Kind.EQUIPMENT, invalidPeriod,
                                List.of(new ReservationItem(testEquipmentId, 1))))));

        check("total stock cannot drop below committed quantity",
                !catalogService.saveEquipment(withQuantity(savedEquipment, 1), null, false).isSuccess());

        // --------------------------------------------------------------
        // 8. Admin review workflow
        // --------------------------------------------------------------
        OperationResult approve = adminReservationService.approve(
                equipmentReservationId, adminId, "Approved by integration test.");
        check("admin approves equipment reservation: " + approve.getMessage(), approve.isSuccess());
        check("status is Approved",
                "Approved".equals(scalarString("SELECT reservation_status FROM reservation WHERE reservation_id = "
                        + equipmentReservationId)));
        check("approval records reviewer and timestamp",
                scalarInt("SELECT COUNT(*) FROM reservation WHERE reservation_id = "
                        + equipmentReservationId + " AND reviewed_by = " + adminId
                        + " AND reviewed_at IS NOT NULL") == 1);
        check("approving twice is refused",
                !adminReservationService.approve(equipmentReservationId, adminId, null).isSuccess());

        OperationResult cancelApproved = adminReservationService.cancel(
                equipmentReservationId, adminId, "Cancelled by integration test.");
        check("admin cancels an approved reservation", cancelApproved.isSuccess());
        check("cancelled reservation releases stock",
                catalogService.getAvailableQuantity(testEquipmentId) == 5);

        int classroomReservationId = scalarInt("SELECT reservation_id FROM reservation "
                + "WHERE reservation_code = '" + classroomReservation.getReservationCode() + "'");
        OperationResult reject = adminReservationService.reject(
                classroomReservationId, adminId, "Schedule conflict with a department meeting.");
        check("admin rejects with remarks: " + reject.getMessage(), reject.isSuccess());
        check("rejection remarks stored",
                "Schedule conflict with a department meeting.".equals(scalarString(
                        "SELECT admin_remarks FROM reservation WHERE reservation_id = "
                                + classroomReservationId)));
        check("rejected classroom slot is released",
                reservationService.areResourcesAvailable(roomId, TOMORROW,
                        LocalTime.of(9, 0), LocalTime.of(11, 0), List.of()));

        // --------------------------------------------------------------
        // 9. Admin user management and dashboard statistics
        // --------------------------------------------------------------
        check("admin can deactivate an account",
                adminUserService.setAccountStatus(studentId, "Inactive").isSuccess());
        check("deactivated account cannot sign in",
                loginService.login(studentSchoolId, "Test@12345") == null);
        check("admin can reactivate an account",
                adminUserService.setAccountStatus(studentId, "Active").isSuccess());
        check("reactivated account can sign in",
                loginService.login(studentSchoolId, "Test@12345") != null);

        execute("INSERT INTO classroom (classroom_code, classroom_name, category_id, building_id, "
                + "capacity, status) VALUES ('TST-DEL-" + shortId()
                + "', 'Disposable Room', 1, 1, 10, 'Active')");
        Classroom disposable = classroomDAO.findByCode(scalarString(
                "SELECT classroom_code FROM classroom WHERE classroom_name = 'Disposable Room'"));
        check("unreferenced classroom can be deleted",
                catalogService.deleteClassroom(disposable.getClassroomId()).isSuccess());

        int freshRoomId = roomId;
        check("classroom referenced by reservations cannot be deleted",
                !catalogService.deleteClassroom(freshRoomId).isSuccess());
        check("classroom can be deactivated instead",
                catalogService.setClassroomStatus(freshRoomId, "Inactive").isSuccess());
        check("deactivation is stored",
                "Inactive".equals(classroomDAO.findById(freshRoomId).getClassroomStatus()));

        // --------------------------------------------------------------
        // 9b. Student cancellation and dashboard queries
        // --------------------------------------------------------------
        // The room was deactivated by the test above; re-activate it first.
        check("classroom can be activated again",
                catalogService.setClassroomStatus(roomId, "Active").isSuccess());

        Reservation cancellable = new Reservation();
        cancellable.setReservationCode("TSTX-" + shortId());
        cancellable.setUserId(studentId);
        cancellable.setClassroomId(roomId);
        cancellable.setReservationDate(TOMORROW);
        cancellable.setStartTime(LocalTime.of(13, 0));
        cancellable.setEndTime(LocalTime.of(14, 0));
        cancellable.setPurpose("Cancellation test reservation.");
        check("second classroom reservation submitted",
                reservationService.createBookings(List.of(
                        new ReservationBooking(ReservationBooking.Kind.CLASSROOM,
                                cancellable, List.of()))));

        int cancellableId = scalarInt("SELECT reservation_id FROM reservation "
                + "WHERE reservation_code = '" + cancellable.getReservationCode() + "'");
        com.dssc.service.ReservationCancellationService cancellationService =
                new com.dssc.service.impl.ReservationCancellationServiceImpl(
                        new com.dssc.dao.impl.ReservationCancellationDAOImpl());
        check("student can cancel a pending reservation",
                cancellationService.cancelPendingReservation(cancellableId, studentId)
                        == com.dssc.service.ReservationCancellationService
                                .CancellationResult.CANCELLED);
        check("cancellation releases the classroom slot",
                reservationService.areResourcesAvailable(roomId, TOMORROW,
                        LocalTime.of(13, 0), LocalTime.of(14, 0), List.of()));
        check("student cannot cancel somebody else's reservation",
                cancellationService.cancelPendingReservation(cancellableId, adminId)
                        == com.dssc.service.ReservationCancellationService
                                .CancellationResult.NOT_ELIGIBLE);

        com.dssc.dao.StudentDashboardDAO studentDashboardDAO =
                new com.dssc.dao.impl.StudentDashboardDAOImpl();
        check("student dashboard reads recent reservations",
                !studentDashboardDAO.getRecentReservations(studentId, 5).isEmpty());
        check("student dashboard reads equipment names",
                studentDashboardDAO.getReservationEquipmentNames(equipmentReservationId) != null);
        check("student dashboard reads approved/used counters",
                studentDashboardDAO.getApprovedReservationsCount(studentId) >= 0
                        && studentDashboardDAO.getUsedClassroomsCount() >= 0
                        && studentDashboardDAO.getUsedEquipmentCount() >= 0);

        DashboardStatistics statistics = adminReservationService.getStatistics();
        check("dashboard counts come from MySQL",
                statistics.getTotalUsers() > 0
                        && statistics.getTotalClassrooms() > 0
                        && statistics.getTotalEquipment() > 0);
        check("pending counter is numeric",
                statistics.getPendingReservations() >= 0);

        // --------------------------------------------------------------
        // 10. FXML / controller reference validation (static)
        // --------------------------------------------------------------
        FxmlValidator.validate(projectRoot, projectRoot.resolve("src/main/resources"));

        // --------------------------------------------------------------
        // Result
        // --------------------------------------------------------------
        System.out.println();
        System.out.println("PASSED: " + passed + "   FAILED: " + failed);
        if (!failures.isEmpty()) {
            System.out.println("Failures:");
            failures.forEach(failure -> System.out.println(" - " + failure));
        }
        if (failed > 0) {
            System.exit(1);
        }
    }

    // ==============================================================
    // Helpers
    // ==============================================================

    private static Equipment withQuantity(Equipment source, int quantity) {
        Equipment copy = new Equipment();
        copy.setEquipmentId(source.getEquipmentId());
        copy.setEquipmentCode(source.getEquipmentCode());
        copy.setEquipmentName(source.getEquipmentName());
        copy.setCategoryId(source.getCategoryId());
        copy.setDescription(source.getDescription());
        copy.setImagePath(source.getImagePath());
        copy.setTotalQuantity(quantity);
        copy.setEquipmentStatus(source.getEquipmentStatus());
        return copy;
    }

    private static String shortId() {
        return UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }

    private static File createImage(String name, int width, int height, String format) throws Exception {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D graphics = image.createGraphics();
        graphics.setColor(new java.awt.Color(0x28, 0x6B, 0xC8));
        graphics.fillRect(0, 0, width, height);
        graphics.setColor(java.awt.Color.WHITE);
        graphics.fillOval(width / 4, height / 4, width / 2, height / 2);
        graphics.dispose();
        File file = new File(Files.createTempDirectory("dssc-img-").toFile(), name);
        ImageIO.write(image, format, file);
        return file;
    }

    private static void checkImageRejected(File file, String label) {
        try {
            imageStorage.saveImage(file, "classrooms");
            check(label + " rejected", false);
        } catch (ImageStorageService.ImageStorageException exception) {
            check(label + " rejected: " + exception.getMessage(),
                    exception.getMessage().contains("PNG, JPG, or JPEG"));
        }
    }

    private static void check(String name, boolean condition) {
        if (condition) {
            passed++;
            System.out.println("PASS  " + name);
        } else {
            failed++;
            failures.add(name);
            System.out.println("FAIL  " + name);
        }
    }

    private static Connection connection() throws Exception {
        return DatabaseConnection.getConnection();
    }

    private static boolean tableExists(String table) throws Exception {
        return scalarInt("SELECT COUNT(*) FROM information_schema.tables "
                + "WHERE table_schema = 'dssc_reservation_db' AND table_name = '" + table + "'") > 0;
    }

    private static boolean columnExists(String table, String column) throws Exception {
        return scalarInt("SELECT COUNT(*) FROM information_schema.columns "
                + "WHERE table_schema = 'dssc_reservation_db' AND table_name = '" + table
                + "' AND column_name = '" + column + "'") > 0;
    }

    private static String columnNullable(String table, String column) throws Exception {
        return scalarString("SELECT is_nullable FROM information_schema.columns "
                + "WHERE table_schema = 'dssc_reservation_db' AND table_name = '" + table
                + "' AND column_name = '" + column + "'");
    }

    private static int scalarInt(String sql) throws Exception {
        try (Connection connection = connection();
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(sql)) {
            return resultSet.next() ? resultSet.getInt(1) : 0;
        }
    }

    private static String scalarString(String sql) throws Exception {
        try (Connection connection = connection();
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(sql)) {
            return resultSet.next() ? resultSet.getString(1) : null;
        }
    }

    private static void execute(String sql) throws Exception {
        try (Connection connection = connection();
             Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }
}

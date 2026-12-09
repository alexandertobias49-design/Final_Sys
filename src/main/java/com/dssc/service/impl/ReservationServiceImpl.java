package com.dssc.service.impl;

import com.dssc.dao.ReservationDAO;
import com.dssc.dao.ReservationItemDAO;
import com.dssc.database.DatabaseConnection;
import com.dssc.model.AvailableTimeSlot;
import com.dssc.model.Reservation;
import com.dssc.model.ReservationItem;
import com.dssc.model.reservation.ReservationBooking;
import com.dssc.service.ReservationService;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class ReservationServiceImpl implements ReservationService {

    private final ReservationDAO reservationDAO;
    private final ReservationItemDAO reservationItemDAO;

    public ReservationServiceImpl(
            ReservationDAO reservationDAO,
            ReservationItemDAO reservationItemDAO
    ) {
        this.reservationDAO = Objects.requireNonNull(
                reservationDAO,
                "reservationDAO must not be null"
        );

        this.reservationItemDAO = Objects.requireNonNull(
                reservationItemDAO,
                "reservationItemDAO must not be null"
        );
    }

    // =========================================================
    // RETRIEVE ALL RESERVATIONS
    // =========================================================

    @Override
    public List<Reservation> getAllReservations() {
        try {
            return reservationDAO.getAllReservations();

        } catch (SQLException e) {
            System.err.println(
                    "Error retrieving reservations: " + e.getMessage()
            );

            return List.of();
        }
    }

    // =========================================================
    // RETRIEVE RESERVATIONS BY USER
    // =========================================================

    @Override
    public List<Reservation> getReservationsByUserId(int userId) {
        try {
            return reservationDAO.getReservationsByUserId(userId);

        } catch (SQLException e) {
            System.err.println(
                    "Error retrieving user reservations: " + e.getMessage()
            );

            return List.of();
        }
    }

    // =========================================================
    // FIND RESERVATION BY ID
    // =========================================================

    @Override
    public Reservation findById(int reservationId) {
        try {
            return reservationDAO.findById(reservationId);

        } catch (SQLException e) {
            System.err.println(
                    "Error finding reservation: " + e.getMessage()
            );

            return null;
        }
    }

    // =========================================================
    // FIND RESERVATION BY CODE
    // =========================================================

    @Override
    public Reservation findByCode(String reservationCode) {
        try {
            return reservationDAO.findByCode(reservationCode);

        } catch (SQLException e) {
            System.err.println(
                    "Error finding reservation code: " + e.getMessage()
            );

            return null;
        }
    }

    // =========================================================
    // CREATE RESERVATION WITH EQUIPMENT ITEMS
    // =========================================================

    @Override
    public boolean createReservationWithItems(
            Reservation reservation,
            List<ReservationItem> items
    ) {

        List<ReservationItem> safeItems =
                items == null
                        ? List.of()
                        : new ArrayList<>(items);

        // A classroom and equipment are never stored in the same reservation.
        if (reservation != null
                && reservation.getClassroomId() != null
                && !safeItems.isEmpty()) {

            System.err.println(
                    "A reservation cannot hold a classroom and equipment together."
            );

            return false;
        }

        // Validate reservation before opening a transaction.
        if (!isValidReservation(reservation, safeItems)) {
            return false;
        }

        // Normalize purpose before saving.
        reservation.setPurpose(
                reservation.getPurpose().trim()
        );

        /*
         * CLASSROOM-ONLY RESERVATION
         *
         * Equipment borrow and return schedules are not applicable.
         * Ensure that these values are NULL before inserting the
         * reservation into the database.
         */
        if (safeItems.isEmpty()) {
            reservation.setEquipmentBorrowDate(null);
            reservation.setEquipmentBorrowTime(null);
            reservation.setReturnDate(null);
            reservation.setReturnTime(null);
        }

        try (Connection connection = DatabaseConnection.getConnection()) {

            boolean originalAutoCommit = connection.getAutoCommit();
            int originalIsolation = connection.getTransactionIsolation();

            try {
                connection.setAutoCommit(false);
                connection.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);

                /*
                 * Lock the classroom / equipment rows before the final check.
                 * A second customer booking the same item now waits for this
                 * transaction to commit, and the check below then sees the new
                 * record instead of an empty slot.
                 */
                reservationDAO.lockBookingResources(
                        connection,
                        reservation.getClassroomId(),
                        safeItems
                );

                /*
                 * Final availability check is performed again
                 * inside the transaction before inserting the record.
                 */
                boolean available =
                        reservationDAO.areResourcesAvailable(
                                connection,
                                reservation.getClassroomId(),
                                reservation.getReservationDate(),
                                reservation.getStartTime(),
                                reservation.getEndTime(),
                                reservation.getEquipmentBorrowDate(),
                                reservation.getEquipmentBorrowTime(),
                                reservation.getReturnDate(),
                                reservation.getReturnTime(),
                                safeItems
                        );

                if (!available) {
                    connection.rollback();
                    return false;
                }

                // Insert reservation record.
                int reservationId =
                        reservationDAO.addReservation(
                                connection,
                                reservation
                        );

                /*
                 * Save reservation items only when equipment
                 * has actually been selected.
                 *
                 * Classroom-only reservations do not need
                 * ReservationItem records.
                 */
                if (!safeItems.isEmpty()) {

                    boolean itemsSaved =
                            reservationItemDAO.addReservationItems(
                                    connection,
                                    reservationId,
                                    safeItems
                            );

                    if (!itemsSaved) {
                        throw new SQLException(
                                "Failed to save reservation items."
                        );
                    }
                }

                connection.commit();
                return true;

            } catch (SQLException e) {

                try {
                    connection.rollback();

                } catch (SQLException rollbackError) {
                    e.addSuppressed(rollbackError);
                }

                System.err.println(
                        "Error creating reservation: " + e.getMessage()
                );

                return false;

            } finally {

                try {
                    connection.setAutoCommit(originalAutoCommit);
                    connection.setTransactionIsolation(originalIsolation);

                } catch (SQLException e) {
                    System.err.println(
                            "Error restoring connection settings: "
                                    + e.getMessage()
                    );
                }
            }

        } catch (SQLException e) {
            System.err.println(
                    "Database connection error: " + e.getMessage()
            );

            return false;
        }
    }

    // =========================================================
    // RESERVATION VALIDATION
    // =========================================================

    private boolean isValidReservation(
            Reservation reservation,
            List<ReservationItem> items
    ) {

        // RESERVATION OBJECT
        if (reservation == null) {
            return false;
        }

        // RESERVATION CODE
        if (reservation.getReservationCode() == null
                || reservation.getReservationCode().isBlank()) {
            return false;
        }

        // USER
        if (reservation.getUserId() <= 0) {
            return false;
        }

        // PURPOSE
        if (reservation.getPurpose() == null
                || reservation.getPurpose().isBlank()
                || reservation.getPurpose().trim().length() > 120) {
            return false;
        }

        // RESERVATION DATE AND TIME
        if (reservation.getReservationDate() == null
                || reservation.getStartTime() == null
                || reservation.getEndTime() == null) {
            return false;
        }

        // END TIME MUST BE AFTER START TIME
        if (!reservation.getStartTime().isBefore(
                reservation.getEndTime()
        )) {
            return false;
        }

        LocalDate today = LocalDate.now();
        LocalDateTime now = LocalDateTime.now();

        LocalDateTime eventStart =
                LocalDateTime.of(
                        reservation.getReservationDate(),
                        reservation.getStartTime()
                );

        LocalDateTime eventEnd =
                LocalDateTime.of(
                        reservation.getReservationDate(),
                        reservation.getEndTime()
                );

        // EVENT DATE MUST NOT BE IN THE PAST
        if (reservation.getReservationDate().isBefore(today)) {
            return false;
        }

        // EVENT START MUST BE STRICTLY IN THE FUTURE
        if (!eventStart.isAfter(now)) {
            return false;
        }

        // RESOURCE VALIDATION
        List<ReservationItem> safeItems =
                items == null ? List.of() : items;

        // At least one resource is required.
        if (reservation.getClassroomId() == null
                && safeItems.isEmpty()) {
            return false;
        }

        // Classroom ID must be positive when provided.
        if (reservation.getClassroomId() != null
                && reservation.getClassroomId() <= 0) {
            return false;
        }

        // =====================================================
        // EQUIPMENT ITEM VALIDATION
        // =====================================================

        for (ReservationItem item : safeItems) {

            if (item == null
                    || item.getEquipmentId() <= 0
                    || item.getQuantity() <= 0) {
                return false;
            }
        }

        // =====================================================
        // CLASSROOM-ONLY RESERVATION
        // =====================================================

        /*
         * No equipment was selected.
         *
         * Borrow Date, Borrow Time, Return Date, and Return Time
         * are not required and must not affect classroom validation.
         *
         * These fields will be normalized to NULL before saving.
         */
        if (safeItems.isEmpty()) {
            return true;
        }

        // =====================================================
        // EQUIPMENT RESERVATION VALIDATION
        // =====================================================

        // All equipment schedule fields are required.
        if (reservation.getEquipmentBorrowDate() == null
                || reservation.getEquipmentBorrowTime() == null
                || reservation.getReturnDate() == null
                || reservation.getReturnTime() == null) {
            return false;
        }

        // BORROW DATE VALIDATION
        if (reservation.getEquipmentBorrowDate().isBefore(today)
                || reservation.getEquipmentBorrowDate()
                .isAfter(reservation.getReservationDate())) {
            return false;
        }

        LocalDateTime equipmentBorrow =
                LocalDateTime.of(
                        reservation.getEquipmentBorrowDate(),
                        reservation.getEquipmentBorrowTime()
                );

        LocalDateTime equipmentReturn =
                LocalDateTime.of(
                        reservation.getReturnDate(),
                        reservation.getReturnTime()
                );

        // BORROW MUST BE STRICTLY IN THE FUTURE
        if (!equipmentBorrow.isAfter(now)) {
            return false;
        }

        // BORROW MUST BE ON OR BEFORE EVENT START
        if (equipmentBorrow.isAfter(eventStart)) {
            return false;
        }

        // RETURN MUST COVER THE EVENT END
        if (equipmentReturn.isBefore(eventEnd)) {
            return false;
        }

        // RETURN MUST BE LATER THAN BORROW
        if (!equipmentBorrow.isBefore(equipmentReturn)) {
            return false;
        }

        return true;
    }

    // =========================================================
    // LEGACY AVAILABILITY METHOD
    // =========================================================

    @Override
    public boolean areResourcesAvailable(
            Integer classroomId,
            LocalDate reservationDate,
            LocalTime startTime,
            LocalTime endTime,
            List<ReservationItem> items
    ) {
        try {
            return reservationDAO.areResourcesAvailable(
                    classroomId,
                    reservationDate,
                    startTime,
                    endTime,
                    items
            );

        } catch (SQLException e) {
            System.err.println(
                    "Error checking resource availability: "
                            + e.getMessage()
            );

            return false;
        }
    }

    // =========================================================
    // LEGACY AVAILABILITY METHOD WITH RETURN SCHEDULE
    // =========================================================

    @Override
    public boolean areResourcesAvailable(
            Integer classroomId,
            LocalDate reservationDate,
            LocalTime startTime,
            LocalTime endTime,
            LocalDate returnDate,
            LocalTime returnTime,
            List<ReservationItem> items
    ) {
        try {
            return reservationDAO.areResourcesAvailable(
                    classroomId,
                    reservationDate,
                    startTime,
                    endTime,
                    returnDate,
                    returnTime,
                    items
            );

        } catch (SQLException e) {
            System.err.println(
                    "Error checking resource availability: "
                            + e.getMessage()
            );

            return false;
        }
    }

    // =========================================================
    // NEW AVAILABILITY METHOD WITH SEPARATE BORROW PERIOD
    // =========================================================

    @Override
    public boolean areResourcesAvailable(
            Integer classroomId,
            LocalDate reservationDate,
            LocalTime startTime,
            LocalTime endTime,
            LocalDate equipmentBorrowDate,
            LocalTime equipmentBorrowTime,
            LocalDate returnDate,
            LocalTime returnTime,
            List<ReservationItem> items
    ) {
        try {
            return reservationDAO.areResourcesAvailable(
                    classroomId,
                    reservationDate,
                    startTime,
                    endTime,
                    equipmentBorrowDate,
                    equipmentBorrowTime,
                    returnDate,
                    returnTime,
                    items
            );

        } catch (SQLException e) {
            System.err.println(
                    "Error checking resource availability: "
                            + e.getMessage()
            );

            return false;
        }
    }

    // =========================================================
    // CLASSROOM RESERVATION RECORDS
    // =========================================================

    @Override
    public List<Reservation> getReservationsByClassroomAndDate(
            int classroomId,
            LocalDate reservationDate
    ) throws SQLException {

        return reservationDAO.getReservationsByClassroomAndDate(
                classroomId,
                reservationDate
        );
    }

    @Override
    public List<Reservation> getEquipmentConflicts(
            int equipmentId,
            LocalDate borrowDate,
            LocalTime borrowTime,
            LocalDate returnDate,
            LocalTime returnTime
    ) throws SQLException {

        return reservationDAO.getEquipmentConflicts(
                equipmentId,
                borrowDate,
                borrowTime,
                returnDate,
                returnTime
        );
    }

    // =========================================================
    // AVAILABLE CLASSROOM TIME SLOTS
    // =========================================================

    @Override
    public List<AvailableTimeSlot> getAvailableTimeSlots(
            int classroomId,
            LocalDate reservationDate,
            LocalTime openingTime,
            LocalTime closingTime
    ) throws SQLException {

        List<AvailableTimeSlot> availableSlots = new ArrayList<>();

        if (reservationDate == null
                || openingTime == null
                || closingTime == null
                || !openingTime.isBefore(closingTime)) {
            return availableSlots;
        }

        List<Reservation> reservations =
                getReservationsByClassroomAndDate(
                        classroomId,
                        reservationDate
                );

        LocalTime currentTime = openingTime;

        for (Reservation reservation : reservations) {

            LocalTime reservationStart =
                    reservation.getStartTime();

            LocalTime reservationEnd =
                    reservation.getEndTime();

            if (reservationStart == null
                    || reservationEnd == null
                    || !reservationStart.isBefore(reservationEnd)) {
                continue;
            }

            if (!reservationStart.isBefore(closingTime)
                    || !reservationEnd.isAfter(openingTime)) {
                continue;
            }

            LocalTime occupiedStart =
                    reservationStart.isBefore(openingTime)
                            ? openingTime
                            : reservationStart;

            LocalTime occupiedEnd =
                    reservationEnd.isAfter(closingTime)
                            ? closingTime
                            : reservationEnd;

            if (occupiedStart.isAfter(currentTime)) {
                availableSlots.add(
                        new AvailableTimeSlot(
                                currentTime,
                                occupiedStart
                        )
                );
            }

            if (occupiedEnd.isAfter(currentTime)) {
                currentTime = occupiedEnd;
            }

            if (!currentTime.isBefore(closingTime)) {
                break;
            }
        }

        if (currentTime.isBefore(closingTime)) {
            availableSlots.add(
                    new AvailableTimeSlot(
                            currentTime,
                            closingTime
                    )
            );
        }

        return availableSlots;
    }

    // =========================================================
    // UPDATE RESERVATION STATUS
    // =========================================================

    @Override
    public boolean updateReservationStatus(
            int reservationId,
            String status,
            String adminRemarks,
            int reviewedBy
    ) {
        try {
            return reservationDAO.updateReservationStatus(
                    reservationId,
                    status,
                    adminRemarks,
                    reviewedBy
            );

        } catch (SQLException e) {
            System.err.println(
                    "Error updating reservation status: " + e.getMessage()
            );

            return false;
        }
    }

    // =========================================================
    // BOOKING AVAILABILITY
    // =========================================================

    @Override
    public boolean areBookingsAvailable(
            List<ReservationBooking> bookings
    ) {

        if (bookings == null || bookings.isEmpty()) {
            return false;
        }

        try (Connection connection = DatabaseConnection.getConnection()) {

            for (ReservationBooking booking : bookings) {

                if (!isBookingAvailable(connection, booking)) {
                    return false;
                }
            }

            return true;

        } catch (SQLException e) {
            System.err.println(
                    "Error checking booking availability: "
                            + e.getMessage()
            );

            return false;
        }
    }

    private boolean isBookingAvailable(
            Connection connection,
            ReservationBooking booking
    ) throws SQLException {

        if (booking == null || booking.getReservation() == null) {
            return false;
        }

        Reservation reservation = booking.getReservation();

        if (booking.isClassroomBooking()) {

            return reservationDAO.isClassroomAvailable(
                    connection,
                    reservation.getClassroomId(),
                    reservation.getReservationDate(),
                    reservation.getStartTime(),
                    reservation.getEndTime()
            );
        }

        if (booking.isEquipmentBooking()) {

            return reservationDAO.areEquipmentItemsAvailable(
                    connection,
                    reservation.getEquipmentBorrowDate(),
                    reservation.getEquipmentBorrowTime(),
                    reservation.getReturnDate(),
                    reservation.getReturnTime(),
                    booking.getItems()
            );
        }

        return false;
    }

    // =========================================================
    // CREATE BOOKINGS (SEPARATE RECORDS, ONE TRANSACTION)
    // =========================================================

    @Override
    public boolean createBookings(List<ReservationBooking> bookings) {

        if (bookings == null || bookings.isEmpty()) {
            return false;
        }

        /*
         * One transaction stores one kind of resource only: a classroom or
         * equipment. Mixing them would create the combined reservation the
         * Make Reservation form no longer allows.
         */
        ReservationBooking.Kind kind = bookings.get(0) == null
                ? null
                : bookings.get(0).getKind();

        for (ReservationBooking booking : bookings) {

            if (booking == null || booking.getKind() != kind) {

                System.err.println(
                        "A reservation transaction cannot mix classroom and equipment bookings."
                );

                return false;
            }
        }

        // Validate every record before opening a transaction.
        for (ReservationBooking booking : bookings) {

            if (!isValidBooking(booking)) {
                return false;
            }
        }

        try (Connection connection = DatabaseConnection.getConnection()) {

            boolean originalAutoCommit = connection.getAutoCommit();
            int originalIsolation = connection.getTransactionIsolation();

            try {
                connection.setAutoCommit(false);
                connection.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);

                /*
                 * Lock every resource of the request before checking it, so a
                 * classroom and its equipment cannot be taken by another
                 * customer between the check and the insert.
                 */
                for (ReservationBooking booking : bookings) {

                    Reservation lockedReservation = booking.getReservation();

                    reservationDAO.lockBookingResources(
                            connection,
                            booking.isClassroomBooking()
                                    ? lockedReservation.getClassroomId()
                                    : null,
                            booking.isEquipmentBooking()
                                    ? booking.getItems()
                                    : List.of()
                    );
                }

                // Final availability check inside the transaction.
                for (ReservationBooking booking : bookings) {

                    if (!isBookingAvailable(connection, booking)) {
                        connection.rollback();
                        return false;
                    }
                }

                // Insert each record separately.
                for (ReservationBooking booking : bookings) {

                    int reservationId =
                            reservationDAO.addReservation(
                                    connection,
                                    booking.getReservation()
                            );

                    // Only equipment records have ReservationItem rows.
                    if (booking.isEquipmentBooking()) {

                        boolean itemsSaved =
                                reservationItemDAO.addReservationItems(
                                        connection,
                                        reservationId,
                                        booking.getItems()
                                );

                        if (!itemsSaved) {
                            throw new SQLException(
                                    "Failed to save reservation items."
                            );
                        }
                    }
                }

                connection.commit();
                return true;

            } catch (SQLException e) {

                try {
                    connection.rollback();

                } catch (SQLException rollbackError) {
                    e.addSuppressed(rollbackError);
                }

                System.err.println(
                        "Error creating reservation: " + e.getMessage()
                );

                return false;

            } finally {

                try {
                    connection.setAutoCommit(originalAutoCommit);
                    connection.setTransactionIsolation(originalIsolation);

                } catch (SQLException e) {
                    System.err.println(
                            "Error restoring connection settings: "
                                    + e.getMessage()
                    );
                }
            }

        } catch (SQLException e) {
            System.err.println(
                    "Database connection error: " + e.getMessage()
            );

            return false;
        }
    }

    // =========================================================
    // BOOKING VALIDATION
    // =========================================================

    private boolean isValidBooking(ReservationBooking booking) {

        if (booking == null || booking.getReservation() == null) {
            return false;
        }

        Reservation reservation = booking.getReservation();

        // Common fields.
        if (reservation.getReservationCode() == null
                || reservation.getReservationCode().isBlank()
                || reservation.getUserId() <= 0
                || reservation.getPurpose() == null
                || reservation.getPurpose().isBlank()
                || reservation.getPurpose().trim().length() > 120) {
            return false;
        }

        reservation.setPurpose(reservation.getPurpose().trim());

        LocalDate today = LocalDate.now();
        LocalDateTime now = LocalDateTime.now();

        // -----------------------------------------------------
        // CLASSROOM RECORD
        // -----------------------------------------------------
        if (booking.isClassroomBooking()) {

            if (reservation.getClassroomId() == null
                    || reservation.getClassroomId() <= 0
                    || !booking.getItems().isEmpty()
                    || reservation.getReservationDate() == null
                    || reservation.getStartTime() == null
                    || reservation.getEndTime() == null
                    || !reservation.getStartTime()
                    .isBefore(reservation.getEndTime())) {
                return false;
            }

            if (reservation.getReservationDate().isBefore(today)) {
                return false;
            }

            LocalDateTime eventStart = LocalDateTime.of(
                    reservation.getReservationDate(),
                    reservation.getStartTime()
            );

            if (!eventStart.isAfter(now)) {
                return false;
            }

            // Equipment schedule is not applicable.
            reservation.setEquipmentBorrowDate(null);
            reservation.setEquipmentBorrowTime(null);
            reservation.setReturnDate(null);
            reservation.setReturnTime(null);

            return true;
        }

        // -----------------------------------------------------
        // EQUIPMENT RECORD
        // -----------------------------------------------------
        if (booking.isEquipmentBooking()) {

            if (reservation.getClassroomId() != null
                    || booking.getItems().isEmpty()
                    || reservation.getEquipmentBorrowDate() == null
                    || reservation.getEquipmentBorrowTime() == null
                    || reservation.getReturnDate() == null
                    || reservation.getReturnTime() == null) {
                return false;
            }

            for (ReservationItem item : booking.getItems()) {

                if (item == null
                        || item.getEquipmentId() <= 0
                        || item.getQuantity() <= 0) {
                    return false;
                }
            }

            LocalDateTime borrow = LocalDateTime.of(
                    reservation.getEquipmentBorrowDate(),
                    reservation.getEquipmentBorrowTime()
            );

            LocalDateTime returned = LocalDateTime.of(
                    reservation.getReturnDate(),
                    reservation.getReturnTime()
            );

            if (reservation.getEquipmentBorrowDate().isBefore(today)
                    || !borrow.isAfter(now)
                    || !borrow.isBefore(returned)) {
                return false;
            }

            // Event schedule is not applicable.
            reservation.setReservationDate(null);
            reservation.setStartTime(null);
            reservation.setEndTime(null);

            return true;
        }

        return false;
    }
}

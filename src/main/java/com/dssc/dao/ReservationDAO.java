
package com.dssc.dao;

import com.dssc.model.Reservation;
import com.dssc.model.ReservationItem;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface ReservationDAO {

    List<Reservation> getAllReservations() throws SQLException;

    List<Reservation> getReservationsByUserId(int userId)
            throws SQLException;

    Reservation findById(int reservationId) throws SQLException;

    Reservation findByCode(String reservationCode) throws SQLException;

    int addReservation(
            Connection connection,
            Reservation reservation
    ) throws SQLException;

    boolean updateReservationStatus(
            int reservationId,
            String status,
            String adminRemarks,
            int reviewedBy
    ) throws SQLException;

    // Legacy availability method.
    boolean areResourcesAvailable(
            Integer classroomId,
            LocalDate reservationDate,
            LocalTime startTime,
            LocalTime endTime,
            List<ReservationItem> items
    ) throws SQLException;

    // Legacy method with return schedule.
    boolean areResourcesAvailable(
            Integer classroomId,
            LocalDate reservationDate,
            LocalTime startTime,
            LocalTime endTime,
            LocalDate returnDate,
            LocalTime returnTime,
            List<ReservationItem> items
    ) throws SQLException;

    // New method with separate equipment borrowing schedule.
    boolean areResourcesAvailable(
            Integer classroomId,
            LocalDate reservationDate,
            LocalTime startTime,
            LocalTime endTime,
            LocalDate equipmentBorrowDate,
            LocalTime equipmentBorrowTime,
            LocalDate returnDate,
            LocalTime returnTime,
            List<ReservationItem> items
    ) throws SQLException;

    // Legacy transaction-based availability method.
    boolean areResourcesAvailable(
            Connection connection,
            Integer classroomId,
            LocalDate reservationDate,
            LocalTime startTime,
            LocalTime endTime,
            List<ReservationItem> items
    ) throws SQLException;

    // Legacy transaction-based method with return schedule.
    boolean areResourcesAvailable(
            Connection connection,
            Integer classroomId,
            LocalDate reservationDate,
            LocalTime startTime,
            LocalTime endTime,
            LocalDate returnDate,
            LocalTime returnTime,
            List<ReservationItem> items
    ) throws SQLException;

    // New transaction-based method with independent equipment schedule.
    boolean areResourcesAvailable(
            Connection connection,
            Integer classroomId,
            LocalDate reservationDate,
            LocalTime startTime,
            LocalTime endTime,
            LocalDate equipmentBorrowDate,
            LocalTime equipmentBorrowTime,
            LocalDate returnDate,
            LocalTime returnTime,
            List<ReservationItem> items
    ) throws SQLException;

    List<Reservation> getReservationsByClassroomAndDate(
            int classroomId,
            LocalDate reservationDate
    ) throws SQLException;

    /**
     * Pending/Approved equipment reservations that overlap the given borrow
     * period and actually contain the equipment. Used to tell the student who
     * holds the equipment and when it comes back.
     */
    List<Reservation> getEquipmentConflicts(
            int equipmentId,
            LocalDate borrowDate,
            LocalTime borrowTime,
            LocalDate returnDate,
            LocalTime returnTime
    ) throws SQLException;

    // Classroom record: classroom + event schedule only.
    boolean isClassroomAvailable(
            Connection connection,
            Integer classroomId,
            LocalDate reservationDate,
            LocalTime startTime,
            LocalTime endTime
    ) throws SQLException;

    // Equipment record: equipment items + borrow/return schedule only.
    boolean areEquipmentItemsAvailable(
            Connection connection,
            LocalDate equipmentBorrowDate,
            LocalTime equipmentBorrowTime,
            LocalDate returnDate,
            LocalTime returnTime,
            List<ReservationItem> items
    ) throws SQLException;

    /**
     * Locks the classroom row and every equipment row a booking needs, inside
     * the booking transaction. Two customers booking the same item then run one
     * after the other, so the availability check and the insert cannot
     * interleave and create two active reservations for one slot.
     */
    void lockBookingResources(
            Connection connection,
            Integer classroomId,
            List<ReservationItem> items
    ) throws SQLException;

    /**
     * Locks one reservation header row and returns it, or null when the record
     * does not exist. Used by the approval transaction.
     */
    Reservation findByIdForUpdate(
            Connection connection,
            int reservationId
    ) throws SQLException;

    /**
     * Status update for an approval transaction: it only applies when the
     * stored status still equals the expected one, so a stale or concurrent
     * review cannot overwrite another decision.
     */
    boolean updateReservationStatus(
            Connection connection,
            int reservationId,
            String status,
            String adminRemarks,
            int reviewedBy,
            String expectedStatus
    ) throws SQLException;
}

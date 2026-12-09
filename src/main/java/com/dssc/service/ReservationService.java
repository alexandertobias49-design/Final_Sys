
package com.dssc.service;

import com.dssc.model.AvailableTimeSlot;
import com.dssc.model.Reservation;
import com.dssc.model.ReservationItem;
import com.dssc.model.reservation.ReservationBooking;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface ReservationService {

    List<Reservation> getAllReservations();

    List<Reservation> getReservationsByUserId(int userId);

    Reservation findById(int reservationId);

    Reservation findByCode(String reservationCode);

    boolean createReservationWithItems(
            Reservation reservation,
            List<ReservationItem> items
    );

    // Legacy availability method.
    boolean areResourcesAvailable(
            Integer classroomId,
            LocalDate reservationDate,
            LocalTime startTime,
            LocalTime endTime,
            List<ReservationItem> items
    );

    // Legacy availability method with return schedule.
    boolean areResourcesAvailable(
            Integer classroomId,
            LocalDate reservationDate,
            LocalTime startTime,
            LocalTime endTime,
            LocalDate returnDate,
            LocalTime returnTime,
            List<ReservationItem> items
    );

    // New method with independent equipment borrowing schedule.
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
    );

    List<Reservation> getReservationsByClassroomAndDate(
            int classroomId,
            LocalDate reservationDate
    ) throws SQLException;

    List<Reservation> getEquipmentConflicts(
            int equipmentId,
            LocalDate borrowDate,
            LocalTime borrowTime,
            LocalDate returnDate,
            LocalTime returnTime
    ) throws SQLException;

    List<AvailableTimeSlot> getAvailableTimeSlots(
            int classroomId,
            LocalDate reservationDate,
            LocalTime openingTime,
            LocalTime closingTime
    ) throws SQLException;

    boolean updateReservationStatus(
            int reservationId,
            String status,
            String adminRemarks,
            int reviewedBy
    );

    // ---------------------------------------------------------
    // Booking based methods (one booking = one stored record)
    // ---------------------------------------------------------

    // Every booking must be available.
    boolean areBookingsAvailable(List<ReservationBooking> bookings);

    // Stores all bookings in one transaction (all or nothing).
    boolean createBookings(List<ReservationBooking> bookings);
}

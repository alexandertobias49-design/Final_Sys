package com.dssc.service.reservation;

import com.dssc.model.Reservation;
import com.dssc.model.reservation.ReservationBooking;
import com.dssc.model.reservation.ReservationRequest;
import com.dssc.validation.reservation.ClassroomOnlyValidator;

import java.util.List;

/**
 * Classroom Only
 *
 *   Classroom ........ required
 *   Date / Start / End required
 *   Borrow / Return .. not applicable
 *   Purpose .......... required
 */
public class ClassroomOnlyMode extends ReservationMode {

    private final ClassroomOnlyValidator scheduleValidator =
            new ClassroomOnlyValidator();

    @Override
    public String getName() {
        return "Classroom Only";
    }

    @Override
    public String validate(ReservationRequest request) {

        if (!request.hasClassroom()) {
            return "Please select a classroom.";
        }

        String purposeError = validatePurpose(request.getPurpose());

        if (purposeError != null) {
            return purposeError;
        }

        return scheduleValidator.validate(
                request.getReservationDate(),
                request.getStartTime(),
                request.getEndTime()
        );
    }

    @Override
    public List<ReservationBooking> buildBookings(
            ReservationRequest request
    ) {

        Reservation reservation = new Reservation();

        reservation.setClassroomId(
                request.getClassroom().getClassroomId()
        );
        reservation.setClassroomName(
                request.getClassroom().getClassroomName()
        );

        reservation.setReservationDate(request.getReservationDate());
        reservation.setStartTime(request.getStartTime());
        reservation.setEndTime(request.getEndTime());

        // Equipment schedule is not applicable.
        reservation.setEquipmentBorrowDate(null);
        reservation.setEquipmentBorrowTime(null);
        reservation.setReturnDate(null);
        reservation.setReturnTime(null);

        applyCommonReservationFields(reservation, request);

        return List.of(
                new ReservationBooking(
                        ReservationBooking.Kind.CLASSROOM,
                        reservation,
                        List.of()
                )
        );
    }

    @Override
    public String getAvailableMessage() {
        return "Your classroom schedule is available.";
    }
}

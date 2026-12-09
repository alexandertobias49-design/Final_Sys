package com.dssc.service.reservation;

import com.dssc.model.Reservation;
import com.dssc.model.reservation.ReservationBooking;
import com.dssc.model.reservation.ReservationRequest;
import com.dssc.validation.reservation.EquipmentCartValidator;
import com.dssc.validation.reservation.EquipmentOnlyValidator;

import java.util.List;

/**
 * Equipment Only
 *
 *   Classroom ......... optional / not selected
 *   Date / Start / End  not applicable
 *   Borrow Date / Time  required
 *   Return Date / Time  required
 *   Purpose ........... required
 */
public class EquipmentOnlyMode extends ReservationMode {

    private final EquipmentCartValidator cartValidator =
            new EquipmentCartValidator();

    private final EquipmentOnlyValidator scheduleValidator =
            new EquipmentOnlyValidator();

    @Override
    public String getName() {
        return "Equipment Only";
    }

    @Override
    public String validate(ReservationRequest request) {

        if (!request.hasEquipment()) {
            return "Please add at least one equipment.";
        }

        String purposeError = validatePurpose(request.getPurpose());

        if (purposeError != null) {
            return purposeError;
        }

        String cartError =
                cartValidator.validate(request.getItems());

        if (cartError != null) {
            return cartError;
        }

        return scheduleValidator.validate(
                request.getBorrowDate(),
                request.getBorrowTime(),
                request.getReturnDate(),
                request.getReturnTime()
        );
    }

    @Override
    public List<ReservationBooking> buildBookings(
            ReservationRequest request
    ) {

        Reservation reservation = new Reservation();

        // No classroom and no event schedule.
        reservation.setClassroomId(null);
        reservation.setClassroomName(null);
        reservation.setReservationDate(null);
        reservation.setStartTime(null);
        reservation.setEndTime(null);

        reservation.setEquipmentBorrowDate(request.getBorrowDate());
        reservation.setEquipmentBorrowTime(request.getBorrowTime());
        reservation.setReturnDate(request.getReturnDate());
        reservation.setReturnTime(request.getReturnTime());

        applyCommonReservationFields(reservation, request);

        return List.of(
                new ReservationBooking(
                        ReservationBooking.Kind.EQUIPMENT,
                        reservation,
                        request.getItems()
                )
        );
    }

    @Override
    public String getAvailableMessage() {
        return "Your equipment borrowing schedule is available.";
    }
}

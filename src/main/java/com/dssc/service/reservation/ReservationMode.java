package com.dssc.service.reservation;

import com.dssc.model.Reservation;
import com.dssc.model.reservation.ReservationBooking;
import com.dssc.model.reservation.ReservationRequest;
import com.dssc.validation.reservation.PurposeValidator;

import java.util.List;

/**
 * Abstract description of one kind of reservation.
 *
 * This was an interface; it is now an abstract class, so the rules every mode
 * shares (purpose validation and the header fields both workflows store) live
 * in one place. A mode only supplies the parts that really differ:
 *
 *   1. its name,
 *   2. how to validate the form,
 *   3. which records have to be stored.
 *
 * Inheritance:
 *   ReservationMode (this class, abstract)
 *     -> ClassroomOnlyMode
 *     -> EquipmentOnlyMode
 */
public abstract class ReservationMode {

    private final PurposeValidator purposeValidator =
            new PurposeValidator();

    public abstract String getName();

    /** @return an error message, or null when the request is valid. */
    public abstract String validate(ReservationRequest request);

    /**
     * Builds the records to store. The reservation code and user are
     * not set here; the submission step assigns them.
     */
    public abstract List<ReservationBooking> buildBookings(
            ReservationRequest request);

    /** Wording used when the request is available; a mode may override it. */
    public String getAvailableMessage() {
        return "Your reservation schedule is available.";
    }

    /** @return an error message, or null when the purpose is valid. */
    protected final String validatePurpose(String purpose) {
        return purposeValidator.validate(purpose);
    }

    /** Fills the fields every reservation header shares. */
    protected final void applyCommonReservationFields(
            Reservation reservation,
            ReservationRequest request
    ) {
        String purpose = request.getPurpose();

        reservation.setPurpose(
                purpose == null ? "" : purpose.trim()
        );
        reservation.setReservationStatus("Pending");
    }
}

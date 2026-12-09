package com.dssc.service.reservation;

import com.dssc.model.reservation.ReservationRequest;

/**
 * Chooses the correct ReservationMode for a request.
 *
 * One reservation reserves exactly one kind of resource: a classroom OR
 * equipment. Requesting both at the same time is not a valid reservation and
 * is rejected with {@link #MIXED_SELECTION_MESSAGE}.
 */
public class ReservationModeFactory {

    /** Shown whenever a student selects a classroom and equipment together. */
    public static final String MIXED_SELECTION_MESSAGE =
            "Please choose only one: a classroom or equipment. "
            + "A classroom and equipment cannot be reserved in the same reservation. "
            + "Remove the classroom or clear the equipment cart first.";

    private final ReservationMode classroomOnly =
            new ClassroomOnlyMode();

    private final ReservationMode equipmentOnly =
            new EquipmentOnlyMode();

    /**
     * True when the form holds a classroom AND at least one equipment item.
     * That combination is no longer a valid request.
     */
    public boolean isMixedSelection(ReservationRequest request) {

        return request != null
                && request.hasClassroom()
                && request.hasEquipment();
    }

    /**
     * @return the matching mode, or null when nothing has been selected or
     *         when a classroom and equipment are selected together.
     */
    public ReservationMode forRequest(ReservationRequest request) {

        if (request == null) {
            return null;
        }

        boolean hasClassroom = request.hasClassroom();
        boolean hasEquipment = request.hasEquipment();

        // Neither resource, or both of them: no single mode applies.
        if (hasClassroom == hasEquipment) {
            return null;
        }

        return hasClassroom
                ? classroomOnly
                : equipmentOnly;
    }
}

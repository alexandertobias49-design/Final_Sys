package com.dssc.validation.reservation;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Date and time rules for a classroom booking.
 *
 * The "not in the past" and "must be in the future" guards come from
 * {@link ScheduleValidator}; only the classroom-specific wording and
 * the start/end comparison live here.
 */
public class ClassroomOnlyValidator extends ScheduleValidator {

    public String validate(
            LocalDate reservationDate,
            LocalTime startTime,
            LocalTime endTime
    ) {

        if (reservationDate == null) {
            return "Please select a reservation date.";
        }

        String pastDateError =
                requireNotPast(reservationDate, "Reservation date");

        if (pastDateError != null) {
            return pastDateError;
        }

        if (startTime == null || endTime == null) {
            return "Please select start and end time.";
        }

        if (!startTime.isBefore(endTime)) {
            return "End time must be after start time.";
        }

        LocalDateTime eventStart =
                LocalDateTime.of(reservationDate, startTime);

        // Shared guard: the schedule must start strictly in the future.
        return requireFuture(eventStart, "Reservation start time");
    }
}

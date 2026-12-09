package com.dssc.validation.reservation;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Date and time rules for an equipment borrowing schedule.
 *
 * The "not in the past" and "must be in the future" guards come from
 * {@link ScheduleValidator}; only the borrow/return wording and the
 * borrow-before-return comparison live here.
 */
public class EquipmentOnlyValidator extends ScheduleValidator {

    public String validate(
            LocalDate borrowDate,
            LocalTime borrowTime,
            LocalDate returnDate,
            LocalTime returnTime
    ) {

        if (borrowDate == null) {
            return "Please select an equipment borrow date.";
        }

        if (borrowTime == null) {
            return "Please select an equipment borrow time.";
        }

        if (returnDate == null) {
            return "Please select an equipment return date.";
        }

        if (returnTime == null) {
            return "Please select an equipment return time.";
        }

        String pastDateError =
                requireNotPast(borrowDate, "Equipment borrow date");

        if (pastDateError != null) {
            return pastDateError;
        }

        LocalDateTime borrowDateTime =
                LocalDateTime.of(borrowDate, borrowTime);

        LocalDateTime returnDateTime =
                LocalDateTime.of(returnDate, returnTime);

        // Shared guard: borrowing must start strictly in the future.
        String passedError =
                requireFuture(borrowDateTime, "Equipment borrow time");

        if (passedError != null) {
            return passedError;
        }

        if (!borrowDateTime.isBefore(returnDateTime)) {
            return "Equipment return must be later than the borrow schedule.";
        }

        return null;
    }
}

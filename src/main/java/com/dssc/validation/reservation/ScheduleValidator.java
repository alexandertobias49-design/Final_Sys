package com.dssc.validation.reservation;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Shared date and time guards for the two reservation schedules.
 *
 * Both schedules use the same rule and the same English message; only the name
 * of the field changes. Keeping that rule here means a classroom booking and
 * an equipment booking can never drift apart.
 *
 * Inheritance:
 *   ScheduleValidator (this class)
 *     -> ClassroomOnlyValidator
 *     -> EquipmentOnlyValidator
 */
public abstract class ScheduleValidator {

    /** The date the rules are measured against. */
    protected final LocalDate today() {
        return LocalDate.now();
    }

    /** The moment the rules are measured against. */
    protected final LocalDateTime now() {
        return LocalDateTime.now();
    }

    /**
     * @return an error when the date is already in the past, otherwise null.
     *         A missing date is reported by the subclass, which knows which
     *         field the user is looking at.
     */
    protected final String requireNotPast(LocalDate date, String fieldLabel) {

        if (date == null || !date.isBefore(today())) {
            return null;
        }

        return fieldLabel + " cannot be in the past.";
    }

    /**
     * @return an error when the schedule starts now or earlier, otherwise
     *         null.
     */
    protected final String requireFuture(LocalDateTime moment, String fieldLabel) {

        if (moment == null || moment.isAfter(now())) {
            return null;
        }

        return fieldLabel
                + " has already passed. Please select a future time.";
    }
}

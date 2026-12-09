package com.dssc.util;

import com.dssc.model.Reservation;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Small formatting helpers shared by the student and admin tables so every
 * screen shows dates, times, schedules and status badges consistently.
 */
public final class DisplayFormat {

    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter SHORT_DATE =
            DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH);
    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);

    private DisplayFormat() {
    }

    public static String date(LocalDate value) {
        return value == null ? "-" : DATE.format(value);
    }

    public static String shortDate(LocalDate value) {
        return value == null ? "-" : SHORT_DATE.format(value);
    }

    public static String time(LocalTime value) {
        return value == null ? "-" : TIME.format(value);
    }

    public static String timeRange(LocalTime start, LocalTime end) {
        return time(start) + " - " + time(end);
    }

    /** One-line schedule used by list columns. */
    public static String schedule(Reservation reservation) {
        if (reservation == null) {
            return "-";
        }
        if (reservation.isEquipmentReservation()) {
            return shortDate(reservation.getEquipmentBorrowDate())
                    + " " + time(reservation.getEquipmentBorrowTime())
                    + " - " + shortDate(reservation.getReturnDate());
        }
        return shortDate(reservation.getReservationDate())
                + "  " + timeRange(reservation.getStartTime(), reservation.getEndTime());
    }

    /** Full schedule used by the detail panel. */
    public static String fullSchedule(Reservation reservation) {
        if (reservation == null) {
            return "-";
        }
        if (reservation.isEquipmentReservation()) {
            return "Borrow " + date(reservation.getEquipmentBorrowDate())
                    + " " + time(reservation.getEquipmentBorrowTime())
                    + "  →  Return " + date(reservation.getReturnDate())
                    + " " + time(reservation.getReturnTime());
        }
        return date(reservation.getReservationDate())
                + " · " + timeRange(reservation.getStartTime(), reservation.getEndTime());
    }

    /** CSS class for a status badge. */
    public static String statusStyleClass(String status) {
        if (status == null) {
            return "badge, badge-cancelled";
        }
        return switch (status.toLowerCase(Locale.ROOT)) {
            case "approved" -> "badge, badge-approved";
            case "rejected" -> "badge, badge-rejected";
            case "cancelled" -> "badge, badge-cancelled";
            default -> "badge, badge-pending";
        };
    }

    /** CSS class for an Active/Inactive badge. */
    public static String activeStyleClass(String status) {
        return "Active".equalsIgnoreCase(status) ? "badge, badge-active" : "badge, badge-inactive";
    }

    public static String roleName(int roleId) {
        return switch (roleId) {
            case 1 -> "Student";
            case 2 -> "Faculty";
            case 3 -> "Admin";
            default -> "Unknown";
        };
    }

    public static String truncate(String value, int max) {
        if (value == null) {
            return "";
        }
        return value.length() <= max ? value : value.substring(0, Math.max(0, max - 1)) + "…";
    }
}

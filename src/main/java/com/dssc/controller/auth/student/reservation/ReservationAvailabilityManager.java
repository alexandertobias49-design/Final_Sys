package com.dssc.controller.auth.student.reservation;

import com.dssc.model.AvailableTimeSlot;
import com.dssc.model.Classroom;
import com.dssc.model.Reservation;
import com.dssc.model.ReservationItem;
import com.dssc.model.reservation.ReservationBooking;
import com.dssc.model.reservation.ReservationRequest;
import com.dssc.service.ReservationService;
import com.dssc.service.reservation.ReservationMode;
import com.dssc.service.reservation.ReservationModeFactory;
import com.dssc.util.DisplayFormat;

import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class ReservationAvailabilityManager {

    private final ReservationService reservationService;

    private final VBox availabilityBox;
    private final Label availabilityTitleLabel;
    private final Label availabilityMessageLabel;
    private final Button submitReservationButton;

    private final DateTimeFormatter timeFormatter;

    private final ReservationModeFactory modeFactory =
            new ReservationModeFactory();

    /** How many conflicting reservations are listed per equipment item. */
    private static final int MAX_CONFLICT_LINES = 3;

    public ReservationAvailabilityManager(
            ReservationService reservationService,
            VBox availabilityBox,
            Label availabilityTitleLabel,
            Label availabilityMessageLabel,
            Button submitReservationButton,
            DateTimeFormatter timeFormatter
    ) {
        this.reservationService = reservationService;
        this.availabilityBox = availabilityBox;
        this.availabilityTitleLabel = availabilityTitleLabel;
        this.availabilityMessageLabel = availabilityMessageLabel;
        this.submitReservationButton = submitReservationButton;
        this.timeFormatter = timeFormatter;
    }

    public void checkAvailability(
            String validationProblem,
            Classroom selectedClassroom,
            List<ReservationItem> cartItems,
            LocalDate reservationDate,
            LocalTime startTime,
            LocalTime endTime,
            LocalDate equipmentBorrowDate,
            LocalTime equipmentBorrowTime,
            LocalDate returnDate,
            LocalTime returnTime
    ) {

        if (validationProblem != null) {

            setAvailability(
                    false,
                    "✗ " + validationProblem,
                    "Please review your reservation details."
            );

            disableSubmitButton();
            return;
        }

        ReservationRequest request = new ReservationRequest(
                selectedClassroom,
                reservationDate,
                startTime,
                endTime,
                equipmentBorrowDate,
                equipmentBorrowTime,
                returnDate,
                returnTime,
                "",
                cartItems
        );

        // A classroom and equipment selected together are never checked.
        if (modeFactory.isMixedSelection(request)) {

            setAvailability(
                    false,
                    "✗ Choose only one",
                    ReservationModeFactory.MIXED_SELECTION_MESSAGE
            );

            disableSubmitButton();
            return;
        }

        ReservationMode mode = modeFactory.forRequest(request);

        if (mode == null) {

            setAvailability(
                    false,
                    "✗ Nothing selected",
                    "Select a classroom or add equipment."
            );

            disableSubmitButton();
            return;
        }

        try {

            // Each stored record is checked on its own, so the
            // message can say exactly which part is unavailable.
            List<ReservationBooking> bookings =
                    mode.buildBookings(request);

            List<String> problems = new ArrayList<>();

            for (ReservationBooking booking : bookings) {

                boolean available =
                        reservationService.areBookingsAvailable(
                                List.of(booking)
                        );

                if (available) {
                    continue;
                }

                if (booking.isClassroomBooking()) {

                    problems.add(
                            buildClassroomConflictMessage(
                                    selectedClassroom.getClassroomId(),
                                    reservationDate
                            )
                    );

                } else {

                    problems.add(
                            buildEquipmentConflictMessage(
                                    booking,
                                    equipmentBorrowDate,
                                    equipmentBorrowTime,
                                    returnDate,
                                    returnTime
                            )
                    );
                }
            }

            if (problems.isEmpty()) {

                setAvailability(
                        true,
                        "✓ All resources are available",
                        mode.getAvailableMessage()
                );

                enableSubmitButton();
                return;
            }

            disableSubmitButton();

            setAvailability(
                    false,
                    "✗ Resources unavailable",
                    String.join("\n\n", problems)
            );

        } catch (Exception e) {

            disableSubmitButton();

            setAvailability(
                    false,
                    "Unable to check availability",
                    "An error occurred while checking availability. "
                            + "Please try again."
            );

            System.err.println(
                    "Availability check error: " + e.getMessage()
            );

            e.printStackTrace();
        }
    }

    private String buildClassroomConflictMessage(
            int classroomId,
            LocalDate reservationDate
    ) throws Exception {

        List<AvailableTimeSlot> availableSlots =
                reservationService.getAvailableTimeSlots(
                        classroomId,
                        reservationDate,
                        LocalTime.MIDNIGHT,
                        LocalTime.of(23, 59)
                );

        StringBuilder message = new StringBuilder();

        message.append("Available classroom times:\n");

        if (availableSlots.isEmpty()) {

            message.append("No available time slots for this date.\n");

        } else {

            for (AvailableTimeSlot slot : availableSlots) {

                message.append("• ")
                        .append(slot.getStartTime().format(timeFormatter))
                        .append(" - ")
                        .append(slot.getEndTime().format(timeFormatter))
                        .append("\n");
            }
        }

        message.append("\nBooked classroom times:\n");

        List<Reservation> bookedReservations =
                reservationService.getReservationsByClassroomAndDate(
                        classroomId,
                        reservationDate
                );

        if (bookedReservations.isEmpty()) {

            message.append("No booked times for this date.\n");

        } else {

            for (Reservation booked : bookedReservations) {

                message.append("• ")
                        .append(booked.getStartTime().format(timeFormatter))
                        .append(" - ")
                        .append(booked.getEndTime().format(timeFormatter))
                        .append("\n");
            }
        }

        return message.toString();
    }

    /**
     * Equipment conflict message: says the resource is unavailable, who holds
     * it and when it is returned, so the student can pick another schedule.
     */
    private String buildEquipmentConflictMessage(
            ReservationBooking booking,
            LocalDate borrowDate,
            LocalTime borrowTime,
            LocalDate returnDate,
            LocalTime returnTime
    ) throws Exception {

        StringBuilder message = new StringBuilder();

        message.append("The selected equipment is unavailable ")
                .append("for the chosen borrow and return schedule.");

        int listed = 0;

        for (ReservationItem item : booking.getItems()) {

            List<Reservation> conflicts =
                    reservationService.getEquipmentConflicts(
                            item.getEquipmentId(),
                            borrowDate,
                            borrowTime,
                            returnDate,
                            returnTime
                    );

            if (conflicts.isEmpty()) {
                continue;
            }

            String equipmentName = item.getEquipmentName();

            if (equipmentName == null || equipmentName.isBlank()) {
                equipmentName = "This equipment";
            }

            message.append("\n\n")
                    .append(equipmentName)
                    .append(" is already reserved:");

            int shown = 0;

            for (Reservation conflict : conflicts) {

                if (shown == MAX_CONFLICT_LINES) {

                    message.append("\n• and ")
                            .append(conflicts.size() - shown)
                            .append(" more reservation(s)");

                    break;
                }

                message.append("\n• Borrowed by: ")
                        .append(borrowerName(conflict))
                        .append("  (")
                        .append(conflict.getReservationStatus())
                        .append(")\n   ")
                        .append(DisplayFormat.fullSchedule(conflict));

                shown++;
                listed++;
            }
        }

        if (listed == 0) {

            message.append("\n\nAll available units are already held by ")
                    .append("another pending or approved reservation for ")
                    .append("this period.");

        } else {

            message.append("\n\nThe equipment can be reserved again ")
                    .append("once it is returned on the date shown above.");
        }

        return message.toString();
    }

    private String borrowerName(Reservation reservation) {

        String name = reservation.getUserName();

        if (name == null || name.isBlank()) {
            return "another user";
        }

        return name;
    }

    public void resetAvailabilityCheck() {

        disableSubmitButton();

        setAvailability(
                false,
                "Check availability again",
                "Reservation details have changed. "
                        + "Please check availability again."
        );
    }

    public void showUnchecked() {

        disableSubmitButton();

        setAvailability(
                false,
                "Not checked",
                "Select your resources and schedule, then check availability."
        );
    }

    private void disableSubmitButton() {

        if (submitReservationButton != null) {
            submitReservationButton.setDisable(true);
        }
    }

    private void enableSubmitButton() {

        if (submitReservationButton != null) {
            submitReservationButton.setDisable(false);
        }
    }

    private void setAvailability(
            boolean available,
            String title,
            String message
    ) {

        if (availabilityTitleLabel != null) {
            availabilityTitleLabel.setText(title);
        }

        if (availabilityMessageLabel != null) {
            availabilityMessageLabel.setText(message);
        }

        if (availabilityBox != null) {

            availabilityBox.setStyle(
                    available
                            ? "-fx-background-color: #DCFCE7;"
                            + "-fx-background-radius: 10;"
                            + "-fx-border-color: #86EFAC;"
                            + "-fx-border-radius: 10;"
                            + "-fx-border-width: 1.5;"
                            : "-fx-background-color: #FEF2F2;"
                            + "-fx-background-radius: 10;"
                            + "-fx-border-color: #FECACA;"
                            + "-fx-border-radius: 10;"
                            + "-fx-border-width: 1.5;"
            );
        }
    }
}

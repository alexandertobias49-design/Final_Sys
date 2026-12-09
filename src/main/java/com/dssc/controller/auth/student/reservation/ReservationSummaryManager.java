package com.dssc.controller.auth.student.reservation;

import com.dssc.model.Classroom;
import com.dssc.model.ReservationItem;

import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class ReservationSummaryManager {

    private final Label summaryClassroomLabel;
    private final VBox summaryEquipmentContainer;
    private final Label summaryDateLabel;
    private final Label summaryTimeLabel;
    private final Label summaryReturnDateLabel;
    private final Label summaryPurposeLabel;

    private final DateTimeFormatter dateFormatter;
    private final DateTimeFormatter timeFormatter;

    public ReservationSummaryManager(
            Label summaryClassroomLabel,
            VBox summaryEquipmentContainer,
            Label summaryDateLabel,
            Label summaryTimeLabel,
            Label summaryReturnDateLabel,
            Label summaryPurposeLabel,
            DateTimeFormatter dateFormatter,
            DateTimeFormatter timeFormatter
    ) {
        this.summaryClassroomLabel = summaryClassroomLabel;
        this.summaryEquipmentContainer = summaryEquipmentContainer;
        this.summaryDateLabel = summaryDateLabel;
        this.summaryTimeLabel = summaryTimeLabel;
        this.summaryReturnDateLabel = summaryReturnDateLabel;
        this.summaryPurposeLabel = summaryPurposeLabel;

        this.dateFormatter = dateFormatter;
        this.timeFormatter = timeFormatter;
    }

    public void updateSummary(
            Classroom selectedClassroom,
            List<ReservationItem> cartItems,
            LocalDate reservationDate,
            LocalTime startTime,
            LocalTime endTime,
            LocalDate returnDate,
            String purpose
    ) {

        // CLASSROOM SUMMARY

        if (summaryClassroomLabel != null) {

            summaryClassroomLabel.setText(
                    selectedClassroom != null
                            ? selectedClassroom.getClassroomName()
                            : "Not selected"
            );
        }

        // EQUIPMENT SUMMARY

        if (summaryEquipmentContainer != null) {

            summaryEquipmentContainer.getChildren().clear();

            if (cartItems == null || cartItems.isEmpty()) {

                Label emptyLabel =
                        new Label("No equipment selected");

                emptyLabel.getStyleClass().add(
                        "summary-field-value"
                );

                summaryEquipmentContainer.getChildren().add(
                        emptyLabel
                );

            } else {

                for (ReservationItem item : cartItems) {

                    if (item == null) {
                        continue;
                    }

                    Label equipmentLabel = new Label(
                            item.getEquipmentName()
                                    + " × "
                                    + item.getQuantity()
                    );

                    equipmentLabel.getStyleClass().add(
                            "summary-field-value"
                    );

                    equipmentLabel.setWrapText(true);

                    summaryEquipmentContainer.getChildren().add(
                            equipmentLabel
                    );
                }
            }
        }

        // Equipment Only: event date and time are not applicable.
        boolean equipmentOnly =
                selectedClassroom == null
                        && cartItems != null
                        && !cartItems.isEmpty();

        // RESERVATION DATE

        if (summaryDateLabel != null) {

            summaryDateLabel.setText(
                    equipmentOnly
                            ? "Not applicable"
                            : reservationDate != null
                            ? reservationDate.format(dateFormatter)
                            : "Not selected"
            );
        }

        // EVENT TIME

        if (summaryTimeLabel != null) {

            summaryTimeLabel.setText(
                    equipmentOnly
                            ? "Not applicable"
                            : startTime != null && endTime != null
                            ? startTime.format(timeFormatter)
                            + " - "
                            + endTime.format(timeFormatter)
                            : "Not selected"
            );
        }

        // EQUIPMENT RETURN DATE

        if (summaryReturnDateLabel != null) {

            if (cartItems == null || cartItems.isEmpty()) {

                summaryReturnDateLabel.setText(
                        "Not applicable"
                );

            } else if (returnDate != null) {

                summaryReturnDateLabel.setText(
                        returnDate.format(dateFormatter)
                );

            } else {

                summaryReturnDateLabel.setText(
                        "Not selected"
                );
            }
        }

        // PURPOSE

        if (summaryPurposeLabel != null) {

            String cleanPurpose = purpose != null
                    ? purpose.trim()
                    : "";

            summaryPurposeLabel.setText(
                    cleanPurpose.isEmpty()
                            ? "Not provided"
                            : cleanPurpose
            );

            summaryPurposeLabel.setWrapText(true);
        }
    }
}
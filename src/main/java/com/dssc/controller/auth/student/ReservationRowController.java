
package com.dssc.controller.auth.student;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;

import java.util.Locale;
import java.util.function.Consumer;

public class ReservationRowController {

    @FXML
    private Label reservationIdLabel;

    @FXML
    private Label classroomLabel;

    @FXML
    private Label equipmentLabel;

    @FXML
    private Label dateLabel;

    @FXML
    private Label scheduleLabel;

    @FXML
    private Label statusLabel;

    @FXML
    private Button viewDetailsButton;

    @FXML
    private Button cancelButton;

    private String reservationId;

    private Consumer<String> detailsHandler;

    // SET ROW DATA
    public void setReservationData(
            String reservationId,
            String classroom,
            String equipment,
            String date,
            String schedule,
            String status) {

        this.reservationId = reservationId;

        reservationIdLabel.setText(valueOrFallback(reservationId));
        classroomLabel.setText(valueOrFallback(classroom));
        equipmentLabel.setText(valueOrFallback(equipment));
        dateLabel.setText(valueOrFallback(date));
        scheduleLabel.setText(valueOrFallback(schedule));

        setStatus(status);
    }

    // SET DETAILS CALLBACK
    public void setDetailsHandler(Consumer<String> handler) {
        this.detailsHandler = handler;
    }

    // VIEW DETAILS
    @FXML
    private void handleViewDetails() {

        if (detailsHandler != null
                && reservationId != null
                && !reservationId.isBlank()) {

            detailsHandler.accept(reservationId);
        }
    }

    // CANCELLATION IS NOT IMPLEMENTED
    @FXML
    private void handleCancelReservation() {
        // Intentionally inactive until cancellation logic is implemented.
    }

    // STATUS
    private void setStatus(String status) {

        String displayStatus = status == null || status.isBlank()
                ? "Unknown"
                : status.trim();

        statusLabel.setText(displayStatus);

        statusLabel.getStyleClass().removeAll(
                "status-pending",
                "status-approved",
                "status-rejected",
                "status-unknown"
        );

        statusLabel.getStyleClass().add(getStatusClass(displayStatus));
    }

    // GET STATUS CSS CLASS
    private String getStatusClass(String status) {

        return switch (status.toLowerCase(Locale.ROOT)) {
            case "pending" -> "status-pending";
            case "approved" -> "status-approved";
            case "rejected" -> "status-rejected";
            default -> "status-unknown";
        };
    }

    // SAFE DISPLAY VALUE
    private String valueOrFallback(String value) {

        return value == null || value.isBlank()
                ? "-"
                : value.trim();
    }

    // INITIALIZE
    @FXML
    public void initialize() {

        if (cancelButton != null) {
            cancelButton.setDisable(true);

            cancelButton.setTooltip(new Tooltip(
                    "Cancellation feature is not available yet."
            ));
        }
    }
}

package com.dssc.controller.auth.student;

import com.dssc.model.Reservation;
import com.dssc.model.ReservationItem;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import javafx.stage.Window;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;

public class CancelReservationDialogController {

    @FXML private StackPane dialogCard;
    @FXML private VBox whiteCard;
    @FXML private VBox detailsBox;

    @FXML private Label lblReservationId;
    @FXML private Label lblClassroom;
    @FXML private Label lblEquipment;
    @FXML private Label lblDate;
    @FXML private Label lblTime;
    @FXML private Label lblReturnSchedule;
    @FXML private Label lblStatus;
    @FXML private Label lblPurpose;

    private boolean confirmed;

    private final DateTimeFormatter dateFormatter =
            DateTimeFormatter.ofPattern(
                    "MMM dd, yyyy",
                    Locale.ENGLISH
            );

    private final DateTimeFormatter timeFormatter =
            DateTimeFormatter.ofPattern(
                    "h:mm a",
                    Locale.ENGLISH
            );

    @FXML
    public void initialize() {

        confirmed = false;

        if (dialogCard != null) {
            dialogCard.setMaxHeight(Region.USE_PREF_SIZE);
        }

        if (whiteCard != null) {

            whiteCard.setMaxHeight(Region.USE_PREF_SIZE);

            Rectangle roundedClip = new Rectangle();

            roundedClip.widthProperty().bind(
                    whiteCard.widthProperty()
            );

            roundedClip.heightProperty().bind(
                    whiteCard.heightProperty()
            );

            roundedClip.setArcWidth(48);
            roundedClip.setArcHeight(48);

            whiteCard.setClip(roundedClip);
        }

        if (detailsBox != null) {
            detailsBox.setMaxHeight(Region.USE_PREF_SIZE);
        }
    }

    public void setReservationDetails(
            Reservation reservation,
            List<ReservationItem> equipmentItems
    ) {

        if (reservation == null) {
            clearDetails();
            return;
        }

        lblReservationId.setText(
                safeText(reservation.getReservationCode())
        );

        String classroom = reservation.getClassroomName();

        lblClassroom.setText(
                classroom == null || classroom.isBlank()
                        ? "Equipment-only reservation"
                        : classroom.trim()
        );

        lblEquipment.setText(
                formatEquipment(equipmentItems)
        );

        lblDate.setText(
                formatDate(reservation.getReservationDate())
        );

        lblTime.setText(
                formatSchedule(
                        reservation.getStartTime(),
                        reservation.getEndTime()
                )
        );

        lblReturnSchedule.setText(
                formatReturnSchedule(
                        reservation.getReturnDate(),
                        reservation.getReturnTime(),
                        equipmentItems
                )
        );

        setStatus(reservation.getReservationStatus());

        lblPurpose.setText(
                safeText(reservation.getPurpose())
        );
    }

    private void clearDetails() {

        lblReservationId.setText("-");
        lblClassroom.setText("-");
        lblEquipment.setText("No equipment");
        lblDate.setText("-");
        lblTime.setText("-");
        lblReturnSchedule.setText("-");
        lblPurpose.setText("-");

        setStatus("Unknown");
    }

    private String formatEquipment(List<ReservationItem> items) {

        if (items == null || items.isEmpty()) {
            return "No equipment";
        }

        return items.stream()
                .filter(Objects::nonNull)
                .map(item ->
                        safeText(item.getEquipmentName())
                                + " × "
                                + item.getQuantity()
                )
                .collect(Collectors.joining(", "));
    }

    private String formatDate(LocalDate date) {
        return date == null
                ? "-"
                : date.format(dateFormatter);
    }

    private String formatSchedule(
            LocalTime start,
            LocalTime end
    ) {
        if (start == null || end == null) {
            return "-";
        }

        return start.format(timeFormatter)
                + " - "
                + end.format(timeFormatter);
    }

    private String formatReturnSchedule(
            LocalDate date,
            LocalTime time,
            List<ReservationItem> equipmentItems
    ) {

        if (equipmentItems == null || equipmentItems.isEmpty()) {
            return "Not applicable";
        }

        if (date == null || time == null) {
            return "Not recorded";
        }

        return date.format(dateFormatter)
                + " · "
                + time.format(timeFormatter);
    }

    private void setStatus(String status) {

        String displayStatus =
                status == null || status.isBlank()
                        ? "Unknown"
                        : status.trim();

        lblStatus.setText(displayStatus);

        lblStatus.getStyleClass().removeAll(
                "cancel-status-pending",
                "cancel-status-approved",
                "cancel-status-rejected",
                "cancel-status-other"
        );

        String style = switch (displayStatus.toLowerCase(Locale.ROOT)) {
            case "pending" -> "cancel-status-pending";
            case "approved" -> "cancel-status-approved";
            case "rejected" -> "cancel-status-rejected";
            default -> "cancel-status-other";
        };

        lblStatus.getStyleClass().add(style);
    }

    private String safeText(String value) {
        return value == null || value.isBlank()
                ? "-"
                : value.trim();
    }

    public boolean isConfirmed() {
        return confirmed;
    }

    @FXML
    private void handleKeepReservation() {
        confirmed = false;
        closeWindow();
    }

    @FXML
    private void handleConfirmCancellation() {
        confirmed = true;
        closeWindow();
    }

    @FXML
    private void handleCloseIcon() {
        confirmed = false;
        closeWindow();
    }

    private void closeWindow() {

        if (lblReservationId == null
                || lblReservationId.getScene() == null) {
            return;
        }

        Window window =
                lblReservationId.getScene().getWindow();

        if (window != null) {
            window.hide();
        }
    }
}
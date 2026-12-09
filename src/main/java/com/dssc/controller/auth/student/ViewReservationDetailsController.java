package com.dssc.controller.auth.student;

import com.dssc.model.Reservation;
import com.dssc.model.ReservationItem;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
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

public class ViewReservationDetailsController {

    @FXML private StackPane overlay;
    @FXML private StackPane dialogCard;
    @FXML private VBox whiteCard;
    @FXML private VBox detailsBox;

    @FXML private Label lblReservationId;
    @FXML private Label lblClassroom;
    @FXML private Label lblEquipment;
    @FXML private HBox dateRow;
    @FXML private HBox timeRow;
    @FXML private HBox borrowDateRow;
    @FXML private Label lblDate;
    @FXML private Label lblTime;
    @FXML private Label lblBorrowDate;
    @FXML private Label lblReturnSchedule;
    @FXML private Label lblStatus;
    @FXML private Label lblPurpose;
    @FXML private Label lblRemarks;

    @FXML private Button btnClose;
    @FXML private Button btnCloseIcon;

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

        clearDetails();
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

        boolean equipmentOnly =
                classroom == null || classroom.isBlank();

        lblClassroom.setText(
                equipmentOnly
                        ? "Equipment-only reservation"
                        : classroom.trim()
        );

        // Equipment-only reservations have no classroom time slot, so the
        // separate Date and Time rows are replaced by a single Borrow Date row.
        showRow(borrowDateRow, equipmentOnly);
        showRow(dateRow, !equipmentOnly);
        showRow(timeRow, !equipmentOnly);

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

        lblBorrowDate.setText(
                formatBorrowDate(
                        reservation.getReservationDate(),
                        reservation.getStartTime()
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

        lblRemarks.setText(
                safeText(reservation.getAdminRemarks())
        );
    }

    private String formatEquipment(
            List<ReservationItem> equipmentItems
    ) {
        if (equipmentItems == null || equipmentItems.isEmpty()) {
            return "No equipment";
        }

        return equipmentItems.stream()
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
            LocalTime startTime,
            LocalTime endTime
    ) {
        if (startTime == null || endTime == null) {
            return "-";
        }

        return startTime.format(timeFormatter)
                + " - "
                + endTime.format(timeFormatter);
    }

    private String formatBorrowDate(
            LocalDate date,
            LocalTime time
    ) {
        if (date == null) {
            return "-";
        }

        String formattedDate = date.format(dateFormatter);

        return time == null
                ? formattedDate
                : formattedDate + " · " + time.format(timeFormatter);
    }

    private void showRow(
            HBox row,
            boolean show
    ) {
        if (row == null) {
            return;
        }

        row.setVisible(show);
        row.setManaged(show);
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
                "dlg-badge-pending",
                "dlg-badge-approved",
                "dlg-badge-rejected",
                "dlg-badge-unknown"
        );

        lblStatus.getStyleClass().add(
                getStatusStyleClass(displayStatus)
        );
    }

    private String getStatusStyleClass(String status) {

        return switch (status.toLowerCase(Locale.ROOT)) {
            case "pending" -> "dlg-badge-pending";
            case "approved" -> "dlg-badge-approved";
            case "rejected" -> "dlg-badge-rejected";
            default -> "dlg-badge-unknown";
        };
    }

    private void clearDetails() {

        if (lblReservationId != null) {
            lblReservationId.setText("-");
        }

        if (lblClassroom != null) {
            lblClassroom.setText("-");
        }

        if (lblEquipment != null) {
            lblEquipment.setText("-");
        }

        if (lblDate != null) {
            lblDate.setText("-");
        }

        if (lblTime != null) {
            lblTime.setText("-");
        }

        if (lblBorrowDate != null) {
            lblBorrowDate.setText("-");
        }

        if (lblReturnSchedule != null) {
            lblReturnSchedule.setText("-");
        }

        if (lblPurpose != null) {
            lblPurpose.setText("-");
        }

        if (lblRemarks != null) {
            lblRemarks.setText("-");
        }

        if (lblStatus != null) {
            setStatus("Unknown");
        }
    }

    private String safeText(String value) {
        return value == null || value.isBlank()
                ? "-"
                : value.trim();
    }

    @FXML
    private void handleClose() {

        if (overlay == null
                || overlay.getScene() == null) {
            return;
        }

        Window window = overlay.getScene().getWindow();

        if (window != null) {
            window.hide();
        }
    }
}
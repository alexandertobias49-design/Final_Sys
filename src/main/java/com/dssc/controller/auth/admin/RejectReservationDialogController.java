package com.dssc.controller.auth.admin;

import com.dssc.util.ModalOverlay;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.layout.HBox;

/**
 * Controller for the modern "Reject Reservation?" confirmation dialog.
 *
 * FXML: /com/dssc/view/auth/dialog/reject-reservation.fxml
 * Stylesheet: /com/dssc/css/dialog/reject-reservation.css
 *
 * The caller fills the detail rows, the dialog only collects an optional
 * remark and reports whether the administrator confirmed the rejection.
 */
public class RejectReservationDialogController {

    /** Same limit the dialog counter shows. */
    private static final int REMARKS_LIMIT = 210;

    @FXML private Label reservationIdValue;
    @FXML private Label requesterValue;
    @FXML private Label classroomValue;
    @FXML private Label equipmentValue;
    @FXML private Label dateValue;
    @FXML private Label timeValue;
    @FXML private Label counterLabel;
    @FXML private HBox equipmentRow;
    @FXML private TextArea remarksField;

    private boolean confirmed;
    private String remarks = "";

    @FXML
    private void initialize() {

        remarksField.textProperty().addListener((observable, previous, value) -> {

            if (value != null && value.length() > REMARKS_LIMIT) {
                remarksField.setText(value.substring(0, REMARKS_LIMIT));
                return;
            }

            updateCounter(value == null ? 0 : value.length());
        });

        updateCounter(0);
    }

    /** Fills the summary card with the reservation being rejected. */
    public void setDetails(String reservationCode,
                           String requester,
                           String classroom,
                           String equipment,
                           String date,
                           String time) {

        reservationIdValue.setText(text(reservationCode));
        requesterValue.setText(text(requester));
        classroomValue.setText(text(classroom));
        equipmentValue.setText(text(equipment));
        dateValue.setText(text(date));
        timeValue.setText(text(time));

        boolean hasEquipment = equipment != null && !equipment.isBlank();
        equipmentRow.setVisible(hasEquipment);
        equipmentRow.setManaged(hasEquipment);
    }

    public boolean isConfirmed() {
        return confirmed;
    }

    public String getRemarks() {
        return remarks;
    }

    @FXML
    private void handleConfirm(ActionEvent event) {

        remarks = remarksField.getText() == null ? "" : remarksField.getText().trim();
        confirmed = true;

        ModalOverlay.close(event);
    }

    @FXML
    private void handleCancel(ActionEvent event) {

        confirmed = false;

        ModalOverlay.close(event);
    }

    private void updateCounter(int length) {
        counterLabel.setText(length + " / " + REMARKS_LIMIT);
    }

    private String text(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }
}

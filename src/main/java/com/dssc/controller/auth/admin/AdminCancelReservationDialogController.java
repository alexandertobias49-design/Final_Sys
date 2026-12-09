package com.dssc.controller.auth.admin;

import com.dssc.util.ModalOverlay;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;

/**
 * Controller for the modern "Cancel Reservation?" confirmation dialog.
 *
 * FXML: /com/dssc/view/auth/dialog/admin-cancel-reservation.fxml
 * Stylesheet: /com/dssc/css/dialog/admin-cancel-reservation.css
 *
 * The dialog only collects an optional remark and reports whether the
 * administrator confirmed the cancellation; the caller performs it.
 */
public class AdminCancelReservationDialogController {

    /** Same limit the dialog counter shows. */
    private static final int REMARKS_LIMIT = 210;

    @FXML private Label counterLabel;
    @FXML private TextArea remarksField;

    private boolean confirmed;
    private String remarks = "";

    @FXML
    private void initialize() {

        confirmed = false;

        remarksField.textProperty().addListener((observable, previous, value) -> {

            if (value != null && value.length() > REMARKS_LIMIT) {
                remarksField.setText(value.substring(0, REMARKS_LIMIT));
                return;
            }

            updateCounter(value == null ? 0 : value.length());
        });

        updateCounter(0);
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
}

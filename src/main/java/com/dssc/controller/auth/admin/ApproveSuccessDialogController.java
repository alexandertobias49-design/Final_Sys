package com.dssc.controller.auth.admin;

import com.dssc.util.ModalOverlay;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;

/**
 * Controller for the modern "Reservation Approved" result dialog.
 *
 * FXML: /com.dssc/view/auth/dialog/approve-success.fxml
 * Stylesheet: /com/dssc/css/dialog/approve-success.css
 *
 * The caller names the approved reservation and hands in the remarks that were
 * saved with the approval; the administrator may adjust them in the dialog and
 * the caller persists the change when it is closed.
 */
public class ApproveSuccessDialogController {

    /** Same limit the dialog counter shows. */
    private static final int REMARKS_LIMIT = 210;

    @FXML private Label codeLabel;
    @FXML private Label counterLabel;
    @FXML private TextArea remarksField;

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

    /**
     * Fills the card after a successful approval.
     *
     * @param reservationCode the reservation that was approved
     * @param remarks         the admin remarks saved with the approval
     */
    public void setResult(String reservationCode, String remarks) {

        codeLabel.setText(reservationCode == null || reservationCode.isBlank()
                ? "-"
                : reservationCode.trim());

        String text = remarks == null ? "" : remarks;

        if (text.length() > REMARKS_LIMIT) {
            text = text.substring(0, REMARKS_LIMIT);
        }

        remarksField.setText(text);
        remarksField.positionCaret(text.length());

        updateCounter(text.length());
    }

    /** Remarks exactly as they are in the dialog when it is closed. */
    public String getRemarks() {
        String text = remarksField.getText();
        return text == null ? "" : text.trim();
    }

    @FXML
    private void handleOk(ActionEvent event) {
        ModalOverlay.close(event);
    }

    private void updateCounter(int length) {
        counterLabel.setText(length + " / " + REMARKS_LIMIT);
    }
}

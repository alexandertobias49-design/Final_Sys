package com.dssc.controller.auth.admin;

import com.dssc.util.ModalOverlay;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Label;

/**
 * Controller for the modern "Rejected Successfully" result dialog.
 *
 * FXML: /com.dssc/view/auth/dialog/reject-success.fxml
 * Stylesheet: /com/dssc/css/dialog/reject-success.css
 *
 * The caller names the rejected reservation; the dialog only reports the result
 * and closes on OK.
 */
public class RejectSuccessDialogController {

    @FXML private Label messageLabel;

    /**
     * Fills the card after a successful rejection.
     *
     * @param reservationCode the reservation shown in the message, e.g. RSV-021
     */
    public void setResult(String reservationCode) {

        String code = reservationCode == null || reservationCode.isBlank()
                ? "The reservation"
                : reservationCode;

        messageLabel.setText(code + " has been rejected.");
    }

    @FXML
    private void handleOk(ActionEvent event) {
        ModalOverlay.close(event);
    }
}

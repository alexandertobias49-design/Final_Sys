package com.dssc.controller.auth.student;

import com.dssc.util.ModalOverlay;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Label;

/**
 * Controller for the modern "Reservation Cancelled" success dialog.
 *
 * FXML: /com.dssc/view/auth/dialog/cancel-success.fxml
 * Stylesheet: /com.dssc/css/dialog/cancel-success.css
 *
 * The dialog has a single OK action: it closes the transparent modal window it
 * is shown in. No data is read or written here.
 */
public class CancelSuccessDialogController {

    @FXML private Label messageLabel;

    /** Lets a caller word the result line; the FXML default is kept otherwise. */
    public void setMessage(String message) {
        if (message != null && !message.isBlank()) {
            messageLabel.setText(message);
        }
    }

    @FXML
    private void handleOk(ActionEvent event) {
        ModalOverlay.close(event);
    }
}

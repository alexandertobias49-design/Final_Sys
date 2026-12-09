package com.dssc.controller.auth.admin;

import com.dssc.util.ModalOverlay;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Label;

/**
 * Controller for the modern classroom success dialog.
 *
 * FXML: /com.dssc/view/auth/dialog/classroom-success.fxml
 * Stylesheet: /com.dssc/css/dialog/classroom-success.css
 *
 * The caller names the result; the dialog only reports it and closes on OK.
 */
public class ClassroomSuccessDialogController {

    @FXML private Label titleLabel;
    @FXML private Label messageLabel;

    /**
     * Fills the card after a successful save or delete.
     *
     * @param title   e.g. {@code Classroom Updated}
     * @param message the result text returned by the service
     */
    public void setResult(String title, String message) {

        if (title != null && !title.isBlank()) {
            titleLabel.setText(title.trim());
        }

        if (message != null && !message.isBlank()) {
            messageLabel.setText(message.trim());
        }
    }

    @FXML
    private void handleOk(ActionEvent event) {
        ModalOverlay.close(event);
    }
}

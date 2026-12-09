package com.dssc.controller.auth.admin;

import com.dssc.util.ModalOverlay;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Label;

/**
 * Controller for the modern "Account Status Updated" success dialog.
 *
 * FXML: /com/dssc/view/auth/dialog/account-status-success.fxml
 * Stylesheet: /com/dssc/css/dialog/account-status-success.css
 *
 * The caller names the account and its new status; the dialog only reports the
 * result and closes on OK.
 */
public class AccountStatusSuccessDialogController {

    @FXML private Label messageLabel;

    /**
     * Fills the card after a successful status change.
     *
     * @param fullName the account owner shown in the message
     * @param status   the account's new status, e.g. {@code Active}
     */
    public void setResult(String fullName, String status) {

        String name = fullName == null || fullName.isBlank() ? "The account" : fullName;
        String value = status == null || status.isBlank() ? "updated" : status;

        messageLabel.setText(name + "'s account is now " + value + ".");
    }

    @FXML
    private void handleOk(ActionEvent event) {
        ModalOverlay.close(event);
    }
}

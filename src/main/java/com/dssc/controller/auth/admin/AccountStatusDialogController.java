package com.dssc.controller.auth.admin;

import com.dssc.util.ModalOverlay;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;

/**
 * Controller for the modern "Deactivate Account?" / "Activate Account?"
 * confirmation dialog.
 *
 * FXML: /com/dssc/view/auth/dialog/account-status.fxml
 * Stylesheet: /com/dssc/css/dialog/account-status.css
 *
 * The caller names the account and its current state; the dialog only reports
 * whether the administrator confirmed the status change.
 */
public class AccountStatusDialogController {

    @FXML private Label titleLabel;
    @FXML private Label messageLabel;
    @FXML private Label iconGlyph;
    @FXML private StackPane iconHalo;
    @FXML private StackPane iconCircle;
    @FXML private Button confirmButton;

    private boolean confirmed;

    /**
     * Fills the card for one account.
     *
     * @param fullName the account owner shown in the message
     * @param active   {@code true} when the account is active, so the dialog
     *                 asks to deactivate it
     */
    public void setAccount(String fullName, boolean active) {

        String name = fullName == null || fullName.isBlank() ? "this account" : fullName;
        String action = active ? "deactivate" : "activate";

        titleLabel.setText(active ? "Deactivate Account?" : "Activate Account?");
        messageLabel.setText("Are you sure you want to " + action
                + "\n" + name + "'s account?");

        confirmButton.setText(active ? "Deactivate" : "Activate");

        // Deactivate warns in amber; Activate confirms in green.
        iconHalo.getStyleClass().setAll(active
                ? "account-status-halo"
                : "account-status-green-halo");
        iconCircle.getStyleClass().setAll(active
                ? "account-status-icon"
                : "account-status-green-icon");
        iconGlyph.setText(active ? "!" : "?");
        confirmButton.getStyleClass().setAll(active
                ? "account-status-danger-button"
                : "account-status-green-button");
    }

    public boolean isConfirmed() {
        return confirmed;
    }

    @FXML
    private void handleConfirm(ActionEvent event) {

        confirmed = true;

        ModalOverlay.close(event);
    }

    @FXML
    private void handleCancel(ActionEvent event) {

        confirmed = false;

        ModalOverlay.close(event);
    }
}

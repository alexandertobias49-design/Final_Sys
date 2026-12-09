package com.dssc.controller.auth.admin;

import com.dssc.util.ModalOverlay;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Label;

/**
 * Controller for the modern delete confirmation dialog shared by Classroom and
 * Equipment Management.
 *
 * FXML: /com.dssc/view/auth/dialog/delete-confirm.fxml
 * Stylesheet: /com/dssc/css/dialog/delete-confirm.css
 *
 * The caller names the record, then reads {@link #isConfirmed()} after the
 * dialog closes. Nothing is deleted here.
 */
public class DeleteConfirmDialogController {

    @FXML private Label titleLabel;
    @FXML private Label messageLabel;

    private boolean confirmed;

    /**
     * Fills the card before it is shown.
     *
     * @param recordType "Classroom" or "Equipment"
     * @param recordName the name shown in the warning message
     */
    public void setTarget(String recordType, String recordName) {

        String type = recordType == null || recordType.isBlank()
                ? "Record"
                : recordType.trim();

        String name = recordName == null || recordName.isBlank()
                ? "this record"
                : recordName.trim();

        titleLabel.setText("Delete " + type + "?");
        messageLabel.setText("Delete " + name + "? This cannot be undone.");
    }

    /** True only when the user pressed Delete. */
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
        ModalOverlay.close(event);
    }
}

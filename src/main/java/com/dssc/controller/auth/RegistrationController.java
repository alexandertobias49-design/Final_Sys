
package com.dssc.controller.auth;

import com.dssc.dao.impl.UserDAOImpl;
import com.dssc.service.RegistrationService;
import com.dssc.service.impl.RegistrationServiceImpl;
import com.dssc.util.WindowDragHelper;
import com.dssc.validation.RegistrationValidator;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import java.io.IOException;

public class RegistrationController {

    // Registration form fields
    @FXML
    private TextField txtFullName;

    @FXML
    private TextField txtSchoolId;

    @FXML
    private TextField txtEmail;

    @FXML
    private PasswordField pfPassword;

    @FXML
    private PasswordField pfConfirmPassword;

    // Role selection
    @FXML
    private RadioButton rbStudent;

    @FXML
    private RadioButton rbFaculty;

    // Message label
    @FXML
    private Label lblMessage;

    // Buttons and hyperlink
    @FXML
    private Button btnRegister;

    @FXML
    private Hyperlink linkLogin;

    @FXML
    private Button btnMinimize;

    @FXML
    private Button btnFullscreen;

    @FXML
    private Button btnClose;

    // Registration service
    private RegistrationService registrationService;

    // Initialize
    @FXML
    public void initialize() {

        registrationService = new RegistrationServiceImpl(
                new UserDAOImpl(),
                new RegistrationValidator()
        );

        rbStudent.setSelected(true);

        // Allow numbers only in School ID
        txtSchoolId.setTextFormatter(
                new javafx.scene.control.TextFormatter<String>(change -> {

                    String newText = change.getControlNewText();

                    if (newText.matches("\\d*")) {
                        return change;
                    }

                    return null;
                })
        );
    }

    // Register account
    @FXML
    private void handleRegister(ActionEvent event) {

        String fullName = txtFullName.getText().trim();
        String schoolId = txtSchoolId.getText().trim();
        String email = txtEmail.getText().trim();
        String password = pfPassword.getText();
        String confirmPassword = pfConfirmPassword.getText();

        int roleId;

        if (rbStudent.isSelected()) {
            roleId = 1;
        } else if (rbFaculty.isSelected()) {
            roleId = 2;
        } else {
            lblMessage.setText("Please select your role.");
            return;
        }

        String result = registrationService.register(
                fullName,
                schoolId,
                email,
                password,
                confirmPassword,
                roleId
        );

        lblMessage.setText(result);

        if ("Registration successful!".equals(result)) {
            clearFields();
            rbStudent.setSelected(true);
        }
    }

    // Navigate to Login page
    @FXML
    private void handleLogin(ActionEvent event) {

        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/com.dssc/view/auth/Login.fxml"
                    )
            );

            Parent root = loader.load();

            Stage stage = getStage(event);

            if (stage != null) {
                WindowDragHelper.replaceContent(stage, root);
            }

        } catch (IOException | RuntimeException e) {
            e.printStackTrace();
            lblMessage.setText("Unable to open Login page.");
        }
    }

    // Clear registration fields
    private void clearFields() {

        txtFullName.clear();
        txtSchoolId.clear();
        txtEmail.clear();
        pfPassword.clear();
        pfConfirmPassword.clear();
    }

    // Minimize window
    @FXML
    private void handleMinimize(ActionEvent event) {

        Stage stage = getStage(event);

        if (stage != null) {
            stage.setIconified(true);
        }
    }

    // Maximize / Restore window
    @FXML
    private void handleFullscreen(ActionEvent event) {

        Stage stage = getStage(event);

        if (stage != null) {
            WindowDragHelper.toggleMaximize(stage);
        }
    }

    // Close window
    @FXML
    private void handleClose(ActionEvent event) {

        Stage stage = getStage(event);

        if (stage != null) {
            stage.close();
        }
    }

    // Get current stage
    private Stage getStage(ActionEvent event) {

        if (event.getSource() instanceof Node node
                && node.getScene() != null) {

            return (Stage) node.getScene().getWindow();
        }

        return null;
    }
}

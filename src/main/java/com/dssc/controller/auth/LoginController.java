package com.dssc.controller.auth;

import com.dssc.Main;
import com.dssc.dao.impl.UserDAOImpl;
import com.dssc.model.User;
import com.dssc.service.LoginService;
import com.dssc.service.impl.LoginServiceImpl;
import com.dssc.util.SessionManager;
import com.dssc.util.WindowDragHelper;
import com.dssc.validation.LoginValidator;

import java.io.IOException;
import java.util.prefs.Preferences;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.stage.Stage;

public class LoginController {

    @FXML private TextField txtIdentifier;
    @FXML private PasswordField pfPassword;
    @FXML private TextField txtPasswordVisible;
    @FXML private Button btnShowPassword;
    @FXML private CheckBox cbRemember;
    @FXML private Label lblMessage;
    @FXML private Button btnLogin;
    @FXML private Hyperlink linkRegister;

    @FXML private Button btnMinimize;
    @FXML private Button btnFullscreen;
    @FXML private Button btnClose;

    private LoginService loginService;
    private Preferences prefs;

    @FXML
    public void initialize() {

        loginService = new LoginServiceImpl(
                new UserDAOImpl(),
                new LoginValidator()
        );

        txtPasswordVisible.setManaged(false);
        txtPasswordVisible.setVisible(false);
        lblMessage.setText("");

        prefs = Preferences.userNodeForPackage(Main.class);

        String savedIdentifier = prefs.get("savedIdentifier", "");
        boolean isRemembered =
                prefs.getBoolean("isRemembered", false);

        if (isRemembered) {
            txtIdentifier.setText(savedIdentifier);
            cbRemember.setSelected(true);
        }
    }

    // Show / Hide password
    @FXML
    private void handleTogglePassword(ActionEvent event) {

        if (pfPassword.isVisible()) {

            txtPasswordVisible.setText(pfPassword.getText());

            pfPassword.setVisible(false);
            pfPassword.setManaged(false);

            txtPasswordVisible.setVisible(true);
            txtPasswordVisible.setManaged(true);

            btnShowPassword.setText("Hide");

        } else {

            pfPassword.setText(txtPasswordVisible.getText());

            txtPasswordVisible.setVisible(false);
            txtPasswordVisible.setManaged(false);

            pfPassword.setVisible(true);
            pfPassword.setManaged(true);

            btnShowPassword.setText("Show");
        }
    }

    // Login using database credentials
    @FXML
    private void handleLogin(ActionEvent event) {

        lblMessage.setText("");

        String identifier = txtIdentifier.getText().trim();

        String password = pfPassword.isVisible()
                ? pfPassword.getText()
                : txtPasswordVisible.getText();

        String validationError =
                new LoginValidator().validateLogin(
                        identifier,
                        password
                );

        if (validationError != null) {
            lblMessage.setText(validationError);
            return;
        }

        btnLogin.setDisable(true);

        try {

            User user = loginService.login(
                    identifier,
                    password
            );

            if (user == null) {
                lblMessage.setText(
                        "Invalid credentials or inactive account."
                );
                return;
            }

            // Remember Me
            if (cbRemember.isSelected()) {

                prefs.put("savedIdentifier", identifier);
                prefs.putBoolean("isRemembered", true);

            } else {

                prefs.remove("savedIdentifier");
                prefs.putBoolean("isRemembered", false);
            }

            // Store logged-in user
            SessionManager.setCurrentUser(user);

            // Role-based navigation through the account type itself.
            // Student and Faculty share the reservation dashboard, an Admin
            // opens the management dashboard. No role id is inspected here, so
            // a new account type only has to override the AccountType contract.
            if (user.isAdministrator()) {

                loadDashboard(
                        "/com.dssc/view/auth/admin/AdminDashboard.fxml",
                        event
                );

            } else if (user.canReserveResources()) {

                loadDashboard(
                        "/com.dssc/view/auth/student/"
                                + "StudentDashboard.fxml",
                        event
                );

            } else {

                lblMessage.setText(
                        "Your account role is not supported."
                );
                SessionManager.clearSession();
            }

        } catch (IOException e) {

            e.printStackTrace();

            SessionManager.clearSession();

            lblMessage.setText(
                    "Unable to open the dashboard."
            );

        } catch (RuntimeException e) {

            e.printStackTrace();

            SessionManager.clearSession();

            lblMessage.setText(
                    "An unexpected login error occurred."
            );

        } finally {

            btnLogin.setDisable(false);
        }
    }

    // Load Dashboard
    private void loadDashboard(
            String fxmlPath,
            ActionEvent event) throws IOException {

        FXMLLoader loader = new FXMLLoader(
                getClass().getResource(fxmlPath)
        );

        Parent root = loader.load();

        Stage stage = getStage(event);

        if (stage != null) {
            WindowDragHelper.replaceContent(stage, root);
        }
    }

    // Navigate to Registration
    @FXML
    private void handleRegister(ActionEvent event) {

        try {

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/com.dssc/view/auth/registration.fxml"
                    )
            );

            Parent root = loader.load();

            Stage stage = getStage(event);

            if (stage != null) {
                WindowDragHelper.replaceContent(stage, root);
            }

        } catch (IOException | RuntimeException e) {

            e.printStackTrace();

            lblMessage.setText(
                    "Unable to open Registration page."
            );
        }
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

    // Get current Stage
    private Stage getStage(ActionEvent event) {

        if (event.getSource() instanceof Node node
                && node.getScene() != null) {

            return (Stage) node.getScene().getWindow();
        }

        return null;
    }
}

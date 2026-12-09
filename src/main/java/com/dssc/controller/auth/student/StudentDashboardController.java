package com.dssc.controller.auth.student;

import com.dssc.model.User;
import com.dssc.model.Classroom;
import com.dssc.model.Equipment;
import com.dssc.model.reservation.ReservationFormState;
import com.dssc.util.SessionManager;
import com.dssc.util.WindowDragHelper;

import java.io.IOException;
import java.net.URL;
import java.util.Objects;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.effect.GaussianBlur;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.StackPane;
import javafx.application.Platform;
import javafx.stage.Stage;

public class StudentDashboardController {

    // Blur strength of the dashboard while the success overlay is open
    private static final double OVERLAY_BLUR_RADIUS = 8;

    @FXML
    private BorderPane rootPane;

    @FXML
    private Button dashboardButton;

    @FXML
    private Button classroomsButton;

    @FXML
    private Button equipmentButton;

    @FXML
    private Button makeReservationButton;

    @FXML
    private Button myReservationsButton;

    @FXML
    private Button logoutButton;

    @FXML
    private Label pageTitleLabel;

    @FXML
    private Label userInitialLabel;

    @FXML
    private Label userInfoLabel;

    @FXML
    private Label roleLabel;

    @FXML
    private StackPane contentArea;

    // Reservation Success Overlay
    @FXML
    private StackPane overlayRoot;

    @FXML
    private StackPane successOverlayLayer;

    // Window controls
    @FXML
    private Button btnMinimize;

    @FXML
    private Button btnFullscreen;

    @FXML
    private Button btnClose;

    private Button activeButton;

    // Temporary storage of the reservation form draft
    private ReservationFormState reservationDraft;

    // Saves the reservation form draft
    public void saveReservationDraft(ReservationFormState draft) {
        this.reservationDraft = draft;
    }

    // Returns the saved reservation draft
    public ReservationFormState getReservationDraft() {
        return reservationDraft;
    }

    // Clears the saved draft after it has been restored
    public void clearReservationDraft() {
        reservationDraft = null;
    }

    // =========================================
    // INITIALIZE
    // =========================================

    @FXML
    public void initialize() {

        loadUserInformation();

        handleDashboardNav();
    }

    // =========================================
    // LOAD USER INFORMATION
    // =========================================

    private void loadUserInformation() {

        User currentUser = SessionManager.getCurrentUser();

        if (currentUser == null) {

            System.err.println("No active user session found.");
            return;
        }

        String fullName = currentUser.getFullName();

        if (fullName == null || fullName.trim().isEmpty()) {
            fullName = "User";
        }

        userInfoLabel.setText(fullName);

        userInitialLabel.setText(
                fullName.substring(0, 1).toUpperCase()
        );

        String role;

        switch (currentUser.getRoleId()) {

            case 1:
                role = "Student";
                break;

            case 2:
                role = "Faculty";
                break;

            case 3:
                role = "Admin";
                break;

            default:
                role = "Unknown Role";
                break;
        }

        roleLabel.setText(role);
    }

    // =========================================
    // DASHBOARD NAVIGATION
    // =========================================

    @FXML
    private void handleDashboardNav() {

        String fxmlPath =
                "/com.dssc/view/auth/student/student-content/DashboardContent.fxml";

        try {

            URL resource = getClass().getResource(fxmlPath);

            if (resource == null) {
                System.err.println("DashboardContent.fxml not found!");
                return;
            }

            FXMLLoader loader = new FXMLLoader(resource);

            Parent content = loader.load();

            DashboardContentController controller =
                    loader.getController();

            // Connect Dashboard Content Controller
            controller.setDashboardController(this);

            // Display Dashboard Content
            contentArea.getChildren().setAll(content);

            // Update page title
            pageTitleLabel.setText("Dashboard");

            // Set active sidebar button
            setActiveButton(dashboardButton);

        } catch (IOException e) {

            System.err.println("Failed to load Dashboard Content.");
            e.printStackTrace();
        }
    }

    // =========================================
    // CLASSROOM LIST NAVIGATION
    // =========================================

    @FXML
    private void handleClassroomNav() {

        String fxmlPath =
                "/com.dssc/view/auth/student/student-content/ClassroomContent.fxml";

        try {

            URL resource = getClass().getResource(fxmlPath);

            if (resource == null) {

                System.err.println("ClassroomContent.fxml not found!");
                return;
            }

            FXMLLoader loader = new FXMLLoader(resource);

            Parent content = loader.load();

            ClassroomContentController controller =
                    loader.getController();

            // Pass this dashboard controller
            controller.setDashboardController(this);

            // Display classroom list
            contentArea.getChildren().setAll(content);

            // Update page title
            pageTitleLabel.setText("Classrooms");

            // Keep Classroom navigation active
            setActiveButton(classroomsButton);

        } catch (IOException e) {

            System.err.println("Failed to load Classroom Content.");
            e.printStackTrace();
        }
    }

    // =========================================
    // OPEN CLASSROOM DETAILS
    // =========================================

    public void showClassroomDetails(Classroom classroom) {

        if (classroom == null) {
            return;
        }

        String fxmlPath =
                "/com.dssc/view/auth/student/student-content/ClassroomDetails.fxml";

        try {

            URL resource = getClass().getResource(fxmlPath);

            if (resource == null) {

                System.err.println("FXML file not found: " + fxmlPath);
                return;
            }

            FXMLLoader loader = new FXMLLoader(resource);

            Parent content = loader.load();

            ClassroomDetailsController controller =
                    loader.getController();

            // Pass Dashboard Controller
            controller.setDashboardController(this);

            // Pass Selected Classroom Data
            controller.setClassroom(classroom);

            // Display Details Page
            contentArea.getChildren().setAll(content);

            // Update Page Title
            pageTitleLabel.setText("Classroom Details");

            // Keep Classroom Navigation Active
            setActiveButton(classroomsButton);

        } catch (IOException e) {

            System.err.println("Failed to load Classroom Details page.");
            e.printStackTrace();
        }
    }

    // =========================================
    // RETURN TO CLASSROOM LIST
    // =========================================

    public void showClassroomList() {

        handleClassroomNav();
    }

    // =========================================
    // EQUIPMENT NAVIGATION
    // =========================================

    // =========================================
    // OPEN EQUIPMENT DETAILS
    // =========================================

    public void showEquipmentDetails(Equipment equipment) {

        if (equipment == null) {
            return;
        }

        String fxmlPath =
                "/com.dssc/view/auth/student/student-content/EquipmentDetails.fxml";

        try {

            URL resource = getClass().getResource(fxmlPath);

            if (resource == null) {

                System.err.println("FXML file not found: " + fxmlPath);
                return;
            }

            FXMLLoader loader = new FXMLLoader(resource);

            Parent content = loader.load();

            EquipmentDetailsController controller =
                    loader.getController();

            // Pass Dashboard Controller
            controller.setDashboardController(this);

            // Pass Selected Equipment Data
            controller.setEquipment(equipment);

            // Display Equipment Details Page
            contentArea.getChildren().setAll(content);

            // Update Page Title
            pageTitleLabel.setText("Equipment Details");

            // Keep Equipment Navigation Active
            setActiveButton(equipmentButton);

        } catch (IOException e) {

            System.err.println("Failed to load Equipment Details page.");
            e.printStackTrace();
        }
    }

    @FXML
    private void handleEquipmentNav() {

        loadContent(
                "/com.dssc/view/auth/student/student-content/EquipmentContent.fxml",
                "Equipment",
                equipmentButton
        );
    }

    public void showEquipmentList() {

        handleEquipmentNav();
    }

    // =========================================
    // MAKE RESERVATION NAVIGATION
    // =========================================

    @FXML
    private void handleMakeReservationNav() {

        // Do not reload if already on Make Reservation page
        if (activeButton == makeReservationButton) {
            return;
        }

        String fxmlPath =
                "/com.dssc/view/auth/student/student-content/MakeReservationContent.fxml";

        try {

            URL resource = getClass().getResource(fxmlPath);

            if (resource == null) {
                System.err.println("MakeReservationContent.fxml not found!");
                return;
            }

            FXMLLoader loader = new FXMLLoader(resource);

            Parent content = loader.load();

            MakeReservationContentController controller =
                    loader.getController();

            // Connect Dashboard Controller
            controller.setDashboardController(this);

            // Restore the previous reservation form if a draft exists
            if (reservationDraft != null) {

                controller.restoreReservationState(reservationDraft);
                clearReservationDraft();
            }

            // Display Make Reservation page
            contentArea.getChildren().setAll(content);

            // Update page title
            pageTitleLabel.setText("Make Reservation");

            // Set active sidebar button
            setActiveButton(makeReservationButton);

        } catch (IOException e) {

            System.err.println("Failed to load Make Reservation page.");
            e.printStackTrace();
        }
    }

    public void showMakeReservationPage() {

        handleMakeReservationNav();
    }

    public void showMakeReservation(Classroom classroom) {

        String fxmlPath =
                "/com.dssc/view/auth/student/student-content/MakeReservationContent.fxml";

        try {

            URL resource = getClass().getResource(fxmlPath);

            if (resource == null) {
                System.err.println("MakeReservationContent.fxml not found!");
                return;
            }

            FXMLLoader loader = new FXMLLoader(resource);

            Parent content = loader.load();

            MakeReservationContentController controller =
                    loader.getController();

            // Pass Dashboard Controller
            controller.setDashboardController(this);

            // Restore the previous reservation form if a draft exists
            if (reservationDraft != null) {

                controller.restoreReservationState(reservationDraft);

                // Clear the draft after restoring it
                clearReservationDraft();
            }

            // Apply the newly selected classroom after restoring the draft
            controller.setSelectedClassroom(classroom);

            // Display Make Reservation page
            contentArea.getChildren().setAll(content);

            // Update page title
            pageTitleLabel.setText("Make Reservation");

            // Set active sidebar button
            setActiveButton(makeReservationButton);

        } catch (IOException e) {

            System.err.println("Failed to load Make Reservation page.");
            e.printStackTrace();
        }
    }

    // Opens reservation form and passes the selected equipment
    public void showMakeReservationWithEquipment(Equipment equipment) {

        if (equipment == null) {
            return;
        }

        String fxmlPath =
                "/com.dssc/view/auth/student/student-content/MakeReservationContent.fxml";

        try {

            URL resource = getClass().getResource(fxmlPath);

            if (resource == null) {
                System.err.println("MakeReservationContent.fxml not found!");
                return;
            }

            FXMLLoader loader = new FXMLLoader(resource);

            Parent content = loader.load();

            MakeReservationContentController controller =
                    loader.getController();

            controller.setDashboardController(this);

            // Restore the previous reservation form if a draft exists
            if (reservationDraft != null) {

                controller.restoreReservationState(reservationDraft);
                clearReservationDraft();
            }

            controller.addEquipmentFromNavigation(equipment);

            contentArea.getChildren().setAll(content);

            pageTitleLabel.setText("Make Reservation");

            setActiveButton(makeReservationButton);

        } catch (IOException e) {

            System.err.println("Failed to load Make Reservation page.");
            e.printStackTrace();
        }
    }

    // =========================================
    // MY RESERVATIONS NAVIGATION
    // =========================================

    @FXML
    private void handleMyReservationsNav() {

        loadContent(
                "/com.dssc/view/auth/student/student-content/MyReservationsContent.fxml",
                "My Reservations",
                myReservationsButton
        );
    }

    // For Dialog
    public void showMyReservations() {

        handleMyReservationsNav();
    }

    // =========================================
    // RESERVATION SUCCESS OVERLAY
    // =========================================

    public void showReservationSuccessOverlay(Parent overlayContent) {

        if (successOverlayLayer == null || overlayContent == null) {
            System.err.println("Cannot display reservation success overlay.");
            return;
        }

        // Attach the success popup content
        successOverlayLayer.getChildren().setAll(overlayContent);

        // Enable the overlay layer
        successOverlayLayer.setManaged(true);
        successOverlayLayer.setVisible(true);

        // Place the overlay above the dashboard
        successOverlayLayer.toFront();

        // Blur the dashboard behind the overlay
        setBackgroundBlur(true);

        // Refresh overlay layout
        successOverlayLayer.requestLayout();

        // Refresh root layout safely
        if (overlayRoot != null) {
            overlayRoot.requestLayout();
        }

        System.out.println("Reservation success overlay displayed.");
    }

    public void hideReservationSuccessOverlay() {

        if (successOverlayLayer == null) {
            return;
        }

        // Remove the blur from the dashboard
        setBackgroundBlur(false);

        // Hide the overlay layer
        successOverlayLayer.setVisible(false);
        successOverlayLayer.setManaged(false);

        // Remove popup content after closing
        successOverlayLayer.getChildren().clear();

        // Refresh dashboard layout safely
        if (overlayRoot != null) {
            overlayRoot.requestLayout();
        }

        System.out.println("Reservation success overlay closed.");
    }

    // Blurs (or un-blurs) everything behind the success overlay.
    // The overlay keeps its own dim color from CSS, so only a blur is added.
    private void setBackgroundBlur(boolean enabled) {

        GaussianBlur blur = enabled
                ? new GaussianBlur(OVERLAY_BLUR_RADIUS)
                : null;

        if (overlayRoot != null) {

            for (Node child : overlayRoot.getChildren()) {

                if (child != successOverlayLayer) {
                    child.setEffect(blur);
                }
            }

        } else if (rootPane != null) {

            rootPane.setEffect(blur);
        }
    }

    // =========================================
    // REUSABLE CONTENT LOADER
    // =========================================

    private void loadContent(
            String fxmlPath,
            String pageTitle,
            Button selectedButton) {

        try {

            URL resource = getClass().getResource(fxmlPath);

            if (resource == null) {

                System.err.println("FXML file not found: " + fxmlPath);
                return;
            }

            FXMLLoader loader = new FXMLLoader(resource);

            Parent content = loader.load();

            Object pageController = loader.getController();

            if (pageController instanceof MakeReservationContentController) {

                MakeReservationContentController reservationController =
                        (MakeReservationContentController) pageController;

                reservationController.setDashboardController(this);
            }

            // Connect Equipment Content Controller
            if (pageController instanceof EquipmentContentController) {

                EquipmentContentController equipmentController =
                        (EquipmentContentController) pageController;

                equipmentController.setDashboardController(this);
            }

            contentArea.getChildren().setAll(content);

            pageTitleLabel.setText(pageTitle);

            setActiveButton(selectedButton);

            // A screen switch must never drop a full-screen window.
            Platform.runLater(() -> {
                if (rootPane.getScene() != null) {
                    WindowDragHelper.restoreState((Stage) rootPane.getScene().getWindow());
                }
            });

        } catch (IOException e) {

            System.err.println("Failed to load content: " + fxmlPath);
            e.printStackTrace();
        }
    }

    // =========================================
    // ACTIVE NAVIGATION BUTTON
    // =========================================

    private void setActiveButton(Button selectedButton) {

        if (activeButton != null) {

            activeButton.getStyleClass()
                    .remove("nav-button-active");
        }

        activeButton = selectedButton;

        if (activeButton != null
                && !activeButton.getStyleClass()
                .contains("nav-button-active")) {

            activeButton.getStyleClass()
                    .add("nav-button-active");
        }
    }

    // =========================================
    // LOGOUT
    // =========================================

    @FXML
    private void handleLogout() {

        SessionManager.clearSession();

        try {

            FXMLLoader loader = new FXMLLoader(
                    Objects.requireNonNull(
                            getClass().getResource(
                                    "/com.dssc/view/auth/Login.fxml"
                            )
                    )
            );

            Parent loginRoot = loader.load();

            Stage stage = (Stage) rootPane.getScene().getWindow();

            stage.getScene().setRoot(loginRoot);

        } catch (IOException | NullPointerException e) {

            System.err.println("Failed to return to Login screen.");
            e.printStackTrace();
        }
    }

    // =========================================
    // WINDOW CONTROLS
    // =========================================

    @FXML
    private void handleMinimize(ActionEvent event) {

        Stage stage = (Stage) rootPane.getScene().getWindow();

        if (stage != null) {
            stage.setIconified(true);
        }
    }

    @FXML
    private void handleFullscreen(ActionEvent event) {

        Stage stage = (Stage) rootPane.getScene().getWindow();

        if (stage != null) {
            WindowDragHelper.toggleFullScreen(stage);
        }
    }

    @FXML
    private void handleClose(ActionEvent event) {

        Stage stage = (Stage) rootPane.getScene().getWindow();

        if (stage != null) {
            stage.close();
        }
    }
}

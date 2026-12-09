package com.dssc.controller.auth.student;

import com.dssc.model.User;
import com.dssc.model.Reservation;
import com.dssc.util.SessionManager;
import com.dssc.service.StudentDashboardService;
import com.dssc.service.impl.StudentDashboardServiceImpl;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.RowConstraints;
import javafx.geometry.HPos;
import javafx.geometry.VPos;

import java.time.format.DateTimeFormatter;
import java.util.List;

public class DashboardContentController {

    @FXML private Label welcomeLabel;
    @FXML private Label welcomeSubtitleLabel;
    @FXML private HBox statsRow;

    @FXML private Label availableClassroomsLabel;
    @FXML private Label availableEquipmentLabel;
    @FXML private Label pendingReservationsLabel;
    @FXML private Label approvedReservationsLabel;
    @FXML private Label rejectedReservationsLabel;

    @FXML private Label usedClassroomsLabel;
    @FXML private Label usedEquipmentLabel;

    @FXML private VBox quickActionsCard;
    @FXML private VBox recentReservationsCard;
    @FXML private VBox recentReservationsContainer;

    // Quick Action buttons
    // Kept connected to FXML, but no selected-state styling is needed.
    @FXML private javafx.scene.control.Button reserveClassroomButton;
    @FXML private javafx.scene.control.Button borrowEquipmentButton;
    @FXML private javafx.scene.control.Button viewMyReservationsButton;

    private final StudentDashboardService dashboardService =
            new StudentDashboardServiceImpl();

    private StudentDashboardController dashboardController;

    private static final int RECENT_RESERVATION_LIMIT = 5;

    // ==============================
    // INITIALIZE
    // ==============================

    @FXML
    public void initialize() {

        loadWelcomeInformation();
        loadDashboardData();
    }

    public void setDashboardController(
            StudentDashboardController dashboardController) {

        this.dashboardController = dashboardController;
    }

    // ==============================
    // WELCOME INFORMATION
    // ==============================

    private void loadWelcomeInformation() {

        User currentUser = SessionManager.getCurrentUser();

        if (currentUser == null) {
            welcomeLabel.setText("Welcome!");
            welcomeSubtitleLabel.setText(
                    "Welcome to the Classroom and Equipment Reservation System.");
            return;
        }

        String fullName = currentUser.getFullName();

        if (fullName == null || fullName.trim().isEmpty()) {
            fullName = "Student";
        }

        welcomeLabel.setText("Welcome, " + fullName + "!");
        welcomeSubtitleLabel.setText(
                "Manage your classroom and equipment reservations here.");
    }

    // ==============================
    // DASHBOARD DATA
    // ==============================

    private void loadDashboardData() {

        User currentUser = SessionManager.getCurrentUser();

        try {

            availableClassroomsLabel.setText(
                    String.valueOf(
                            dashboardService.getAvailableClassroomsCount()));

            availableEquipmentLabel.setText(
                    String.valueOf(
                            dashboardService.getAvailableEquipmentCount()));

            usedClassroomsLabel.setText(
                    String.valueOf(
                            dashboardService.getUsedClassroomsCount()));

            usedEquipmentLabel.setText(
                    String.valueOf(
                            dashboardService.getUsedEquipmentCount()));

            if (currentUser != null) {

                int userId = currentUser.getUserId();

                pendingReservationsLabel.setText(
                        String.valueOf(
                                dashboardService.getPendingReservationsCount(userId)));

                approvedReservationsLabel.setText(
                        String.valueOf(
                                dashboardService.getApprovedReservationsCount(userId)));

                rejectedReservationsLabel.setText(
                        String.valueOf(
                                dashboardService.getRejectedReservationsCount(userId)));

                loadRecentReservations(userId);

            } else {

                pendingReservationsLabel.setText("0");
                approvedReservationsLabel.setText("0");
                rejectedReservationsLabel.setText("0");

                showEmptyReservationsMessage();
            }

        } catch (Exception e) {

            e.printStackTrace();

            availableClassroomsLabel.setText("—");
            availableEquipmentLabel.setText("—");
            usedClassroomsLabel.setText("—");
            usedEquipmentLabel.setText("—");
            pendingReservationsLabel.setText("—");
            approvedReservationsLabel.setText("—");
            rejectedReservationsLabel.setText("—");

            showEmptyReservationsMessage();

            System.err.println(
                    "Failed to load student dashboard data: "
                            + e.getMessage());
        }
    }

    // ==============================
    // RECENT RESERVATIONS
    // ==============================

    private void loadRecentReservations(int userId) {

        recentReservationsContainer.getChildren().clear();

        List<Reservation> reservations =
                dashboardService.getRecentReservations(
                        userId,
                        RECENT_RESERVATION_LIMIT);

        if (reservations == null || reservations.isEmpty()) {
            showEmptyReservationsMessage();
            return;
        }

        for (Reservation reservation : reservations) {

            List<String> equipmentNames =
                    dashboardService.getReservationEquipmentNames(
                            reservation.getReservationId());

            String equipmentText = equipmentNames.isEmpty()
                    ? "—"
                    : String.join(", ", equipmentNames);

            GridPane row =
                    createReservationRow(reservation, equipmentText);

            recentReservationsContainer.getChildren().add(row);
        }
    }

    private GridPane createReservationRow(
            Reservation reservation,
            String equipmentText) {

        GridPane row = new GridPane();

        row.getStyleClass().add("table-row-box");
        row.setMinHeight(58);
        row.setPrefHeight(58);

        double[] columnWidths = {
                9.62, 14.64, 20.92, 13.60, 14.44, 26.78
        };

        for (double width : columnWidths) {

            ColumnConstraints column = new ColumnConstraints();

            column.setPercentWidth(width);
            column.setHalignment(HPos.LEFT);

            row.getColumnConstraints().add(column);
        }

        RowConstraints rowConstraints = new RowConstraints();

        rowConstraints.setValignment(VPos.CENTER);
        row.getRowConstraints().add(rowConstraints);

        String reservationCode =
                reservation.getReservationCode();

        String classroomName =
                reservation.getClassroomName() == null
                        ? "Equipment only"
                        : reservation.getClassroomName();

        // Equipment-only records have no event date or time.
        String reservationDate =
                reservation.getReservationDate() == null
                        ? "-"
                        : reservation.getReservationDate().format(
                        DateTimeFormatter.ofPattern("MMM d, yyyy"));

        DateTimeFormatter timeFormatter =
                DateTimeFormatter.ofPattern("h:mm a");

        String reservationTime =
                reservation.getStartTime() == null
                        || reservation.getEndTime() == null
                        ? "-"
                        : reservation.getStartTime().format(timeFormatter)
                        + " - "
                        + reservation.getEndTime().format(timeFormatter);

        Label idLabel = createCellLabel(reservationCode);
        Label classroomLabel = createCellLabel(classroomName);
        Label equipmentLabel = createCellLabel(equipmentText);
        Label dateLabel = createCellLabel(reservationDate);
        Label timeLabel = createCellLabel(reservationTime);

        Label statusLabel = new Label(reservation.getReservationStatus());

        statusLabel.getStyleClass().add("status-pill");

        String statusClass =
                "status-" + reservation.getReservationStatus().toLowerCase();

        statusLabel.getStyleClass().add(statusClass);

        GridPane.setHalignment(statusLabel, HPos.CENTER);

        row.add(idLabel, 0, 0);
        row.add(classroomLabel, 1, 0);
        row.add(equipmentLabel, 2, 0);
        row.add(dateLabel, 3, 0);
        row.add(timeLabel, 4, 0);
        row.add(statusLabel, 5, 0);

        return row;
    }

    private Label createCellLabel(String text) {

        Label label = new Label(
                text == null || text.trim().isEmpty()
                        ? "—"
                        : text);

        label.getStyleClass().add("cell-text");
        label.setWrapText(true);

        return label;
    }

    private void showEmptyReservationsMessage() {

        recentReservationsContainer.getChildren().clear();

        Label emptyLabel =
                new Label("No reservations found.");

        emptyLabel.getStyleClass().add("cell-text");
        emptyLabel.setMaxWidth(Double.MAX_VALUE);

        recentReservationsContainer.getChildren().add(emptyLabel);
    }

    // ==============================
    // QUICK ACTION HANDLERS
    // ==============================

    @FXML
    private void handleReserveClassroom() {

        if (dashboardController == null) {
            System.err.println(
                    "Student Dashboard controller is not connected.");
            return;
        }

        dashboardController.showMakeReservationPage();
    }

    @FXML
    private void handleBorrowEquipment() {

        if (dashboardController == null) {
            System.err.println(
                    "Student Dashboard controller is not connected.");
            return;
        }

        dashboardController.showEquipmentList();
    }

    @FXML
    private void handleViewMyReservations() {

        if (dashboardController == null) {
            System.err.println(
                    "Student Dashboard controller is not connected.");
            return;
        }

        dashboardController.showMyReservations();
    }
}

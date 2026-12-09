package com.dssc.controller.auth.student;

import com.dssc.dao.impl.ReservationDAOImpl;
import com.dssc.dao.impl.ReservationItemDAOImpl;
import com.dssc.dao.impl.ReservationCancellationDAOImpl;
import com.dssc.model.Reservation;
import com.dssc.model.ReservationItem;
import com.dssc.model.User;
import com.dssc.service.ReservationCancellationService;
import com.dssc.service.impl.ReservationCancellationServiceImpl;
import com.dssc.util.ModalOverlay;
import com.dssc.util.SessionManager;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.effect.ColorAdjust;
import javafx.scene.effect.Effect;
import javafx.scene.effect.GaussianBlur;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import java.net.URL;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;

public class MyReservationsContentController {

    // FILTER CONTROLS
    @FXML private ComboBox<String> statusFilter;
    @FXML private DatePicker dateFilter;
    @FXML private TextField searchField;
    @FXML private Label reservationCountLabel;

    // CONTENT CONTAINERS
    @FXML private VBox reservationsTableContainer;
    @FXML private VBox emptyStateContainer;
    @FXML private VBox noResultsContainer;

    // DATABASE ACCESS
    private final ReservationDAOImpl reservationDAO =
            new ReservationDAOImpl();

    private final ReservationItemDAOImpl reservationItemDAO =
            new ReservationItemDAOImpl();

    // OOP SERVICE LAYER FOR CANCELLATION
    private final ReservationCancellationService cancellationService =
            new ReservationCancellationServiceImpl(
                    new ReservationCancellationDAOImpl()
            );

    // RESERVATION DATA
    private final List<ReservationDisplayData> reservations =
            new ArrayList<>();

    // FORMATTERS
    private final DateTimeFormatter dateFormatter =
            DateTimeFormatter.ofPattern("MMM dd, yyyy", Locale.ENGLISH);

    private final DateTimeFormatter timeFormatter =
            DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);

    private final DateTimeFormatter dateTimeFormatter =
            DateTimeFormatter.ofPattern(
                    "MMM dd, yyyy h:mm a",
                    Locale.ENGLISH
            );

    // INITIALIZATION
    @FXML
    public void initialize() {
        initializeStatusFilter();
        initializeDateFilter();
        initializePageState();
        loadReservationsFromDatabase();

        System.out.println("My Reservations initialized.");
    }

    // STATUS FILTER
    private void initializeStatusFilter() {
        if (statusFilter == null) {
            return;
        }

        statusFilter.getItems().setAll(
                "All Status",
                "Pending",
                "Approved",
                "Rejected",
                "Cancelled"
        );

        statusFilter.setValue("All Status");
    }

    // DATE FILTER
    private void initializeDateFilter() {
        if (dateFilter != null) {
            // Reservation history must allow past dates.
            dateFilter.setEditable(false);
        }
    }

    // INITIAL PAGE STATE
    private void initializePageState() {
        if (reservationsTableContainer != null) {
            reservationsTableContainer.getChildren().clear();
        }

        updateReservationCount(0);
        showEmptyState();
    }

    // LOAD DATABASE RECORDS
    private void loadReservationsFromDatabase() {
        reservations.clear();

        User currentUser = SessionManager.getCurrentUser();

        if (currentUser == null) {
            showError(
                    "Session Error",
                    "No logged-in user was found.",
                    "Please log in again to view your reservations."
            );

            updateReservationCount(0);
            showEmptyState();
            return;
        }

        try {
            List<Reservation> databaseRecords =
                    reservationDAO.getReservationsByUserId(
                            currentUser.getUserId()
                    );

            if (databaseRecords != null) {
                for (Reservation reservation : databaseRecords) {
                    if (reservation == null) {
                        continue;
                    }

                    List<ReservationItem> equipmentItems =
                            reservationItemDAO.getItemsByReservationId(
                                    reservation.getReservationId()
                            );

                    reservations.add(
                            new ReservationDisplayData(
                                    reservation.getReservationCode(),
                                    reservation.getClassroomName(),
                                    formatEquipment(equipmentItems),
                                    reservation.getReservationDate(),
                                    formatSchedule(
                                            reservation.getStartTime(),
                                            reservation.getEndTime()
                                    ),
                                    reservation.getReservationStatus(),
                                    "-",
                                    reservation.getCreatedAt() == null
                                            ? "-"
                                            : reservation.getCreatedAt()
                                            .format(dateTimeFormatter),
                                    reservation.getAdminRemarks(),
                                    reservation,
                                    equipmentItems
                            )
                    );
                }
            }

            applyFilters();

            System.out.println(
                    "Loaded " + reservations.size()
                            + " reservations for user ID "
                            + currentUser.getUserId()
            );

        } catch (SQLException e) {
            e.printStackTrace();

            reservations.clear();
            updateReservationCount(0);
            showEmptyState();

            showError(
                    "Database Error",
                    "Unable to load your reservation records.",
                    "Please check the database connection and try again."
            );
        }
    }

    // FORMAT EQUIPMENT
    private String formatEquipment(List<ReservationItem> equipmentItems) {
        if (equipmentItems == null || equipmentItems.isEmpty()) {
            return "No equipment";
        }

        return equipmentItems.stream()
                .filter(Objects::nonNull)
                .map(item ->
                        safeText(item.getEquipmentName())
                                + " × "
                                + item.getQuantity()
                )
                .collect(Collectors.joining(", "));
    }

    // FORMAT SCHEDULE
    private String formatSchedule(LocalTime startTime, LocalTime endTime) {
        if (startTime == null || endTime == null) {
            return "-";
        }

        return startTime.format(timeFormatter)
                + " - "
                + endTime.format(timeFormatter);
    }

    // STATUS FILTER EVENT
    @FXML
    private void handleFilterChanged() {
        applyFilters();
    }

    // SEARCH EVENT
    @FXML
    private void handleSearch() {
        applyFilters();
    }

    // RESET FILTERS
    @FXML
    private void handleResetFilters() {
        if (statusFilter != null) {
            statusFilter.setValue("All Status");
        }

        if (dateFilter != null) {
            dateFilter.setValue(null);
        }

        if (searchField != null) {
            searchField.clear();
        }

        applyFilters();
    }

    // CASE-INSENSITIVE SEARCH
    private boolean containsIgnoreCase(String value, String keyword) {
        if (value == null || keyword == null) {
            return false;
        }

        return value.toLowerCase(Locale.ROOT)
                .contains(keyword.toLowerCase(Locale.ROOT));
    }

    // APPLY FILTERS
    private void applyFilters() {
        if (reservationsTableContainer == null) {
            return;
        }

        reservationsTableContainer.getChildren().clear();

        if (reservations.isEmpty()) {
            updateReservationCount(0);
            showEmptyState();
            return;
        }

        String selectedStatus =
                statusFilter != null
                        ? statusFilter.getValue()
                        : "All Status";

        LocalDate selectedDate =
                dateFilter != null
                        ? dateFilter.getValue()
                        : null;

        String searchKeyword =
                searchField != null && searchField.getText() != null
                        ? searchField.getText().trim()
                        : "";

        List<ReservationDisplayData> filteredReservations =
                reservations.stream()
                        .filter(Objects::nonNull)
                        .filter(reservation ->
                                selectedStatus == null
                                        || "All Status".equals(selectedStatus)
                                        || safeText(reservation.getStatus())
                                        .equalsIgnoreCase(selectedStatus)
                        )
                        .filter(reservation ->
                                selectedDate == null
                                        || selectedDate.equals(
                                        reservation.getReservationDate()
                                )
                        )
                        .filter(reservation ->
                                searchKeyword.isEmpty()
                                        || containsIgnoreCase(
                                        safeText(
                                                reservation.getReservationId()
                                        ),
                                        searchKeyword
                                )
                        )
                        .collect(Collectors.toList());

        updateReservationCount(filteredReservations.size());

        if (filteredReservations.isEmpty()) {
            showNoResultsState();
            return;
        }

        for (ReservationDisplayData reservation : filteredReservations) {
            reservationsTableContainer.getChildren().add(
                    createReservationRow(reservation)
            );
        }

        showTableState();
    }

    // CREATE RESERVATION ROW
    private GridPane createReservationRow(
            ReservationDisplayData reservation
    ) {
        GridPane row = new GridPane();
        row.getStyleClass().add("table-row-box");

        row.getColumnConstraints().addAll(
                createColumn(15),
                createColumn(14),
                createColumn(18),
                createColumn(13),
                createColumn(14),
                createColumn(12),
                createColumn(14)
        );

        row.setMinHeight(65);
        row.setPrefHeight(GridPane.USE_COMPUTED_SIZE);

        Label reservationIdLabel =
                createCellLabel(
                        safeText(reservation.getReservationId()),
                        "cell-text-bold"
                );

        Label classroomLabel =
                createCellLabel(
                        safeText(reservation.getClassroom()),
                        "cell-text"
                );

        Label equipmentLabel =
                createCellLabel(
                        safeText(reservation.getEquipment()),
                        "cell-text"
                );
        equipmentLabel.setWrapText(true);

        Label dateLabel =
                createCellLabel(
                        formatDate(reservation.getReservationDate()),
                        "cell-text"
                );

        Label scheduleLabel =
                createCellLabel(
                        safeText(reservation.getSchedule()),
                        "cell-text"
                );

        Label statusLabel = createStatusLabel(reservation.getStatus());
        VBox actionContainer = createActionButtons(reservation);

        row.add(reservationIdLabel, 0, 0);
        row.add(classroomLabel, 1, 0);
        row.add(equipmentLabel, 2, 0);
        row.add(dateLabel, 3, 0);
        row.add(scheduleLabel, 4, 0);
        row.add(statusLabel, 5, 0);
        row.add(actionContainer, 6, 0);

        return row;
    }

    // COLUMN
    private ColumnConstraints createColumn(double percentage) {
        ColumnConstraints column = new ColumnConstraints();
        column.setPercentWidth(percentage);
        return column;
    }

    // CELL LABEL
    private Label createCellLabel(String text, String styleClass) {
        Label label = new Label(
                text == null || text.isBlank() ? "-" : text
        );

        label.setMaxWidth(Double.MAX_VALUE);
        label.setWrapText(true);
        label.getStyleClass().add(styleClass);

        return label;
    }

    // STATUS BADGE
    private Label createStatusLabel(String status) {
        String safeStatus =
                status == null || status.isBlank()
                        ? "Unknown"
                        : status.trim();

        Label label = new Label(safeStatus);
        label.getStyleClass().add("status-pill");

        switch (safeStatus.toLowerCase(Locale.ROOT)) {
            case "pending" ->
                    label.getStyleClass().add("status-pending");

            case "approved" ->
                    label.getStyleClass().add("status-approved");

            case "rejected" ->
                    label.getStyleClass().add("status-rejected");

            // Use the existing neutral badge style for Cancelled.
            case "cancelled" ->
                    label.getStyleClass().add("status-unknown");

            default ->
                    label.getStyleClass().add("status-unknown");
        }

        return label;
    }

    // ACTION BUTTONS
    private VBox createActionButtons(
            ReservationDisplayData reservation
    ) {
        VBox actions = new VBox(6);
        actions.getStyleClass().add("table-action-container");
        actions.setAlignment(Pos.CENTER);

        Button detailsButton = new Button("Details");
        detailsButton.getStyleClass().addAll(
                "table-action",
                "details-button"
        );
        detailsButton.setOnAction(
                event -> handleViewDetails(reservation)
        );

        Button cancelButton = new Button("Cancel");
        cancelButton.getStyleClass().addAll(
                "table-action",
                "cancel-button"
        );

        boolean canCancel = isPending(reservation.getStatus());
        cancelButton.setDisable(!canCancel);
        cancelButton.setTooltip(
                new Tooltip(
                        canCancel
                                ? "Cancel this pending reservation."
                                : "Only pending reservations can be cancelled."
                )
        );

        cancelButton.setOnAction(
                event -> handleCancelReservation(reservation)
        );

        actions.getChildren().addAll(detailsButton, cancelButton);
        return actions;
    }

    private boolean isPending(String status) {
        return status != null
                && "Pending".equalsIgnoreCase(status.trim());
    }

    // VIEW RESERVATION DETAILS MODAL
    private void handleViewDetails(ReservationDisplayData displayData) {
        if (displayData == null
                || displayData.getSourceReservation() == null) {
            showError(
                    "Reservation Error",
                    "Reservation information is unavailable.",
                    "Please reload your reservations and try again."
            );
            return;
        }

        Node ownerRoot = null;
        Effect previousEffect = null;

        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/com.dssc/view/auth/student/student-content/"
                                    + "ViewReservationDetails.fxml"
                    )
            );

            Parent root = loader.load();

            ViewReservationDetailsController controller =
                    loader.getController();

            controller.setReservationDetails(
                    displayData.getSourceReservation(),
                    displayData.getSourceEquipment()
            );

            Stage modalStage = new Stage();
            modalStage.initStyle(StageStyle.TRANSPARENT);
            modalStage.initModality(Modality.WINDOW_MODAL);

            if (reservationsTableContainer.getScene() != null
                    && reservationsTableContainer.getScene().getWindow()
                    != null) {
                modalStage.initOwner(
                        reservationsTableContainer
                                .getScene()
                                .getWindow()
                );
            }

            Scene scene = new Scene(root);
            scene.setFill(Color.TRANSPARENT);

            modalStage.setScene(scene);
            modalStage.setResizable(false);
            modalStage.sizeToScene();

            if (reservationsTableContainer.getScene() != null) {
                ownerRoot = reservationsTableContainer
                        .getScene()
                        .getRoot();

                previousEffect = ownerRoot.getEffect();

                ColorAdjust dim = new ColorAdjust();
                dim.setBrightness(-0.35);
                dim.setInput(new GaussianBlur(8));

                ownerRoot.setEffect(dim);
            }

            modalStage.showAndWait();

        } catch (Exception e) {
            e.printStackTrace();

            showError(
                    "Display Error",
                    "Unable to open reservation details.",
                    "Please try again."
            );

        } finally {
            if (ownerRoot != null) {
                ownerRoot.setEffect(previousEffect);
            }
        }
    }

    // CANCEL RESERVATION CONFIRMATION
    private void handleCancelReservation(
            ReservationDisplayData displayData
    ) {
        if (displayData == null
                || displayData.getSourceReservation() == null) {
            showError(
                    "Reservation Error",
                    "Reservation information is unavailable.",
                    "Please reload your reservations and try again."
            );
            return;
        }

        Reservation reservation = displayData.getSourceReservation();

        /*
         * UI validation is for user experience only.
         * The DAO performs the final Pending + ownership check in SQL.
         */
        if (!isPending(reservation.getReservationStatus())) {
            showInformation(
                    "Reservation Not Eligible",
                    "Only Pending reservations can be cancelled."
            );
            loadReservationsFromDatabase();
            return;
        }

        User currentUser = SessionManager.getCurrentUser();
        if (currentUser == null) {
            showError(
                    "Session Error",
                    "No active user session was found.",
                    "Please log in again and retry."
            );
            return;
        }

        CancelReservationDialogController dialogController;
        Stage modalStage;
        Node ownerRoot = null;
        Effect previousEffect = null;

        try {
            URL dialogFxmlUrl = getClass().getResource(
                    "/com.dssc/view/auth/dialog/cancel-reservation.fxml"
            );

            if (dialogFxmlUrl == null) {
                throw new IllegalStateException(
                        "Cancel reservation FXML was not found at "
                                + "/com.dssc/view/auth/dialog/cancel-reservation.fxml"
                );
            }

            FXMLLoader loader = new FXMLLoader(dialogFxmlUrl);
            Parent root = loader.load();

            dialogController = loader.getController();
            dialogController.setReservationDetails(
                    reservation,
                    displayData.getSourceEquipment()
            );

            modalStage = new Stage();
            modalStage.initStyle(StageStyle.TRANSPARENT);
            modalStage.initModality(Modality.WINDOW_MODAL);

            if (reservationsTableContainer.getScene() != null
                    && reservationsTableContainer.getScene().getWindow()
                    != null) {
                modalStage.initOwner(
                        reservationsTableContainer
                                .getScene()
                                .getWindow()
                );

                ownerRoot = reservationsTableContainer
                        .getScene()
                        .getRoot();

                previousEffect = ownerRoot.getEffect();

                ColorAdjust dim = new ColorAdjust();
                dim.setBrightness(-0.35);
                dim.setInput(new GaussianBlur(8));
                ownerRoot.setEffect(dim);
            }

            Scene scene = new Scene(root);
            scene.setFill(Color.TRANSPARENT);

            modalStage.setScene(scene);
            modalStage.setResizable(false);
            modalStage.sizeToScene();

            modalStage.showAndWait();

        } catch (Exception e) {
            e.printStackTrace();

            showError(
                    "Display Error",
                    "Unable to open the cancellation confirmation.",
                    "Please try again."
            );
            return;

        } finally {
            if (ownerRoot != null) {
                ownerRoot.setEffect(previousEffect);
            }
        }

        // Keep Reservation, X, and window close all leave confirmed=false.
        if (!dialogController.isConfirmed()) {
            return;
        }

        ReservationCancellationService.CancellationResult result =
                cancellationService.cancelPendingReservation(
                        reservation.getReservationId(),
                        currentUser.getUserId()
                );

        switch (result) {
            case CANCELLED -> {
                loadReservationsFromDatabase();
                showCancellationSuccess();
            }

            case NOT_ELIGIBLE -> {
                loadReservationsFromDatabase();
                showInformation(
                        "Reservation Not Cancelled",
                        "This reservation may have already been updated. "
                                + "Only Pending reservations can be cancelled."
                );
            }

            case ERROR -> showError(
                    "Cancellation Failed",
                    "Unable to cancel this reservation.",
                    "Please check your database connection and try again."
            );
        }
    }

    // MODERN CANCELLATION SUCCESS DIALOG
    private void showCancellationSuccess() {

        try {
            ModalOverlay.show(
                    "/com.dssc/view/auth/dialog/cancel-success.fxml",
                    reservationsTableContainer,
                    null
            );

        } catch (Exception e) {
            e.printStackTrace();

            showInformation(
                    "Reservation Cancelled",
                    "Your reservation has been cancelled successfully."
            );
        }
    }

    // INFORMATION ALERT
    private void showInformation(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    // ERROR ALERT
    private void showError(
            String title,
            String header,
            String message
    ) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(message);
        alert.showAndWait();
    }

    // SAFE TEXT
    private String safeText(String value) {
        return value == null || value.isBlank()
                ? "-"
                : value.trim();
    }

    // DATE FORMAT
    private String formatDate(LocalDate date) {
        return date == null ? "-" : date.format(dateFormatter);
    }

    // RESERVATION COUNT
    private void updateReservationCount(int count) {
        if (reservationCountLabel == null) {
            return;
        }

        reservationCountLabel.setText(
                count == 1
                        ? "1 Reservation"
                        : count + " Reservations"
        );
    }

    // TABLE STATE
    private void showTableState() {
        setContainerState(emptyStateContainer, false);
        setContainerState(noResultsContainer, false);
    }

    // EMPTY STATE
    private void showEmptyState() {
        setContainerState(emptyStateContainer, true);
        setContainerState(noResultsContainer, false);
    }

    // NO RESULTS STATE
    private void showNoResultsState() {
        setContainerState(emptyStateContainer, false);
        setContainerState(noResultsContainer, true);
    }

    // CONTAINER VISIBILITY
    private void setContainerState(VBox container, boolean visible) {
        if (container == null) {
            return;
        }

        container.setVisible(visible);
        container.setManaged(visible);
    }

    // MANUAL DATA RELOAD
    public void reloadReservations() {
        loadReservationsFromDatabase();
    }

    // RESERVATION DISPLAY MODEL
    public static class ReservationDisplayData {

        private final String reservationId;
        private final String classroom;
        private final String equipment;
        private final LocalDate reservationDate;
        private final String schedule;
        private final String status;
        private final String purpose;
        private final String submittedDate;
        private final String adminRemarks;

        private final Reservation sourceReservation;
        private final List<ReservationItem> sourceEquipment;

        public ReservationDisplayData(
                String reservationId,
                String classroom,
                String equipment,
                LocalDate reservationDate,
                String schedule,
                String status,
                String purpose,
                String submittedDate,
                String adminRemarks,
                Reservation sourceReservation,
                List<ReservationItem> sourceEquipment
        ) {
            this.reservationId = reservationId;
            this.classroom = classroom;
            this.equipment = equipment;
            this.reservationDate = reservationDate;
            this.schedule = schedule;
            this.status = status;
            this.purpose = purpose;
            this.submittedDate = submittedDate;
            this.adminRemarks = adminRemarks;
            this.sourceReservation = sourceReservation;

            this.sourceEquipment = sourceEquipment == null
                    ? new ArrayList<>()
                    : new ArrayList<>(sourceEquipment);
        }

        public String getReservationId() {
            return reservationId;
        }

        public String getClassroom() {
            return classroom;
        }

        public String getEquipment() {
            return equipment;
        }

        public LocalDate getReservationDate() {
            return reservationDate;
        }

        public String getSchedule() {
            return schedule;
        }

        public String getStatus() {
            return status;
        }

        public String getPurpose() {
            return purpose;
        }

        public String getSubmittedDate() {
            return submittedDate;
        }

        public String getAdminRemarks() {
            return adminRemarks;
        }

        public Reservation getSourceReservation() {
            return sourceReservation;
        }

        public List<ReservationItem> getSourceEquipment() {
            return new ArrayList<>(sourceEquipment);
        }
    }
}
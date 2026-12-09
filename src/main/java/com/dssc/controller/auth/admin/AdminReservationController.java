package com.dssc.controller.auth.admin;

import com.dssc.controller.auth.student.CancelSuccessDialogController;
import com.dssc.dao.AdminDAO;
import com.dssc.dao.ClassroomDAO;
import com.dssc.dao.ReservationDAO;
import com.dssc.dao.ReservationItemDAO;
import com.dssc.dao.impl.AdminDAOImpl;
import com.dssc.dao.impl.ClassroomDAOImpl;
import com.dssc.dao.impl.ReservationDAOImpl;
import com.dssc.dao.impl.ReservationItemDAOImpl;
import com.dssc.model.Classroom;
import com.dssc.model.OperationResult;
import com.dssc.model.Reservation;
import com.dssc.model.ReservationItem;
import com.dssc.model.User;
import com.dssc.service.AdminReservationService;
import com.dssc.service.ImageStorageService;
import com.dssc.service.impl.AdminReservationServiceImpl;
import com.dssc.service.impl.ImageStorageServiceImpl;
import com.dssc.util.DisplayFormat;
import com.dssc.util.FixedTableColumns;
import com.dssc.util.ModalOverlay;
import com.dssc.util.SessionManager;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.net.URL;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Admin Reservation Management.
 *
 * Shows the two workflows separately: a classroom reservation displays the room
 * and its date/time block; an equipment reservation displays the items,
 * quantities and the borrow/return period. Approving re-checks availability
 * while excluding the record itself (AdminDAO.isStillAvailable).
 *
 * Flow: FXML -> controller -> AdminReservationService -> DAO -> MySQL.
 */
public class AdminReservationController extends AdminRefreshable {

    @FXML private ComboBox<String> statusFilter;
    @FXML private DatePicker dateFilter;
    @FXML private TextField searchField;
    @FXML private Label countLabel;

    @FXML private TableView<Reservation> reservationTable;
    @FXML private TableColumn<Reservation, String> idColumn;
    @FXML private TableColumn<Reservation, String> userColumn;
    @FXML private TableColumn<Reservation, String> resourceColumn;
    @FXML private TableColumn<Reservation, String> scheduleColumn;
    @FXML private TableColumn<Reservation, String> statusColumn;

    @FXML private Label detailCodeLabel;
    @FXML private Label detailStatusBadge;
    @FXML private Label detailTypeBadge;
    @FXML private Label detailRequesterLabel;
    @FXML private VBox classroomSection;
    @FXML private VBox equipmentSection;
    @FXML private ImageView classroomImage;
    @FXML private Label detailClassroomName;
    @FXML private Label detailClassroomMeta;
    @FXML private VBox equipmentItemsBox;
    @FXML private Label detailScheduleLabel;
    @FXML private Label detailPurposeLabel;
    @FXML private HBox availabilityBox;
    @FXML private Label availabilityLabel;
    @FXML private Label messageLabel;
    @FXML private Button approveButton;
    @FXML private Button rejectButton;
    @FXML private Button cancelReservationButton;

    private final AdminReservationService reservationService;
    private final AdminDAO adminDAO;
    private final ClassroomDAO classroomDAO;
    private final ImageStorageService imageStorageService;
    private final ObservableList<Reservation> rows = FXCollections.observableArrayList();
    /** Item names per equipment reservation, for the Classroom / Equipment column. */
    private final Map<Integer, String> equipmentNames = new HashMap<>();

    private List<Reservation> allReservations = List.of();
    private Reservation selected;

    public AdminReservationController() {
        ReservationDAO reservationDAO = new ReservationDAOImpl();
        ReservationItemDAO itemDAO = new ReservationItemDAOImpl();
        this.adminDAO = new AdminDAOImpl();
        this.classroomDAO = new ClassroomDAOImpl();
        this.imageStorageService = new ImageStorageServiceImpl();
        this.reservationService =
                new AdminReservationServiceImpl(reservationDAO, itemDAO, adminDAO);
    }

    @FXML
    public void initialize() {
        statusFilter.setItems(FXCollections.observableArrayList(
                "All Status", "Pending", "Approved", "Rejected", "Cancelled"));
        statusFilter.setValue("All Status");

        configureColumns();
        FixedTableColumns.lock(reservationTable);
        reservationTable.setItems(rows);
        reservationTable.setPlaceholder(new Label("No reservations match the current filters."));

        statusFilter.valueProperty().addListener((observable, previous, value) -> applyFilters());
        dateFilter.valueProperty().addListener((observable, previous, value) -> applyFilters());
        searchField.textProperty().addListener((observable, previous, value) -> applyFilters());

        refreshData();
        clearDetail();
    }

    private void configureColumns() {
        idColumn.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getReservationCode()));

        userColumn.setCellValueFactory(data -> new SimpleStringProperty(
                data.getValue().getUserName()));
        userColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String name, boolean empty) {
                super.updateItem(name, empty);
                if (empty || name == null) {
                    setGraphic(null);
                    return;
                }
                Reservation reservation = getTableView().getItems().get(getIndex());
                Label title = new Label(name);
                title.getStyleClass().add("cell-title");
                Label subtitle = new Label(reservation.getUserRole() == null
                        ? "" : reservation.getUserRole());
                subtitle.getStyleClass().add("cell-subtitle");
                setGraphic(new VBox(2, title, subtitle));
                setText(null);
            }
        });

        resourceColumn.setCellValueFactory(data -> {
            Reservation reservation = data.getValue();
            if (reservation.isEquipmentReservation()) {
                String names = equipmentNames.get(reservation.getReservationId());
                return new SimpleStringProperty(names == null ? "-" : names);
            }
            return new SimpleStringProperty(reservation.getClassroomName() == null
                    ? "-" : reservation.getClassroomName());
        });

        scheduleColumn.setCellValueFactory(data ->
                new SimpleStringProperty(DisplayFormat.schedule(data.getValue())));

        statusColumn.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getReservationStatus()));
        statusColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null) {
                    setGraphic(null);
                    return;
                }
                Label badge = new Label(status);
                badge.getStyleClass().addAll(DisplayFormat.statusStyleClass(status).split(", "));
                setGraphic(badge);
                setText(null);
            }
        });

        reservationTable.getSelectionModel().selectedItemProperty().addListener(
                (observable, previous, current) -> {
                    if (current != null) {
                        showDetails(current);
                    }
                });
    }

    @Override
    public void refreshData() {
        allReservations = reservationService.getAllReservations();
        loadEquipmentNames();
        applyFilters();
    }

    /**
     * Reads the reserved item names once per refresh, so the table column shows
     * "Laptop, Projector" instead of a classroom name for equipment requests.
     */
    private void loadEquipmentNames() {
        equipmentNames.clear();
        for (Reservation reservation : allReservations) {
            if (reservation.isEquipmentReservation()) {
                equipmentNames.put(
                        reservation.getReservationId(),
                        equipmentNamesFor(reservation.getReservationId()));
            }
        }
    }

    private String equipmentNamesFor(int reservationId) {
        List<ReservationItem> items = reservationService.getEquipmentItems(reservationId);
        if (items.isEmpty()) {
            return "No equipment";
        }
        StringBuilder names = new StringBuilder();
        for (ReservationItem item : items) {
            if (names.length() > 0) {
                names.append(", ");
            }
            names.append(item.getEquipmentName());
        }
        return names.toString();
    }

    private void applyFilters() {
        String status = statusFilter.getValue();
        String query = searchField.getText() == null
                ? "" : searchField.getText().trim().toLowerCase(Locale.ROOT);

        List<Reservation> filtered = allReservations.stream()
                .filter(reservation -> status == null || "All Status".equals(status)
                        || status.equalsIgnoreCase(reservation.getReservationStatus()))
                .filter(reservation -> dateFilter.getValue() == null
                        || dateFilter.getValue().equals(reservation.getReservationDate())
                        || dateFilter.getValue().equals(reservation.getEquipmentBorrowDate()))
                .filter(reservation -> query.isEmpty()
                        || contains(reservation.getReservationCode(), query)
                        || contains(reservation.getUserName(), query)
                        || contains(reservation.getClassroomName(), query)
                        || contains(equipmentNames.get(reservation.getReservationId()), query))
                .toList();

        rows.setAll(filtered);
        countLabel.setText(filtered.size() + " record(s)");

        if (selected != null) {
            reservationTable.getItems().stream()
                    .filter(reservation -> reservation.getReservationId() == selected.getReservationId())
                    .findFirst()
                    .ifPresentOrElse(
                            reservationTable.getSelectionModel()::select,
                            this::clearDetail);
        }
    }

    private boolean contains(String value, String query) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(query);
    }

    @FXML
    private void handleClearFilters() {
        statusFilter.setValue("All Status");
        dateFilter.setValue(null);
        searchField.clear();
    }

    // =========================================================
    // DETAILS
    // =========================================================

    private void showDetails(Reservation reservation) {
        selected = reservation;
        messageLabel.setText("");

        detailCodeLabel.setText(reservation.getReservationCode());
        detailStatusBadge.setText(reservation.getReservationStatus());
        detailStatusBadge.getStyleClass().setAll("badge");
        detailStatusBadge.getStyleClass().addAll(
                DisplayFormat.statusStyleClass(reservation.getReservationStatus()).split(", "));

        boolean equipment = reservation.isEquipmentReservation();
        detailTypeBadge.setText(equipment ? "Equipment only" : "Classroom only");

        String role = reservation.getUserRole() == null ? "" : " · " + reservation.getUserRole();
        detailRequesterLabel.setText(reservation.getUserName() + role);

        classroomSection.setVisible(!equipment);
        classroomSection.setManaged(!equipment);
        equipmentSection.setVisible(equipment);
        equipmentSection.setManaged(equipment);

        if (!equipment) {
            detailClassroomName.setText(reservation.getClassroomName());
            try {
                Classroom classroom = classroomDAO.findById(reservation.getClassroomId());
                detailClassroomMeta.setText(classroom == null ? ""
                        : classroom.getClassroomCode() + " · Capacity " + classroom.getCapacity());
                Image image = classroom == null ? null
                        : imageStorageService.loadImage(classroom.getImagePath());
                classroomImage.setImage(image != null ? image : imageStorageService.getPlaceholder());
            } catch (Exception exception) {
                detailClassroomMeta.setText("");
            }
        } else {
            loadEquipmentItems(reservation);
        }

        detailScheduleLabel.setText(DisplayFormat.fullSchedule(reservation));
        detailPurposeLabel.setText(reservation.getPurpose());
        refreshAvailability(reservation);
        updateActionAvailability(reservation);
    }

    /**
     * Approve, Reject and Cancel work on a Pending request only. An Approved,
     * Rejected or Cancelled record is already decided, so the three buttons are
     * disabled and each guard also says why.
     */
    private void updateActionAvailability(Reservation reservation) {

        boolean pending = reservation != null && isPending(reservation.getReservationStatus());

        if (approveButton != null) {
            approveButton.setDisable(!pending);
        }
        if (rejectButton != null) {
            rejectButton.setDisable(!pending);
        }
        if (cancelReservationButton != null) {
            cancelReservationButton.setDisable(!pending);
        }
    }

    private boolean isPending(String status) {
        return status != null && "Pending".equalsIgnoreCase(status.trim());
    }

    private void loadEquipmentItems(Reservation reservation) {
        equipmentItemsBox.getChildren().clear();
        List<ReservationItem> items = reservationService.getEquipmentItems(reservation.getReservationId());

        if (items.isEmpty()) {
            Label empty = new Label("No equipment lines were recorded.");
            empty.getStyleClass().add("muted-text");
            equipmentItemsBox.getChildren().add(empty);
            return;
        }

        for (ReservationItem item : items) {
            Label name = new Label(item.getEquipmentName() + " × " + item.getQuantity());
            name.getStyleClass().add("value-text");
            Label code = new Label(item.getEquipmentCode());
            code.getStyleClass().add("muted-text");
            HBox row = new HBox(10, name, code);
            row.setStyle("-fx-background-color: #F4F7FB; -fx-background-radius: 8; -fx-padding: 8;");
            equipmentItemsBox.getChildren().add(row);
        }
    }

    private void refreshAvailability(Reservation reservation) {
        if (!"Pending".equalsIgnoreCase(reservation.getReservationStatus())) {
            availabilityBox.getStyleClass().setAll("availability-warn");
            availabilityLabel.setText("This reservation is " + reservation.getReservationStatus().toLowerCase(Locale.ROOT)
                    + "; availability is only re-checked for pending requests.");
            return;
        }
        try {
            boolean available = adminDAO.isStillAvailable(reservation.getReservationId());
            availabilityBox.getStyleClass().setAll(available ? "availability-ok" : "availability-warn");
            availabilityLabel.setText(available
                    ? (reservation.isEquipmentReservation()
                        ? "Stock re-checked: all items available."
                        : "Availability re-checked: available.")
                    : (reservation.isEquipmentReservation()
                        ? "Stock re-check failed: some items are no longer available."
                        : "Availability re-check failed: this classroom is already booked."));
        } catch (Exception exception) {
            availabilityBox.getStyleClass().setAll("availability-warn");
            availabilityLabel.setText("Unable to re-check availability right now.");
        }
    }

    private void clearDetail() {
        selected = null;
        detailCodeLabel.setText("Select a reservation");
        detailStatusBadge.setText("");
        detailTypeBadge.setText("");
        detailRequesterLabel.setText("-");
        detailScheduleLabel.setText("-");
        detailPurposeLabel.setText("");
        classroomSection.setVisible(false);
        equipmentSection.setVisible(false);
        availabilityLabel.setText("");
        messageLabel.setText("");
        updateActionAvailability(null);
    }

    // =========================================================
    // ACTIONS
    // =========================================================

    @FXML
    private void handleApprove() {
        if (!requireSelection()) {
            return;
        }

        if (!isPending(selected.getReservationStatus())) {
            messageLabel.setText("Only Pending reservations can be approved.");
            updateActionAvailability(selected);
            return;
        }
        User admin = SessionManager.getCurrentUser();
        if (admin == null) {
            messageLabel.setText("No active administrator session.");
            return;
        }

        int reservationId = selected.getReservationId();
        String reservationCode = selected.getReservationCode();

        // Remarks are entered in the result card, so the approval itself
        // carries none; the card saves them afterwards.
        OperationResult result = reservationService.approve(
                reservationId, admin.getUserId(), null);

        if (result.isSuccess()) {
            refreshData();
            showApproveSuccess(reservationId, reservationCode, null, admin.getUserId());
        } else {
            messageLabel.setText(result.getMessage());
        }
    }

    @FXML
    private void handleReject() {
        if (!requireSelection()) {
            return;
        }

        if (!isPending(selected.getReservationStatus())) {
            messageLabel.setText("Only Pending reservations can be rejected.");
            updateActionAvailability(selected);
            return;
        }
        User admin = SessionManager.getCurrentUser();
        if (admin == null) {
            messageLabel.setText("No active administrator session.");
            return;
        }

        // Modern confirmation dialog replaces the old remarks prompt.
        Optional<String> remarks = showRejectDialog(selected);
        if (remarks.isEmpty()) {
            return;
        }

        String reservationCode = selected.getReservationCode();

        OperationResult result = reservationService.reject(
                selected.getReservationId(), admin.getUserId(), remarks.get());

        if (result.isSuccess()) {
            refreshData();
            showRejectSuccess(reservationCode);
        } else {
            messageLabel.setText(result.getMessage());
        }
    }

    @FXML
    private void handleCancelReservation() {
        if (!requireSelection()) {
            return;
        }

        if (!isPending(selected.getReservationStatus())) {
            messageLabel.setText("Only Pending reservations can be cancelled.");
            updateActionAvailability(selected);
            return;
        }
        User admin = SessionManager.getCurrentUser();
        if (admin == null) {
            messageLabel.setText("No active administrator session.");
            return;
        }

        // Modern confirmation dialog replaces the old system Alert.
        Optional<String> remarks = showCancelDialog();
        if (remarks.isEmpty()) {
            return;
        }

        OperationResult result = reservationService.cancel(
                selected.getReservationId(), admin.getUserId(), remarks.get());
        finishAction(result);
    }

    /** Modern "Cancel Reservation?" card; empty means the admin backed out. */
    private Optional<String> showCancelDialog() {

        try {
            AdminCancelReservationDialogController dialog =
                    ModalOverlay.<AdminCancelReservationDialogController>show(
                            "/com.dssc/view/auth/dialog/admin-cancel-reservation.fxml",
                            messageLabel,
                            null
                    );

            return dialog.isConfirmed()
                    ? Optional.of(dialog.getRemarks())
                    : Optional.empty();

        } catch (Exception e) {
            // Never fail silently: the admin must know why nothing happened.
            e.printStackTrace();
            messageLabel.setText(
                    "Unable to open the cancel dialog: " + e.getMessage());
            return Optional.empty();
        }
    }

    // MODERN REJECT CONFIRMATION DIALOG
    private Optional<String> showRejectDialog(Reservation reservation) {

        try {
            boolean equipment = reservation.isEquipmentReservation();

            String requester = reservation.getUserName()
                    + (reservation.getUserRole() == null
                        ? ""
                        : " \u00b7 " + reservation.getUserRole());

            String classroom = equipment
                    ? "No classroom"
                    : reservation.getClassroomName();

            String date = DisplayFormat.date(equipment
                    ? reservation.getEquipmentBorrowDate()
                    : reservation.getReservationDate());

            String time = equipment
                    ? DisplayFormat.timeRange(
                            reservation.getEquipmentBorrowTime(),
                            reservation.getReturnTime())
                    : DisplayFormat.timeRange(
                            reservation.getStartTime(),
                            reservation.getEndTime());

            RejectReservationDialogController dialog = ModalOverlay.show(
                    "/com.dssc/view/auth/dialog/reject-reservation.fxml",
                    messageLabel,
                    controller -> controller.setDetails(
                            reservation.getReservationCode(),
                            requester,
                            classroom,
                            equipment ? equipmentSummary(reservation) : "",
                            date,
                            time
                    )
            );

            return dialog.isConfirmed()
                    ? Optional.of(dialog.getRemarks())
                    : Optional.empty();

        } catch (Exception e) {
            e.printStackTrace();
            return Optional.empty();
        }
    }

    /** "Projector × 1, Speaker × 2" summary for the confirm dialog. */
    private String equipmentSummary(Reservation reservation) {

        List<ReservationItem> items = reservationService.getEquipmentItems(
                reservation.getReservationId());

        StringBuilder summary = new StringBuilder();

        for (ReservationItem item : items) {
            if (summary.length() > 0) {
                summary.append(", ");
            }
            summary.append(item.getEquipmentName())
                    .append(" × ")
                    .append(item.getQuantity());
        }

        return summary.length() == 0 ? "No equipment lines" : summary.toString();
    }

    private boolean requireSelection() {
        if (selected == null) {
            messageLabel.setText("Please select a reservation first.");
            return false;
        }
        return true;
    }

    private void finishAction(OperationResult result) {
        if (result.isSuccess()) {
            refreshData();
            showCancellationSuccess();
        } else {
            messageLabel.setText(result.getMessage());
        }
    }

    /** Modern "Reservation Cancelled" card; falls back to the status label. */
    private void showCancellationSuccess() {

        try {
            ModalOverlay.<CancelSuccessDialogController>show(
                    "/com.dssc/view/auth/dialog/cancel-success.fxml",
                    messageLabel,
                    controller -> controller.setMessage(
                            "Reservation cancelled successfully.")
            );
        } catch (Exception e) {
            e.printStackTrace();
            messageLabel.setText("Reservation cancelled successfully.");
        }
    }

    /**
     * Modern "Reservation Approved" card. The administrator can adjust the
     * optional admin remarks there; a change is saved once the card is closed.
     */
    private void showApproveSuccess(int reservationId,
                                    String reservationCode,
                                    String remarks,
                                    int adminId) {

        try {
            ApproveSuccessDialogController dialog =
                    ModalOverlay.<ApproveSuccessDialogController>show(
                            "/com.dssc/view/auth/dialog/approve-success.fxml",
                            messageLabel,
                            controller -> controller.setResult(reservationCode, remarks)
                    );

            String updated = dialog.getRemarks();
            String original = remarks == null ? "" : remarks.trim();

            if (!updated.equals(original)) {
                OperationResult saved = reservationService.updateRemarks(
                        reservationId, adminId, updated);

                if (!saved.isSuccess()) {
                    messageLabel.setText(saved.getMessage());
                    return;
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
            messageLabel.setText(reservationCode + " has been approved.");
        }
    }

    /** Modern "Rejected Successfully" card; falls back to the status label. */
    private void showRejectSuccess(String reservationCode) {

        try {
            ModalOverlay.<RejectSuccessDialogController>show(
                    "/com.dssc/view/auth/dialog/reject-success.fxml",
                    messageLabel,
                    controller -> controller.setResult(reservationCode)
            );
        } catch (Exception e) {
            e.printStackTrace();
            messageLabel.setText(reservationCode + " has been rejected.");
        }
    }
}

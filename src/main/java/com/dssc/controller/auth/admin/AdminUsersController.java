package com.dssc.controller.auth.admin;

import com.dssc.dao.UserDAO;
import com.dssc.dao.impl.UserDAOImpl;
import com.dssc.model.OperationResult;
import com.dssc.model.User;
import com.dssc.service.AdminUserService;
import com.dssc.service.impl.AdminUserServiceImpl;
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
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.util.List;
import java.util.Locale;

/**
 * Admin Manage Users.
 *
 * Lists every account from MySQL and lets the administrator activate or
 * deactivate one. An administrator can never deactivate their own account.
 *
 * Flow: FXML -> controller -> AdminUserService -> UserDAO -> user table.
 */
public class AdminUsersController extends AdminRefreshable {

    @FXML private TextField searchField;
    @FXML private ComboBox<String> roleFilter;
    @FXML private ComboBox<String> statusFilter;
    @FXML private Label countLabel;
    @FXML private Label messageLabel;

    @FXML private TableView<User> userTable;
    @FXML private TableColumn<User, String> nameColumn;
    @FXML private TableColumn<User, String> schoolIdColumn;
    @FXML private TableColumn<User, String> emailColumn;
    @FXML private TableColumn<User, String> roleColumn;
    @FXML private TableColumn<User, String> statusColumn;
    @FXML private TableColumn<User, User> actionColumn;

    private final AdminUserService userService;
    private final ObservableList<User> rows = FXCollections.observableArrayList();

    private List<User> allUsers = List.of();

    public AdminUsersController() {
        UserDAO userDAO = new UserDAOImpl();
        this.userService = new AdminUserServiceImpl(userDAO);
    }

    @FXML
    public void initialize() {
        roleFilter.setItems(FXCollections.observableArrayList(
                "All Roles", "Student", "Faculty", "Admin"));
        roleFilter.setValue("All Roles");
        statusFilter.setItems(FXCollections.observableArrayList(
                "All Status", "Active", "Inactive"));
        statusFilter.setValue("All Status");

        configureColumns();
        FixedTableColumns.lock(userTable);
        userTable.setItems(rows);
        userTable.setPlaceholder(new Label("No accounts match the current filters."));

        searchField.textProperty().addListener((observable, previous, value) -> applyFilters());
        roleFilter.valueProperty().addListener((observable, previous, value) -> applyFilters());
        statusFilter.valueProperty().addListener((observable, previous, value) -> applyFilters());

        refreshData();
    }

    private void configureColumns() {
        nameColumn.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getFullName()));
        schoolIdColumn.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getSchoolId()));
        emailColumn.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getEmail()));
        // Polymorphic call: each account class reports its own type.
        roleColumn.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getUserType()));

        statusColumn.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getAccountStatus()));
        statusColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null) {
                    setGraphic(null);
                    return;
                }
                Label badge = new Label(status);
                badge.getStyleClass().addAll(DisplayFormat.activeStyleClass(status).split(", "));
                setGraphic(badge);
                setText(null);
            }
        });

        actionColumn.setCellValueFactory(data ->
                new javafx.beans.property.SimpleObjectProperty<>(data.getValue()));
        actionColumn.setCellFactory(column -> new TableCell<>() {
            private final Button toggle = new Button();
            {
                toggle.setOnAction(event -> toggleStatus(getItem()));
            }

            @Override
            protected void updateItem(User user, boolean empty) {
                super.updateItem(user, empty);
                if (empty || user == null) {
                    setGraphic(null);
                    return;
                }
                boolean active = user.isActive();
                toggle.setText(active ? "Deactivate" : "Activate");
                toggle.getStyleClass().setAll(active ? "mini-button-danger" : "mini-button");
                setGraphic(toggle);
            }
        });
    }

    @Override
    public void refreshData() {
        allUsers = userService.getUsers();
        applyFilters();
    }

    private void applyFilters() {
        String query = searchField.getText() == null
                ? "" : searchField.getText().trim().toLowerCase(Locale.ROOT);
        String role = roleFilter.getValue();
        String status = statusFilter.getValue();

        List<User> filtered = allUsers.stream()
                .filter(user -> query.isEmpty()
                        || contains(user.getFullName(), query)
                        || contains(user.getSchoolId(), query)
                        || contains(user.getEmail(), query))
                .filter(user -> role == null || "All Roles".equals(role)
                        || role.equalsIgnoreCase(user.getUserType()))
                .filter(user -> status == null || "All Status".equals(status)
                        || status.equalsIgnoreCase(user.getAccountStatus()))
                .toList();

        rows.setAll(filtered);
        countLabel.setText(filtered.size() + " account(s)");
    }

    private boolean contains(String value, String query) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(query);
    }

    private void toggleStatus(User user) {
        messageLabel.setText("");
        if (user == null) {
            return;
        }

        User current = SessionManager.getCurrentUser();
        if (current != null && current.getUserId() == user.getUserId()) {
            messageLabel.setText("You cannot change the status of your own account.");
            return;
        }

        boolean active = user.isActive();
        String targetStatus = active ? "Inactive" : "Active";

        // Modern confirmation card replaces the old system prompt.
        if (!confirmStatusChange(user, active)) {
            return;
        }

        OperationResult result = userService.setAccountStatus(user.getUserId(), targetStatus);
        if (result.isSuccess()) {
            refreshData();
            showStatusUpdated(user, targetStatus);
        } else {
            messageLabel.setText(result.getMessage());
        }
    }

    // MODERN ACCOUNT STATUS CONFIRMATION DIALOG
    private boolean confirmStatusChange(User user, boolean active) {

        try {
            AccountStatusDialogController dialog = ModalOverlay.show(
                    "/com.dssc/view/auth/dialog/account-status.fxml",
                    userTable,
                    controller -> controller.setAccount(user.getFullName(), active)
            );

            return dialog.isConfirmed();

        } catch (Exception e) {
            e.printStackTrace();
            messageLabel.setText("Unable to open the account status confirmation.");
            return false;
        }
    }

    // MODERN ACCOUNT STATUS SUCCESS DIALOG
    private void showStatusUpdated(User user, String status) {

        try {
            ModalOverlay.<AccountStatusSuccessDialogController>show(
                    "/com.dssc/view/auth/dialog/account-status-success.fxml",
                    userTable,
                    controller -> controller.setResult(user.getFullName(), status)
            );

        } catch (Exception e) {
            e.printStackTrace();
            messageLabel.setText(user.getFullName() + "'s account is now " + status + ".");
        }
    }
}

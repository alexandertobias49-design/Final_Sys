package com.dssc.controller.auth.admin;

import com.dssc.dao.AdminDAO;
import com.dssc.dao.ClassroomDAO;
import com.dssc.dao.EquipmentDAO;
import com.dssc.dao.impl.AdminDAOImpl;
import com.dssc.dao.impl.ClassroomDAOImpl;
import com.dssc.dao.impl.EquipmentDAOImpl;
import com.dssc.model.Equipment;
import com.dssc.model.LookupItem;
import com.dssc.model.OperationResult;
import com.dssc.service.AdminCatalogService;
import com.dssc.service.ImageStorageService;
import com.dssc.service.impl.AdminCatalogServiceImpl;
import com.dssc.service.impl.ImageStorageServiceImpl;
import com.dssc.util.DisplayFormat;
import com.dssc.util.FixedTableColumns;
import com.dssc.util.ImageFilePicker;
import com.dssc.util.ModalOverlay;

import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.io.File;
import java.util.List;

/**
 * Admin Equipment Management.
 *
 * Available stock is never stored: it is calculated as
 * equipment.total_quantity minus the quantities committed by Pending/Approved
 * equipment reservations. Total stock can never be lowered below what is
 * already committed.
 *
 * Flow: FXML -> this controller -> AdminCatalogService -> EquipmentDAO -> MySQL.
 */
public class AdminEquipmentController extends AdminRefreshable {

    @FXML private TableView<Equipment> equipmentTable;
    @FXML private TableColumn<Equipment, Equipment> imageColumn;
    @FXML private TableColumn<Equipment, String> nameColumn;
    @FXML private TableColumn<Equipment, Integer> totalColumn;
    @FXML private TableColumn<Equipment, Integer> availableColumn;
    @FXML private TableColumn<Equipment, String> statusColumn;
    @FXML private TableColumn<Equipment, Equipment> actionsColumn;

    @FXML private Label formTitleLabel;
    @FXML private TextField nameField;
    @FXML private TextField codeField;
    @FXML private TextArea descriptionArea;
    @FXML private TextField quantityField;
    @FXML private ComboBox<String> statusCombo;
    @FXML private ComboBox<LookupItem> categoryCombo;
    @FXML private Label stockHintLabel;
    @FXML private ImageView imagePreview;
    @FXML private Label imagePlaceholderLabel;
    @FXML private Label messageLabel;

    private final AdminCatalogService catalogService;
    private final ImageStorageService imageStorageService;
    private final ObservableList<Equipment> equipmentItems = FXCollections.observableArrayList();

    private Equipment editing;
    private File pendingImage;
    private boolean removeExistingImage;
    private ImageFilePicker imageFilePicker =
            ImageFilePicker.fileChooser("Select Equipment Image");

    public AdminEquipmentController() {
        ClassroomDAO classroomDAO = new ClassroomDAOImpl();
        EquipmentDAO equipmentDAO = new EquipmentDAOImpl();
        AdminDAO adminDAO = new AdminDAOImpl();
        this.imageStorageService = new ImageStorageServiceImpl();
        this.catalogService = new AdminCatalogServiceImpl(
                classroomDAO, equipmentDAO, adminDAO, imageStorageService);
    }

    @FXML
    public void initialize() {
        statusCombo.setItems(FXCollections.observableArrayList("Active", "Inactive"));
        configureColumns();
        FixedTableColumns.lock(equipmentTable);
        equipmentTable.setItems(equipmentItems);
        equipmentTable.setPlaceholder(new Label("No equipment yet. Add the first item."));
        loadCategories();
        refreshData();
        resetForm();
    }

    private void loadCategories() {
        try {
            categoryCombo.setItems(FXCollections.observableArrayList(
                    catalogService.getEquipmentCategories()));
        } catch (Exception exception) {
            messageLabel.setText("Unable to load equipment categories.");
        }
    }

    // =========================================================
    // TABLE
    // =========================================================

    private void configureColumns() {
        imageColumn.setCellValueFactory(data -> new SimpleObjectProperty<>(data.getValue()));
        imageColumn.setCellFactory(column -> new TableCell<>() {
            private final ImageView view = new ImageView();
            {
                view.setFitWidth(44);
                view.setFitHeight(44);
                view.setPreserveRatio(true);
                view.setSmooth(true);
            }

            @Override
            protected void updateItem(Equipment equipment, boolean empty) {
                super.updateItem(equipment, empty);
                if (empty || equipment == null) {
                    setGraphic(null);
                    return;
                }
                Image image = catalogService.loadImage(equipment.getImagePath());
                view.setImage(image != null ? image : catalogService.getPlaceholder());
                setGraphic(view);
            }
        });

        nameColumn.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getEquipmentName()));
        nameColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String name, boolean empty) {
                super.updateItem(name, empty);
                if (empty || name == null) {
                    setGraphic(null);
                    return;
                }
                Equipment equipment = getTableView().getItems().get(getIndex());
                Label title = new Label(name);
                title.getStyleClass().add("cell-title");
                Label subtitle = new Label(equipment.getEquipmentCode()
                        + (equipment.getDescription() == null || equipment.getDescription().isBlank()
                        ? "" : " · " + DisplayFormat.truncate(equipment.getDescription(), 42)));
                subtitle.getStyleClass().add("cell-subtitle");
                setGraphic(new VBox(2, title, subtitle));
                setText(null);
            }
        });

        totalColumn.setCellValueFactory(data ->
                new SimpleObjectProperty<>(data.getValue().getTotalQuantity()));
        availableColumn.setCellValueFactory(data ->
                new SimpleObjectProperty<>(catalogService.getAvailableQuantity(
                        data.getValue().getEquipmentId())));

        statusColumn.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getEquipmentStatus()));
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

        actionsColumn.setCellValueFactory(data -> new SimpleObjectProperty<>(data.getValue()));
        actionsColumn.setCellFactory(column -> new TableCell<>() {
            private final Button view = new Button("View");
            private final Button edit = new Button("Edit");
            private final Button delete = new Button("Delete");
            private final HBox box = new HBox(6, view, edit, delete);
            {
                view.getStyleClass().add("mini-button");
                edit.getStyleClass().add("mini-button");
                delete.getStyleClass().add("mini-button-danger");
                view.setOnAction(event -> showDetails(getItem()));
                edit.setOnAction(event -> selectForEdit(getItem()));
                delete.setOnAction(event -> confirmDelete(getItem()));
            }

            @Override
            protected void updateItem(Equipment equipment, boolean empty) {
                super.updateItem(equipment, empty);
                setGraphic(empty || equipment == null ? null : box);
            }
        });

        equipmentTable.getSelectionModel().selectedItemProperty().addListener(
                (observable, previous, selected) -> {
                    if (selected != null) {
                        selectForEdit(selected);
                    }
                });
    }

    @Override
    public void refreshData() {
        equipmentItems.setAll(catalogService.getEquipment());
    }

    // =========================================================
    // FORM
    // =========================================================

    private void selectForEdit(Equipment equipment) {
        if (equipment == null) {
            return;
        }
        editing = equipment;
        pendingImage = null;
        removeExistingImage = false;

        formTitleLabel.setText("Edit Equipment");
        nameField.setText(equipment.getEquipmentName());
        codeField.setText(equipment.getEquipmentCode());
        descriptionArea.setText(equipment.getDescription());
        quantityField.setText(String.valueOf(equipment.getTotalQuantity()));
        statusCombo.setValue(equipment.getEquipmentStatus() == null ? "Active" : equipment.getEquipmentStatus());
        for (LookupItem item : categoryCombo.getItems()) {
            if (item.getId() == equipment.getCategoryId()) {
                categoryCombo.setValue(item);
                break;
            }
        }

        int committed = catalogService.getCommittedQuantity(equipment.getEquipmentId());
        int available = catalogService.getAvailableQuantity(equipment.getEquipmentId());
        stockHintLabel.setText("Committed to active reservations: " + committed
                + " · Available now: " + available);
        messageLabel.setText("");
        showImage(equipment.getImagePath());
    }

    private void showImage(String path) {
        Image image = catalogService.loadImage(path);
        imagePreview.setImage(image);
        imagePlaceholderLabel.setVisible(image == null);
    }

    @FXML
    private void handleNew() {
        resetForm();
    }

    private void resetForm() {
        editing = null;
        pendingImage = null;
        removeExistingImage = false;
        formTitleLabel.setText("Add Equipment");
        nameField.clear();
        codeField.clear();
        descriptionArea.clear();
        quantityField.clear();
        statusCombo.setValue("Active");
        if (!categoryCombo.getItems().isEmpty()) {
            categoryCombo.setValue(categoryCombo.getItems().get(0));
        }
        stockHintLabel.setText("");
        messageLabel.setText("");
        imagePreview.setImage(null);
        imagePlaceholderLabel.setVisible(true);
        equipmentTable.getSelectionModel().clearSelection();
    }

    @FXML
    private void handleSave() {
        messageLabel.setText("");

        int quantity;
        try {
            quantity = Integer.parseInt(quantityField.getText().trim());
        } catch (NumberFormatException exception) {
            messageLabel.setText("Total quantity must be a whole number.");
            return;
        }
        if (quantity < 0) {
            messageLabel.setText("Total quantity cannot be negative.");
            return;
        }

        LookupItem category = categoryCombo.getValue();
        if (category == null) {
            messageLabel.setText("Please select an equipment category.");
            return;
        }

        Equipment equipment = new Equipment();
        if (editing != null) {
            equipment.setEquipmentId(editing.getEquipmentId());
            equipment.setImagePath(editing.getImagePath());
        }
        equipment.setEquipmentName(nameField.getText());
        equipment.setEquipmentCode(codeField.getText());
        equipment.setDescription(descriptionArea.getText());
        equipment.setTotalQuantity(quantity);
        equipment.setCategoryId(category.getId());
        equipment.setEquipmentStatus(statusCombo.getValue() == null ? "Active" : statusCombo.getValue());

        OperationResult result = catalogService.saveEquipment(
                equipment, pendingImage, removeExistingImage);

        if (result.isSuccess()) {
            refreshData();
            resetForm();
            showInfo(result.getMessage());
        } else {
            messageLabel.setText(result.getMessage());
        }
    }

    @FXML
    private void handleCancel() {
        resetForm();
    }

    /** Lets tests supply an image without opening the native file chooser. */
    public void setImageFilePicker(ImageFilePicker imageFilePicker) {
        this.imageFilePicker = imageFilePicker;
    }

    @FXML
    private void handleUploadImage() {
        File selected = imageFilePicker.pick(
                nameField.getScene() == null ? null : nameField.getScene().getWindow());
        if (selected == null) {
            return;
        }
                try {
            imageStorageService.validateImage(selected);
        } catch (ImageStorageService.ImageStorageException exception) {
            pendingImage = null;
            imagePreview.setImage(null);
            imagePlaceholderLabel.setVisible(true);
            messageLabel.setText(exception.getMessage());
            return;
        }

        pendingImage = selected;
        removeExistingImage = false;

        Image preview = new Image(selected.toURI().toString(), false);
        if (preview.isError()) {
            pendingImage = null;
            imagePreview.setImage(null);
            imagePlaceholderLabel.setVisible(true);
            messageLabel.setText(
                    "The selected image could not be previewed. Please choose a PNG, JPG, or JPEG image.");
            return;
        }
        imagePreview.setImage(preview);
        imagePlaceholderLabel.setVisible(false);
        messageLabel.setText("New image selected. Save to store it.");
    }

    @FXML
    private void handleRemoveImage() {
        pendingImage = null;
        removeExistingImage = true;
        imagePreview.setImage(null);
        imagePlaceholderLabel.setVisible(true);
        messageLabel.setText("The image will be removed when you save.");
    }

    private void confirmDelete(Equipment equipment) {
        if (equipment == null) {
            messageLabel.setText("Please select an equipment item to delete.");
            return;
        }

        if (!showDeleteDialog("Equipment", equipment.getEquipmentName())) {
            return;
        }

        OperationResult result = catalogService.deleteEquipment(equipment.getEquipmentId());

        if (result.isSuccess()) {
            refreshData();
            resetForm();
            showInfo(result.getMessage());
        } else {
            messageLabel.setText(result.getMessage());
        }
    }

    /** Modern delete confirmation card; falls back to the status label. */
    private boolean showDeleteDialog(String recordType, String recordName) {

        try {
            DeleteConfirmDialogController dialog = ModalOverlay.show(
                    "/com.dssc/view/auth/dialog/delete-confirm.fxml",
                    messageLabel,
                    controller -> controller.setTarget(recordType, recordName)
            );

            return dialog.isConfirmed();

        } catch (Exception e) {
            e.printStackTrace();
            messageLabel.setText(
                    "The delete confirmation could not be opened. Please try again.");
            return false;
        }
    }

    /** Read-only details dialog: one image plus stock information. */
    /** Modern details card; falls back to the status label. */
    private void showDetails(Equipment equipment) {

        if (equipment == null) {
            return;
        }

        Image image = catalogService.loadImage(equipment.getImagePath());
        if (image == null) {
            image = catalogService.getPlaceholder();
        }
        Image recordImage = image;

        int total = equipment.getTotalQuantity();
        int committed = catalogService.getCommittedQuantity(equipment.getEquipmentId());
        int available = catalogService.getAvailableQuantity(equipment.getEquipmentId());

        try {
            ModalOverlay.<RecordDetailsDialogController>show(
                    "/com.dssc/view/auth/dialog/record-details.fxml",
                    equipmentTable,
                    controller -> controller.setDetails(
                            "Equipment Details",
                            equipment.getEquipmentName()
                                    + " (" + equipment.getEquipmentCode() + ")",
                            recordImage,
                            List.of(
                                    new RecordDetailsDialogController.Stat(
                                            "Total Quantity", String.valueOf(total), "navy"),
                                    new RecordDetailsDialogController.Stat(
                                            "Committed", String.valueOf(committed), "amber"),
                                    new RecordDetailsDialogController.Stat(
                                            "Available Now", String.valueOf(available), "green")
                            ),
                            List.of(new RecordDetailsDialogController.Field(
                                    "Category", equipment.getCategoryName())),
                            equipment.getEquipmentStatus(),
                            equipment.getDescription()
                    )
            );
        } catch (Exception e) {
            e.printStackTrace();
            messageLabel.setText("Unable to open the equipment details.");
        }
    }

    /** Modern success card; falls back to the status label. */
    private void showInfo(String message) {

        try {
            ModalOverlay.<EquipmentSuccessDialogController>show(
                    "/com.dssc/view/auth/dialog/equipment-success.fxml",
                    messageLabel,
                    controller -> controller.setResult(successTitle(message), message)
            );
        } catch (Exception e) {
            e.printStackTrace();
            messageLabel.setText(message);
        }
    }

    /** "Equipment updated successfully." -> "Equipment Updated". */
    private String successTitle(String message) {

        String text = message == null ? "" : message.toLowerCase();

        if (text.contains("deleted")) {
            return "Equipment Deleted";
        }
        if (text.contains("updated")) {
            return "Equipment Updated";
        }
        if (text.contains("added")) {
            return "Equipment Added";
        }
        return "Equipment Saved";
    }
}

package com.dssc.controller.auth.admin;

import com.dssc.dao.AdminDAO;
import com.dssc.dao.ClassroomDAO;
import com.dssc.dao.EquipmentDAO;
import com.dssc.dao.impl.AdminDAOImpl;
import com.dssc.dao.impl.ClassroomDAOImpl;
import com.dssc.dao.impl.EquipmentDAOImpl;
import com.dssc.model.Classroom;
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
import javafx.scene.control.Button;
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
 * Admin Classroom Management.
 *
 * Create / read / update / delete the classroom table, including exactly one
 * primary image per record. Images are stored on disk by ImageStorageService
 * and only the relative path is written to classroom.image_path.
 *
 * Flow: FXML -> this controller -> AdminCatalogService -> ClassroomDAO -> MySQL.
 */
public class AdminClassroomController extends AdminRefreshable {

    @FXML private TableView<Classroom> classroomTable;
    @FXML private TableColumn<Classroom, Classroom> imageColumn;
    @FXML private TableColumn<Classroom, String> nameColumn;
    @FXML private TableColumn<Classroom, Integer> capacityColumn;
    @FXML private TableColumn<Classroom, String> statusColumn;
    @FXML private TableColumn<Classroom, Classroom> actionsColumn;

    @FXML private Label formTitleLabel;
    @FXML private TextField nameField;
    @FXML private TextField codeField;
    @FXML private TextField capacityField;
    @FXML private TextArea descriptionArea;
    @FXML private ComboBox<LookupItem> categoryCombo;
    @FXML private ComboBox<LookupItem> buildingCombo;
    @FXML private ComboBox<String> statusCombo;
    @FXML private ImageView imagePreview;
    @FXML private Label imagePlaceholderLabel;
    @FXML private Label messageLabel;

    private final AdminCatalogService catalogService;
    private final ImageStorageService imageStorageService;
    private final ObservableList<Classroom> classrooms = FXCollections.observableArrayList();

    private Classroom editing;
    private File pendingImage;
    private boolean removeExistingImage;
    private ImageFilePicker imageFilePicker =
            ImageFilePicker.fileChooser("Select Classroom Image");

    public AdminClassroomController() {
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
        FixedTableColumns.lock(classroomTable);
        classroomTable.setItems(classrooms);
        classroomTable.setPlaceholder(new Label("No classrooms yet. Add the first classroom."));
        loadLookups();
        refreshData();
        resetForm();
    }

    private void loadLookups() {
        try {
            categoryCombo.setItems(FXCollections.observableArrayList(
                    catalogService.getClassroomCategories()));
            buildingCombo.setItems(FXCollections.observableArrayList(
                    catalogService.getBuildings()));
        } catch (Exception exception) {
            messageLabel.setText("Unable to load categories or buildings.");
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
                view.setPreserveRatio(true); // no cropping, no stretching
                view.setSmooth(true);
            }

            @Override
            protected void updateItem(Classroom classroom, boolean empty) {
                super.updateItem(classroom, empty);
                if (empty || classroom == null) {
                    setGraphic(null);
                    return;
                }
                Image image = catalogService.loadImage(classroom.getImagePath());
                view.setImage(image != null ? image : catalogService.getPlaceholder());
                setGraphic(view);
            }
        });

        nameColumn.setCellValueFactory(data -> new SimpleStringProperty(
                data.getValue().getClassroomName()));
        nameColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String name, boolean empty) {
                super.updateItem(name, empty);
                if (empty || name == null) {
                    setGraphic(null);
                    return;
                }
                Classroom classroom = getTableView().getItems().get(getIndex());
                Label title = new Label(name);
                title.getStyleClass().add("cell-title");
                Label subtitle = new Label(classroom.getClassroomCode()
                        + (classroom.getBuildingName() == null ? "" : " · " + classroom.getBuildingName()));
                subtitle.getStyleClass().add("cell-subtitle");
                setGraphic(new VBox(2, title, subtitle));
                setText(null);
            }
        });

        capacityColumn.setCellValueFactory(data ->
                new SimpleObjectProperty<>(data.getValue().getCapacity()));

        statusColumn.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getClassroomStatus()));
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
            protected void updateItem(Classroom classroom, boolean empty) {
                super.updateItem(classroom, empty);
                setGraphic(empty || classroom == null ? null : box);
            }
        });

        classroomTable.getSelectionModel().selectedItemProperty().addListener(
                (observable, previous, selected) -> {
                    if (selected != null) {
                        selectForEdit(selected);
                    }
                });
    }

    @Override
    public void refreshData() {
        classrooms.setAll(catalogService.getClassrooms());
    }

    // =========================================================
    // FORM
    // =========================================================

    private void selectForEdit(Classroom classroom) {
        if (classroom == null) {
            return;
        }
        editing = classroom;
        removeExistingImage = false;
        pendingImage = null;

        formTitleLabel.setText("Edit Classroom");
        nameField.setText(classroom.getClassroomName());
        codeField.setText(classroom.getClassroomCode());
        capacityField.setText(String.valueOf(classroom.getCapacity()));
        descriptionArea.setText(classroom.getDescription());
        statusCombo.setValue(classroom.getClassroomStatus() == null ? "Active" : classroom.getClassroomStatus());
        selectLookup(categoryCombo, classroom.getCategoryId());
        selectLookup(buildingCombo, classroom.getBuildingId());
        messageLabel.setText("");
        showImage(classroom.getImagePath());
    }

    private void selectLookup(ComboBox<LookupItem> combo, int id) {
        for (LookupItem item : combo.getItems()) {
            if (item.getId() == id) {
                combo.setValue(item);
                return;
            }
        }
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
        formTitleLabel.setText("Add Classroom");
        nameField.clear();
        codeField.clear();
        capacityField.clear();
        descriptionArea.clear();
        statusCombo.setValue("Active");
        if (!categoryCombo.getItems().isEmpty()) {
            categoryCombo.setValue(categoryCombo.getItems().get(0));
        }
        if (!buildingCombo.getItems().isEmpty()) {
            buildingCombo.setValue(buildingCombo.getItems().get(0));
        }
        messageLabel.setText("");
        imagePreview.setImage(null);
        imagePlaceholderLabel.setVisible(true);
        classroomTable.getSelectionModel().clearSelection();
    }

    @FXML
    private void handleSave() {
        messageLabel.setText("");

        int capacity;
        try {
            capacity = Integer.parseInt(capacityField.getText().trim());
        } catch (NumberFormatException exception) {
            messageLabel.setText("Capacity must be a whole number.");
            return;
        }

        LookupItem category = categoryCombo.getValue();
        LookupItem building = buildingCombo.getValue();
        if (category == null || building == null) {
            messageLabel.setText("Please select a category and a building.");
            return;
        }

        Classroom classroom = new Classroom();
        if (editing != null) {
            classroom.setClassroomId(editing.getClassroomId());
            // Keep the existing image unless a new file or a removal was chosen.
            classroom.setImagePath(editing.getImagePath());
        }
        classroom.setClassroomName(nameField.getText());
        classroom.setClassroomCode(codeField.getText());
        classroom.setCapacity(capacity);
        classroom.setDescription(descriptionArea.getText());
        classroom.setCategoryId(category.getId());
        classroom.setBuildingId(building.getId());
        classroom.setClassroomStatus(statusCombo.getValue() == null ? "Active" : statusCombo.getValue());

        OperationResult result = catalogService.saveClassroom(
                classroom, pendingImage, removeExistingImage);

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

    private void confirmDelete(Classroom classroom) {
        if (classroom == null) {
            messageLabel.setText("Please select a classroom to delete.");
            return;
        }

        if (!showDeleteDialog("Classroom", classroom.getClassroomName())) {
            return;
        }

        OperationResult result = catalogService.deleteClassroom(classroom.getClassroomId());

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

    /** Read-only details dialog: one image plus the record's fields. */
    private void showDetails(Classroom classroom) {
        if (classroom == null) {
            return;
        }
        Image image = catalogService.loadImage(classroom.getImagePath());
        if (image == null) {
            image = catalogService.getPlaceholder();
        }
        Image recordImage = image;

        try {
            ModalOverlay.<RecordDetailsDialogController>show(
                    "/com.dssc/view/auth/dialog/record-details.fxml",
                    classroomTable,
                    controller -> controller.setDetails(
                            "Classroom Details",
                            classroom.getClassroomName()
                                    + " (" + classroom.getClassroomCode() + ")",
                            recordImage,
                            List.of(),
                            List.of(
                                    new RecordDetailsDialogController.Field(
                                            "Category", classroom.getCategoryName()),
                                    new RecordDetailsDialogController.Field(
                                            "Building", classroom.getBuildingName()),
                                    new RecordDetailsDialogController.Field(
                                            "Capacity", String.valueOf(classroom.getCapacity()))
                            ),
                            classroom.getClassroomStatus(),
                            classroom.getDescription()
                    )
            );
        } catch (Exception e) {
            e.printStackTrace();
            messageLabel.setText("Unable to open the classroom details.");
        }
    }

    /** Modern success card; falls back to the status label. */
    private void showInfo(String message) {

        try {
            ModalOverlay.<ClassroomSuccessDialogController>show(
                    "/com.dssc/view/auth/dialog/classroom-success.fxml",
                    messageLabel,
                    controller -> controller.setResult(successTitle(message), message)
            );
        } catch (Exception e) {
            e.printStackTrace();
            messageLabel.setText(message);
        }
    }

    /** "Classroom updated successfully." -> "Classroom Updated". */
    private String successTitle(String message) {

        String text = message == null ? "" : message.toLowerCase();

        if (text.contains("deleted")) {
            return "Classroom Deleted";
        }
        if (text.contains("updated")) {
            return "Classroom Updated";
        }
        if (text.contains("added")) {
            return "Classroom Added";
        }
        return "Classroom Saved";
    }

}

package com.dssc.controller.auth.student;

import com.dssc.dao.impl.ClassroomDAOImpl;
import com.dssc.dao.impl.EquipmentDAOImpl;
import com.dssc.dao.impl.ReservationDAOImpl;
import com.dssc.dao.impl.ReservationItemDAOImpl;
import com.dssc.model.*;
import com.dssc.service.ClassroomService;
import com.dssc.service.EquipmentService;
import com.dssc.service.ReservationService;
import com.dssc.service.impl.ClassroomServiceImpl;
import com.dssc.service.impl.EquipmentServiceImpl;
import com.dssc.service.impl.ReservationServiceImpl;
import com.dssc.service.reservation.ReservationModeFactory;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.io.File;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;


import com.dssc.controller.auth.student.reservation.ReservationSubmissionManager;
import com.dssc.controller.auth.student.reservation.ReservationAvailabilityManager;
import com.dssc.controller.auth.student.reservation.EquipmentCartManager;
import com.dssc.validation.reservation.ReservationValidator;
import com.dssc.model.reservation.ReservationFormState;
import com.dssc.controller.auth.student.reservation.ReservationSummaryManager;

public class MakeReservationContentController {

    // =========================================================
    // OOP SERVICES
    // =========================================================

    private final EquipmentService equipmentService =
            new EquipmentServiceImpl(new EquipmentDAOImpl());

    private final ClassroomService classroomService =
            new ClassroomServiceImpl(new ClassroomDAOImpl());

    private final ReservationService reservationService =
            new ReservationServiceImpl(
                    new ReservationDAOImpl(),
                    new ReservationItemDAOImpl()
            );
    private final ReservationValidator reservationValidator =
            new ReservationValidator();

    private ReservationSummaryManager reservationSummaryManager;

    private EquipmentCartManager equipmentCartManager;

    private ReservationAvailabilityManager reservationAvailabilityManager;

    private ReservationSubmissionManager reservationSubmissionManager;

    // =========================================================
    // RESERVATION FORM STATE
    // =========================================================

    private Classroom selectedClassroom;

    private int classroomImageRequestId;

    // Actual event schedule.
    private LocalDate reservationDate;
    private LocalTime startTime;
    private LocalTime endTime;

    // Independent equipment borrowing schedule.
    private LocalDate equipmentBorrowDate;
    private LocalTime equipmentBorrowTime;

    // Equipment return schedule.
    private LocalDate returnDate;
    private LocalTime returnTime;

    private StudentDashboardController dashboardController;

    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern(
                    "MMM dd, yyyy",
                    Locale.ENGLISH
            );

    private static final DateTimeFormatter TIME_FORMATTER =
            DateTimeFormatter.ofPattern(
                    "h:mm a",
                    Locale.ENGLISH
            );

    private final ObservableList<ReservationItem> cartItems =
            FXCollections.observableArrayList();

    private final Map<Integer, Equipment> equipmentCache =
            new LinkedHashMap<>();

    // =========================================================
    // FXML CONTROLS
    // =========================================================

    @FXML private StackPane classroomImagePreview;
    @FXML private Label noClassroomImageLabel;

    @FXML private VBox equipmentRowsContainer;

    // Event schedule (classroom date / start / end).
    // Hidden for Equipment Only reservations.
    @FXML private HBox eventScheduleBox;

    @FXML private Label borrowHintLabel;
    @FXML private Label returnHintLabel;

    @FXML private VBox equipmentBorrowScheduleBox;
    @FXML private DatePicker equipmentBorrowDatePicker;
    @FXML private ComboBox<LocalTime> equipmentBorrowTimeComboBox;

    @FXML private VBox returnScheduleBox;
    @FXML private DatePicker returnDatePicker;
    @FXML private ComboBox<LocalTime> returnTimeComboBox;

    @FXML private Label selectedClassroomNameLabel;
    @FXML private Label selectedClassroomDetailsLabel;

    @FXML private DatePicker reservationDatePicker;
    @FXML private ComboBox<LocalTime> startTimeComboBox;
    @FXML private ComboBox<LocalTime> endTimeComboBox;

    @FXML private TextField purposeTextField;
    @FXML private Label purposeCountLabel;

    @FXML private Label summaryClassroomLabel;
    @FXML private VBox summaryEquipmentContainer;
    @FXML private Label summaryDateLabel;
    @FXML private Label summaryTimeLabel;
    @FXML private Label summaryReturnDateLabel;
    @FXML private Label summaryPurposeLabel;

    @FXML private VBox availabilityBox;
    @FXML private Label availabilityTitleLabel;
    @FXML private Label availabilityMessageLabel;

    @FXML private Label submitStatusLabel;
    @FXML private Button submitReservationButton;

    // =========================================================
    // INITIALIZATION
    // =========================================================

    @FXML
    public void initialize() {

        reservationSubmissionManager =
                new ReservationSubmissionManager(
                        reservationService,
                        submitReservationButton,
                        message -> setStatus(message, true)
                );

        reservationAvailabilityManager =
                new ReservationAvailabilityManager(
                        reservationService,
                        availabilityBox,
                        availabilityTitleLabel,
                        availabilityMessageLabel,
                        submitReservationButton,
                        TIME_FORMATTER
                );

        reservationSummaryManager = new ReservationSummaryManager(
                summaryClassroomLabel,
                summaryEquipmentContainer,
                summaryDateLabel,
                summaryTimeLabel,
                summaryReturnDateLabel,
                summaryPurposeLabel,
                DATE_FORMATTER,
                TIME_FORMATTER
        );

        equipmentCartManager = new EquipmentCartManager(
                cartItems,
                equipmentCache,
                equipmentService,
                equipmentRowsContainer,

                () -> equipmentBorrowDate,
                () -> equipmentBorrowTime,
                () -> returnDate,
                () -> returnTime,
                () -> reservationDate,
                () -> endTime,

                this::updateSummary,
                this::resetAvailabilityCheck,
                this::updateReturnScheduleVisibility,

                message -> setStatus(message, false),
                message -> setStatus(message, true)
        );

        loadClassrooms();
        loadEquipment();

        loadTimeSlots();

        setupDateTimeListeners();
        setupEquipmentBorrowScheduleListeners();
        setupReturnScheduleListeners();
        setupPurposeInput();

        updateEquipmentBorrowDateRules();
        updateReturnDateRules();

        updateReturnScheduleVisibility();
        updateSummary();

        if (reservationDatePicker != null) {
            reservationDatePicker.setEditable(false);
        }

        if (equipmentBorrowDatePicker != null) {
            equipmentBorrowDatePicker.setEditable(false);
        }

        if (returnDatePicker != null) {
            returnDatePicker.setEditable(false);
        }

        if (submitReservationButton != null) {
            submitReservationButton.setDisable(true);
        }
    }

    private void loadClassrooms() {
        try {
            classroomService.getAllClassrooms();
        } catch (Exception e) {
            System.err.println(
                    "Error loading classrooms: " + e.getMessage()
            );
        }
    }

    private void loadEquipment() {
        try {
            List<Equipment> equipmentList =
                    equipmentService.getAllEquipment();

            equipmentCache.clear();

            for (Equipment equipment : equipmentList) {
                equipmentCache.put(
                        equipment.getEquipmentId(),
                        equipment
                );
            }

            rebuildEquipmentRows();

        } catch (Exception e) {
            System.err.println(
                    "Error loading equipment: " + e.getMessage()
            );
        }
    }

    public void setDashboardController(
            StudentDashboardController dashboardController
    ) {
        this.dashboardController = dashboardController;
    }

    // =========================================================
    // CLASSROOM SELECTION
    // =========================================================

    @FXML
    private void handleChangeClassroom() {

        // One reservation holds either a classroom or equipment, never both.
        if (!cartItems.isEmpty()) {
            setStatus(ReservationModeFactory.MIXED_SELECTION_MESSAGE, true);
            return;
        }

        if (dashboardController == null) {
            setStatus("Unable to open Classroom List.", true);
            return;
        }

        dashboardController.saveReservationDraft(
                captureReservationState()
        );

        dashboardController.showClassroomList();
    }

    public void setSelectedClassroom(Classroom classroom) {

        if (classroom == null) {
            return;
        }

        // The equipment cart has to be emptied before a classroom is added.
        if (!cartItems.isEmpty()) {
            setStatus(ReservationModeFactory.MIXED_SELECTION_MESSAGE, true);
            return;
        }

        applySelectedClassroom(classroom);
    }

    private void applySelectedClassroom(Classroom classroom) {

        if (classroom == null) {
            return;
        }

        selectedClassroom = classroom;

        updateClassroomImagePreview(classroom.getImagePath());

        if (selectedClassroomNameLabel != null) {
            selectedClassroomNameLabel.setText(
                    classroom.getClassroomName()
            );
        }

        if (selectedClassroomDetailsLabel != null) {
            selectedClassroomDetailsLabel.setText(
                    classroom.getClassroomCode()
                            + " · Capacity: "
                            + classroom.getCapacity()
            );
        }

        updateEventScheduleVisibility();
        updateSummary();
        resetAvailabilityCheck();
    }

    @FXML
    private void handleRemoveClassroom() {

        selectedClassroom = null;

        updateClassroomImagePreview(null);

        if (selectedClassroomNameLabel != null) {
            selectedClassroomNameLabel.setText(
                    "No classroom selected"
            );
        }

        if (selectedClassroomDetailsLabel != null) {
            selectedClassroomDetailsLabel.setText(
                    "Equipment-only reservation"
            );
        }

        updateEventScheduleVisibility();
        updateSummary();
        resetAvailabilityCheck();
    }

    // =========================================================
    // CLASSROOM IMAGE
    // =========================================================

    private void updateClassroomImagePreview(String imagePath) {

        int currentRequestId = ++classroomImageRequestId;

        if (classroomImagePreview == null
                || noClassroomImageLabel == null) {
            return;
        }

        classroomImagePreview.getChildren().removeIf(
                node -> node instanceof ImageView
        );

        noClassroomImageLabel.setVisible(true);
        noClassroomImageLabel.setManaged(true);

        if (imagePath == null || imagePath.isBlank()) {
            return;
        }

        try {
            String path = imagePath.trim();
            Image image;

            if (path.startsWith("file:/")) {
                image = new Image(path, true);
            } else {
                File imageFile = new File(path);

                if (!imageFile.exists() || !imageFile.isFile()) {
                    return;
                }

                image = new Image(
                        imageFile.toURI().toString(),
                        true
                );
            }

            ImageView imageView = new ImageView(image);

            imageView.setFitWidth(100);
            imageView.setFitHeight(50);
            imageView.setPreserveRatio(true);
            imageView.setSmooth(true);

            classroomImagePreview.getChildren().add(imageView);

            image.progressProperty().addListener(
                    (observable, oldValue, newValue) -> {

                        if (currentRequestId != classroomImageRequestId) {
                            return;
                        }

                        if (newValue.doubleValue() >= 1.0
                                && !image.isError()) {

                            noClassroomImageLabel.setVisible(false);
                            noClassroomImageLabel.setManaged(false);
                        }
                    }
            );

            image.errorProperty().addListener(
                    (observable, oldValue, newValue) -> {

                        if (currentRequestId != classroomImageRequestId) {
                            return;
                        }

                        if (newValue) {
                            classroomImagePreview.getChildren()
                                    .remove(imageView);

                            noClassroomImageLabel.setVisible(true);
                            noClassroomImageLabel.setManaged(true);

                            System.err.println(
                                    "Error loading classroom image: "
                                            + image.getException()
                            );
                        }
                    }
            );

            if (currentRequestId == classroomImageRequestId
                    && image.getProgress() >= 1.0
                    && !image.isError()) {

                noClassroomImageLabel.setVisible(false);
                noClassroomImageLabel.setManaged(false);
            }

        } catch (Exception e) {

            if (currentRequestId == classroomImageRequestId) {
                noClassroomImageLabel.setVisible(true);
                noClassroomImageLabel.setManaged(true);
            }

            System.err.println(
                    "Error loading classroom image: " + e.getMessage()
            );
        }
    }

    // =========================================================
    // FORM STATE SAVE / RESTORE
    // =========================================================

    public ReservationFormState captureReservationState() {

        return new ReservationFormState(
                selectedClassroom,
                reservationDate,
                startTime,
                endTime,
                equipmentBorrowDate,
                equipmentBorrowTime,
                returnDate,
                returnTime,
                purposeTextField != null
                        ? purposeTextField.getText()
                        : "",
                new ArrayList<>(cartItems)
        );
    }

    public void restoreReservationState(ReservationFormState state) {

        if (state == null) {
            return;
        }

        if (state.getClassroom() != null) {
            applySelectedClassroom(state.getClassroom());
        } else {
            selectedClassroom = null;
            updateClassroomImagePreview(null);

            if (selectedClassroomNameLabel != null) {
                selectedClassroomNameLabel.setText(
                        "No classroom selected"
                );
            }

            if (selectedClassroomDetailsLabel != null) {
                selectedClassroomDetailsLabel.setText(
                        "Equipment-only reservation"
                );
            }
        }

        cartItems.clear();
        cartItems.addAll(state.getItems());

        reservationDate = state.getDate();
        startTime = state.getStart();
        endTime = state.getEnd();

        equipmentBorrowDate = state.getEquipmentBorrowDate();
        equipmentBorrowTime = state.getEquipmentBorrowTime();

        returnDate = state.getReturnDate();
        returnTime = state.getReturnTime();

        if (reservationDatePicker != null) {
            reservationDatePicker.setValue(reservationDate);
        }

        if (startTimeComboBox != null) {
            startTimeComboBox.setValue(startTime);
        }

        if (endTimeComboBox != null) {
            endTimeComboBox.setValue(endTime);
        }

        if (equipmentBorrowDatePicker != null) {
            equipmentBorrowDatePicker.setValue(equipmentBorrowDate);
        }

        if (equipmentBorrowTimeComboBox != null) {
            equipmentBorrowTimeComboBox.setValue(equipmentBorrowTime);
        }

        if (returnDatePicker != null) {
            returnDatePicker.setValue(returnDate);
        }

        if (returnTimeComboBox != null) {
            returnTimeComboBox.setValue(returnTime);
        }

        if (purposeTextField != null) {
            purposeTextField.setText(state.getPurpose());
        }

        rebuildEquipmentRows();

        updateEquipmentBorrowDateRules();
        updateReturnDateRules();

        clearInvalidBorrowSchedule();
        clearInvalidReturnSchedule();

        updateReturnScheduleVisibility();

        updateSummary();
        resetAvailabilityCheck();
    }

    // =========================================================
    // EQUIPMENT NAVIGATION
    // =========================================================

    @FXML
    private void handleAddEquipment() {

        // A classroom is already selected: equipment cannot be added as well.
        if (selectedClassroom != null) {
            setStatus(ReservationModeFactory.MIXED_SELECTION_MESSAGE, true);
            return;
        }

        if (dashboardController == null) {
            setStatus("Unable to open Equipment List.", true);
            return;
        }

        dashboardController.saveReservationDraft(
                captureReservationState()
        );

        dashboardController.showEquipmentList();
    }

    public boolean addEquipmentFromNavigation(Equipment equipment) {
        return addEquipmentToCart(equipment);
    }

    // =========================================================
    // EQUIPMENT CART
    // =========================================================

    private boolean addEquipmentToCart(Equipment equipment) {

        if (equipmentCartManager == null) {
            return false;
        }

        // Equipment cannot be added while a classroom is selected.
        if (selectedClassroom != null) {
            setStatus(ReservationModeFactory.MIXED_SELECTION_MESSAGE, true);
            return false;
        }

        return equipmentCartManager.addEquipmentToCart(equipment);
    }

    private int getAvailableQuantityForCurrentForm(
            Equipment equipment
    ) {

        if (equipmentCartManager == null) {
            return equipment != null
                    ? equipment.getTotalQuantity()
                    : 0;
        }

        return equipmentCartManager
                .getAvailableQuantityForCurrentForm(equipment);
    }

    private void rebuildEquipmentRows() {

        if (equipmentCartManager == null) {
            return;
        }

        equipmentCartManager.rebuildEquipmentRows();
    }

    @FXML
    private void handleDecreaseQuantity(ActionEvent event) {
        // Dynamic equipment rows use their own event handlers.
    }

    @FXML
    private void handleIncreaseQuantity(ActionEvent event) {
        // Dynamic equipment rows use their own event handlers.
    }

    @FXML
    private void handleRemoveEquipment(ActionEvent event) {
        // Dynamic equipment rows use their own event handlers.
    }


    // =========================================================
    // EQUIPMENT SCHEDULE VISIBILITY
    // =========================================================

    private void updateReturnScheduleVisibility() {

        boolean hasEquipment = !cartItems.isEmpty();

        if (equipmentBorrowScheduleBox != null) {
            equipmentBorrowScheduleBox.setVisible(hasEquipment);
            equipmentBorrowScheduleBox.setManaged(hasEquipment);
        }

        if (returnScheduleBox != null) {
            returnScheduleBox.setVisible(hasEquipment);
            returnScheduleBox.setManaged(hasEquipment);
        }

        if (!hasEquipment) {

            equipmentBorrowDate = null;
            equipmentBorrowTime = null;

            returnDate = null;
            returnTime = null;

            if (equipmentBorrowDatePicker != null) {
                equipmentBorrowDatePicker.setValue(null);
            }

            if (equipmentBorrowTimeComboBox != null) {
                equipmentBorrowTimeComboBox.setValue(null);
            }

            if (returnDatePicker != null) {
                returnDatePicker.setValue(null);
            }

            if (returnTimeComboBox != null) {
                returnTimeComboBox.setValue(null);
            }
        }

        updateEventScheduleVisibility();
    }

    // =========================================================
    // EVENT SCHEDULE (CLASSROOM) VISIBILITY
    // =========================================================

    /*
     * Equipment Only: Reservation Date, Start Time and End Time are
     * not applicable. They stay visible, but they are disabled so the
     * student cannot pick a value that the system will ignore. Their
     * values are cleared too.
     *
     * Classroom Only and Classroom + Equipment: they stay enabled.
     * Nothing selected yet: they stay enabled, like the original form.
     */
    private void updateEventScheduleVisibility() {

        boolean equipmentOnly =
                selectedClassroom == null && !cartItems.isEmpty();

        // Grey out the whole row, including the three field labels.
        if (eventScheduleBox != null) {
            eventScheduleBox.setOpacity(equipmentOnly ? 0.5 : 1.0);
        }

        if (reservationDatePicker != null) {
            reservationDatePicker.setDisable(equipmentOnly);
        }

        if (startTimeComboBox != null) {
            startTimeComboBox.setDisable(equipmentOnly);
        }

        if (endTimeComboBox != null) {
            endTimeComboBox.setDisable(equipmentOnly);
        }

        if (equipmentOnly) {

            reservationDate = null;
            startTime = null;
            endTime = null;

            if (reservationDatePicker != null
                    && reservationDatePicker.getValue() != null) {
                reservationDatePicker.setValue(null);
            }

            if (startTimeComboBox != null
                    && startTimeComboBox.getValue() != null) {
                startTimeComboBox.setValue(null);
            }

            if (endTimeComboBox != null
                    && endTimeComboBox.getValue() != null) {
                endTimeComboBox.setValue(null);
            }

            updateEquipmentBorrowDateRules();
            updateReturnDateRules();
        }

        updateScheduleHints();
    }

    private void updateScheduleHints() {

        boolean withClassroom = selectedClassroom != null;

        if (borrowHintLabel != null) {
            borrowHintLabel.setText(
                    withClassroom
                            ? "Equipment must be borrowed on or before the reservation start date and time."
                            : "Choose when you will pick up the equipment."
            );
        }

        if (returnHintLabel != null) {
            returnHintLabel.setText(
                    withClassroom
                            ? "Equipment must be returned on or after the reservation end date and time."
                            : "Choose when you will return the equipment. It must be later than the borrow schedule."
            );
        }
    }

    // =========================================================
    // TIME SLOT SETUP
    // =========================================================

    private void loadTimeSlots() {

        List<LocalTime> eventStartSlots = new ArrayList<>();

        for (int hour = 0; hour < 24; hour++) {
            eventStartSlots.add(LocalTime.of(hour, 0));
        }

        List<LocalTime> eventEndSlots = new ArrayList<>();

        for (int hour = 1; hour < 24; hour++) {
            eventEndSlots.add(LocalTime.of(hour, 0));
        }

        eventEndSlots.add(LocalTime.of(23, 59));

        List<LocalTime> equipmentTimeSlots = new ArrayList<>();
        equipmentTimeSlots.add(LocalTime.MIDNIGHT);

        for (int hour = 1; hour < 24; hour++) {
            equipmentTimeSlots.add(LocalTime.of(hour, 0));
        }

        equipmentTimeSlots.add(LocalTime.of(23, 59));

        StringConverter<LocalTime> converter =
                new StringConverter<>() {

                    @Override
                    public String toString(LocalTime time) {
                        return time == null
                                ? ""
                                : time.format(TIME_FORMATTER);
                    }

                    @Override
                    public LocalTime fromString(String text) {
                        if (text == null || text.isBlank()) {
                            return null;
                        }

                        return LocalTime.parse(
                                text,
                                TIME_FORMATTER
                        );
                    }
                };

        if (startTimeComboBox != null) {
            startTimeComboBox.setItems(
                    FXCollections.observableArrayList(eventStartSlots)
            );
            startTimeComboBox.setConverter(converter);
        }

        if (endTimeComboBox != null) {
            endTimeComboBox.setItems(
                    FXCollections.observableArrayList(eventEndSlots)
            );
            endTimeComboBox.setConverter(converter);
        }

        if (equipmentBorrowTimeComboBox != null) {
            equipmentBorrowTimeComboBox.setItems(
                    FXCollections.observableArrayList(equipmentTimeSlots)
            );
            equipmentBorrowTimeComboBox.setConverter(converter);
        }

        if (returnTimeComboBox != null) {
            returnTimeComboBox.setItems(
                    FXCollections.observableArrayList(equipmentTimeSlots)
            );
            returnTimeComboBox.setConverter(converter);
        }
    }

    // =========================================================
    // RESERVATION DATE AND TIME LISTENERS
    // =========================================================

    private void setupDateTimeListeners() {

        if (reservationDatePicker != null) {

            reservationDatePicker.setConverter(
                    new StringConverter<>() {

                        @Override
                        public String toString(LocalDate date) {
                            return date == null
                                    ? ""
                                    : date.format(DATE_FORMATTER);
                        }

                        @Override
                        public LocalDate fromString(String text) {
                            if (text == null || text.isBlank()) {
                                return null;
                            }

                            return LocalDate.parse(
                                    text,
                                    DATE_FORMATTER
                            );
                        }
                    }
            );

            reservationDatePicker.setDayCellFactory(
                    picker -> new DateCell() {

                        @Override
                        public void updateItem(
                                LocalDate date,
                                boolean empty
                        ) {
                            super.updateItem(date, empty);

                            setDisable(
                                    empty
                                            || date == null
                                            || date.isBefore(LocalDate.now())
                            );
                        }
                    }
            );

            reservationDatePicker.valueProperty().addListener(
                    (observable, oldValue, newValue) -> {

                        reservationDate = newValue;

                        updateEquipmentBorrowDateRules();
                        updateReturnDateRules();

                        clearInvalidBorrowSchedule();
                        clearInvalidReturnSchedule();

                        updateSummary();
                        resetAvailabilityCheck();
                    }
            );
        }

        if (startTimeComboBox != null) {
            startTimeComboBox.valueProperty().addListener(
                    (observable, oldValue, newValue) -> {

                        startTime = newValue;

                        clearInvalidBorrowSchedule();
                        clearInvalidReturnSchedule();

                        updateSummary();
                        resetAvailabilityCheck();
                    }
            );
        }

        if (endTimeComboBox != null) {
            endTimeComboBox.valueProperty().addListener(
                    (observable, oldValue, newValue) -> {

                        endTime = newValue;

                        clearInvalidReturnSchedule();

                        updateSummary();
                        resetAvailabilityCheck();
                    }
            );
        }
    }

    // =========================================================
    // EQUIPMENT BORROW DATE AND TIME LISTENERS
    // =========================================================

    private void setupEquipmentBorrowScheduleListeners() {

        if (equipmentBorrowDatePicker != null) {

            equipmentBorrowDatePicker.setConverter(
                    new StringConverter<>() {

                        @Override
                        public String toString(LocalDate date) {
                            return date == null
                                    ? ""
                                    : date.format(DATE_FORMATTER);
                        }

                        @Override
                        public LocalDate fromString(String text) {
                            if (text == null || text.isBlank()) {
                                return null;
                            }

                            return LocalDate.parse(
                                    text,
                                    DATE_FORMATTER
                            );
                        }
                    }
            );

            updateEquipmentBorrowDateRules();

            equipmentBorrowDatePicker.valueProperty().addListener(
                    (observable, oldValue, newValue) -> {

                        equipmentBorrowDate = newValue;

                        clearInvalidBorrowSchedule();

                        updateSummary();
                        resetAvailabilityCheck();
                    }
            );
        }

        if (equipmentBorrowTimeComboBox != null) {
            equipmentBorrowTimeComboBox.valueProperty().addListener(
                    (observable, oldValue, newValue) -> {

                        equipmentBorrowTime = newValue;

                        clearInvalidBorrowSchedule();

                        updateSummary();
                        resetAvailabilityCheck();
                    }
            );
        }
    }



    private void updateEquipmentBorrowDateRules() {

        if (equipmentBorrowDatePicker == null) {
            return;
        }

        LocalDate minimumDate = LocalDate.now();
        LocalDate maximumDate = reservationDate;

        equipmentBorrowDatePicker.setDayCellFactory(
                picker -> new DateCell() {

                    @Override
                    public void updateItem(
                            LocalDate date,
                            boolean empty
                    ) {
                        super.updateItem(date, empty);

                        boolean invalid =
                                empty
                                        || date == null
                                        || date.isBefore(minimumDate)
                                        || (maximumDate != null
                                        && date.isAfter(maximumDate));

                        setDisable(invalid);
                    }
                }
        );
    }



    private void clearInvalidBorrowSchedule() {

        if (equipmentBorrowDate == null
                || reservationDate == null
                || startTime == null) {
            return;
        }

        boolean borrowDateAfterEvent =
                equipmentBorrowDate.isAfter(reservationDate);

        boolean sameDateBorrowAfterEvent =
                equipmentBorrowDate.equals(reservationDate)
                        && equipmentBorrowTime != null
                        && equipmentBorrowTime.isAfter(startTime);

        if (borrowDateAfterEvent || sameDateBorrowAfterEvent) {

            equipmentBorrowDate = null;
            equipmentBorrowTime = null;

            if (equipmentBorrowDatePicker != null) {
                equipmentBorrowDatePicker.setValue(null);
            }

            if (equipmentBorrowTimeComboBox != null) {
                equipmentBorrowTimeComboBox.setValue(null);
            }
        }
    }

    // =========================================================
    // EQUIPMENT RETURN DATE AND TIME LISTENERS
    // =========================================================

    private void setupReturnScheduleListeners() {

        if (returnDatePicker != null) {

            returnDatePicker.setConverter(
                    new StringConverter<>() {

                        @Override
                        public String toString(LocalDate date) {
                            return date == null
                                    ? ""
                                    : date.format(DATE_FORMATTER);
                        }

                        @Override
                        public LocalDate fromString(String text) {
                            if (text == null || text.isBlank()) {
                                return null;
                            }

                            return LocalDate.parse(
                                    text,
                                    DATE_FORMATTER
                            );
                        }
                    }
            );

            updateReturnDateRules();

            returnDatePicker.valueProperty().addListener(
                    (observable, oldValue, newValue) -> {

                        returnDate = newValue;

                        clearInvalidReturnSchedule();

                        updateSummary();
                        resetAvailabilityCheck();
                    }
            );
        }

        if (returnTimeComboBox != null) {
            returnTimeComboBox.valueProperty().addListener(
                    (observable, oldValue, newValue) -> {

                        returnTime = newValue;

                        clearInvalidReturnSchedule();

                        updateSummary();
                        resetAvailabilityCheck();
                    }
            );
        }
    }

    private void updateReturnDateRules() {

        if (returnDatePicker == null) {
            return;
        }

        LocalDate minimumDate = reservationDate != null
                ? reservationDate
                : LocalDate.now();

        returnDatePicker.setDayCellFactory(
                picker -> new DateCell() {

                    @Override
                    public void updateItem(
                            LocalDate date,
                            boolean empty
                    ) {
                        super.updateItem(date, empty);

                        setDisable(
                                empty
                                        || date == null
                                        || date.isBefore(minimumDate)
                        );
                    }
                }
        );
    }

    private void clearInvalidReturnSchedule() {

        if (returnDate == null
                || reservationDate == null
                || endTime == null) {
            return;
        }

        boolean dateBeforeEvent =
                returnDate.isBefore(reservationDate);

        boolean sameDateButBeforeEventEnd =
                returnDate.equals(reservationDate)
                        && returnTime != null
                        && returnTime.isBefore(endTime);

        boolean beforeEquipmentBorrow =
                equipmentBorrowDate != null
                        && equipmentBorrowTime != null
                        && returnTime != null
                        && LocalDateTime.of(returnDate, returnTime)
                        .isBefore(
                                LocalDateTime.of(
                                        equipmentBorrowDate,
                                        equipmentBorrowTime
                                )
                        );

        if (dateBeforeEvent
                || sameDateButBeforeEventEnd
                || beforeEquipmentBorrow) {

            returnDate = null;
            returnTime = null;

            if (returnDatePicker != null) {
                returnDatePicker.setValue(null);
            }

            if (returnTimeComboBox != null) {
                returnTimeComboBox.setValue(null);
            }
        }
    }

    // =========================================================
    // PURPOSE INPUT
    // =========================================================

    private void setupPurposeInput() {

        if (purposeTextField == null) {
            return;
        }

        TextFormatter<String> formatter =
                new TextFormatter<>(change ->
                        change.getControlNewText().length() <= 120
                                ? change
                                : null
                );

        purposeTextField.setTextFormatter(formatter);

        purposeTextField.textProperty().addListener(
                (observable, oldValue, newValue) -> {

                    updatePurposeCounter();
                    updateSummary();
                    resetAvailabilityCheck();
                }
        );

        updatePurposeCounter();
    }

    private void updatePurposeCounter() {

        if (purposeCountLabel == null) {
            return;
        }

        String purpose = purposeTextField == null
                || purposeTextField.getText() == null
                ? ""
                : purposeTextField.getText();

        purposeCountLabel.setText(
                purpose.length() + " / 120"
        );
    }

    // =========================================================
    // RESERVATION SUMMARY
    // =========================================================

    private void updateSummary() {

        if (reservationSummaryManager == null) {
            return;
        }

        reservationSummaryManager.updateSummary(
                selectedClassroom,
                new ArrayList<>(cartItems),
                reservationDate,
                startTime,
                endTime,
                returnDate,
                purposeTextField != null
                        ? purposeTextField.getText()
                        : ""
        );
    }

    // =========================================================
    // AVAILABILITY CHECK
    // =========================================================

    @FXML
    private void handleCheckAvailability() {

        if (reservationAvailabilityManager == null) {
            return;
        }

        reservationAvailabilityManager.checkAvailability(
                validateForm(),
                selectedClassroom,
                new ArrayList<>(cartItems),
                reservationDate,
                startTime,
                endTime,
                equipmentBorrowDate,
                equipmentBorrowTime,
                returnDate,
                returnTime
        );
    }

    // =========================================================
    // SUBMIT RESERVATION
    // =========================================================


    @FXML
    private void handleSubmitReservation() {

        if (reservationSubmissionManager == null) {
            setStatus(
                    "Reservation submission is unavailable. Please try again.",
                    true
            );
            return;
        }

        reservationSubmissionManager.submitReservation(
                validateForm(),
                dashboardController,
                selectedClassroom,
                new ArrayList<>(cartItems),
                reservationDate,
                startTime,
                endTime,
                equipmentBorrowDate,
                equipmentBorrowTime,
                returnDate,
                returnTime,
                purposeTextField != null
                        ? purposeTextField.getText()
                        : "",
                this::resetForm,
                this::resetAvailabilityCheck
        );
    }


    // =========================================================
    // FORM VALIDATION
    // =========================================================

    private String validateForm() {

        return reservationValidator.validate(
                selectedClassroom,
                new ArrayList<>(cartItems),
                reservationDate,
                startTime,
                endTime,
                equipmentBorrowDate,
                equipmentBorrowTime,
                returnDate,
                returnTime,
                purposeTextField != null
                        ? purposeTextField.getText()
                        : ""
        );
    }

    // =========================================================
    // RESET FORM
    // =========================================================

    private void resetForm() {

        selectedClassroom = null;

        if (selectedClassroomNameLabel != null) {
            selectedClassroomNameLabel.setText(
                    "No classroom selected"
            );
        }

        if (selectedClassroomDetailsLabel != null) {
            selectedClassroomDetailsLabel.setText(
                    "Equipment-only reservation"
            );
        }

        updateClassroomImagePreview(null);

        cartItems.clear();

        reservationDate = null;
        startTime = null;
        endTime = null;

        equipmentBorrowDate = null;
        equipmentBorrowTime = null;

        returnDate = null;
        returnTime = null;

        if (reservationDatePicker != null) {
            reservationDatePicker.setValue(null);
        }

        if (startTimeComboBox != null) {
            startTimeComboBox.setValue(null);
        }

        if (endTimeComboBox != null) {
            endTimeComboBox.setValue(null);
        }

        if (equipmentBorrowDatePicker != null) {
            equipmentBorrowDatePicker.setValue(null);
        }

        if (equipmentBorrowTimeComboBox != null) {
            equipmentBorrowTimeComboBox.setValue(null);
        }

        if (returnDatePicker != null) {
            returnDatePicker.setValue(null);
        }

        if (returnTimeComboBox != null) {
            returnTimeComboBox.setValue(null);
        }

        if (purposeTextField != null) {
            purposeTextField.clear();
        }

        if (submitReservationButton != null) {
            submitReservationButton.setDisable(true);
        }

        rebuildEquipmentRows();

        updateEquipmentBorrowDateRules();
        updateReturnDateRules();

        updateEventScheduleVisibility();

        updateSummary();
        updatePurposeCounter();

        if (reservationAvailabilityManager != null) {
            reservationAvailabilityManager.showUnchecked();
        }
    }

    // =========================================================
    // AVAILABILITY RESET
    // =========================================================

    private void resetAvailabilityCheck() {

        if (reservationAvailabilityManager == null) {
            return;
        }

        reservationAvailabilityManager.resetAvailabilityCheck();
    }

    // =========================================================
    // STATUS AND AVAILABILITY DISPLAY
    // =========================================================

    private void setStatus(
            String message,
            boolean isError
    ) {
        if (availabilityTitleLabel != null) {
            availabilityTitleLabel.setText(
                    isError
                            ? "✗ " + message
                            : message
            );
        }

        if (availabilityMessageLabel != null) {
            availabilityMessageLabel.setText("");
        }

        System.out.println(
                (isError ? "[ERROR] " : "[OK] ") + message
        );
    }

}

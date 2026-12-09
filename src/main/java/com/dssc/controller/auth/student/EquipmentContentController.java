
package com.dssc.controller.auth.student;

import com.dssc.dao.impl.EquipmentDAOImpl;
import com.dssc.model.Equipment;
import com.dssc.service.EquipmentService;
import com.dssc.service.impl.EquipmentServiceImpl;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;
import javafx.scene.control.TextField;
import javafx.scene.control.ComboBox;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public class EquipmentContentController {

    // OOP Abstraction: Service layer ang tawag natin
    private final EquipmentService equipmentService =
            new EquipmentServiceImpl(new EquipmentDAOImpl());

    // Original equipment data from database
    private List<Equipment> equipmentList = new ArrayList<>();

    // For View Details
    private StudentDashboardController dashboardController;

    @FXML
    private TextField equipmentSearchField;

    @FXML
    private ComboBox<String> equipmentCategoryComboBox;

    @FXML
    private ComboBox<String> equipmentAvailabilityComboBox;

    @FXML
    private ComboBox<String> equipmentSortComboBox;

    @FXML
    private FlowPane equipmentCardsPane;


    // Set Dashboard Controller and refresh cards
    public void setDashboardController(
            StudentDashboardController dashboardController) {

        this.dashboardController = dashboardController;

        // Re-render cards after the Dashboard Controller is connected
        applyFilters();
    }

    // =========================================================
    // INITIALIZATION
    // =========================================================

    @FXML
    public void initialize() {

        initializeFilters();

        loadEquipmentData();

        initializeSearchListener();

        initializeCategoryOptions();

        applyFilters();
    }


    // =========================================================
    // INITIALIZE FILTER OPTIONS
    // =========================================================

    private void initializeFilters() {

        // Category
        equipmentCategoryComboBox.getItems().setAll("All Categories");
        equipmentCategoryComboBox.setValue("All Categories");

        // Availability
        equipmentAvailabilityComboBox.getItems().setAll(
                "All Status",
                "Available",
                "Unavailable"
        );

        equipmentAvailabilityComboBox.setValue("All Status");

        // Sorting
        equipmentSortComboBox.getItems().setAll(
                "Name (A-Z)",
                "Name (Z-A)",
                "Quantity (Low-High)",
                "Quantity (High-Low)"
        );

        equipmentSortComboBox.setValue("Name (A-Z)");
    }


    // =========================================================
    // LOAD EQUIPMENT FROM DATABASE
    // =========================================================

    private void loadEquipmentData() {

        // OOP Abstraction:
        // Database logic is handled by Service and DAO layers
        equipmentList = equipmentService.getAllEquipment();

        if (equipmentList == null) {
            equipmentList = new ArrayList<>();
        }
    }


    // =========================================================
    // DYNAMIC CATEGORY OPTIONS
    // =========================================================

    private void initializeCategoryOptions() {

        List<String> categories = equipmentList.stream()
                .map(Equipment::getCategoryName)
                .filter(category -> category != null && !category.isBlank())
                .distinct()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .collect(Collectors.toList());

        equipmentCategoryComboBox.getItems().setAll("All Categories");

        equipmentCategoryComboBox.getItems().addAll(categories);

        equipmentCategoryComboBox.setValue("All Categories");
    }


    // =========================================================
    // SEARCH LISTENER
    // =========================================================

    private void initializeSearchListener() {

        // Real-time search habang nagta-type
        equipmentSearchField.textProperty().addListener(
                (observable, oldValue, newValue) -> applyFilters()
        );
    }


    // =========================================================
    // SEARCH HANDLER
    // =========================================================

    @FXML
    private void handleEquipmentSearch() {

        applyFilters();
    }


    // =========================================================
    // FILTER HANDLER
    // =========================================================

    @FXML
    private void handleEquipmentFilterChanged() {

        applyFilters();
    }


    // =========================================================
    // APPLY SEARCH + CATEGORY + AVAILABILITY + SORTING
    // =========================================================

    private void applyFilters() {

        if (equipmentList == null) {
            return;
        }

        // Search keyword - FINAL para safe gamitin sa lambda
        final String searchText = equipmentSearchField.getText() == null
                ? ""
                : equipmentSearchField.getText()
                .trim()
                .toLowerCase(Locale.ROOT);

        // Selected category
        final String selectedCategory =
                equipmentCategoryComboBox.getValue();

        // Selected availability
        final String selectedAvailability =
                equipmentAvailabilityComboBox.getValue();

        // Selected sorting
        final String selectedSort =
                equipmentSortComboBox.getValue();


        // -----------------------------------------------------
        // SEARCH + FILTER
        // -----------------------------------------------------

        List<Equipment> filteredEquipment = equipmentList.stream()

                // Search by equipment name
                .filter(equipment -> {

                    if (searchText.isEmpty()) {
                        return true;
                    }

                    String equipmentName = equipment.getEquipmentName();

                    return equipmentName != null
                            && equipmentName.toLowerCase(Locale.ROOT)
                            .contains(searchText);
                })

                // Category filter
                .filter(equipment -> {

                    if (selectedCategory == null
                            || selectedCategory.equals("All Categories")) {
                        return true;
                    }

                    return selectedCategory.equalsIgnoreCase(
                            equipment.getCategoryName()
                    );
                })

                // Availability filter
                .filter(equipment -> {

                    if (selectedAvailability == null
                            || selectedAvailability.equals("All Status")) {
                        return true;
                    }

                    String status = equipment.getEquipmentStatus();

                    if (status == null) {
                        return false;
                    }

                    if (selectedAvailability.equals("Available")) {
                        return status.equalsIgnoreCase("Active");
                    }

                    if (selectedAvailability.equals("Unavailable")) {
                        return status.equalsIgnoreCase("Unavailable");
                    }

                    return true;
                })

                .collect(Collectors.toList());


        // -----------------------------------------------------
        // SORTING
        // -----------------------------------------------------

        if (selectedSort != null) {

            switch (selectedSort) {

                case "Name (A-Z)":

                    filteredEquipment.sort(
                            Comparator.comparing(
                                    Equipment::getEquipmentName,
                                    Comparator.nullsLast(
                                            String.CASE_INSENSITIVE_ORDER
                                    )
                            )
                    );

                    break;


                case "Name (Z-A)":

                    filteredEquipment.sort(
                            Comparator.comparing(
                                    Equipment::getEquipmentName,
                                    Comparator.nullsLast(
                                            String.CASE_INSENSITIVE_ORDER
                                    )
                            ).reversed()
                    );

                    break;


                case "Quantity (Low-High)":

                    filteredEquipment.sort(
                            Comparator.comparingInt(
                                    Equipment::getTotalQuantity
                            )
                    );

                    break;


                case "Quantity (High-Low)":

                    filteredEquipment.sort(
                            Comparator.comparingInt(
                                    Equipment::getTotalQuantity
                            ).reversed()
                    );

                    break;
            }
        }


        // -----------------------------------------------------
        // DISPLAY FILTERED EQUIPMENT
        // -----------------------------------------------------

        renderCards(filteredEquipment);
    }


    // =========================================================
    // AVAILABILITY FILTER - FIXED
    // =========================================================

    private boolean matchesAvailabilityFilter(
            String equipmentStatus,
            String selectedAvailability
    ) {

        // No filter selected
        if (selectedAvailability == null
                || selectedAvailability.equalsIgnoreCase("All Status")) {
            return true;
        }

        // Ignore null or empty database status
        if (equipmentStatus == null || equipmentStatus.isBlank()) {
            return false;
        }

        // Normalize database status
        String status = equipmentStatus
                .trim()
                .replace("_", " ")
                .replace("-", " ")
                .replaceAll("\\s+", " ")
                .toLowerCase(Locale.ROOT);

        // Available filter
        if (selectedAvailability.equalsIgnoreCase("Available")) {
            return status.equals("available");
        }

        // Unavailable filter
        if (selectedAvailability.equalsIgnoreCase("Unavailable")) {
            return status.equals("unavailable")
                    || status.equals("not available")
                    || status.equals("out of stock");
        }

        return true;
    }


    // =========================================================
    // RENDER EQUIPMENT CARDS
    // =========================================================

    private void renderCards(List<Equipment> items) {

        equipmentCardsPane.getChildren().clear();

        for (Equipment equipment : items) {

            try {

                // Load reusable Equipment Card FXML
                FXMLLoader loader = new FXMLLoader(
                        getClass().getResource(
                                "/com.dssc/view/auth/student/student-content/components/EquipmentCard.fxml"
                        )
                );

                VBox card = loader.load();

                // Get card controller
                EquipmentCardController cardController =
                        loader.getController();

                // Pass Dashboard Controller to card
                cardController.setDashboardController(dashboardController);

                // Pass equipment data to card
                cardController.setEquipment(equipment);

                // Add card to FlowPane
                equipmentCardsPane.getChildren().add(card);

            } catch (IOException e) {

                System.err.println(
                        "Failed to load equipment card: "
                                + equipment.getEquipmentName()
                );

                e.printStackTrace();
            }
        }
    }
}
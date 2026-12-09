
package com.dssc.controller.auth.student;

import com.dssc.dao.impl.ClassroomDAOImpl;
import com.dssc.model.Classroom;
import com.dssc.service.ClassroomService;
import com.dssc.service.impl.ClassroomServiceImpl;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class ClassroomContentController {

    // =========================================
    // BACKEND SERVICE
    // =========================================

    private final ClassroomService classroomService =
            new ClassroomServiceImpl(new ClassroomDAOImpl());

    private List<Classroom> classroomList = new ArrayList<>();


    // =========================================
    // DASHBOARD CONTROLLER
    // =========================================

    private StudentDashboardController dashboardController;

    public void setDashboardController(
            StudentDashboardController dashboardController) {

        this.dashboardController = dashboardController;

        // Refresh cards after the dashboard controller is assigned
        applyFilters();
    }


    // =========================================
    // FXML COMPONENTS
    // =========================================

    @FXML
    private TextField classroomSearchField;

    @FXML
    private ComboBox<String> classroomCategoryComboBox;

    @FXML
    private ComboBox<String> classroomAvailabilityComboBox;

    @FXML
    private ComboBox<String> classroomSortComboBox;

    @FXML
    private FlowPane classroomCardsPane;


    // =========================================
    // INITIALIZE
    // =========================================

    @FXML
    public void initialize() {

        initializeFilters();
        loadClassrooms();
    }


    // =========================================
    // INITIALIZE FILTERS
    // =========================================

    private void initializeFilters() {

        classroomCategoryComboBox.getItems().setAll(
                "All Categories"
        );

        classroomCategoryComboBox.setValue("All Categories");

        classroomAvailabilityComboBox.getItems().setAll(
                "All Status",
                "Active",
                "Inactive"
        );

        classroomAvailabilityComboBox.setValue("All Status");

        classroomSortComboBox.getItems().setAll(
                "Name (A-Z)",
                "Name (Z-A)",
                "Capacity (Low to High)",
                "Capacity (High to Low)"
        );

        classroomSortComboBox.setValue("Name (A-Z)");
    }


    // =========================================
    // LOAD CLASSROOMS
    // =========================================

    private void loadClassrooms() {

        classroomList = classroomService.getAllClassrooms();

        if (classroomList == null) {
            classroomList = new ArrayList<>();
        }

        populateCategoryFilter();
        applyFilters();
    }


    // =========================================
    // POPULATE CATEGORY FILTER
    // =========================================

    private void populateCategoryFilter() {

        List<String> categories = classroomList.stream()
                .map(Classroom::getCategoryName)
                .filter(category -> category != null && !category.isBlank())
                .distinct()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .collect(Collectors.toList());

        classroomCategoryComboBox.getItems().setAll(
                "All Categories"
        );

        classroomCategoryComboBox.getItems().addAll(categories);

        classroomCategoryComboBox.setValue("All Categories");
    }


    // =========================================
    // SEARCH HANDLER
    // =========================================

    @FXML
    private void handleClassroomSearch() {

        applyFilters();
    }


    // =========================================
    // FILTER HANDLER
    // =========================================

    @FXML
    private void handleClassroomFilterChanged() {

        applyFilters();
    }


    // =========================================
    // APPLY FILTERS AND SORTING
    // =========================================

    private void applyFilters() {

        String searchText = classroomSearchField.getText() == null
                ? ""
                : classroomSearchField.getText().trim().toLowerCase();

        String selectedCategory =
                classroomCategoryComboBox.getValue();

        String selectedStatus =
                classroomAvailabilityComboBox.getValue();

        List<Classroom> filteredClassrooms = classroomList.stream()

                // SEARCH
                .filter(classroom ->
                        safe(classroom.getClassroomName())
                                .toLowerCase().contains(searchText)

                                || safe(classroom.getClassroomCode())
                                .toLowerCase().contains(searchText)

                                || safe(classroom.getCategoryName())
                                .toLowerCase().contains(searchText)

                                || safe(classroom.getBuildingName())
                                .toLowerCase().contains(searchText)
                )

                // CATEGORY FILTER
                .filter(classroom ->
                        selectedCategory == null
                                || selectedCategory.equals("All Categories")
                                || selectedCategory.equals(classroom.getCategoryName())
                )

                // STATUS FILTER
                .filter(classroom ->
                        selectedStatus == null
                                || selectedStatus.equals("All Status")
                                || selectedStatus.equalsIgnoreCase(
                                safe(classroom.getClassroomStatus())
                        )
                )

                .collect(Collectors.toList());


        // =========================================
        // SORTING
        // =========================================

        String selectedSort = classroomSortComboBox.getValue();

        if (selectedSort != null) {

            switch (selectedSort) {

                case "Name (Z-A)":

                    filteredClassrooms.sort(
                            Comparator.comparing(
                                    Classroom::getClassroomName,
                                    Comparator.nullsLast(
                                            String.CASE_INSENSITIVE_ORDER
                                    )
                            ).reversed()
                    );

                    break;


                case "Capacity (Low to High)":

                    filteredClassrooms.sort(
                            Comparator.comparingInt(
                                    Classroom::getCapacity
                            )
                    );

                    break;


                case "Capacity (High to Low)":

                    filteredClassrooms.sort(
                            Comparator.comparingInt(
                                    Classroom::getCapacity
                            ).reversed()
                    );

                    break;


                default:

                    filteredClassrooms.sort(
                            Comparator.comparing(
                                    Classroom::getClassroomName,
                                    Comparator.nullsLast(
                                            String.CASE_INSENSITIVE_ORDER
                                    )
                            )
                    );

                    break;
            }
        }

        displayClassrooms(filteredClassrooms);
    }


    // =========================================
    // DYNAMIC CLASSROOM CARDS
    // =========================================

    private void displayClassrooms(List<Classroom> classrooms) {

        // Remove existing cards
        classroomCardsPane.getChildren().clear();

        int displayCount = 0;

        for (Classroom classroom : classrooms) {

            try {

                FXMLLoader loader = new FXMLLoader(
                        getClass().getResource(
                                "/com.dssc/view/auth/student/student-content/components/ClassroomCard.fxml"
                        )
                );

                // Load reusable card FXML
                VBox card = loader.load();

                // Get its controller
                ClassroomCardController cardController =
                        loader.getController();

                // Pass dashboard controller to card
                cardController.setDashboardController(
                        dashboardController
                );

                // Set classroom information
                cardController.setClassroom(classroom);

                // Add card to FlowPane
                classroomCardsPane.getChildren().add(card);

                displayCount++;

            } catch (IOException | RuntimeException e) {

                System.err.println(
                        "Failed to load classroom card: "
                                + safe(classroom.getClassroomCode())
                );

                e.printStackTrace();
            }
        }

        System.out.println(
                "Classrooms displayed: " + displayCount
        );
    }


    // =========================================
    // HELPER METHODS
    // =========================================

    private String safe(String value) {

        return value == null ? "" : value;
    }
}

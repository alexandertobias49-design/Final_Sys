
package com.dssc.controller.auth.student;

import com.dssc.controller.auth.student.StudentDashboardController;
import com.dssc.model.Equipment;
import com.dssc.service.ImageService;
import com.dssc.service.impl.ImageServiceImpl;
import com.dssc.dao.EquipmentDAO;
import com.dssc.dao.impl.EquipmentDAOImpl;


import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import java.sql.SQLException;

public class EquipmentDetailsController {

    @FXML
    private ImageView equipmentImageView;

    @FXML
    private Label equipmentNoImageLabel;

    @FXML
    private Label equipmentNameLabel;

    @FXML
    private Label equipmentMetaLabel;

    @FXML
    private Label equipmentStatusLabel;

    @FXML
    private Label equipmentDescriptionLabel;

    @FXML
    private Label equipmentTotalQuantityLabel;

    @FXML
    private Label equipmentAvailableQuantityLabel;

    @FXML
    private Button addToReservationButton;

    @FXML
    private Button backButton;

    private StudentDashboardController dashboardController;

    private Equipment currentEquipment;

    private final EquipmentDAO equipmentDAO = new EquipmentDAOImpl();

    private final ImageService imageService = new ImageServiceImpl();

    // Connect to the Student Dashboard
    public void setDashboardController(StudentDashboardController dashboardController) {
        this.dashboardController = dashboardController;
    }

    // Display selected equipment information
    public void setEquipment(Equipment equipment) {

        if (equipment == null) {
            return;
        }

        currentEquipment = equipment;

        equipmentNameLabel.setText(
                safe(equipment.getEquipmentName())
        );

        equipmentMetaLabel.setText(
                safe(equipment.getEquipmentCode())
                        + " • "
                        + safe(equipment.getCategoryName())
        );

        equipmentDescriptionLabel.setText(
                safe(equipment.getDescription())
        );

        equipmentTotalQuantityLabel.setText(
                String.valueOf(equipment.getTotalQuantity())
        );

        // Remaining stock for any date: total minus Pending/Approved quantities
        int availableQuantity = 0;

        try {
            availableQuantity = equipmentDAO.getAvailableStock(
                    equipment.getEquipmentId()
            );

            equipmentAvailableQuantityLabel.setText(
                    String.valueOf(availableQuantity)
            );

        } catch (SQLException e) {

            equipmentAvailableQuantityLabel.setText("Unavailable");

            e.printStackTrace();
        }

        setEquipmentImage(equipment.getImagePath());

        /*
         * Same rule as the equipment card and the list filter:
         * Unavailable means the item is inactive or has no stock left.
         */
        boolean active = "Active".equalsIgnoreCase(equipment.getEquipmentStatus());
        boolean unavailable = !active || availableQuantity <= 0;
        String statusText = unavailable ? "Unavailable" : "Available";

        equipmentStatusLabel.setText(statusText);

        updateStatusStyle(statusText);

        // Same rule as the equipment card: no stock or inactive means
        // the item cannot be added to a reservation.
        addToReservationButton.setDisable(unavailable);
    }

    // Load equipment image or show fallback
    private void setEquipmentImage(String imagePath) {

        var image = imageService.loadImage(imagePath);

        if (image != null) {
            equipmentImageView.setImage(image);
            equipmentImageView.setVisible(true);
            equipmentImageView.setManaged(true);

            equipmentNoImageLabel.setVisible(false);
            equipmentNoImageLabel.setManaged(false);
        } else {
            equipmentImageView.setImage(null);
            equipmentImageView.setVisible(false);
            equipmentImageView.setManaged(false);

            equipmentNoImageLabel.setVisible(true);
            equipmentNoImageLabel.setManaged(true);
        }
    }

    // Update status appearance
    private void updateStatusStyle(String status) {

        equipmentStatusLabel.getStyleClass().removeAll(
                "status-available",
                "status-unavailable"
        );

        if (status != null && status.equalsIgnoreCase("Available")) {
            equipmentStatusLabel.getStyleClass().add("status-available");
        } else {
            equipmentStatusLabel.getStyleClass().add("status-unavailable");
        }
    }

    // Handle Back button
    @FXML
    private void handleBack() {

        if (dashboardController != null) {
            dashboardController.showEquipmentList();
        }
    }


    // Ipinapasa ang napiling equipment sa reservation page
    @FXML
    private void handleAddToReservation() {

        if (dashboardController == null || currentEquipment == null) {
            return;
        }

        // Unavailable equipment can never be added.
        if (addToReservationButton.isDisable()) {
            return;
        }

        dashboardController.showMakeReservationWithEquipment(
                currentEquipment
        );
    }


    // Convert null or blank values to readable text
    private String safe(String value) {

        if (value == null || value.isBlank()) {
            return "Not specified";
        }

        return value;
    }
}

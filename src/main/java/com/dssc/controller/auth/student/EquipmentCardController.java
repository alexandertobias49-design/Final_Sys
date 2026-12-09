
package com.dssc.controller.auth.student;

import com.dssc.dao.EquipmentDAO;
import com.dssc.dao.impl.EquipmentDAOImpl;
import com.dssc.model.Equipment;
import com.dssc.service.ImageService;
import com.dssc.service.impl.ImageServiceImpl;

import javafx.scene.layout.StackPane;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;

import javafx.event.ActionEvent;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;


public class EquipmentCardController {

    @FXML
    private ImageView equipmentImageView;

    @FXML
    private StackPane equipmentImageContainer;

    @FXML
    private Label equipmentNoImageLabel;

    @FXML
    private Label equipmentNameLabel;

    @FXML
    private Label equipmentCodeLabel;

    @FXML
    private Label equipmentInfoLabel;

    @FXML
    private Label equipmentAvailableLabel;

    @FXML
    private Label equipmentStatusLabel;

    @FXML
    private Button viewDetailsButton;

    @FXML
    private Button addToReservationButton;

    private Equipment equipment;

    // Set the Student Dashboard Controller for navigation
    private StudentDashboardController dashboardController;

    private final ImageService imageService = new ImageServiceImpl();

    private final EquipmentDAO equipmentDAO = new EquipmentDAOImpl();


    public void setDashboardController(
            StudentDashboardController dashboardController) {

        this.dashboardController = dashboardController;
    }

    // ==========================================================
    // SET EQUIPMENT DATA
    // ==========================================================

    public void setEquipment(Equipment equipment) {

        this.equipment = equipment;

        if (equipment == null) {
            return;
        }

        // Equipment name
        equipmentNameLabel.setText(
                equipment.getEquipmentName() != null
                        ? equipment.getEquipmentName()
                        : "Unnamed Equipment"
        );

        // Equipment code
        equipmentCodeLabel.setText(
                equipment.getEquipmentCode() != null
                        ? equipment.getEquipmentCode()
                        : "N/A"
        );

        // Equipment description
        equipmentInfoLabel.setText(
                equipment.getDescription() != null
                        && !equipment.getDescription().isBlank()
                        ? equipment.getDescription()
                        : "No description available."
        );

        // ======================================================
        // AVAILABILITY (units left for today)
        // ======================================================

        Integer availableToday = availableToday(equipment);

        if (availableToday != null) {

            equipmentAvailableLabel.setText(
                    "Available: " + availableToday
                            + " of " + equipment.getTotalQuantity()
            );

        } else {

            equipmentAvailableLabel.setText(
                    "Total Stock: " + equipment.getTotalQuantity()
            );
        }

        // ======================================================
        // STATUS TEXT AND BADGE COLOR
        // ======================================================

        boolean active = "Active".equalsIgnoreCase(equipment.getEquipmentStatus());
        boolean soldOut = active
                && availableToday != null
                && availableToday <= 0;
        boolean unavailable = !active || soldOut;
        boolean lowStock = !unavailable
                && availableToday != null
                && availableToday < equipment.getTotalQuantity();

        String equipmentStatus;
        String badgeClass;

        if (unavailable) {

            equipmentStatus = "Unavailable";
            badgeClass = "badge-unavailable";

        } else if (lowStock) {

            equipmentStatus = "Low Stock";
            badgeClass = "badge-lowstock";

        } else {

            equipmentStatus = "Available";
            badgeClass = "badge-available";
        }

        equipmentStatusLabel.setText(equipmentStatus);

        // Remove previous status classes to prevent duplication
        equipmentStatusLabel.getStyleClass().removeAll(
                "badge-available",
                "badge-lowstock",
                "badge-unavailable",
                "status-available",
                "status-lowstock",
                "status-unavailable"
        );

        equipmentStatusLabel.getStyleClass().add(badgeClass);

        // Nothing left to borrow: the card cannot be added to a reservation.
        addToReservationButton.setDisable(unavailable);

        // ======================================================
        // EQUIPMENT IMAGE
        // ======================================================
        setEquipmentImage(equipment.getImagePath());

        // ======================================================
        // BUTTON USER DATA
        // ======================================================

        String equipmentCode = equipment.getEquipmentCode();

        viewDetailsButton.setUserData(equipmentCode);
        addToReservationButton.setUserData(equipmentCode);
    }

    // ==========================================================
    // AVAILABILITY FOR TODAY
    // ==========================================================

    /** @return remaining units for today, or null when it cannot be read. */
    private Integer availableToday(Equipment equipment) {

        try {

            return equipmentDAO.getAvailableQuantity(
                    equipment.getEquipmentId(),
                    LocalDate.now(),
                    LocalTime.MIN,
                    LocalTime.MAX
            );

        } catch (SQLException exception) {

            System.err.println(
                    "Failed to read equipment availability: "
                            + equipment.getEquipmentId()
            );

            return null;
        }
    }

    // ==========================================================
    // SET EQUIPMENT IMAGE
    // ==========================================================
    private void setEquipmentImage(String imagePath) {

        javafx.scene.image.Image image = imageService.loadImage(imagePath);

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

    // ==========================================================
    // VIEW DETAILS BUTTON
    // ==========================================================

    // Open Equipment Details page for the selected equipment
    @FXML
    private void handleViewDetails(ActionEvent event) {

        if (equipment == null || dashboardController == null) {
            return;
        }

        dashboardController.showEquipmentDetails(equipment);
    }

    // ==========================================================
    // ADD TO RESERVATION BUTTON
    // ==========================================================

    // Ipinapasa ang napiling equipment sa reservation page
    @FXML
    private void handleAddToReservation(ActionEvent event) {

        if (equipment == null || dashboardController == null) {
            return;
        }

        // Fully booked / inactive equipment can never be added.
        if (addToReservationButton.isDisable()) {
            return;
        }

        dashboardController.showMakeReservationWithEquipment(
                equipment
        );
    }
}
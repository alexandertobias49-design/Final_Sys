package com.dssc.controller.auth.student;

import com.dssc.dao.impl.ReservationDAOImpl;
import com.dssc.model.Classroom;
import com.dssc.model.Reservation;
import com.dssc.service.ImageService;
import com.dssc.service.impl.ImageServiceImpl;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;


public class ClassroomCardController {

    @FXML
    private StackPane classroomImage;

    @FXML
    private ImageView classroomImageView;

    @FXML
    private Label classroomNoImageLabel;

    @FXML
    private Label classroomNameLabel;

    @FXML
    private Label classroomCodeLabel;

    @FXML
    private Label classroomInfoLabel;

    @FXML
    private Label classroomStatusLabel;

    @FXML
    private Button selectClassroomButton;


    // =========================================
    // CURRENT CLASSROOM
    // =========================================

    private Classroom currentClassroom;

    private StudentDashboardController dashboardController;

    //Sa Image
    private final ImageService imageService = new ImageServiceImpl();

    private final ReservationDAOImpl reservationDAO =
            new ReservationDAOImpl();

    // =========================================
    // SET DASHBOARD CONTROLLER
    // =========================================

    public void setDashboardController(
            StudentDashboardController dashboardController) {

        this.dashboardController = dashboardController;
    }


    // =========================================
    // VIEW CLASSROOM DETAILS
    // =========================================

    @FXML
    private void handleViewDetails() {

        if (currentClassroom == null || dashboardController == null) {
            return;
        }

        dashboardController.showClassroomDetails(currentClassroom);
    }

    public void handleSelectClassroom() {

        if (selectClassroomButton != null
                && selectClassroomButton.isDisable()) {
            return;
        }

        if (currentClassroom != null && dashboardController != null) {
            dashboardController.showMakeReservation(currentClassroom);
        }
    }

    // =========================================
    // SET CLASSROOM INFORMATION
    // =========================================

    /**
     * Sets the classroom information displayed in this card.
     */
    public void setClassroom(Classroom classroom) {

        if (classroom == null) {
            return;
        }

        currentClassroom = classroom;

        setClassroomImage(classroom.getImagePath());

        classroomNameLabel.setText(
                safeText(classroom.getClassroomName())
        );

        classroomCodeLabel.setText(
                safeText(classroom.getClassroomCode())
        );

        classroomInfoLabel.setText(
                safeText(classroom.getCategoryName())
                        + " | "
                        + safeText(classroom.getBuildingName())
                        + " | Capacity: "
                        + classroom.getCapacity()
        );

        // A classroom is unavailable when its record is inactive or when a
        // pending/approved reservation is using it right now.
        boolean active = "Active".equalsIgnoreCase(classroom.getClassroomStatus());
        boolean inUse = active && isInUseNow(classroom);
        boolean unavailable = !active || inUse;

        classroomStatusLabel.setText(
                unavailable ? "Unavailable" : "Available"
        );

        classroomStatusLabel.getStyleClass().removeAll(
                "status-available",
                "status-unavailable"
        );

        classroomStatusLabel.getStyleClass().add(
                unavailable ? "status-unavailable" : "status-available"
        );

        // Fully booked / inactive: cannot be selected for a reservation.
        if (selectClassroomButton != null) {
            selectClassroomButton.setDisable(unavailable);
        }
    }


    // =========================================
    // IS THE CLASSROOM IN USE RIGHT NOW?
    // =========================================

    private boolean isInUseNow(Classroom classroom) {

        try {

            List<Reservation> today =
                    reservationDAO.getReservationsByClassroomAndDate(
                            classroom.getClassroomId(),
                            LocalDate.now()
                    );

            LocalTime now = LocalTime.now();

            for (Reservation reservation : today) {

                LocalTime start = reservation.getStartTime();
                LocalTime end = reservation.getEndTime();

                if (start == null || end == null) {
                    continue;
                }

                if (!now.isBefore(start) && now.isBefore(end)) {
                    return true;
                }
            }

        } catch (SQLException exception) {

            System.err.println(
                    "Failed to read classroom availability: "
                            + classroom.getClassroomId()
            );
        }

        return false;
    }


    // SET CLASSROOM IMAGE

    private void setClassroomImage(String imagePath) {

        Image image = imageService.loadImage(imagePath);

        if (image != null) {

            classroomImageView.setImage(image);

            classroomImageView.setVisible(true);
            classroomImageView.setManaged(true);

            classroomNoImageLabel.setVisible(false);
            classroomNoImageLabel.setManaged(false);

        } else {

            classroomImageView.setImage(null);

            classroomImageView.setVisible(false);
            classroomImageView.setManaged(false);

            classroomNoImageLabel.setVisible(true);
            classroomNoImageLabel.setManaged(true);
        }
    }

    // =========================================
    // SAFE TEXT
    // =========================================

    private String safeText(String value) {

        return value == null ? "" : value;
    }


}
package com.dssc.view.dialog;

import com.dssc.controller.auth.student.StudentDashboardController;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.Region;

import java.io.IOException;
import java.util.Objects;

public class ReservationSuccessDialog {

    private final StudentDashboardController dashboardController;

    public ReservationSuccessDialog(
            StudentDashboardController dashboardController,
            String reservationCode,
            Runnable onViewReservations,
            Runnable onMakeAnother
    ) {
        this.dashboardController = dashboardController;

        createOverlay(
                reservationCode,
                onViewReservations,
                onMakeAnother
        );
    }

    private void createOverlay(
            String reservationCode,
            Runnable onViewReservations,
            Runnable onMakeAnother
    ) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    Objects.requireNonNull(
                            getClass().getResource(
                                    "/com.dssc/view/auth/dialog/reservation-submitted.fxml"
                            )
                    )
            );

            Parent overlayContent = loader.load();

            Region successCardContainer = (Region) loader.getNamespace()
                    .get("successCardContainer");

            Region successCard = (Region) loader.getNamespace()
                    .get("successCard");

            if (successCardContainer != null) {
                successCardContainer.setMaxHeight(Region.USE_PREF_SIZE);
            }

            if (successCard != null) {
                successCard.setMaxHeight(Region.USE_PREF_SIZE);
            }

            Label reservationMessage = (Label) loader.getNamespace().get(
                    "reservationMessage"
            );

            Button viewReservationsButton = (Button) loader.getNamespace().get(
                    "viewReservationsButton"
            );

            Button makeAnotherButton = (Button) loader.getNamespace().get(
                    "makeAnotherButton"
            );

            Button closeSuccessButton = (Button) loader.getNamespace().get(
                    "closeSuccessButton"
            );

            // Dynamic reservation message
            if (reservationMessage != null) {
                reservationMessage.setText(
                        "Your reservation " + reservationCode
                                + " was submitted successfully."
                );
            }

            // View My Reservations
            if (viewReservationsButton != null) {
                viewReservationsButton.setOnAction(event -> {

                    dashboardController.hideReservationSuccessOverlay();

                    if (onViewReservations != null) {
                        onViewReservations.run();
                    }
                });
            }

            // Make Another Reservation
            if (makeAnotherButton != null) {
                makeAnotherButton.setOnAction(event -> {

                    dashboardController.hideReservationSuccessOverlay();

                    if (onMakeAnother != null) {
                        onMakeAnother.run();
                    }
                });
            }

            // Close Success Overlay
            if (closeSuccessButton != null) {
                closeSuccessButton.setOnAction(event -> {

                    dashboardController.hideReservationSuccessOverlay();

                });
            }

            // Display overlay on the existing dashboard
            // (the dashboard controller handles the background blur)
            dashboardController.showReservationSuccessOverlay(
                    overlayContent
            );

        } catch (IOException exception) {
            throw new RuntimeException(
                    "Failed to load reservation success overlay.",
                    exception
            );
        }
    }
}

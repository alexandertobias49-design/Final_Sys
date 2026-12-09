
package com.dssc.controller.auth.student.reservation;

import com.dssc.controller.auth.student.StudentDashboardController;
import com.dssc.model.Classroom;
import com.dssc.model.Reservation;
import com.dssc.model.ReservationItem;
import com.dssc.model.User;
import com.dssc.model.reservation.ReservationBooking;
import com.dssc.model.reservation.ReservationRequest;
import com.dssc.service.ReservationService;
import com.dssc.service.reservation.ReservationMode;
import com.dssc.service.reservation.ReservationModeFactory;
import com.dssc.util.SessionManager;
import com.dssc.view.dialog.ReservationSuccessDialog;

import javafx.scene.control.Button;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Consumer;

public class ReservationSubmissionManager {

    private final ReservationService reservationService;
    private final Button submitReservationButton;
    private final Consumer<String> errorStatus;

    private final ReservationModeFactory modeFactory =
            new ReservationModeFactory();

    public ReservationSubmissionManager(
            ReservationService reservationService,
            Button submitReservationButton,
            Consumer<String> errorStatus
    ) {
        this.reservationService = reservationService;
        this.submitReservationButton = submitReservationButton;
        this.errorStatus = errorStatus;
    }

    public void submitReservation(
            String validationProblem,
            StudentDashboardController dashboardController,
            Classroom selectedClassroom,
            List<ReservationItem> cartItems,
            LocalDate reservationDate,
            LocalTime startTime,
            LocalTime endTime,
            LocalDate equipmentBorrowDate,
            LocalTime equipmentBorrowTime,
            LocalDate returnDate,
            LocalTime returnTime,
            String purpose,
            Runnable resetForm,
            Runnable resetAvailabilityCheck
    ) {

        // 1. Form validation
        if (validationProblem != null) {
            errorStatus.accept(validationProblem);
            return;
        }

        // 2. Availability must be checked first
        if (submitReservationButton == null
                || submitReservationButton.isDisable()) {

            errorStatus.accept(
                    "Please check availability before submitting."
            );
            return;
        }

        // 3. Dashboard connection validation
        if (dashboardController == null) {
            errorStatus.accept(
                    "Dashboard connection is unavailable. Please try again."
            );
            return;
        }

        try {

            // 4. Get logged-in user
            User user = SessionManager.getCurrentUser();

            if (user == null) {
                errorStatus.accept(
                        "No active session. Log in again."
                );
                return;
            }

            // 5. Pick the reservation mode
            ReservationRequest request = new ReservationRequest(
                    selectedClassroom,
                    reservationDate,
                    startTime,
                    endTime,
                    equipmentBorrowDate,
                    equipmentBorrowTime,
                    returnDate,
                    returnTime,
                    purpose,
                    cartItems
            );

            // A classroom and equipment cannot be reserved together.
            if (modeFactory.isMixedSelection(request)) {
                errorStatus.accept(
                        ReservationModeFactory.MIXED_SELECTION_MESSAGE
                );
                return;
            }

            ReservationMode mode = modeFactory.forRequest(request);

            if (mode == null) {
                errorStatus.accept(
                        "Please select a classroom or add at least one equipment."
                );
                return;
            }

            // 6. Build the single record to store.
            List<ReservationBooking> bookings =
                    mode.buildBookings(request);

            List<String> codes = new ArrayList<>();

            for (ReservationBooking booking : bookings) {

                Reservation reservation = booking.getReservation();

                String code = generateReservationCode();

                codes.add(code);

                reservation.setReservationCode(code);
                reservation.setUserId(user.getUserId());
                reservation.setUserName(user.getFullName());
                reservation.setReservationStatus("Pending");
            }

            // 7. Save all records in one transaction
            boolean saved = reservationService.createBookings(bookings);

            // 10. Handle result
            if (saved) {

                new ReservationSuccessDialog(
                        dashboardController,
                        formatCodes(bookings, codes),
                        dashboardController::showMyReservations,
                        resetForm
                );

            } else {

                errorStatus.accept(
                        "The reservation could not be saved. "
                                + "Availability may have changed. "
                                + "Please check availability again."
                );

                resetAvailabilityCheck.run();
            }

        } catch (Exception e) {

            errorStatus.accept(
                    "Error submitting reservation. Please try again."
            );

            System.err.println(
                    "Reservation submission error: " + e.getMessage()
            );

            e.printStackTrace();
        }
    }

    private String generateReservationCode() {

        return "RES-"
                + UUID.randomUUID()
                .toString()
                .substring(0, 8)
                .toUpperCase(Locale.ROOT);
    }

    // One code for a single record, labelled codes for two records.
    private String formatCodes(
            List<ReservationBooking> bookings,
            List<String> codes
    ) {

        if (codes.size() == 1) {
            return codes.get(0);
        }

        List<String> labelled = new ArrayList<>();

        for (int i = 0; i < bookings.size(); i++) {

            String label = bookings.get(i).isClassroomBooking()
                    ? "Classroom"
                    : "Equipment";

            labelled.add(codes.get(i) + " (" + label + ")");
        }

        return String.join(" & ", labelled);
    }
}

package com.dssc.service.impl;

import com.dssc.dao.AdminDAO;
import com.dssc.dao.ReservationDAO;
import com.dssc.dao.ReservationItemDAO;
import com.dssc.database.DatabaseConnection;
import com.dssc.model.DashboardStatistics;
import com.dssc.model.OperationResult;
import com.dssc.model.Reservation;
import com.dssc.model.ReservationItem;
import com.dssc.service.AdminReservationService;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/**
 * Business rules for reviewing reservations.
 *
 * Approval re-checks the resources against the normalized child tables while
 * excluding the reservation being approved, so an overlapping sibling request
 * can never be approved twice. Rejected and Cancelled rows release stock.
 */
public class AdminReservationServiceImpl implements AdminReservationService {

    private final ReservationDAO reservationDAO;
    private final ReservationItemDAO reservationItemDAO;
    private final AdminDAO adminDAO;

    public AdminReservationServiceImpl(
            ReservationDAO reservationDAO,
            ReservationItemDAO reservationItemDAO,
            AdminDAO adminDAO) {
        this.reservationDAO = reservationDAO;
        this.reservationItemDAO = reservationItemDAO;
        this.adminDAO = adminDAO;
    }

    @Override
    public List<Reservation> getAllReservations() {
        try {
            return reservationDAO.getAllReservations();
        } catch (SQLException exception) {
            System.err.println("Unable to load reservations: " + exception.getMessage());
            return List.of();
        }
    }

    @Override
    public List<ReservationItem> getEquipmentItems(int reservationId) {
        try {
            return reservationItemDAO.getItemsByReservationId(reservationId);
        } catch (SQLException exception) {
            System.err.println("Unable to load reservation items: " + exception.getMessage());
            return List.of();
        }
    }

    @Override
    public DashboardStatistics getStatistics() throws SQLException {
        return adminDAO.getStatistics();
    }

    /**
     * Approves one pending reservation as a single transaction: lock the
     * reservation row, lock its classroom or equipment rows, re-check
     * availability, then flip the status only while it is still Pending.
     *
     * The row locks make approval serialise with a booking that targets the
     * same room or stock, and the conditional UPDATE makes sure two reviewers
     * can never turn one row into two conflicting approvals.
     */
    @Override
    public OperationResult approve(int reservationId, int adminId, String remarks) {

        try (Connection connection = DatabaseConnection.getConnection()) {

            boolean originalAutoCommit = connection.getAutoCommit();
            int originalIsolation = connection.getTransactionIsolation();

            try {
                connection.setAutoCommit(false);
                connection.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);

                Reservation reservation = reservationDAO.findByIdForUpdate(connection, reservationId);
                if (reservation == null) {
                    connection.rollback();
                    return OperationResult.failure("The reservation could not be found.");
                }
                if (!"Pending".equalsIgnoreCase(reservation.getReservationStatus())) {
                    connection.rollback();
                    return OperationResult.failure(
                            "Only pending reservations can be approved.");
                }

                adminDAO.lockReservationResources(connection, reservationId);

                if (!adminDAO.isStillAvailable(connection, reservationId)) {
                    connection.rollback();
                    String reason = "Equipment".equalsIgnoreCase(reservation.getReservationType())
                            ? "Stock re-check failed: some equipment is no longer available."
                            : "Availability re-check failed: the classroom is already booked.";
                    return OperationResult.failure(reason);
                }

                boolean updated = reservationDAO.updateReservationStatus(
                        connection, reservationId, "Approved",
                        normalise(remarks), adminId, "Pending");

                if (!updated) {
                    connection.rollback();
                    return OperationResult.failure(
                            "Failed to approve the reservation. Please try again.");
                }

                connection.commit();
                return OperationResult.success("Reservation approved successfully.");

            } catch (SQLException exception) {

                try {
                    connection.rollback();
                } catch (SQLException rollbackError) {
                    exception.addSuppressed(rollbackError);
                }

                System.err.println("Approval error: " + exception.getMessage());
                return OperationResult.failure(
                        "Failed to approve the reservation. Please try again.");

            } finally {

                try {
                    connection.setAutoCommit(originalAutoCommit);
                    connection.setTransactionIsolation(originalIsolation);
                } catch (SQLException exception) {
                    System.err.println(
                            "Error restoring connection settings: " + exception.getMessage());
                }
            }

        } catch (SQLException exception) {
            System.err.println("Approval error: " + exception.getMessage());
            return OperationResult.failure("Failed to approve the reservation. Please try again.");
        }
    }

    @Override
    public OperationResult reject(int reservationId, int adminId, String remarks) {

        if (remarks == null || remarks.isBlank()) {
            return OperationResult.failure("Please provide remarks explaining the rejection.");
        }

        try {
            Reservation reservation = reservationDAO.findById(reservationId);
            if (reservation == null) {
                return OperationResult.failure("The reservation could not be found.");
            }
            if (!"Pending".equalsIgnoreCase(reservation.getReservationStatus())) {
                return OperationResult.failure("Only pending reservations can be rejected.");
            }

            boolean updated = reservationDAO.updateReservationStatus(
                    reservationId, "Rejected", remarks.trim(), adminId);

            return updated
                    ? OperationResult.success("Reservation rejected successfully.")
                    : OperationResult.failure("Failed to reject the reservation. Please try again.");

        } catch (SQLException exception) {
            System.err.println("Rejection error: " + exception.getMessage());
            return OperationResult.failure("Failed to reject the reservation. Please try again.");
        }
    }

    @Override
    public OperationResult updateRemarks(int reservationId, int adminId, String remarks) {

        try {
            Reservation reservation = reservationDAO.findById(reservationId);
            if (reservation == null) {
                return OperationResult.failure("The reservation could not be found.");
            }

            boolean updated = reservationDAO.updateReservationStatus(
                    reservationId, reservation.getReservationStatus(), normalise(remarks), adminId);

            return updated
                    ? OperationResult.success("Admin remarks saved.")
                    : OperationResult.failure("Failed to save the admin remarks.");

        } catch (SQLException exception) {
            System.err.println("Remarks update error: " + exception.getMessage());
            return OperationResult.failure("Failed to save the admin remarks.");
        }
    }

    @Override
    public OperationResult cancel(int reservationId, int adminId, String remarks) {

        try {
            Reservation reservation = reservationDAO.findById(reservationId);
            if (reservation == null) {
                return OperationResult.failure("The reservation could not be found.");
            }
            if ("Cancelled".equalsIgnoreCase(reservation.getReservationStatus())) {
                return OperationResult.failure("This reservation is already cancelled.");
            }

            boolean updated = reservationDAO.updateReservationStatus(
                    reservationId, "Cancelled", normalise(remarks), adminId);

            return updated
                    ? OperationResult.success("Reservation cancelled successfully.")
                    : OperationResult.failure("Failed to cancel the reservation. Please try again.");

        } catch (SQLException exception) {
            System.err.println("Cancellation error: " + exception.getMessage());
            return OperationResult.failure("Failed to cancel the reservation. Please try again.");
        }
    }

    private String normalise(String remarks) {
        return remarks == null || remarks.isBlank() ? null : remarks.trim();
    }
}

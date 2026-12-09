package com.dssc.dao.impl;

import com.dssc.dao.ReservationCancellationDAO;
import com.dssc.database.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/**
 * MySQL implementation of reservation cancellation.
 */
public class ReservationCancellationDAOImpl
        implements ReservationCancellationDAO {

    @Override
    public boolean cancelPendingReservation(
            int reservationId,
            int userId
    ) throws SQLException {

        if (reservationId <= 0 || userId <= 0) {
            return false;
        }

        /*
         * This is intentionally one conditional UPDATE.
         *
         * The database checks ownership and current status in the same
         * statement, preventing a stale UI or another caller from cancelling
         * an Approved, Rejected, or already Cancelled reservation.
         *
         * Do not update reviewed_by/reviewed_at here. Those fields represent
         * an administrator's review, not a student's cancellation.
         */
        String sql = """
                UPDATE reservation
                SET reservation_status = 'Cancelled'
                WHERE reservation_id = ?
                  AND user_id = ?
                  AND LOWER(reservation_status) = 'pending'
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, reservationId);
            statement.setInt(2, userId);

            return statement.executeUpdate() == 1;
        }
    }
}

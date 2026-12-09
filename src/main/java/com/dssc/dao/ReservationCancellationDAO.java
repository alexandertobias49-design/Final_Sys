package com.dssc.dao;

import java.sql.SQLException;

/**
 * Data-access contract for student reservation cancellation.
 */
public interface ReservationCancellationDAO {

    /**
     * Cancels a reservation only when it belongs to the given user
     * and its current database status is Pending.
     *
     * @return true when exactly one reservation was updated
     */
    boolean cancelPendingReservation(
            int reservationId,
            int userId
    ) throws SQLException;
}

package com.dssc.service.impl;

import com.dssc.dao.ReservationCancellationDAO;
import com.dssc.service.ReservationCancellationService;

import java.sql.SQLException;
import java.util.Objects;

/**
 * Business rules for student reservation cancellation.
 */
public class ReservationCancellationServiceImpl
        implements ReservationCancellationService {

    private final ReservationCancellationDAO cancellationDAO;

    public ReservationCancellationServiceImpl(
            ReservationCancellationDAO cancellationDAO
    ) {
        this.cancellationDAO = Objects.requireNonNull(
                cancellationDAO,
                "cancellationDAO must not be null"
        );
    }

    @Override
    public CancellationResult cancelPendingReservation(
            int reservationId,
            int userId
    ) {
        if (reservationId <= 0 || userId <= 0) {
            return CancellationResult.NOT_ELIGIBLE;
        }

        try {
            boolean cancelled =
                    cancellationDAO.cancelPendingReservation(
                            reservationId,
                            userId
                    );

            return cancelled
                    ? CancellationResult.CANCELLED
                    : CancellationResult.NOT_ELIGIBLE;

        } catch (SQLException e) {
            System.err.println(
                    "Unable to cancel reservation "
                            + reservationId + ": " + e.getMessage()
            );
            e.printStackTrace();

            return CancellationResult.ERROR;
        }
    }
}

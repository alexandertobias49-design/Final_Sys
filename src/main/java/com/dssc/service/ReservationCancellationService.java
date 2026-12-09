package com.dssc.service;

/**
 * Business-logic contract for reservation cancellation.
 */
public interface ReservationCancellationService {

    enum CancellationResult {
        CANCELLED,
        NOT_ELIGIBLE,
        ERROR
    }

    CancellationResult cancelPendingReservation(
            int reservationId,
            int userId
    );
}

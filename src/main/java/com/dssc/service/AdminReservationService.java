package com.dssc.service;

import com.dssc.model.DashboardStatistics;
import com.dssc.model.OperationResult;
import com.dssc.model.Reservation;
import com.dssc.model.ReservationItem;

import java.sql.SQLException;
import java.util.List;

/**
 * Admin review workflow. Implemented by AdminReservationServiceImpl and called
 * by AdminDashboardContentController and AdminReservationController.
 */
public interface AdminReservationService {

    List<Reservation> getAllReservations();

    List<ReservationItem> getEquipmentItems(int reservationId);

    DashboardStatistics getStatistics() throws SQLException;

    /** Re-checks availability (excluding the record itself) and approves. */
    OperationResult approve(int reservationId, int adminId, String remarks);

    OperationResult reject(int reservationId, int adminId, String remarks);

    /** Saves admin remarks on an already reviewed reservation. */
    OperationResult updateRemarks(int reservationId, int adminId, String remarks);

    /** Admin-side cancellation; releases classroom/equipment resources. */
    OperationResult cancel(int reservationId, int adminId, String remarks);
}

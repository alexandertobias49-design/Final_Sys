package com.dssc.dao;

import com.dssc.model.DashboardStatistics;
import com.dssc.model.LookupItem;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/**
 * Admin-only database operations: dashboard counters, lookup lists and the
 * final availability re-check performed while approving a reservation.
 *
 * Implemented by AdminDAOImpl and called by AdminDashboardService and
 * AdminReservationService.
 */
public interface AdminDAO {

    DashboardStatistics getStatistics() throws SQLException;

    List<LookupItem> getBuildings() throws SQLException;

    List<LookupItem> getClassroomCategories() throws SQLException;

    List<LookupItem> getEquipmentCategories() throws SQLException;

    /**
     * Re-checks the resources of an existing pending reservation while
     * excluding that reservation from its own conflict calculation.
     *
     * @return true when the classroom slot or the equipment stock is still free
     */
    boolean isStillAvailable(int reservationId) throws SQLException;

    /**
     * Same re-check, run inside the caller's approval transaction so the check
     * and the status change are one atomic step.
     *
     * @return true when the classroom slot or the equipment stock is still free
     */
    boolean isStillAvailable(Connection connection, int reservationId) throws SQLException;

    /**
     * Locks the inventory rows a reservation holds (classroom or equipment) for
     * the duration of the approval transaction.
     */
    void lockReservationResources(Connection connection, int reservationId)
            throws SQLException;
}

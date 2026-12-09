package com.dssc.dao;

import com.dssc.model.Reservation;
import java.sql.SQLException;
import java.util.List;

public interface StudentDashboardDAO {

    int getAvailableClassroomsCount() throws SQLException;
    int getAvailableEquipmentCount() throws SQLException;
    int getPendingReservationsCount(int userId) throws SQLException;
    int getApprovedReservationsCount(int userId) throws SQLException;
    int getRejectedReservationsCount(int userId) throws SQLException;

    // --- Additional dashboard counters ---
    int getUsedClassroomsCount() throws SQLException;
    int getUsedEquipmentCount() throws SQLException;
    // -------------------------

    List<Reservation> getRecentReservations(int userId, int limit) throws SQLException;
    List<String> getReservationEquipmentNames(int reservationId) throws SQLException;
}
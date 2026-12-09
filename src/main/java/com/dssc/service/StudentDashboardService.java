package com.dssc.service;

import com.dssc.model.Reservation;
import java.sql.SQLException;
import java.util.List;

public interface StudentDashboardService {

    int getAvailableClassroomsCount();
    int getAvailableEquipmentCount();
    int getPendingReservationsCount(int userId);
    int getApprovedReservationsCount(int userId);
    int getRejectedReservationsCount(int userId);

    // --- Additional dashboard counters ---
    int getUsedClassroomsCount();
    int getUsedEquipmentCount();
    // -------------------------

    List<Reservation> getRecentReservations(int userId, int limit);
    List<String> getReservationEquipmentNames(int reservationId);
}
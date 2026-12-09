package com.dssc.service.impl;

import com.dssc.dao.StudentDashboardDAO;
import com.dssc.dao.impl.StudentDashboardDAOImpl;
import com.dssc.model.Reservation;
import com.dssc.service.StudentDashboardService;

import java.sql.SQLException;
import java.util.Collections;
import java.util.List;

public class StudentDashboardServiceImpl implements StudentDashboardService {

    private final StudentDashboardDAO dashboardDAO = new StudentDashboardDAOImpl();

    @Override
    public int getAvailableClassroomsCount() {
        try { return dashboardDAO.getAvailableClassroomsCount(); }
        catch (SQLException e) { e.printStackTrace(); return 0; }
    }

    @Override
    public int getAvailableEquipmentCount() {
        try { return dashboardDAO.getAvailableEquipmentCount(); }
        catch (SQLException e) { e.printStackTrace(); return 0; }
    }

    @Override
    public int getPendingReservationsCount(int userId) {
        try { return dashboardDAO.getPendingReservationsCount(userId); }
        catch (SQLException e) { e.printStackTrace(); return 0; }
    }

    @Override
    public int getApprovedReservationsCount(int userId) {
        try { return dashboardDAO.getApprovedReservationsCount(userId); }
        catch (SQLException e) { e.printStackTrace(); return 0; }
    }

    @Override
    public int getRejectedReservationsCount(int userId) {
        try { return dashboardDAO.getRejectedReservationsCount(userId); }
        catch (SQLException e) { e.printStackTrace(); return 0; }
    }

    // --- Additional dashboard counters ---
    @Override
    public int getUsedClassroomsCount() {
        try { return dashboardDAO.getUsedClassroomsCount(); }
        catch (SQLException e) { e.printStackTrace(); return 0; }
    }

    @Override
    public int getUsedEquipmentCount() {
        try { return dashboardDAO.getUsedEquipmentCount(); }
        catch (SQLException e) { e.printStackTrace(); return 0; }
    }
    // -------------------------

    @Override
    public List<Reservation> getRecentReservations(int userId, int limit) {
        try { return dashboardDAO.getRecentReservations(userId, limit); }
        catch (SQLException e) { e.printStackTrace(); return Collections.emptyList(); }
    }

    @Override
    public List<String> getReservationEquipmentNames(int reservationId) {
        try { return dashboardDAO.getReservationEquipmentNames(reservationId); }
        catch (SQLException e) { e.printStackTrace(); return Collections.emptyList(); }
    }
}
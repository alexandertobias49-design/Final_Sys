package com.dssc.model;

/**
 * Counters shown on the admin dashboard. Every value is read from MySQL by
 * AdminDAOImpl; nothing is hard-coded in the interface layer.
 */
public class DashboardStatistics {

    private int totalUsers;
    private int totalClassrooms;
    private int totalEquipment;
    private int pendingReservations;
    private int approvedReservations;
    private int rejectedReservations;

    public int getTotalUsers() {
        return totalUsers;
    }

    public void setTotalUsers(int totalUsers) {
        this.totalUsers = totalUsers;
    }

    public int getTotalClassrooms() {
        return totalClassrooms;
    }

    public void setTotalClassrooms(int totalClassrooms) {
        this.totalClassrooms = totalClassrooms;
    }

    public int getTotalEquipment() {
        return totalEquipment;
    }

    public void setTotalEquipment(int totalEquipment) {
        this.totalEquipment = totalEquipment;
    }

    public int getPendingReservations() {
        return pendingReservations;
    }

    public void setPendingReservations(int pendingReservations) {
        this.pendingReservations = pendingReservations;
    }

    public int getApprovedReservations() {
        return approvedReservations;
    }

    public void setApprovedReservations(int approvedReservations) {
        this.approvedReservations = approvedReservations;
    }

    public int getRejectedReservations() {
        return rejectedReservations;
    }

    public void setRejectedReservations(int rejectedReservations) {
        this.rejectedReservations = rejectedReservations;
    }
}

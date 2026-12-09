
package com.dssc.service.impl;

import com.dssc.dao.ReservationItemDAO;
import com.dssc.model.ReservationItem;
import com.dssc.service.ReservationItemService;

import java.sql.SQLException;
import java.util.List;

public class ReservationItemServiceImpl implements ReservationItemService {

    private final ReservationItemDAO reservationItemDAO;

    public ReservationItemServiceImpl(ReservationItemDAO reservationItemDAO) {
        this.reservationItemDAO = reservationItemDAO;
    }

    @Override
    public List<ReservationItem> getItemsByReservationId(int reservationId) {
        try {
            return reservationItemDAO.getItemsByReservationId(reservationId);
        } catch (SQLException e) {
            System.err.println("Error retrieving reservation items: " + e.getMessage());
            return List.of();
        }
    }

    @Override
    public boolean addReservationItem(ReservationItem item) {
        try {
            return reservationItemDAO.addReservationItem(item);
        } catch (SQLException e) {
            System.err.println("Error adding reservation item: " + e.getMessage());
            return false;
        }
    }

    @Override
    public boolean deleteItemsByReservationId(int reservationId) {
        try {
            return reservationItemDAO.deleteItemsByReservationId(reservationId);
        } catch (SQLException e) {
            System.err.println("Error deleting reservation items: " + e.getMessage());
            return false;
        }
    }
}

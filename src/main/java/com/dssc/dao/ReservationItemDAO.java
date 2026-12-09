
package com.dssc.dao;

import com.dssc.model.ReservationItem;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public interface ReservationItemDAO {

    List<ReservationItem> getItemsByReservationId(int reservationId)
            throws SQLException;

    boolean addReservationItem(ReservationItem item)
            throws SQLException;

    boolean addReservationItems(
            Connection connection,
            int reservationId,
            List<ReservationItem> items
    ) throws SQLException;

    boolean deleteItemsByReservationId(int reservationId)
            throws SQLException;
}

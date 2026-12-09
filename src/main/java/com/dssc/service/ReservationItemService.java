
package com.dssc.service;

import com.dssc.model.ReservationItem;

import java.util.List;

public interface ReservationItemService {

    List<ReservationItem> getItemsByReservationId(int reservationId);

    boolean addReservationItem(ReservationItem item);

    boolean deleteItemsByReservationId(int reservationId);
}

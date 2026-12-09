
package com.dssc.validation.reservation;

import com.dssc.model.ReservationItem;

import java.util.List;

public class EquipmentCartValidator {

    public String validate(List<ReservationItem> items) {

        if (items == null || items.isEmpty()) {
            return "Please add at least one equipment.";
        }

        for (ReservationItem item : items) {

            if (item == null) {
                return "Invalid equipment selection. Please review your equipment list.";
            }

            if (item.getEquipmentId() <= 0) {
                return "Invalid equipment selection. Please select valid equipment.";
            }

            if (item.getQuantity() <= 0) {
                return "Equipment quantity must be greater than zero.";
            }
        }

        return null;
    }
}

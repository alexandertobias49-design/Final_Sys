
package com.dssc.service;

import com.dssc.model.Equipment;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface EquipmentService {

    List<Equipment> getAllEquipment();

    Equipment findById(int equipmentId);

    Equipment findByCode(String equipmentCode);

    // Legacy single-day availability method.
    int getAvailableQuantity(
            int equipmentId,
            LocalDate reservationDate,
            LocalTime startTime,
            LocalTime endTime
    );

    // Independent equipment borrowing availability method.
    int getAvailableQuantity(
            int equipmentId,
            LocalDate equipmentBorrowDate,
            LocalTime equipmentBorrowTime,
            LocalDate returnDate,
            LocalTime returnTime
    );

    boolean addEquipment(Equipment equipment);

    boolean updateEquipment(Equipment equipment);

    boolean deleteEquipment(int equipmentId);

    /**
     * Remaining stock for any date: total_quantity minus every Pending/Approved
     * quantity. Returns 0 when the item is inactive or the read fails.
     */
    int getAvailableStock(int equipmentId);
}


package com.dssc.dao;

import com.dssc.model.Equipment;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface EquipmentDAO {

    List<Equipment> getAllEquipment() throws SQLException;

    Equipment findById(int equipmentId) throws SQLException;

    Equipment findByCode(String equipmentCode) throws SQLException;

    // Legacy single-day availability method.
    int getAvailableQuantity(
            int equipmentId,
            LocalDate reservationDate,
            LocalTime startTime,
            LocalTime endTime
    ) throws SQLException;

    // Equipment availability using its independent borrowing period.
    int getAvailableQuantity(
            int equipmentId,
            LocalDate equipmentBorrowDate,
            LocalTime equipmentBorrowTime,
            LocalDate returnDate,
            LocalTime returnTime
    ) throws SQLException;

    boolean addEquipment(Equipment equipment) throws SQLException;

    boolean updateEquipment(Equipment equipment) throws SQLException;

    boolean deleteEquipment(int equipmentId) throws SQLException;

    // Admin status toggle (Active / Inactive) without deleting history.
    boolean updateStatus(int equipmentId, String status) throws SQLException;

    // True when any reservation item references this equipment.
    boolean isReferencedByReservation(int equipmentId) throws SQLException;

    // Quantity committed to Pending/Approved reservations (never released).
    int getCommittedQuantity(int equipmentId) throws SQLException;

    /**
     * Stock the student can still borrow, for any date.
     * total_quantity minus every Pending/Approved quantity in reservationitem.
     * Rejected and Cancelled rows release their stock automatically.
     * Returns 0 when the item is missing, inactive or fully committed.
     */
    int getAvailableStock(int equipmentId) throws SQLException;
}

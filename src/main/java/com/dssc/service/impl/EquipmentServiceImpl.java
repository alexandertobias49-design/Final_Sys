
package com.dssc.service.impl;

import com.dssc.dao.EquipmentDAO;
import com.dssc.model.Equipment;
import com.dssc.service.EquipmentService;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class EquipmentServiceImpl implements EquipmentService {

    private final EquipmentDAO equipmentDAO;

    public EquipmentServiceImpl(EquipmentDAO equipmentDAO) {
        this.equipmentDAO = Objects.requireNonNull(
                equipmentDAO,
                "equipmentDAO must not be null"
        );
    }

    @Override
    public List<Equipment> getAllEquipment() {
        try {
            return equipmentDAO.getAllEquipment();
        } catch (SQLException e) {
            System.err.println(
                    "Error retrieving equipment: " + e.getMessage()
            );
            return Collections.emptyList();
        }
    }

    @Override
    public Equipment findById(int equipmentId) {
        try {
            return equipmentDAO.findById(equipmentId);
        } catch (SQLException e) {
            System.err.println(
                    "Error finding equipment by ID: " + e.getMessage()
            );
            return null;
        }
    }

    @Override
    public Equipment findByCode(String equipmentCode) {
        try {
            return equipmentDAO.findByCode(equipmentCode);
        } catch (SQLException e) {
            System.err.println(
                    "Error finding equipment by code: " + e.getMessage()
            );
            return null;
        }
    }

    // --------------------------------------------------
    // LEGACY SINGLE-DAY AVAILABILITY
    // --------------------------------------------------

    @Override
    public int getAvailableQuantity(
            int equipmentId,
            LocalDate reservationDate,
            LocalTime startTime,
            LocalTime endTime
    ) {
        try {
            return equipmentDAO.getAvailableQuantity(
                    equipmentId,
                    reservationDate,
                    startTime,
                    endTime
            );
        } catch (SQLException e) {
            System.err.println(
                    "Error checking equipment availability: "
                            + e.getMessage()
            );
            return 0;
        }
    }

    // --------------------------------------------------
    // NEW EQUIPMENT BORROWING-PERIOD AVAILABILITY
    // --------------------------------------------------

    @Override
    public int getAvailableQuantity(
            int equipmentId,
            LocalDate equipmentBorrowDate,
            LocalTime equipmentBorrowTime,
            LocalDate returnDate,
            LocalTime returnTime
    ) {
        try {
            return equipmentDAO.getAvailableQuantity(
                    equipmentId,
                    equipmentBorrowDate,
                    equipmentBorrowTime,
                    returnDate,
                    returnTime
            );
        } catch (SQLException e) {
            System.err.println(
                    "Error checking equipment borrowing-period availability: "
                            + e.getMessage()
            );
            return 0;
        }
    }

    // --------------------------------------------------
    // EQUIPMENT MANAGEMENT
    // --------------------------------------------------

    @Override
    public boolean addEquipment(Equipment equipment) {
        try {
            return equipmentDAO.addEquipment(equipment);
        } catch (SQLException e) {
            System.err.println(
                    "Error adding equipment: " + e.getMessage()
            );
            return false;
        }
    }

    @Override
    public boolean updateEquipment(Equipment equipment) {
        try {
            return equipmentDAO.updateEquipment(equipment);
        } catch (SQLException e) {
            System.err.println(
                    "Error updating equipment: " + e.getMessage()
            );
            return false;
        }
    }

    @Override
    public boolean deleteEquipment(int equipmentId) {
        try {
            return equipmentDAO.deleteEquipment(equipmentId);
        } catch (SQLException e) {
            System.err.println(
                    "Error deleting equipment: " + e.getMessage()
            );
            return false;
        }
    }

    @Override
    public int getAvailableStock(int equipmentId) {
        try {
            return equipmentDAO.getAvailableStock(equipmentId);
        } catch (SQLException e) {
            System.err.println(
                    "Error reading equipment stock: " + e.getMessage()
            );
            return 0;
        }
    }
}

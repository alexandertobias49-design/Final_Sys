
package com.dssc.dao.impl;

import com.dssc.dao.EquipmentDAO;
import com.dssc.database.DatabaseConnection;
import com.dssc.model.Equipment;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Date;
import java.sql.Time;
import java.util.ArrayList;
import java.util.List;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public class EquipmentDAOImpl implements EquipmentDAO {

    @Override
    public List<Equipment> getAllEquipment() throws SQLException {

        List<Equipment> equipmentList = new ArrayList<>();

        String sql = """
                SELECT e.equipment_id,
                       e.equipment_code,
                       e.equipment_name,
                       e.category_id,
                       ec.category_name,
                       e.description,
                       e.image_path,
                       e.total_quantity,
                       e.equipment_status
                FROM equipment e
                JOIN equipmentcategory ec
                    ON e.category_id = ec.category_id
                ORDER BY e.equipment_name ASC
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                equipmentList.add(mapResultSet(resultSet));
            }
        }

        return equipmentList;
    }

    @Override
    public Equipment findById(int equipmentId) throws SQLException {

        String sql = """
                SELECT e.equipment_id,
                       e.equipment_code,
                       e.equipment_name,
                       e.category_id,
                       ec.category_name,
                       e.description,
                       e.image_path,
                       e.total_quantity,
                       e.equipment_status
                FROM equipment e
                JOIN equipmentcategory ec
                    ON e.category_id = ec.category_id
                WHERE e.equipment_id = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, equipmentId);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapResultSet(resultSet);
                }
            }
        }

        return null;
    }

    @Override
    public Equipment findByCode(String equipmentCode) throws SQLException {

        String sql = """
                SELECT e.equipment_id,
                       e.equipment_code,
                       e.equipment_name,
                       e.category_id,
                       ec.category_name,
                       e.description,
                       e.image_path,
                       e.total_quantity,
                       e.equipment_status
                FROM equipment e
                JOIN equipmentcategory ec
                    ON e.category_id = ec.category_id
                WHERE e.equipment_code = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, equipmentCode);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapResultSet(resultSet);
                }
            }
        }

        return null;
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
    ) throws SQLException {

        return getAvailableQuantity(
                equipmentId,
                reservationDate,
                startTime,
                reservationDate,
                endTime
        );
    }

    // --------------------------------------------------
    // EQUIPMENT BORROWING-PERIOD AVAILABILITY
    // --------------------------------------------------

    @Override
    public int getAvailableQuantity(
            int equipmentId,
            LocalDate equipmentBorrowDate,
            LocalTime equipmentBorrowTime,
            LocalDate returnDate,
            LocalTime returnTime
    ) throws SQLException {

        if (equipmentId <= 0
                || equipmentBorrowDate == null
                || equipmentBorrowTime == null
                || returnDate == null
                || returnTime == null) {
            return 0;
        }

        LocalDateTime requestedBorrow = LocalDateTime.of(
                equipmentBorrowDate,
                equipmentBorrowTime
        );

        LocalDateTime requestedReturn = LocalDateTime.of(
                returnDate,
                returnTime
        );

        if (!requestedBorrow.isBefore(requestedReturn)) {
            return 0;
        }

        String equipmentSql = """
                SELECT total_quantity, equipment_status
                FROM equipment
                WHERE equipment_id = ?
                """;

        /*
         * Overlapping borrowing periods come from the normalized
         * equipment_reservation child table. Pending and Approved rows hold
         * stock; Rejected and Cancelled rows release it automatically.
         */
        String reservedSql = """
                SELECT COALESCE(SUM(ri.quantity), 0)
                FROM reservationitem ri
                JOIN equipment_reservation er
                    ON er.reservation_id = ri.equipment_reservation_id
                JOIN reservation r
                    ON r.reservation_id = er.reservation_id
                WHERE ri.equipment_id = ?
                  AND r.reservation_status IN ('Pending', 'Approved')
                  AND TIMESTAMP(er.borrow_date, er.borrow_time) < TIMESTAMP(?, ?)
                  AND TIMESTAMP(er.return_date, er.return_time) > TIMESTAMP(?, ?)
                """;

        try (Connection connection = DatabaseConnection.getConnection()) {

            int totalQuantity;
            String status;

            // Get equipment quantity and status.
            try (PreparedStatement statement =
                         connection.prepareStatement(equipmentSql)) {

                statement.setInt(1, equipmentId);

                try (ResultSet resultSet = statement.executeQuery()) {

                    if (!resultSet.next()) {
                        return 0;
                    }

                    totalQuantity =
                            resultSet.getInt("total_quantity");

                    status =
                            resultSet.getString("equipment_status");
                }
            }

            if (!"Active".equalsIgnoreCase(status)
                    || totalQuantity <= 0) {
                return 0;
            }

            int reservedQuantity;

            try (PreparedStatement statement =
                         connection.prepareStatement(reservedSql)) {

                statement.setInt(1, equipmentId);

                // Requested return datetime.
                statement.setDate(
                        2,
                        Date.valueOf(returnDate)
                );

                statement.setTime(
                        3,
                        Time.valueOf(returnTime)
                );

                // Requested borrow datetime.
                statement.setDate(
                        4,
                        Date.valueOf(equipmentBorrowDate)
                );

                statement.setTime(
                        5,
                        Time.valueOf(equipmentBorrowTime)
                );

                try (ResultSet resultSet = statement.executeQuery()) {
                    reservedQuantity = resultSet.next()
                            ? resultSet.getInt(1)
                            : 0;
                }
            }

            return Math.max(
                    0,
                    totalQuantity - reservedQuantity
            );
        }
    }

    // --------------------------------------------------
    // EQUIPMENT MANAGEMENT
    // --------------------------------------------------

    @Override
    public boolean addEquipment(Equipment equipment) throws SQLException {

        String sql = """
                INSERT INTO equipment
                (
                    equipment_code,
                    equipment_name,
                    category_id,
                    description,
                    image_path,
                    total_quantity,
                    equipment_status
                )
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, equipment.getEquipmentCode());
            statement.setString(2, equipment.getEquipmentName());
            statement.setInt(3, equipment.getCategoryId());
            statement.setString(4, equipment.getDescription());
            statement.setString(5, equipment.getImagePath());
            statement.setInt(6, equipment.getTotalQuantity());
            statement.setString(7, equipment.getEquipmentStatus());

            return statement.executeUpdate() > 0;
        }
    }

    @Override
    public boolean updateEquipment(Equipment equipment) throws SQLException {

        String sql = """
                UPDATE equipment
                SET equipment_code = ?,
                    equipment_name = ?,
                    category_id = ?,
                    description = ?,
                    image_path = ?,
                    total_quantity = ?,
                    equipment_status = ?
                WHERE equipment_id = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, equipment.getEquipmentCode());
            statement.setString(2, equipment.getEquipmentName());
            statement.setInt(3, equipment.getCategoryId());
            statement.setString(4, equipment.getDescription());
            statement.setString(5, equipment.getImagePath());
            statement.setInt(6, equipment.getTotalQuantity());
            statement.setString(7, equipment.getEquipmentStatus());
            statement.setInt(8, equipment.getEquipmentId());

            return statement.executeUpdate() > 0;
        }
    }

    @Override
    public boolean deleteEquipment(int equipmentId) throws SQLException {

        String sql = """
                DELETE FROM equipment
                WHERE equipment_id = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, equipmentId);

            return statement.executeUpdate() > 0;
        }
    }

    @Override
    public boolean updateStatus(int equipmentId, String status) throws SQLException {
        String sql = "UPDATE equipment SET equipment_status = ? WHERE equipment_id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status);
            statement.setInt(2, equipmentId);
            return statement.executeUpdate() > 0;
        }
    }

    @Override
    public boolean isReferencedByReservation(int equipmentId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM reservationitem WHERE equipment_id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, equipmentId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() && resultSet.getInt(1) > 0;
            }
        }
    }

    /**
     * Quantity already promised to Pending/Approved reservations. Used by the
     * admin equipment form so total stock can never drop below the committed
     * amount.
     */
    @Override
    public int getCommittedQuantity(int equipmentId) throws SQLException {
        String sql = """
                SELECT COALESCE(SUM(ri.quantity), 0)
                FROM reservationitem ri
                JOIN equipment_reservation er
                    ON er.reservation_id = ri.equipment_reservation_id
                JOIN reservation r ON r.reservation_id = er.reservation_id
                WHERE ri.equipment_id = ?
                  AND r.reservation_status IN ('Pending', 'Approved')
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, equipmentId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? resultSet.getInt(1) : 0;
            }
        }
    }

    /**
     * Stock left for ANY date: total_quantity minus every Pending/Approved
     * quantity. The card and the details page use this number, so a fully
     * committed item shows as Unavailable even when the reservation is on
     * another date. Nothing is stored twice and nothing is deducted, so a
     * rejected or cancelled row gives the stock back at once.
     */
    @Override
    public int getAvailableStock(int equipmentId) throws SQLException {

        if (equipmentId <= 0) {
            return 0;
        }

        String sql = """
                SELECT e.total_quantity,
                       e.equipment_status,
                       COALESCE((
                           SELECT SUM(ri.quantity)
                           FROM reservationitem ri
                           JOIN equipment_reservation er
                               ON er.reservation_id = ri.equipment_reservation_id
                           JOIN reservation r
                               ON r.reservation_id = er.reservation_id
                           WHERE ri.equipment_id = e.equipment_id
                             AND r.reservation_status IN ('Pending', 'Approved')
                       ), 0) AS committed
                FROM equipment e
                WHERE e.equipment_id = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, equipmentId);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (!resultSet.next()) {
                    return 0;
                }

                if (!"Active".equalsIgnoreCase(
                        resultSet.getString("equipment_status"))) {
                    return 0;
                }

                int total = resultSet.getInt("total_quantity");
                int committed = resultSet.getInt("committed");

                return Math.max(0, total - committed);
            }
        }
    }

    // --------------------------------------------------
    // RESULT MAPPING
    // --------------------------------------------------

    private Equipment mapResultSet(ResultSet resultSet)
            throws SQLException {

        return new Equipment(
                resultSet.getInt("equipment_id"),
                resultSet.getString("equipment_code"),
                resultSet.getString("equipment_name"),
                resultSet.getInt("category_id"),
                resultSet.getString("category_name"),
                resultSet.getString("description"),
                resultSet.getString("image_path"),
                resultSet.getInt("total_quantity"),
                resultSet.getString("equipment_status")
        );
    }
}

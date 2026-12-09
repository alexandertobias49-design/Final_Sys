package com.dssc.dao.impl;

import com.dssc.dao.AdminDAO;
import com.dssc.database.DatabaseConnection;
import com.dssc.model.DashboardStatistics;
import com.dssc.model.LookupItem;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Admin SQL queries.
 *
 * Tables read:
 *   user, classroom, equipment, reservation       (dashboard counters)
 *   building, classroomcategory, equipmentcategory (combo boxes)
 *   classroom_reservation, equipment_reservation,
 *   reservationitem                                (approval re-check)
 */
public class AdminDAOImpl implements AdminDAO {

    @Override
    public DashboardStatistics getStatistics() throws SQLException {

        DashboardStatistics statistics = new DashboardStatistics();

        String sql = """
                SELECT
                    (SELECT COUNT(*) FROM user WHERE role_id IN (1, 2)) AS total_users,
                    (SELECT COUNT(*) FROM classroom)                    AS total_classrooms,
                    (SELECT COUNT(*) FROM equipment)                     AS total_equipment,
                    (SELECT COUNT(*) FROM reservation WHERE reservation_status = 'Pending')  AS pending,
                    (SELECT COUNT(*) FROM reservation WHERE reservation_status = 'Approved') AS approved,
                    (SELECT COUNT(*) FROM reservation WHERE reservation_status = 'Rejected') AS rejected
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            if (resultSet.next()) {
                statistics.setTotalUsers(resultSet.getInt("total_users"));
                statistics.setTotalClassrooms(resultSet.getInt("total_classrooms"));
                statistics.setTotalEquipment(resultSet.getInt("total_equipment"));
                statistics.setPendingReservations(resultSet.getInt("pending"));
                statistics.setApprovedReservations(resultSet.getInt("approved"));
                statistics.setRejectedReservations(resultSet.getInt("rejected"));
            }
        }

        return statistics;
    }

    @Override
    public List<LookupItem> getBuildings() throws SQLException {
        return lookup("SELECT building_id, building_name FROM building ORDER BY building_name");
    }

    @Override
    public List<LookupItem> getClassroomCategories() throws SQLException {
        return lookup("""
                SELECT category_id, category_name FROM classroomcategory
                ORDER BY category_name
                """);
    }

    @Override
    public List<LookupItem> getEquipmentCategories() throws SQLException {
        return lookup("""
                SELECT category_id, category_name FROM equipmentcategory
                ORDER BY category_name
                """);
    }

    private List<LookupItem> lookup(String sql) throws SQLException {
        List<LookupItem> items = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                items.add(new LookupItem(resultSet.getInt(1), resultSet.getString(2)));
            }
        }
        return items;
    }

    /**
     * Approval guard. A classroom reservation conflicts when another Pending or
     * Approved record overlaps the same room and time. An equipment
     * reservation conflicts when the sum of other active quantities would
     * exceed total_quantity. The record under review is always excluded.
     */
    @Override
    public boolean isStillAvailable(int reservationId) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            return isStillAvailable(connection, reservationId);
        }
    }

    /**
     * Same guard, read through the caller's approval transaction so the
     * re-check and the status change stay one atomic step.
     */
    @Override
    public boolean isStillAvailable(Connection connection, int reservationId)
            throws SQLException {

        if (connection == null) {
            return false;
        }

        String typeSql = "SELECT reservation_type FROM reservation WHERE reservation_id = ?";
        String type;
        try (PreparedStatement statement = connection.prepareStatement(typeSql)) {
            statement.setInt(1, reservationId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return false;
                }
                type = resultSet.getString(1);
            }
        }

        if ("Classroom".equalsIgnoreCase(type)) {
            String sql = """
                    SELECT COUNT(*)
                    FROM classroom_reservation target
                    JOIN classroom_reservation other
                      ON other.classroom_id = target.classroom_id
                     AND other.reservation_date = target.reservation_date
                     AND other.start_time < target.end_time
                     AND other.end_time > target.start_time
                     AND other.reservation_id <> target.reservation_id
                    JOIN reservation r ON r.reservation_id = other.reservation_id
                    WHERE target.reservation_id = ?
                      AND r.reservation_status IN ('Pending', 'Approved')
                    """;
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setInt(1, reservationId);
                try (ResultSet resultSet = statement.executeQuery()) {
                    return !(resultSet.next() && resultSet.getInt(1) > 0);
                }
            }
        }

        /*
         * One stock pool for every date, the same rule the booking and the
         * screens use. The record under review is left out of the total, and
         * one row is returned per equipment line that would exceed the stock.
         */
        String sql = """
                SELECT COUNT(*)
                FROM reservationitem target
                JOIN equipment e ON e.equipment_id = target.equipment_id
                WHERE target.equipment_reservation_id = ?
                  AND target.quantity + COALESCE((
                        SELECT SUM(other.quantity)
                        FROM reservationitem other
                        JOIN equipment_reservation oer
                          ON oer.reservation_id = other.equipment_reservation_id
                        JOIN reservation r
                          ON r.reservation_id = oer.reservation_id
                        WHERE other.equipment_id = target.equipment_id
                          AND other.equipment_reservation_id
                              <> target.equipment_reservation_id
                          AND r.reservation_status IN ('Pending', 'Approved')
                      ), 0) > e.total_quantity
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, reservationId);
            try (ResultSet resultSet = statement.executeQuery()) {
                // COUNT(*) always returns one row: the stock is free when that
                // count is zero, meaning no line would exceed it.
                return resultSet.next() && resultSet.getInt(1) == 0;
            }
        }
    }

    /**
     * Locks the inventory rows one reservation holds, inside the caller's
     * approval transaction. A booking that starts at the same moment waits on
     * the same rows, so the two operations cannot interleave.
     */
    @Override
    public void lockReservationResources(Connection connection, int reservationId)
            throws SQLException {

        if (connection == null) {
            return;
        }

        String classroomSql = """
                SELECT classroom_id
                FROM classroom
                WHERE classroom_id IN (
                    SELECT classroom_id
                    FROM classroom_reservation
                    WHERE reservation_id = ?
                )
                FOR UPDATE
                """;
        try (PreparedStatement statement = connection.prepareStatement(classroomSql)) {
            statement.setInt(1, reservationId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    // Reading the row is enough: FOR UPDATE holds the lock to commit.
                }
            }
        }

        String equipmentSql = """
                SELECT equipment_id
                FROM equipment
                WHERE equipment_id IN (
                    SELECT ri.equipment_id
                    FROM reservationitem ri
                    JOIN equipment_reservation er
                      ON er.reservation_id = ri.equipment_reservation_id
                    WHERE er.reservation_id = ?
                )
                ORDER BY equipment_id
                FOR UPDATE
                """;
        try (PreparedStatement statement = connection.prepareStatement(equipmentSql)) {
            statement.setInt(1, reservationId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    // Reading the row is enough: FOR UPDATE holds the lock to commit.
                }
            }
        }
    }
}

package com.dssc.dao.impl;

import com.dssc.dao.StudentDashboardDAO;
import com.dssc.database.DatabaseConnection;
import com.dssc.model.Reservation;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * Dashboard queries for the student/faculty home screen.
 *
 * Tables read: classroom, equipment, reservation,
 *              classroom_reservation, equipment_reservation, reservationitem
 *
 * Pending and Approved reservations are the ones that hold a resource, so the
 * "used" counters only count those. Everything is read live from MySQL.
 */
public class StudentDashboardDAOImpl implements StudentDashboardDAO {

    @Override
    public int getAvailableClassroomsCount() throws SQLException {
        String sql = "SELECT COUNT(*) FROM classroom WHERE classroom_status = 'Active'";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            return resultSet.next() ? resultSet.getInt(1) : 0;
        }
    }

    @Override
    public int getAvailableEquipmentCount() throws SQLException {
        String sql = "SELECT COALESCE(SUM(total_quantity), 0) FROM equipment "
                + "WHERE equipment_status = 'Active'";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            return resultSet.next() ? resultSet.getInt(1) : 0;
        }
    }

    @Override
    public int getPendingReservationsCount(int userId) throws SQLException {
        return countForUser(userId, "Pending");
    }

    @Override
    public int getApprovedReservationsCount(int userId) throws SQLException {
        return countForUser(userId, "Approved");
    }

    @Override
    public int getRejectedReservationsCount(int userId) throws SQLException {
        return countForUser(userId, "Rejected");
    }

    private int countForUser(int userId, String status) throws SQLException {
        String sql = "SELECT COUNT(*) FROM reservation WHERE user_id = ? AND reservation_status = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            statement.setString(2, status);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? resultSet.getInt(1) : 0;
            }
        }
    }

    @Override
    public int getUsedClassroomsCount() throws SQLException {
        // Distinct rooms that currently have an approved classroom booking.
        String sql = """
                SELECT COUNT(DISTINCT cr.classroom_id)
                FROM classroom_reservation cr
                JOIN reservation r ON r.reservation_id = cr.reservation_id
                WHERE r.reservation_status = 'Approved'
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            return resultSet.next() ? resultSet.getInt(1) : 0;
        }
    }

    @Override
    public int getUsedEquipmentCount() throws SQLException {
        // Total approved equipment quantity across all reservations.
        String sql = """
                SELECT COALESCE(SUM(ri.quantity), 0)
                FROM reservationitem ri
                JOIN equipment_reservation er
                    ON er.reservation_id = ri.equipment_reservation_id
                JOIN reservation r ON r.reservation_id = er.reservation_id
                WHERE r.reservation_status = 'Approved'
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            return resultSet.next() ? resultSet.getInt(1) : 0;
        }
    }

    @Override
    public List<Reservation> getRecentReservations(int userId, int limit) throws SQLException {

        List<Reservation> reservations = new ArrayList<>();
        String sql = """
                SELECT v.*
                FROM v_reservation_overview v
                WHERE v.user_id = ?
                ORDER BY v.created_at DESC, v.reservation_id DESC
                LIMIT ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, userId);
            statement.setInt(2, Math.max(1, limit));

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    reservations.add(mapResultSet(resultSet));
                }
            }
        }
        return reservations;
    }

    private Reservation mapResultSet(ResultSet resultSet) throws SQLException {

        Date reservationDate = resultSet.getDate("reservation_date");
        Time startTime = resultSet.getTime("start_time");
        Time endTime = resultSet.getTime("end_time");
        Timestamp createdAt = resultSet.getTimestamp("created_at");
        Timestamp updatedAt = resultSet.getTimestamp("updated_at");
        Timestamp reviewedAt = resultSet.getTimestamp("reviewed_at");
        int reviewedByValue = resultSet.getInt("reviewed_by");

        Reservation reservation = new Reservation(
                resultSet.getInt("reservation_id"),
                resultSet.getString("reservation_code"),
                resultSet.getInt("user_id"),
                resultSet.getString("user_name"),
                nullableInt(resultSet, "classroom_id"),
                resultSet.getString("classroom_name"),
                reservationDate != null ? reservationDate.toLocalDate() : null,
                startTime != null ? startTime.toLocalTime() : null,
                endTime != null ? endTime.toLocalTime() : null,
                resultSet.getString("reservation_status"),
                resultSet.getString("admin_remarks"),
                createdAt != null ? createdAt.toLocalDateTime() : null,
                updatedAt != null ? updatedAt.toLocalDateTime() : null,
                resultSet.wasNull() ? null : reviewedByValue,
                resultSet.getString("reviewer_name"),
                reviewedAt != null ? reviewedAt.toLocalDateTime() : null);

        reservation.setReservationType(resultSet.getString("reservation_type"));
        reservation.setPurpose(resultSet.getString("purpose"));
        reservation.setUserRole(resultSet.getString("user_role"));
        reservation.setUserSchoolId(resultSet.getString("user_school_id"));

        Date borrowDate = resultSet.getDate("borrow_date");
        Time borrowTime = resultSet.getTime("borrow_time");
        Date returnDate = resultSet.getDate("return_date");
        Time returnTime = resultSet.getTime("return_time");
        reservation.setEquipmentBorrowDate(borrowDate != null ? borrowDate.toLocalDate() : null);
        reservation.setEquipmentBorrowTime(borrowTime != null ? borrowTime.toLocalTime() : null);
        reservation.setReturnDate(returnDate != null ? returnDate.toLocalDate() : null);
        reservation.setReturnTime(returnTime != null ? returnTime.toLocalTime() : null);

        return reservation;
    }

    private Integer nullableInt(ResultSet resultSet, String column) throws SQLException {
        int value = resultSet.getInt(column);
        return resultSet.wasNull() ? null : value;
    }

    @Override
    public List<String> getReservationEquipmentNames(int reservationId) throws SQLException {
        List<String> equipmentNames = new ArrayList<>();
        String sql = """
                SELECT e.equipment_name
                FROM reservationitem ri
                JOIN equipment e ON e.equipment_id = ri.equipment_id
                WHERE ri.equipment_reservation_id = ?
                ORDER BY e.equipment_name
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, reservationId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    equipmentNames.add(resultSet.getString("equipment_name"));
                }
            }
        }
        return equipmentNames;
    }
}

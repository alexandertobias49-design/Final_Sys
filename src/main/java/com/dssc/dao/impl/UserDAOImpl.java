package com.dssc.dao.impl;

import com.dssc.dao.UserDAO;
import com.dssc.database.DatabaseConnection;
import com.dssc.model.User;
import com.dssc.model.UserFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * SQL access for the user table.
 *
 * Tables: user (PK user_id, FK role_id -> role)
 * Columns: full_name, school_id, email, password (PBKDF2 hash), role_id, account_status
 *
 * Used by login, registration and the admin Manage Users screen.
 */
public class UserDAOImpl implements UserDAO {

    private static final String SELECT_USER = """
            SELECT user_id, full_name, school_id, email, password,
                   role_id, account_status, created_at
            FROM user
            """;

    @Override
    public boolean isSchoolIdExists(String schoolId) throws SQLException {
        return exists("SELECT COUNT(*) FROM user WHERE school_id = ?", schoolId);
    }

    @Override
    public boolean isEmailExists(String email) throws SQLException {
        return exists("SELECT COUNT(*) FROM user WHERE email = ?", email);
    }

    private boolean exists(String sql, String value) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, value);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() && resultSet.getInt(1) > 0;
            }
        }
    }

    @Override
    public boolean registerUser(User user) throws SQLException {
        String sql = """
                INSERT INTO user (full_name, school_id, email, password, role_id, account_status)
                VALUES (?, ?, ?, ?, ?, ?)
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, user.getFullName());
            statement.setString(2, user.getSchoolId());
            statement.setString(3, user.getEmail());
            statement.setString(4, user.getPassword());
            statement.setInt(5, user.getRoleId());
            statement.setString(6, user.getAccountStatus());
            return statement.executeUpdate() > 0;
        }
    }

    @Override
    public User findByIdentifier(String identifier) throws SQLException {
        String sql = SELECT_USER + " WHERE school_id = ? OR email = ? LIMIT 1";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, identifier);
            statement.setString(2, identifier);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? mapResultSet(resultSet) : null;
            }
        }
    }

    @Override
    public List<User> findAllUsers() throws SQLException {
        List<User> users = new ArrayList<>();
        String sql = SELECT_USER + " ORDER BY full_name ASC";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                users.add(mapResultSet(resultSet));
            }
        }
        return users;
    }

    @Override
    public boolean updateStatus(int userId, String status) throws SQLException {
        String sql = "UPDATE user SET account_status = ? WHERE user_id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status);
            statement.setInt(2, userId);
            return statement.executeUpdate() > 0;
        }
    }

    @Override
    public boolean updatePassword(int userId, String hashedPassword) throws SQLException {
        String sql = "UPDATE user SET password = ? WHERE user_id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, hashedPassword);
            statement.setInt(2, userId);
            return statement.executeUpdate() > 0;
        }
    }

    /**
     * Every row becomes the subclass that matches its role id, so the rest of
     * the application receives a StudentUser, FacultyUser or AdminUser.
     */
    private User mapResultSet(ResultSet resultSet) throws SQLException {
        Timestamp createdAt = resultSet.getTimestamp("created_at");
        return UserFactory.fromRecord(
                resultSet.getInt("user_id"),
                resultSet.getString("full_name"),
                resultSet.getString("school_id"),
                resultSet.getString("email"),
                resultSet.getString("password"),
                resultSet.getInt("role_id"),
                resultSet.getString("account_status"),
                createdAt != null ? createdAt.toLocalDateTime() : null);
    }
}


package com.dssc.dao.impl;

import com.dssc.dao.ClassroomDAO;
import com.dssc.database.DatabaseConnection;
import com.dssc.model.Classroom;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ClassroomDAOImpl implements ClassroomDAO {

    @Override
    public List<Classroom> getAllClassrooms() throws SQLException {

        List<Classroom> classrooms = new ArrayList<>();

        String sql = """
                SELECT c.classroom_id,
                       c.classroom_code,
                       c.classroom_name,
                       c.category_id,
                       cc.category_name,
                       c.building_id,
                       b.building_name,
                       c.capacity,
                       c.description,
                       c.image_path,
                       c.classroom_status
                FROM classroom c
                JOIN classroomcategory cc
                    ON c.category_id = cc.category_id
                JOIN building b
                    ON c.building_id = b.building_id
                ORDER BY c.classroom_name ASC
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                classrooms.add(mapResultSet(resultSet));
            }
        }

        return classrooms;
    }

    @Override
    public Classroom findById(int classroomId) throws SQLException {

        String sql = """
                SELECT c.classroom_id,
                       c.classroom_code,
                       c.classroom_name,
                       c.category_id,
                       cc.category_name,
                       c.building_id,
                       b.building_name,
                       c.capacity,
                       c.description,
                       c.image_path,
                       c.classroom_status
                FROM classroom c
                JOIN classroomcategory cc
                    ON c.category_id = cc.category_id
                JOIN building b
                    ON c.building_id = b.building_id
                WHERE c.classroom_id = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, classroomId);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapResultSet(resultSet);
                }
            }
        }

        return null;
    }

    @Override
    public Classroom findByCode(String classroomCode) throws SQLException {

        String sql = """
                SELECT c.classroom_id,
                       c.classroom_code,
                       c.classroom_name,
                       c.category_id,
                       cc.category_name,
                       c.building_id,
                       b.building_name,
                       c.capacity,
                       c.description,
                       c.image_path,
                       c.classroom_status
                FROM classroom c
                JOIN classroomcategory cc
                    ON c.category_id = cc.category_id
                JOIN building b
                    ON c.building_id = b.building_id
                WHERE c.classroom_code = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, classroomCode);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapResultSet(resultSet);
                }
            }
        }

        return null;
    }

    @Override
    public boolean addClassroom(Classroom classroom) throws SQLException {

        String sql = """
                INSERT INTO classroom
                (classroom_code, classroom_name, category_id,
                 building_id, capacity, description, image_path, classroom_status)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, classroom.getClassroomCode());
            statement.setString(2, classroom.getClassroomName());
            statement.setInt(3, classroom.getCategoryId());
            statement.setInt(4, classroom.getBuildingId());
            statement.setInt(5, classroom.getCapacity());
            statement.setString(6, classroom.getDescription());
            statement.setString(7, classroom.getImagePath());
            statement.setString(8, classroom.getClassroomStatus());

            return statement.executeUpdate() > 0;
        }
    }

    @Override
    public boolean updateClassroom(Classroom classroom) throws SQLException {

        String sql = """
                UPDATE classroom
                SET classroom_code = ?,
                    classroom_name = ?,
                    category_id = ?,
                    building_id = ?,
                    capacity = ?,
                    description = ?,
                    image_path = ?,
                    classroom_status = ?
                WHERE classroom_id = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, classroom.getClassroomCode());
            statement.setString(2, classroom.getClassroomName());
            statement.setInt(3, classroom.getCategoryId());
            statement.setInt(4, classroom.getBuildingId());
            statement.setInt(5, classroom.getCapacity());
            statement.setString(6, classroom.getDescription());
            statement.setString(7, classroom.getImagePath());
            statement.setString(8, classroom.getClassroomStatus());
            statement.setInt(9, classroom.getClassroomId());

            return statement.executeUpdate() > 0;
        }
    }

    @Override
    public boolean deleteClassroom(int classroomId) throws SQLException {

        String sql = "DELETE FROM classroom WHERE classroom_id = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, classroomId);

            return statement.executeUpdate() > 0;
        }
    }

    @Override
    public boolean updateStatus(int classroomId, String status) throws SQLException {
        String sql = "UPDATE classroom SET classroom_status = ? WHERE classroom_id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status);
            statement.setInt(2, classroomId);
            return statement.executeUpdate() > 0;
        }
    }

    @Override
    public boolean isReferencedByReservation(int classroomId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM classroom_reservation WHERE classroom_id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, classroomId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() && resultSet.getInt(1) > 0;
            }
        }
    }

    private Classroom mapResultSet(ResultSet resultSet) throws SQLException {

        return new Classroom(
                resultSet.getInt("classroom_id"),
                resultSet.getString("classroom_code"),
                resultSet.getString("classroom_name"),
                resultSet.getInt("category_id"),
                resultSet.getString("category_name"),
                resultSet.getInt("building_id"),
                resultSet.getString("building_name"),
                resultSet.getInt("capacity"),
                resultSet.getString("description"),
                resultSet.getString("image_path"),
                resultSet.getString("classroom_status")
        );
    }
}

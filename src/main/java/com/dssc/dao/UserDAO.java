package com.dssc.dao;

import com.dssc.model.User;

import java.sql.SQLException;
import java.util.List;

/**
 * Account persistence. Implemented by UserDAOImpl.
 * Used by RegistrationServiceImpl, LoginServiceImpl and AdminUserService.
 */
public interface UserDAO {

    // Registration
    boolean isSchoolIdExists(String schoolId) throws SQLException;

    boolean isEmailExists(String email) throws SQLException;

    boolean registerUser(User user) throws SQLException;

    // Login
    User findByIdentifier(String identifier) throws SQLException;

    // Admin user management
    List<User> findAllUsers() throws SQLException;

    boolean updateStatus(int userId, String status) throws SQLException;

    // Password upgrade / administrative reset (stores an already-hashed value)
    boolean updatePassword(int userId, String hashedPassword) throws SQLException;
}

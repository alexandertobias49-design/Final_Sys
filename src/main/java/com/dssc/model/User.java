package com.dssc.model;

import java.time.LocalDateTime;

/**
 * Concrete user model used by the login, registration, session and DAO code.
 *
 * It keeps the previous public API unchanged — same two constructors, same
 * getters and setters — but now inherits the data contract from
 * {@link UserBase} and only supplies its account type.
 */
public class User extends UserBase {

    // Constructor for new registration
    public User(String fullName, String schoolId, String email,
                String password, int roleId) {
        super(fullName, schoolId, email, password, roleId);
    }

    // Constructor for existing user records
    public User(int userId, String fullName, String schoolId,
                String email, String password, int roleId,
                String status, LocalDateTime createdAt) {
        super(userId, fullName, schoolId, email, password,
                roleId, status, createdAt);
    }

    @Override
    public String getUserType() {
        return "User";
    }
}

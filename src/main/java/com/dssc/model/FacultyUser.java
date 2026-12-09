package com.dssc.model;

import java.time.LocalDateTime;

/**
 * Faculty account specialization.
 *
 * Inherits every constructor, getter and setter from {@link User} and only
 * changes the account type it reports.
 */
public class FacultyUser extends User {

    public FacultyUser(String fullName, String schoolId, String email,
                       String password, int roleId) {
        super(fullName, schoolId, email, password, roleId);
    }

    public FacultyUser(int userId, String fullName, String schoolId,
                       String email, String password, int roleId,
                       String status, LocalDateTime createdAt) {
        super(userId, fullName, schoolId, email, password,
                roleId, status, createdAt);
    }

    @Override
    public String getUserType() {
        return "Faculty";
    }

    /** Faculty book classrooms and borrow equipment like students. */
    @Override
    public boolean canReserveResources() {
        return true;
    }
}

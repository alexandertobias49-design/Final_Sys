package com.dssc.model;

import java.time.LocalDateTime;

/**
 * Admin account specialization.
 *
 * Inherits every constructor, getter and setter from {@link User} and only
 * changes the account type it reports.
 */
public class AdminUser extends User {

    public AdminUser(String fullName, String schoolId, String email,
                     String password, int roleId) {
        super(fullName, schoolId, email, password, roleId);
    }

    public AdminUser(int userId, String fullName, String schoolId,
                     String email, String password, int roleId,
                     String status, LocalDateTime createdAt) {
        super(userId, fullName, schoolId, email, password,
                roleId, status, createdAt);
    }

    @Override
    public String getUserType() {
        return "Admin";
    }

    /** The administrator manages records and does not reserve them. */
    @Override
    public boolean isAdministrator() {
        return true;
    }

    @Override
    public boolean canReserveResources() {
        return false;
    }
}

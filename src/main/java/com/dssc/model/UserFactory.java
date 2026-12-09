package com.dssc.model;

import java.time.LocalDateTime;

/**
 * Builds the concrete account class that belongs to a role id.
 *
 * This is the only place that knows the mapping between `role.role_id` and the
 * Java type, so registration and the DAO never hard-code a subclass:
 *
 *   1 -> StudentUser
 *   2 -> FacultyUser
 *   3 -> AdminUser
 *   anything else -> plain User (an unsupported row still loads instead of
 *                   crashing the login or the Manage Users screen)
 *
 * Because the returned type is {@link User}, every caller keeps working with
 * the parent type while the object it holds is the correct subclass. Calling
 * {@link User#getUserType()} then runs the subclass version (polymorphism).
 */
public final class UserFactory {

    public static final int STUDENT_ROLE_ID = 1;
    public static final int FACULTY_ROLE_ID = 2;
    public static final int ADMIN_ROLE_ID = 3;

    private UserFactory() {
    }

    /** A brand new account; the id and timestamp come from the database. */
    public static User newAccount(String fullName,
                                  String schoolId,
                                  String email,
                                  String password,
                                  int roleId) {

        return switch (roleId) {
            case STUDENT_ROLE_ID -> new StudentUser(
                    fullName, schoolId, email, password, roleId);
            case FACULTY_ROLE_ID -> new FacultyUser(
                    fullName, schoolId, email, password, roleId);
            case ADMIN_ROLE_ID -> new AdminUser(
                    fullName, schoolId, email, password, roleId);
            default -> new User(
                    fullName, schoolId, email, password, roleId);
        };
    }

    /** An account read from the user table. */
    public static User fromRecord(int userId,
                                  String fullName,
                                  String schoolId,
                                  String email,
                                  String password,
                                  int roleId,
                                  String status,
                                  LocalDateTime createdAt) {

        return switch (roleId) {
            case STUDENT_ROLE_ID -> new StudentUser(
                    userId, fullName, schoolId, email, password,
                    roleId, status, createdAt);
            case FACULTY_ROLE_ID -> new FacultyUser(
                    userId, fullName, schoolId, email, password,
                    roleId, status, createdAt);
            case ADMIN_ROLE_ID -> new AdminUser(
                    userId, fullName, schoolId, email, password,
                    roleId, status, createdAt);
            default -> new User(
                    userId, fullName, schoolId, email, password,
                    roleId, status, createdAt);
        };
    }
}

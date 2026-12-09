package com.dssc.model;

import java.time.LocalDateTime;

/**
 * Shared abstract parent of every application user type.
 *
 * Holds the user data contract (identity, credentials, role and status) in one
 * place and extends the {@link AccountType} contract, so a concrete account
 * type only decides what it calls itself and what it is allowed to do.
 *
 * Encapsulation: every field is private. The status can only be moved through
 * the {@link #activate()} and {@link #deactivate()} operations, and callers ask
 * {@link #isActive()} instead of comparing raw status text.
 *
 * Inheritance:
 *   AccountType (abstract class)
 *     -> UserBase (this class, abstract)
 *          -> User
 *               -> StudentUser
 *               -> FacultyUser
 *               -> AdminUser
 */
public abstract class UserBase extends AccountType {

    private int userId;
    private String fullName;
    private String schoolId;
    private String email;
    private String password;
    private int roleId;
    private String accountStatus;
    private LocalDateTime createdAt;

    /** Constructor for a new registration (id and timestamp come from the DB). */
    protected UserBase(String fullName, String schoolId, String email,
                       String password, int roleId) {
        this.fullName = fullName;
        this.schoolId = schoolId;
        this.email = email;
        this.password = password;
        this.roleId = roleId;
        this.accountStatus = AccountStatus.ACTIVE.getLabel();
    }

    /** Constructor for an existing user record. */
    protected UserBase(int userId, String fullName, String schoolId,
                       String email, String password, int roleId,
                       String status, LocalDateTime createdAt) {
        this.userId = userId;
        this.fullName = fullName;
        this.schoolId = schoolId;
        this.email = email;
        this.password = password;
        this.roleId = roleId;
        this.accountStatus = status;
        this.createdAt = createdAt;
    }

    /** The account type this instance represents. */
    @Override
    public abstract String getUserType();

    // ------------------------------------------------------------------
    // Account status (encapsulated state)
    // ------------------------------------------------------------------

    /** True when the account may sign in. */
    public boolean isActive() {
        return AccountStatus.ACTIVE.getLabel().equalsIgnoreCase(accountStatus);
    }

    /** Marks the account as able to sign in. */
    public void activate() {
        this.accountStatus = AccountStatus.ACTIVE.getLabel();
    }

    /** Marks the account as blocked from signing in. */
    public void deactivate() {
        this.accountStatus = AccountStatus.INACTIVE.getLabel();
    }

    // Getters
    public int getUserId() {
        return userId;
    }

    public String getFullName() {
        return fullName;
    }

    public String getSchoolId() {
        return schoolId;
    }

    public String getEmail() {
        return email;
    }

    public String getPassword() {
        return password;
    }

    public int getRoleId() {
        return roleId;
    }

    public String getAccountStatus() {
        return accountStatus;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    // Setters
    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public void setSchoolId(String schoolId) {
        this.schoolId = schoolId;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public void setRoleId(int roleId) {
        this.roleId = roleId;
    }

    /**
     * Kept for records loaded from the database. Application code changes the
     * state through {@link #activate()} and {@link #deactivate()}.
     */
    public void setAccountStatus(String status) {
        this.accountStatus = status;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}

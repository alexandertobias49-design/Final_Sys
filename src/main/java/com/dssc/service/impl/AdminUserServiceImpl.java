package com.dssc.service.impl;

import com.dssc.dao.UserDAO;
import com.dssc.model.AccountStatus;
import com.dssc.model.OperationResult;
import com.dssc.model.User;
import com.dssc.service.AdminUserService;

import java.util.List;

/**
 * Account management used by the admin Manage Users screen.
 * Reads: user table. Writes: user.status only.
 */
public class AdminUserServiceImpl implements AdminUserService {

    private final UserDAO userDAO;

    public AdminUserServiceImpl(UserDAO userDAO) {
        this.userDAO = userDAO;
    }

    @Override
    public List<User> getUsers() {
        try {
            return userDAO.findAllUsers();
        } catch (Exception exception) {
            System.err.println("Unable to load users: " + exception.getMessage());
            return List.of();
        }
    }

    @Override
    public OperationResult setAccountStatus(int userId, String status) {

        // The enum owns the accepted status values, not this service.
        AccountStatus accountStatus = AccountStatus.fromLabel(status);

        if (accountStatus == null) {
            return OperationResult.failure("Unsupported account status.");
        }

        try {
            return userDAO.updateStatus(userId, accountStatus.getLabel())
                    ? OperationResult.success("Account status updated.")
                    : OperationResult.failure("Failed to update the account status.");
        } catch (Exception exception) {
            return OperationResult.failure("Failed to update the account status. Please try again.");
        }
    }
}

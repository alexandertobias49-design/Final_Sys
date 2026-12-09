package com.dssc.service;

import com.dssc.model.OperationResult;
import com.dssc.model.User;

import java.util.List;

/**
 * Admin account management. Admin accounts cannot be created here: only
 * students and faculty self-register, and the admin only activates or
 * deactivates existing accounts.
 */
public interface AdminUserService {

    List<User> getUsers();

    OperationResult setAccountStatus(int userId, String status);
}

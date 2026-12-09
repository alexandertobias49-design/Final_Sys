package com.dssc.service.impl;

import com.dssc.dao.UserDAO;
import com.dssc.model.User;
import com.dssc.service.LoginService;
import com.dssc.util.PasswordUtil;
import com.dssc.validation.LoginValidator;

import java.sql.SQLException;

/**
 * Authentication service.
 *
 * Flow: LoginController -> LoginService -> LoginServiceImpl -> UserDAO ->
 *       user table -> PasswordUtil verification.
 *
 * Passwords are verified against salted PBKDF2 hashes. A legacy plain-text row
 * is accepted once and immediately re-saved as a hash, so the database is
 * upgraded without locking anybody out.
 */
public class LoginServiceImpl implements LoginService {

    private final UserDAO userDAO;
    private final LoginValidator validator;

    public LoginServiceImpl(UserDAO userDAO, LoginValidator validator) {
        this.userDAO = userDAO;
        this.validator = validator;
    }

    @Override
    public User login(String identifier, String password) {

        if (validator.validateLogin(identifier, password) != null) {
            return null;
        }

        try {
            User user = userDAO.findByIdentifier(identifier.trim());
            if (user == null) {
                return null;
            }

            if (!user.isActive()) {
                return null;
            }

            if (!PasswordUtil.matches(password, user.getPassword())) {
                return null;
            }

            // Transparent upgrade of legacy plain-text passwords.
            if (!PasswordUtil.isHashed(user.getPassword())) {
                String hashed = PasswordUtil.hash(password);
                userDAO.updatePassword(user.getUserId(), hashed);
                user.setPassword(hashed);
            }

            return user;

        } catch (SQLException exception) {
            System.err.println("Login database error: " + exception.getMessage());
            return null;
        }
    }
}


package com.dssc.service.impl;

import com.dssc.dao.UserDAO;
import com.dssc.model.User;
import com.dssc.model.UserFactory;
import com.dssc.service.RegistrationService;
import com.dssc.util.PasswordUtil;
import com.dssc.validation.RegistrationValidator;

import java.sql.SQLException;

public class RegistrationServiceImpl implements RegistrationService {

    private final UserDAO userDAO;
    private final RegistrationValidator validator;

    public RegistrationServiceImpl(
            UserDAO userDAO,
            RegistrationValidator validator) {

        this.userDAO = userDAO;
        this.validator = validator;
    }

    @Override
    public String register(
            String fullName,
            String schoolId,
            String email,
            String password,
            String confirmPassword,
            int roleId) {

        // Validate registration inputs
        if (fullName == null || fullName.trim().isEmpty()) {
            return "Full Name is required.";
        }

        String validationError = validator.validateRegistration(
                schoolId,
                email,
                password,
                confirmPassword,
                roleId
        );

        if (validationError != null) {
            return validationError;
        }

        try {

            if (userDAO.isSchoolIdExists(schoolId.trim())) {
                return "School ID is already registered.";
            }

            if (userDAO.isEmailExists(email.trim())) {
                return "Email is already registered.";
            }

            // Only the salted hash is stored; the plain password never reaches MySQL.
            // The factory turns the selected role into the matching account class.
            User user = UserFactory.newAccount(
                    fullName.trim(),
                    schoolId.trim(),
                    email.trim(),
                    PasswordUtil.hash(password),
                    roleId
            );

            boolean isRegistered = userDAO.registerUser(user);

            if (isRegistered) {
                return "Registration successful!";
            }

            return "Registration failed. Please try again.";

        } catch (SQLException e) {
            e.printStackTrace();
            return "Database error. Please try again later.";
        }
    }
}

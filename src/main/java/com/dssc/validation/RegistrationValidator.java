
package com.dssc.validation;

public class RegistrationValidator {

    public String validateRegistration(
            String schoolId,
            String email,
            String password,
            String confirmPassword,
            int roleId) {

        if (schoolId == null || schoolId.trim().isEmpty()) {
            return "School ID is required.";
        }

        if (email == null || email.trim().isEmpty()) {
            return "Email is required.";
        }

        if (!email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {
            return "Please enter a valid email address.";
        }

        if (password == null || password.isEmpty()) {
            return "Password is required.";
        }

        if (confirmPassword == null || confirmPassword.isEmpty()) {
            return "Please confirm your password.";
        }

        if (!password.equals(confirmPassword)) {
            return "Passwords do not match.";
        }

        if (roleId != 1 && roleId != 2) {
            return "Please select a valid role.";
        }

        return null;
    }
}

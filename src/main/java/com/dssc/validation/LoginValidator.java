
package com.dssc.validation;

public class LoginValidator {

    public String validateLogin(
            String identifier,
            String password) {

        if (identifier == null || identifier.trim().isEmpty()) {
            return "School ID or Email is required.";
        }

        if (password == null || password.isEmpty()) {
            return "Password is required.";
        }

        return null;
    }
}

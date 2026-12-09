
package com.dssc.service;

public interface RegistrationService {

    String register(
            String fullName,
            String schoolId,
            String email,
            String password,
            String confirmPassword,
            int roleId
    );
}

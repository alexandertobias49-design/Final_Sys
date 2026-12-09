package com.dssc.validation.reservation;

public class PurposeValidator {

    public static final int MAX_LENGTH = 120;

    public String validate(String purpose) {

        String value = purpose != null
                ? purpose.trim()
                : "";

        if (value.isEmpty()) {
            return "Please provide the purpose of your reservation.";
        }

        if (value.length() > MAX_LENGTH) {
            return "Purpose must not exceed " + MAX_LENGTH + " characters.";
        }

        return null;
    }
}

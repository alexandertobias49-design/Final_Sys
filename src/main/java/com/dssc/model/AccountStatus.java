package com.dssc.model;

/**
 * The only two values the system stores in `user.account_status`.
 *
 * Keeping the labels in one place stops the rest of the code from comparing
 * raw strings, so a typo ("active", "ENABLED") can no longer reach the
 * database through the admin screen.
 */
public enum AccountStatus {

    ACTIVE("Active"),
    INACTIVE("Inactive");

    private final String label;

    AccountStatus(String label) {
        this.label = label;
    }

    /** The exact text stored in the account_status column. */
    public String getLabel() {
        return label;
    }

    public boolean isActive() {
        return this == ACTIVE;
    }

    /**
     * @return the matching status, or null when the label is not one the
     *         system supports.
     */
    public static AccountStatus fromLabel(String label) {
        if (label == null) {
            return null;
        }

        String value = label.trim();

        for (AccountStatus status : values()) {
            if (status.label.equalsIgnoreCase(value)) {
                return status;
            }
        }

        return null;
    }
}

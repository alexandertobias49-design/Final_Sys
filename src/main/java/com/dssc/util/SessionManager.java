
package com.dssc.util;

import com.dssc.model.User;

public final class SessionManager {

    private static User currentUser;

    // Prevent object instantiation
    private SessionManager() {
    }

    // Set currently logged-in user
    public static void setCurrentUser(User user) {
        currentUser = user;
    }

    // Get currently logged-in user
    public static User getCurrentUser() {
        return currentUser;
    }

    // Check if a user is logged in
    public static boolean isLoggedIn() {
        return currentUser != null;
    }

    // Clear current session during logout
    public static void clearSession() {
        currentUser = null;
    }
}

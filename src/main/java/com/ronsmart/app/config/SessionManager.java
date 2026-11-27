package com.ronsmart.app.config;

import com.ronsmart.app.HelloApplication;
import com.ronsmart.app.models.User;

/**
 * Central session state holder that keeps {@link HelloApplication#currentUser}
 * synchronized for backward compatibility across the application.
 */
public final class SessionManager {

    private SessionManager() {}

    public static User getCurrentUser() {
        return HelloApplication.currentUser;
    }

    public static void setCurrentUser(User user) {
        HelloApplication.currentUser = user;
    }

    public static boolean isLoggedIn() {
        return HelloApplication.currentUser != null;
    }

    public static boolean isAdmin() {
        User user = HelloApplication.currentUser;
        return user != null && "ADMIN".equalsIgnoreCase(user.getRole());
    }

    public static void logout() {
        HelloApplication.currentUser = null;
    }
}

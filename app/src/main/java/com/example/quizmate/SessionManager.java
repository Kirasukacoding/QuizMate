package com.example.quizmate;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Locale;

/**
 * Helper for resolving the active logged-in username (defaults to demo "student" when unset).
 */
public final class SessionManager {

    public static final String DEMO_USERNAME = "student";

    private SessionManager() {
    }

    public static String getCurrentUsername(Context context) {
        SharedPreferences prefs = context.getApplicationContext()
                .getSharedPreferences(LoginActivity.PREFS_NAME, Context.MODE_PRIVATE);
        String username = prefs.getString(LoginActivity.KEY_CURRENT_USERNAME, DEMO_USERNAME);
        if (username == null || username.trim().isEmpty()) {
            return DEMO_USERNAME;
        }
        return username.trim().toLowerCase(Locale.ROOT);
    }
}

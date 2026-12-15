package com.example.foundit.data;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Demo account stored in SharedPreferences.
 *
 * Coursework prototype only: the password is kept on the device in plain text,
 * which is NOT secure. A real app would use a proper authentication backend.
 */
public class UserSession {

    private static final String PREFS = "demo_user";
    private static final String KEY_NAME = "name";
    private static final String KEY_EMAIL = "email";
    private static final String KEY_PHONE = "phone";
    private static final String KEY_PASSWORD = "password";
    private static final String KEY_LOGGED_IN = "logged_in";

    private final SharedPreferences prefs;

    public UserSession(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public boolean isLoggedIn() {
        return prefs.getBoolean(KEY_LOGGED_IN, false);
    }

    /** Returns true and signs in when the email and password match the stored account. */
    public boolean login(String email, String password) {
        boolean ok = email.equalsIgnoreCase(prefs.getString(KEY_EMAIL, ""))
                && password.equals(prefs.getString(KEY_PASSWORD, ""));
        if (ok) {
            prefs.edit().putBoolean(KEY_LOGGED_IN, true).apply();
        }
        return ok;
    }

    /** @param phone optional; empty when the user left it out */
    public void register(String name, String email, String password, String phone) {
        prefs.edit()
                .putString(KEY_NAME, name)
                .putString(KEY_EMAIL, email)
                .putString(KEY_PHONE, phone)
                .putString(KEY_PASSWORD, password)
                .putBoolean(KEY_LOGGED_IN, true)
                .apply();
    }

    public void updateProfile(String name, String phone) {
        prefs.edit().putString(KEY_NAME, name).putString(KEY_PHONE, phone).apply();
    }

    public void logout() {
        prefs.edit().putBoolean(KEY_LOGGED_IN, false).apply();
    }

    public String getName() {
        return prefs.getString(KEY_NAME, "");
    }

    public String getEmail() {
        return prefs.getString(KEY_EMAIL, "");
    }

    public String getPhone() {
        return prefs.getString(KEY_PHONE, "");
    }
}

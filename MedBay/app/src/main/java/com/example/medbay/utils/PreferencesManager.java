package com.example.medbay.utils;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Utility class for managing local user preferences using SharedPreferences.
 * Other team members can instantiate this class with any Context to check
 * notification settings or read the user's saved name.
 */
public class PreferencesManager {

    private static final String PREFS_NAME = "medbay_prefs";
    private static final String KEY_USER_NAME = "user_name";
    private static final String KEY_MEDICINE_TIME_REMINDER = "medicine_time_reminder_enabled";
    private static final String KEY_LOW_STOCK_REMINDER = "low_stock_reminder_enabled";

    private final SharedPreferences sharedPreferences;

    public PreferencesManager(Context context) {
        this.sharedPreferences = context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    /**
     * Saves the user's display name locally.
     */
    public void saveUserName(String name) {
        String trimmedName = (name != null) ? name.trim() : "";
        sharedPreferences.edit()
                .putString(KEY_USER_NAME, trimmedName)
                .apply();
    }

    /**
     * Returns the saved user name, or an empty string if none has been saved yet.
     */
    public String getUserName() {
        return sharedPreferences.getString(KEY_USER_NAME, "");
    }

    /**
     * Saves whether Medicine Time Reminders are enabled.
     */
    public void setMedicineTimeReminderEnabled(boolean enabled) {
        sharedPreferences.edit()
                .putBoolean(KEY_MEDICINE_TIME_REMINDER, enabled)
                .apply();
    }

    /**
     * Returns true if Medicine Time Reminders are enabled (default is true).
     */
    public boolean isMedicineTimeReminderEnabled() {
        return sharedPreferences.getBoolean(KEY_MEDICINE_TIME_REMINDER, true);
    }

    /**
     * Saves whether Low Stock Reminders are enabled.
     */
    public void setLowStockReminderEnabled(boolean enabled) {
        sharedPreferences.edit()
                .putBoolean(KEY_LOW_STOCK_REMINDER, enabled)
                .apply();
    }

    /**
     * Returns true if Low Stock Reminders are enabled (default is true).
     */
    public boolean isLowStockReminderEnabled() {
        return sharedPreferences.getBoolean(KEY_LOW_STOCK_REMINDER, true);
    }
}

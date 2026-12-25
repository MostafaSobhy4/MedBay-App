package com.example.medbay.utils;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.view.View;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import com.example.medbay.R;
import com.example.medbay.activities.AddMedicineActivity;
import com.example.medbay.activities.DashboardActivity;
import com.example.medbay.activities.ProfileActivity;
import com.example.medbay.activities.TotalMedicinesActivity;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.example.medbay.activities.MedicineTimesActivity;

/**
 * Centralized navigation helper for MedBay.
 * Keeps Bottom Navigation consistent and provides clear integration points
 * for Activities implemented by other team members.
 */
public final class NavigationHelper {

    private NavigationHelper() {
        // Utility class
    }

    /**
     * Configures the BottomNavigationView for an Activity and prevents
     * launching duplicate instances of the currently active screen.
     */
    public static void setupBottomNavigation(Activity activity,
                                             BottomNavigationView bottomNav,
                                             int currentItemId) {
        bottomNav.setSelectedItemId(currentItemId);
        bottomNav.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == currentItemId) {
                return true;
            }

            if (itemId == R.id.nav_pharmacies) {
                openPharmacies(activity);
                return false;
            } else if (itemId == R.id.nav_medicine_times) {
                openMedicineTimes(activity);
                return false;
            } else if (itemId == R.id.nav_home) {
                openDashboard(activity);
                return true;
            } else if (itemId == R.id.nav_total_medicines) {
                openTotalMedicines(activity);
                return false;
            } else if (itemId == R.id.nav_profile) {
                openProfile(activity);
                return true;
            }
            return false;
        });
    }

    /*
    * a function that makes sure that app data isn't covered by the notifications isle of the phone
    * */
    public static void applySystemBarInsets(View rootView) {
        ViewCompat.setOnApplyWindowInsetsListener(rootView, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0);
            return insets;
        });
    }

    /**
     * Navigates to DashboardActivity without creating duplicate instances.
     */
    public static void openDashboard(Context context) {
        Intent intent = new Intent(context, DashboardActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        context.startActivity(intent);
    }

    /**
     * Navigates to ProfileActivity without creating duplicate instances.
     */
    public static void openProfile(Context context) {
        Intent intent = new Intent(context, ProfileActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        context.startActivity(intent);
    }

    /**
     * Integration point for Person 2: Medicine Times Activity.
     * Replace the placeholder dialog below with an explicit Intent once ready.
     */
    public static void openMedicineTimes(Context context) {
        Intent intent = new Intent(context, MedicineTimesActivity.class);
        context.startActivity(intent);
    }

    /**
     * Integration point for Person 3: Total Medicines Activity.
     * Replace the placeholder dialog below with an explicit Intent once ready.
     */
    public static void openTotalMedicines(Context context) {
        // Example when Person 3's Activity is ready:
        // context.startActivity(new Intent(context, TotalMedicinesActivity.class));
        Intent intent = new Intent(context, TotalMedicinesActivity.class);
        context.startActivity(intent);
    }

    /**
     * Integration point for Person 3: Add New Medicine Activity.
     * Replace the placeholder dialog below with an explicit Intent once ready.
     */
    public static void openAddMedicine(Context context) {
        // Example when Person 3's Activity is ready:
        // context.startActivity(new Intent(context, AddMedicineActivity.class));
        Intent intent = new Intent(context, AddMedicineActivity.class);
        context.startActivity(intent);
    }

    /**
     * Integration point for Person 4: Pharmacies Near You Activity.
     * Replace the placeholder dialog below with an explicit Intent once ready.
     */
    public static void openPharmacies(Context context) {
        // Example when Person 4's Activity is ready:
        // context.startActivity(new Intent(context, PharmaciesActivity.class));
        showPlaceholderDialog(context, context.getString(R.string.integration_pharmacies_msg));
    }

    private static void showPlaceholderDialog(Context context, String message) {
        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.integration_placeholder_title)
                .setMessage(message)
                .setPositiveButton(R.string.ok, null)
                .show();
    }
}

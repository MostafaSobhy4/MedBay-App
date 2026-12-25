package com.example.medbay.utils;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import com.example.medbay.utils.PreferencesManager;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.example.medbay.R;

public class NotificationHelper {
    public static final String CHANNEL_DOSE = "medbay_dose_channel";
    public static final String CHANNEL_RESTOCK = "medbay_restock_channel";
    public static void createChannels(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel doseChannel = new NotificationChannel(
                    CHANNEL_DOSE,
                    "Medicine Time Reminders",
                    NotificationManager.IMPORTANCE_HIGH
            );
            NotificationChannel restockChannel = new NotificationChannel(
                    CHANNEL_RESTOCK,
                    "Low Stock Reminders",
                    NotificationManager.IMPORTANCE_HIGH
            );
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(doseChannel);
                manager.createNotificationChannel(restockChannel);
            }
        }
    }

    public static void checkAndNotifyRestock(Context context, int medId, String medName, int pillsLeft) {
        PreferencesManager preferencesManager = new PreferencesManager(context);
        if (!preferencesManager.isLowStockReminderEnabled()) return;

        if (pillsLeft <= 5) {
            if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                return;
            }
            NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_RESTOCK)
                    .setSmallIcon(R.drawable.ic_low_stock)
                    .setContentTitle("Low Stock: " + medName)
                    .setContentText("Only " + pillsLeft + " pills left. Time to buy another packet!")
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setAutoCancel(true);

            NotificationManagerCompat.from(context).notify(1000 + medId, builder.build());
        }
    }
}
package com.example.medbay.receivers;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import com.example.medbay.utils.PreferencesManager;
import android.content.pm.PackageManager;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.example.medbay.R;
import com.example.medbay.utils.NotificationHelper;

public class DoseReminderReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        PreferencesManager preferencesManager = new PreferencesManager(context);
        if (!preferencesManager.isMedicineTimeReminderEnabled()) return;

        int medId = intent.getIntExtra("MED_ID", 1);
        String medName = intent.getStringExtra("MED_NAME");
        int pillsLeft = intent.getIntExtra("PILLS_LEFT", 10);

        Intent yesIntent = new Intent(context, MarkTakenReceiver.class);
        yesIntent.putExtra("MED_ID", medId);
        yesIntent.putExtra("MED_NAME", medName);
        yesIntent.putExtra("PILLS_LEFT", pillsLeft);

        PendingIntent yesPendingIntent = PendingIntent.getBroadcast(
                context,
                medId,
                yesIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, NotificationHelper.CHANNEL_DOSE)
                .setSmallIcon(R.drawable.ic_notifications)
                .setContentTitle("Time for " + medName)
                .setContentText("Have you taken your dose?")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .addAction(R.drawable.ic_schedule, "Yes, Taken", yesPendingIntent);

        NotificationManagerCompat.from(context).notify(medId, builder.build());
    }
}
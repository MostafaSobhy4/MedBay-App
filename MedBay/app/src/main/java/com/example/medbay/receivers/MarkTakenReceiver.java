package com.example.medbay.receivers;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.widget.Toast;

import androidx.core.app.NotificationManagerCompat;

import com.example.medbay.database.AppDatabase;
import com.example.medbay.utils.NotificationHelper;

public class MarkTakenReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        int medId = intent.getIntExtra("MED_ID", -1);
        String medName = intent.getStringExtra("MED_NAME");
        int pillsLeft = intent.getIntExtra("PILLS_LEFT", -1);

        NotificationManagerCompat.from(context).cancel(medId);

        int newPillCount = (pillsLeft >= 0) ? Math.max(0, pillsLeft - 1) : -1;

        if (medId != -1) {
            AppDatabase.getInstance(context).medicineDao().markAsTaken(medId, newPillCount);
        }

        Toast.makeText(context, medName + " marked as taken!", Toast.LENGTH_SHORT).show();

        if (newPillCount >= 0) {
            NotificationHelper.checkAndNotifyRestock(context, medId, medName, newPillCount);
        }
    }
}
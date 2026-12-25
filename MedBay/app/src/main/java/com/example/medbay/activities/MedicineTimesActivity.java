package com.example.medbay.activities;

import android.Manifest;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.medbay.R;
import com.example.medbay.database.AppDatabase;
import com.example.medbay.models.Medicine;
import com.example.medbay.receivers.DoseReminderReceiver;
import com.example.medbay.utils.NavigationHelper;
import com.example.medbay.utils.NotificationHelper;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

public class MedicineTimesActivity extends AppCompatActivity {

    private List<Medicine> medicineList = new ArrayList<>();
    private MedicineAdapter adapter;
    private AppDatabase db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_medicine_times);

        NavigationHelper.applySystemBarInsets(findViewById(R.id.medicineTimesRoot));
        NotificationHelper.createChannels(this);
        requestNotificationPermission();

        db = AppDatabase.getInstance(this);

        RecyclerView rv = findViewById(R.id.rvMedicineTimes);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new MedicineAdapter();
        rv.setAdapter(adapter);

        // Test Alarm Button (fires in 5 seconds)
        findViewById(R.id.btnTestAlarm).setOnClickListener(v -> {
            if (!medicineList.isEmpty()) {
                scheduleTestAlarm(medicineList.get(0));
            }
        });

        BottomNavigationView bottomNav = findViewById(R.id.bottomNavigation);
        NavigationHelper.setupBottomNavigation(this, bottomNav, R.id.nav_medicine_times);
    }

    @Override
    protected void onResume() {
        super.onResume();
        medicineList = db.medicineDao().getAllMedicines();
        adapter.notifyDataSetChanged();
    }

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.POST_NOTIFICATIONS}, 101);
            }
        }
    }

    private void scheduleTestAlarm(Medicine med) {
        Intent intent = new Intent(this, DoseReminderReceiver.class);
        intent.putExtra("MED_ID", med.id);
        intent.putExtra("MED_NAME", med.name);
        intent.putExtra("PILLS_LEFT", med.pillCount);

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                this, med.id, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        if (alarmManager != null) {
            long triggerTime = System.currentTimeMillis() + 5000;
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent);
            Toast.makeText(this, "Reminder scheduled in 5 seconds!", Toast.LENGTH_SHORT).show();
        }
    }

    private class MedicineAdapter extends RecyclerView.Adapter<MedicineAdapter.ViewHolder> {
        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_medicine_time, parent, false);
            return new ViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Medicine med = medicineList.get(position);
            holder.tvName.setText(med.name);

            String pillsText = (med.pillCount >= 0) ? (med.pillCount + " pills left") : "No pill count";
            holder.tvDetails.setText(med.time + " • " + med.dosage + " • " + pillsText);

            if (med.isTakenToday) {
                holder.btnTake.setText("Taken");
                holder.btnTake.setIconResource(R.drawable.ic_check);
                holder.btnTake.setBackgroundTintList(
                        ColorStateList.valueOf(ContextCompat.getColor(MedicineTimesActivity.this, R.color.primary)));
                holder.btnTake.setEnabled(false);
            } else {
                holder.btnTake.setText("Take");
                holder.btnTake.setIconResource(R.drawable.ic_close);
                holder.btnTake.setBackgroundTintList(
                        ColorStateList.valueOf(ContextCompat.getColor(MedicineTimesActivity.this, android.R.color.holo_red_dark)));
                holder.btnTake.setEnabled(true);
                holder.btnTake.setOnClickListener(v -> {
                    med.isTakenToday = true;
                    if (med.pillCount >= 0) {
                        med.pillCount = Math.max(0, med.pillCount - 1);
                    }

                    db.medicineDao().markAsTaken(med.id, med.pillCount);
                    notifyItemChanged(position);

                    if (med.pillCount >= 0) {
                        NotificationHelper.checkAndNotifyRestock(
                                MedicineTimesActivity.this, med.id, med.name, med.pillCount);
                    }
                });
            }
        }

        @Override
        public int getItemCount() {
            return medicineList.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvName, tvDetails;
            MaterialButton btnTake;

            ViewHolder(View itemView) {
                super(itemView);
                tvName = itemView.findViewById(R.id.tvMedName);
                tvDetails = itemView.findViewById(R.id.tvMedDetails);
                btnTake = itemView.findViewById(R.id.btnMarkTaken);
            }
        }
    }
}
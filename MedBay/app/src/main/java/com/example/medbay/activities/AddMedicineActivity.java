package com.example.medbay.activities;

import android.app.TimePickerDialog;
import android.os.Build;
import android.os.Bundle;
import android.widget.Toast;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import com.example.medbay.receivers.DoseReminderReceiver;

import androidx.appcompat.app.AppCompatActivity;

import com.example.medbay.R;
import com.example.medbay.database.AppDatabase;
import com.example.medbay.models.Medicine;
import com.example.medbay.utils.NavigationHelper;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.Calendar;
import java.util.Locale;

public class AddMedicineActivity extends AppCompatActivity {

    private TextInputEditText etName, etDosage, etPrice, etPillCount;
    private MaterialButton btnPickTime;
    private String selectedTime = "";

    private int selectedHour = -1;
    private int selectedMinute = -1;
    private AppDatabase db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_medicine);
        NavigationHelper.applySystemBarInsets(findViewById(R.id.addMedicineRoot));

        db = AppDatabase.getInstance(this);

        etName = findViewById(R.id.etMedName);
        etDosage = findViewById(R.id.etDosage);
        etPrice = findViewById(R.id.etPrice);
        etPillCount = findViewById(R.id.etPillCount);
        btnPickTime = findViewById(R.id.btnPickTime);

        btnPickTime.setOnClickListener(v -> showTimePicker());
        findViewById(R.id.btnSaveMedicine).setOnClickListener(v -> saveMedicine());
    }

    private void showTimePicker() {
        Calendar cal = Calendar.getInstance();
        new TimePickerDialog(this, (view, hourOfDay, minute) -> {
            String amPm = (hourOfDay >= 12) ? "PM" : "AM";
            int hour12 = (hourOfDay % 12 == 0) ? 12 : (hourOfDay % 12);
            selectedTime = String.format(Locale.getDefault(), "%02d:%02d %s", hour12, minute, amPm);
            btnPickTime.setText("Time: " + selectedTime);
            selectedHour = hourOfDay;
            selectedMinute = minute;
        }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), false).show();
    }

    private void saveMedicine() {
        String name = etName.getText() != null ? etName.getText().toString().trim() : "";
        String dosage = etDosage.getText() != null ? etDosage.getText().toString().trim() : "";
        String priceStr = etPrice.getText() != null ? etPrice.getText().toString().trim() : "";
        String pillsStr = etPillCount.getText() != null ? etPillCount.getText().toString().trim() : "";

        if (name.isEmpty()) {
            etName.setError("Required");
            return;
        }
        if (dosage.isEmpty()) {
            etDosage.setError("Required");
            return;
        }
        if (priceStr.isEmpty()) {
            etPrice.setError("Required");
            return;
        }
        if (selectedTime.isEmpty()) {
            Toast.makeText(this, "Please select a time", Toast.LENGTH_SHORT).show();
            return;
        }

        double price = Double.parseDouble(priceStr);
        int pills = pillsStr.isEmpty() ? -1 : Integer.parseInt(pillsStr);

        Medicine newMed = new Medicine(name, dosage, selectedTime, price, pills, false);
        long insertedId = db.medicineDao().insert(newMed);

        // Pass the REAL Room ID to the alarm
        scheduleAlarm((int) insertedId, name, pills, selectedHour, selectedMinute);

        Toast.makeText(this, "Medicine saved & reminder set!", Toast.LENGTH_SHORT).show();
        finish();
        Toast.makeText(this, "Medicine saved!", Toast.LENGTH_SHORT).show();
        finish();
    }

    private void scheduleAlarm(int medId, String medName, int pillsLeft, int hour, int minute) {
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, hour);
        calendar.set(Calendar.MINUTE, minute);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);

        if (calendar.getTimeInMillis() <= System.currentTimeMillis()) {
            calendar.add(Calendar.DAY_OF_YEAR, 1);
        }

        Intent intent = new Intent(this, DoseReminderReceiver.class);
        intent.putExtra("MED_ID", medId);
        intent.putExtra("MED_NAME", medName);
        intent.putExtra("PILLS_LEFT", pillsLeft);

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                this,
                medId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        if (alarmManager != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), pendingIntent);
                } else {
                    alarmManager.set(
                            AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), pendingIntent);
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), pendingIntent);
            } else {
                alarmManager.setExact(
                        AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), pendingIntent);
            }
        }
    }
}
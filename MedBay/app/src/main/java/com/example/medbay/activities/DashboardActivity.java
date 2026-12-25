package com.example.medbay.activities;

import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.example.medbay.database.AppDatabase;
import java.util.Locale;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import com.example.medbay.models.Medicine;

import com.example.medbay.R;
import com.example.medbay.utils.NavigationHelper;
import com.example.medbay.utils.PreferencesManager;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.Calendar;

/**
 * Main Dashboard screen for MedBay.
 * Displays the user's greeting, summary cards (Next Dose, Low Stock, Monthly Cost),
 * quick actions, and consistent bottom navigation.
 */
public class DashboardActivity extends AppCompatActivity {

    private PreferencesManager preferencesManager;

    private TextView tvWelcomeTitle;
    private TextView tvNextDoseName;
    private TextView tvNextDoseTime;
    private TextView tvLowStockCount;
    private TextView tvMonthlyCostValue;
    private TextView tvMonthlyCostSubtitle;
    private BottomNavigationView bottomNavigation;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_dashboard);

        NavigationHelper.applySystemBarInsets(findViewById(R.id.dashboardRoot));

        preferencesManager = new PreferencesManager(this);

        initViews();
        setupClickListeners();
        NavigationHelper.setupBottomNavigation(this, bottomNavigation, R.id.nav_home);
    }

    private void initViews() {
        tvWelcomeTitle = findViewById(R.id.tvWelcomeTitle);
        tvNextDoseName = findViewById(R.id.tvNextDoseName);
        tvNextDoseTime = findViewById(R.id.tvNextDoseTime);
        tvLowStockCount = findViewById(R.id.tvLowStockCount);
        tvMonthlyCostValue = findViewById(R.id.tvMonthlyCostValue);
        tvMonthlyCostSubtitle = findViewById(R.id.tvMonthlyCostSubtitle);
        bottomNavigation = findViewById(R.id.bottomNavigation);
    }

    private void setupClickListeners() {
        ImageButton btnHeaderProfile = findViewById(R.id.btnHeaderProfile);
        LinearLayout cardNextDose = findViewById(R.id.cardNextDose);
        LinearLayout cardLowStock = findViewById(R.id.cardLowStock);
        LinearLayout cardMedicineTimes = findViewById(R.id.cardMedicineTimes);
        LinearLayout cardTotalMedicines = findViewById(R.id.cardTotalMedicines);
        LinearLayout cardAddMedicine = findViewById(R.id.cardAddMedicine);
        LinearLayout cardPharmacies = findViewById(R.id.cardPharmacies);

        btnHeaderProfile.setOnClickListener(v -> NavigationHelper.openProfile(this));
        cardNextDose.setOnClickListener(v -> NavigationHelper.openMedicineTimes(this));
        cardLowStock.setOnClickListener(v -> NavigationHelper.openTotalMedicines(this));
        cardMedicineTimes.setOnClickListener(v -> NavigationHelper.openMedicineTimes(this));
        cardTotalMedicines.setOnClickListener(v -> NavigationHelper.openTotalMedicines(this));
        cardAddMedicine.setOnClickListener(v -> NavigationHelper.openAddMedicine(this));
        cardPharmacies.setOnClickListener(v -> NavigationHelper.openPharmacies(this));
    }

    /**
     * Updates the welcome greeting with the saved user name.
     */
    private void updateWelcomeGreeting() {
        String greeting = getTimeBasedGreeting();
        String savedName = preferencesManager.getUserName();
        if (savedName.isEmpty()) {
            tvWelcomeTitle.setText(greeting);
        } else {
            tvWelcomeTitle.setText(greeting + ", " + savedName);
        }
    }

    private String getTimeBasedGreeting() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (hour < 12) {
            return getString(R.string.greeting_morning);
        } else if (hour < 17) {
            return getString(R.string.greeting_afternoon);
        } else {
            return getString(R.string.greeting_evening);
        }
    }

    /**
     * Helper method for Person 2 integration: updates the Next Dose card.
     * Pass null or empty values to show the default empty state.
     */
    public void updateNextDoseCard(String medicineName, String scheduledTime) {
        if (medicineName == null || medicineName.trim().isEmpty()) {
            tvNextDoseName.setText(R.string.next_dose_empty_title);
            tvNextDoseTime.setText(R.string.next_dose_empty_subtitle);
        } else {
            tvNextDoseName.setText(medicineName);
            tvNextDoseTime.setText(scheduledTime != null ? scheduledTime : "");
        }
    }

    /**
     * Helper method for Person 3 integration: updates the Low Stock count.
     */
    public void updateLowStockCount(int count) {
        tvLowStockCount.setText(String.valueOf(Math.max(0, count)));
    }

    /**
     * Helper method for Person 3 integration: updates the Monthly Cost card.
     * Pass null or empty string to show the default placeholder.
     */
    public void updateMonthlyCost(String formattedCost, String subtitle) {
        if (formattedCost == null || formattedCost.trim().isEmpty()) {
            tvMonthlyCostValue.setText(R.string.monthly_cost_empty_value);
            tvMonthlyCostSubtitle.setText(R.string.monthly_cost_empty_subtitle);
        } else {
            tvMonthlyCostValue.setText(formattedCost);
            tvMonthlyCostSubtitle.setText(subtitle != null ? subtitle : "");
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateWelcomeGreeting();
        loadDashboardStats();
    }

    private void loadDashboardStats() {
        AppDatabase db = AppDatabase.getInstance(this);

        // 1. Update Low Stock Card
        int lowStock = db.medicineDao().getLowStockCount();
        updateLowStockCount(lowStock);

        // 2. Update Monthly Cost Card
        int totalMeds = db.medicineDao().getTotalCount();
        int takenToday = db.medicineDao().getTakenCount();
        double totalCost = db.medicineDao().getTotalPrice();

        if (totalMeds == 0) {
            updateMonthlyCost(null, null);
        } else {
            String formattedCost = String.format(Locale.getDefault(), "%.2f EGP", totalCost);
            String subtitle = totalMeds + " medicines • " + takenToday + "/" + totalMeds + " taken today";
            updateMonthlyCost(formattedCost, subtitle);
        }

        // 3. Update Next Dose Card (shows the first medicine not yet taken today)
        Medicine nextDose = db.medicineDao().getNextDose();
        if (nextDose != null) {
            updateNextDoseCard(nextDose.name + " (" + nextDose.dosage + ")", nextDose.time);
        } else {
            updateNextDoseCard(null, null);
        }
    }
}

package com.example.medbay.activities;

import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.medbay.R;
import com.example.medbay.utils.NavigationHelper;
import com.example.medbay.utils.PreferencesManager;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/**
 * Profile & Settings screen for MedBay.
 * Allows editing and saving the user's name and toggling notification preferences.
 */
public class ProfileActivity extends AppCompatActivity {

    private PreferencesManager preferencesManager;

    private TextView tvProfileName;
    private TextInputLayout tilUserName;
    private TextInputEditText etUserName;
    private MaterialButton btnSaveChanges;
    private MaterialSwitch switchMedicineReminders;
    private MaterialSwitch switchLowStockReminders;
    private BottomNavigationView bottomNavigation;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_profile);

        applySystemBarInsets();

        preferencesManager = new PreferencesManager(this);

        initViews();
        loadSavedSettings();
        setupListeners();
        NavigationHelper.setupBottomNavigation(this, bottomNavigation, R.id.nav_profile);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (bottomNavigation != null) {
            bottomNavigation.setSelectedItemId(R.id.nav_profile);
        }
    }

    private void applySystemBarInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.profileRoot), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0);
            return insets;
        });
    }

    private void initViews() {
        tvProfileName = findViewById(R.id.tvProfileName);
        tilUserName = findViewById(R.id.tilUserName);
        etUserName = findViewById(R.id.etUserName);
        btnSaveChanges = findViewById(R.id.btnSaveChanges);
        switchMedicineReminders = findViewById(R.id.switchMedicineReminders);
        switchLowStockReminders = findViewById(R.id.switchLowStockReminders);
        bottomNavigation = findViewById(R.id.bottomNavigation);
    }

    private void loadSavedSettings() {
        String savedName = preferencesManager.getUserName();
        if (savedName.isEmpty()) {
            tvProfileName.setText(R.string.profile_default_name);
        } else {
            tvProfileName.setText(savedName);
            etUserName.setText(savedName);
        }

        switchMedicineReminders.setChecked(preferencesManager.isMedicineTimeReminderEnabled());
        switchLowStockReminders.setChecked(preferencesManager.isLowStockReminderEnabled());
    }

    private void setupListeners() {
        btnSaveChanges.setOnClickListener(v -> saveUserName());

        switchMedicineReminders.setOnCheckedChangeListener((buttonView, isChecked) ->
                preferencesManager.setMedicineTimeReminderEnabled(isChecked));

        switchLowStockReminders.setOnCheckedChangeListener((buttonView, isChecked) ->
                preferencesManager.setLowStockReminderEnabled(isChecked));
    }

    private void saveUserName() {
        String inputName = (etUserName.getText() != null)
                ? etUserName.getText().toString().trim()
                : "";

        if (inputName.isEmpty()) {
            tilUserName.setError(getString(R.string.profile_name_empty_error));
            return;
        }

        tilUserName.setError(null);
        preferencesManager.saveUserName(inputName);
        tvProfileName.setText(inputName);
        Toast.makeText(this, R.string.profile_saved_message, Toast.LENGTH_SHORT).show();
    }
}

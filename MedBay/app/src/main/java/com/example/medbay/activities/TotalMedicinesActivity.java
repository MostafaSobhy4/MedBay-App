package com.example.medbay.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.medbay.R;
import com.example.medbay.database.AppDatabase;
import com.example.medbay.models.Medicine;
import com.example.medbay.utils.NavigationHelper;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class TotalMedicinesActivity extends AppCompatActivity {

    private AppDatabase db;
    private List<Medicine> medicineList = new ArrayList<>();
    private TotalMedicinesAdapter adapter;
    private TextView tvTotalPrice;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_total_medicines);

        NavigationHelper.applySystemBarInsets(findViewById(R.id.totalMedicinesRoot));
        db = AppDatabase.getInstance(this);

        tvTotalPrice = findViewById(R.id.tvTotalPrice);

        RecyclerView rv = findViewById(R.id.rvTotalMedicines);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new TotalMedicinesAdapter();
        rv.setAdapter(adapter);

        findViewById(R.id.btnGoToAddMedicine).setOnClickListener(v ->
                startActivity(new Intent(this, AddMedicineActivity.class)));

        BottomNavigationView bottomNav = findViewById(R.id.bottomNavigation);
        NavigationHelper.setupBottomNavigation(this, bottomNav, R.id.nav_total_medicines);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadMedicines();
    }

    private void loadMedicines() {
        medicineList = db.medicineDao().getAllMedicines();
        double totalPrice = db.medicineDao().getTotalPrice();
        tvTotalPrice.setText(String.format(Locale.getDefault(), "%.2f EGP", totalPrice));
        adapter.notifyDataSetChanged();
    }

    private class TotalMedicinesAdapter extends RecyclerView.Adapter<TotalMedicinesAdapter.ViewHolder> {
        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_total_medicine, parent, false);
            return new ViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Medicine med = medicineList.get(position);
            holder.tvName.setText(med.name);

            String pillsText = (med.pillCount >= 0) ? (med.pillCount + " pills left") : "No pill count";
            holder.tvDetails.setText(med.dosage + " • " + med.time + " • " + pillsText);
            holder.tvPrice.setText(String.format(Locale.getDefault(), "%.2f EGP", med.price));

            holder.btnDelete.setOnClickListener(v -> {
                db.medicineDao().delete(med);
                loadMedicines();
            });
        }

        @Override
        public int getItemCount() {
            return medicineList.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvName, tvDetails, tvPrice;
            MaterialButton btnDelete;

            ViewHolder(View itemView) {
                super(itemView);
                tvName = itemView.findViewById(R.id.tvItemMedName);
                tvDetails = itemView.findViewById(R.id.tvItemMedDetails);
                tvPrice = itemView.findViewById(R.id.tvItemMedPrice);
                btnDelete = itemView.findViewById(R.id.btnDeleteMedicine);
            }
        }
    }
}
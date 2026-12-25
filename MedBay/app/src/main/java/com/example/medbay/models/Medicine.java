package com.example.medbay.models;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "medicines")
public class Medicine {
    @PrimaryKey(autoGenerate = true)
    public int id;
    public String name;
    public String dosage;
    public String time;
    public double price;
    public int pillCount; // -1 means not specified (optional)
    public boolean isTakenToday;

    public Medicine(String name, String dosage, String time, double price, int pillCount, boolean isTakenToday) {
        this.name = name;
        this.dosage = dosage;
        this.time = time;
        this.price = price;
        this.pillCount = pillCount;
        this.isTakenToday = isTakenToday;
    }
}
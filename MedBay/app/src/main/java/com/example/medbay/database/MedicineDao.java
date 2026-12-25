package com.example.medbay.database;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;

import com.example.medbay.models.Medicine;

import java.util.List;

@Dao
public interface MedicineDao {
    @Insert
    long insert(Medicine medicine);

    @Query("SELECT * FROM medicines")
    List<Medicine> getAllMedicines();

    @Query("UPDATE medicines SET isTakenToday = 1, pillCount = :newPillCount WHERE id = :medId")
    void markAsTaken(int medId, int newPillCount);

    @Delete
    void delete(Medicine medicine);

    @Query("SELECT SUM(price) FROM medicines")
    double getTotalPrice();

    @Query("SELECT COUNT(*) FROM medicines WHERE pillCount >= 0 AND pillCount <= 5")
    int getLowStockCount();

    @Query("SELECT COUNT(*) FROM medicines")
    int getTotalCount();

    @Query("SELECT COUNT(*) FROM medicines WHERE isTakenToday = 1")
    int getTakenCount();

    @Query("SELECT * FROM medicines WHERE isTakenToday = 0 LIMIT 1")
    Medicine getNextDose();
}


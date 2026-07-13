package com.example.moneys;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface SavingsActionDao {
    @Insert
    long insert(SavingsAction action);

    @Update
    void update(SavingsAction action);

    @Delete
    void delete(SavingsAction action);

    @Query("SELECT * FROM savings_actions")
    LiveData<List<SavingsAction>> getAllLiveData();

    @Query("SELECT * FROM savings_actions")
    List<SavingsAction> getAllList();

    @Query("SELECT * FROM savings_actions WHERE active = 1")
    List<SavingsAction> getActiveActions();
    
    @Query("SELECT * FROM savings_actions WHERE id = :id")
    SavingsAction getById(int id);
}

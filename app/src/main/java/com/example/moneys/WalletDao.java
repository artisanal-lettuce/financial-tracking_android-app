package com.example.moneys;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface WalletDao {
    @Query("SELECT * FROM wallets")
    androidx.lifecycle.LiveData<List<Wallet>> getAllLiveData();

    @Query("SELECT * FROM wallets")
    List<Wallet> getAll();

    @Query("SELECT * FROM wallets WHERE id = :id")
    Wallet getWalletById(int id);

    @Insert
    void insert(Wallet wallet);

    @Update
    void update(Wallet wallet);

    @Delete
    void delete(Wallet wallet);
}
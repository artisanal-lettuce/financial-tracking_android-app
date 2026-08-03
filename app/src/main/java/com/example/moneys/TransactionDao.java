package com.example.moneys;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import java.util.List;

@Dao
public interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY date DESC")
    LiveData<List<Transaction>> getAllTransactions();

    @Query("SELECT * FROM transactions WHERE walletId = :walletId OR toWalletId = :walletId OR roundUpDestinationWalletId = :walletId ORDER BY date DESC")
    LiveData<List<Transaction>> getTransactionsByWallet(int walletId);

    @Insert
    long insert(Transaction transaction);

    @androidx.room.Update
    void update(Transaction transaction);

    @Delete
    void delete(Transaction transaction);

    @Query("SELECT * FROM transactions WHERE id = :id")
    Transaction getTransactionById(int id);

    @Query("SELECT * FROM transactions")
    List<Transaction> getAllTransactionsList();

    @Query("SELECT * FROM transactions WHERE recurrence != 'NONE'")
    List<Transaction> getRecurrentTransactions();

    @Query("SELECT * FROM transactions WHERE parentTransactionId = :parentId")
    List<Transaction> getChildTransactions(int parentId);

    @Query("SELECT * FROM transactions WHERE walletId = :walletId AND toWalletId = :toWalletId AND category = :category AND note = :note LIMIT 1")
    Transaction findAccumulatedRoundUp(int walletId, int toWalletId, String category, String note);

    @Query("DELETE FROM transactions WHERE parentTransactionId = :parentId AND date > :afterDate")
    void deleteFutureRecurrences(int parentId, long afterDate);

    @Query("SELECT * FROM transactions WHERE tags LIKE '%' || :tagName || '%'")
    List<Transaction> getTransactionsWithTag(String tagName);
}

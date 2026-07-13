package com.example.moneys;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import java.util.List;

@Dao
public interface CategoryDao {
    @Query("SELECT * FROM categories")
    List<Category> getAll();

    @Insert
    void insert(Category category);

    @androidx.room.Update
    void update(Category category);

    @androidx.room.Delete
    void delete(Category category);
}
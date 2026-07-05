package com.receipttagger.app.data.db;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.receipttagger.app.data.model.Receipt;

import java.util.List;

@Dao
public interface ReceiptDao {

    @Insert
    long insert(Receipt receipt);

    @Update
    void update(Receipt receipt);

    @Delete
    void delete(Receipt receipt);

    @Query("SELECT * FROM receipts ORDER BY capturedAt DESC")
    LiveData<List<Receipt>> getAll();

    @Query("SELECT * FROM receipts WHERE id = :id")
    LiveData<Receipt> getById(long id);

    @Query("SELECT * FROM receipts WHERE id = :id")
    Receipt getByIdSync(long id);

    @Query("SELECT * FROM receipts WHERE capturedAt BETWEEN :start AND :end ORDER BY capturedAt DESC")
    LiveData<List<Receipt>> getByRange(long start, long end);

    @Query("SELECT * FROM receipts WHERE tag = :tag ORDER BY capturedAt DESC")
    LiveData<List<Receipt>> getByTag(String tag);

    @Query("SELECT * FROM receipts WHERE tag = '' ORDER BY capturedAt DESC")
    LiveData<List<Receipt>> getUnclassified();
}

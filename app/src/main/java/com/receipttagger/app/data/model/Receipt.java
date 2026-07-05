package com.receipttagger.app.data.model;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "receipts")
public class Receipt {

    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String imagePath = "";

    @NonNull
    public String tag = "";

    public long amount;

    public long capturedAt;

    public boolean isSubmitted;

    public Receipt() {
    }
}

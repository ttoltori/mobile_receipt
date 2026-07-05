package com.receipttagger.app.data.model;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "tag_history")
public class TagHistory {

    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String tagName = "";

    public int useCount;

    public long lastUsedAt;

    public TagHistory() {
    }
}

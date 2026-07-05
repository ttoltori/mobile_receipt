package com.receipttagger.app.data.db;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.receipttagger.app.data.model.TagHistory;

import java.util.List;

@Dao
public interface TagHistoryDao {

    @Insert
    long insert(TagHistory tagHistory);

    @Update
    void update(TagHistory tagHistory);

    @Query("SELECT * FROM tag_history WHERE tagName = :name LIMIT 1")
    TagHistory findByNameSync(String name);

    @Query("SELECT * FROM tag_history ORDER BY useCount DESC, lastUsedAt DESC LIMIT :limit")
    LiveData<List<TagHistory>> getTopTags(int limit);
}

package com.receipttagger.app.data.repository;

import android.content.Context;

import androidx.lifecycle.LiveData;

import com.receipttagger.app.data.db.AppDatabase;
import com.receipttagger.app.data.db.ReceiptDao;
import com.receipttagger.app.data.db.TagHistoryDao;
import com.receipttagger.app.data.model.Receipt;
import com.receipttagger.app.data.model.TagHistory;
import com.receipttagger.app.util.AppExecutors;

import java.io.File;
import java.util.List;

public class ReceiptRepository {

    public interface OnDoneCallback {
        void onDone(long id);
    }

    private static volatile ReceiptRepository instance;

    private final ReceiptDao receiptDao;
    private final TagHistoryDao tagHistoryDao;
    private final AppExecutors executors;

    private ReceiptRepository(Context context) {
        AppDatabase db = AppDatabase.getInstance(context);
        receiptDao = db.receiptDao();
        tagHistoryDao = db.tagHistoryDao();
        executors = AppExecutors.getInstance();
    }

    public static ReceiptRepository getInstance(Context context) {
        if (instance == null) {
            synchronized (ReceiptRepository.class) {
                if (instance == null) {
                    instance = new ReceiptRepository(context.getApplicationContext());
                }
            }
        }
        return instance;
    }

    public LiveData<List<Receipt>> getAllReceipts() {
        return receiptDao.getAll();
    }

    public LiveData<Receipt> getReceipt(long id) {
        return receiptDao.getById(id);
    }

    public LiveData<List<Receipt>> getByRange(long start, long end) {
        return receiptDao.getByRange(start, end);
    }

    public LiveData<List<Receipt>> getByTag(String tag) {
        return receiptDao.getByTag(tag);
    }

    public LiveData<List<Receipt>> getUnclassified() {
        return receiptDao.getUnclassified();
    }

    public LiveData<List<TagHistory>> getTopTags(int limit) {
        return tagHistoryDao.getTopTags(limit);
    }

    public void insertReceipt(Receipt receipt, OnDoneCallback callback) {
        executors.diskIo(() -> {
            long id = receiptDao.insert(receipt);
            recordTagUsageSync(receipt.tag);
            if (callback != null) {
                executors.mainThread(() -> callback.onDone(id));
            }
        });
    }

    public void updateReceipt(Receipt receipt) {
        executors.diskIo(() -> {
            receiptDao.update(receipt);
            recordTagUsageSync(receipt.tag);
        });
    }

    public void deleteReceipt(Receipt receipt) {
        executors.diskIo(() -> {
            receiptDao.delete(receipt);
            if (receipt.imagePath != null && !receipt.imagePath.isEmpty()) {
                File file = new File(receipt.imagePath);
                if (file.exists()) {
                    file.delete();
                }
            }
        });
    }

    public void recordTagUsage(String tag) {
        executors.diskIo(() -> recordTagUsageSync(tag));
    }

    private void recordTagUsageSync(String tag) {
        if (tag == null || tag.trim().isEmpty()) {
            return;
        }
        String normalized = tag.trim();
        TagHistory existing = tagHistoryDao.findByNameSync(normalized);
        long now = System.currentTimeMillis();
        if (existing != null) {
            existing.useCount += 1;
            existing.lastUsedAt = now;
            tagHistoryDao.update(existing);
        } else {
            TagHistory newTag = new TagHistory();
            newTag.tagName = normalized;
            newTag.useCount = 1;
            newTag.lastUsedAt = now;
            tagHistoryDao.insert(newTag);
        }
    }
}

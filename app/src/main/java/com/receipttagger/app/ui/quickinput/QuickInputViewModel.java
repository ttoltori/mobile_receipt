package com.receipttagger.app.ui.quickinput;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.receipttagger.app.data.model.Receipt;
import com.receipttagger.app.data.model.TagHistory;
import com.receipttagger.app.data.repository.ReceiptRepository;

import java.util.List;

public class QuickInputViewModel extends AndroidViewModel {

    private final ReceiptRepository repository;

    public QuickInputViewModel(@NonNull Application application) {
        super(application);
        repository = ReceiptRepository.getInstance(application);
    }

    public LiveData<List<TagHistory>> getTopTags() {
        return repository.getTopTags(10);
    }

    public void saveReceipt(String imagePath, String tag, long amount, ReceiptRepository.OnDoneCallback callback) {
        Receipt receipt = new Receipt();
        receipt.imagePath = imagePath;
        receipt.tag = tag == null ? "" : tag.trim();
        receipt.amount = amount;
        receipt.capturedAt = System.currentTimeMillis();
        receipt.isSubmitted = false;
        repository.insertReceipt(receipt, callback);
    }
}

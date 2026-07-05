package com.receipttagger.app.ui.detail;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.receipttagger.app.data.model.Receipt;
import com.receipttagger.app.data.repository.ReceiptRepository;

public class ReceiptDetailViewModel extends AndroidViewModel {

    private final ReceiptRepository repository;

    public ReceiptDetailViewModel(@NonNull Application application) {
        super(application);
        repository = ReceiptRepository.getInstance(application);
    }

    public LiveData<Receipt> getReceipt(long id) {
        return repository.getReceipt(id);
    }

    public void updateReceipt(Receipt receipt) {
        repository.updateReceipt(receipt);
    }

    public void deleteReceipt(Receipt receipt) {
        repository.deleteReceipt(receipt);
    }
}

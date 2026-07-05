package com.receipttagger.app.ui.list;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.receipttagger.app.data.model.Receipt;
import com.receipttagger.app.data.repository.ReceiptRepository;
import com.receipttagger.app.ui.home.GroupItem;
import com.receipttagger.app.util.DateUtils;

import java.util.List;

public class ReceiptListViewModel extends AndroidViewModel {

    private final ReceiptRepository repository;

    public ReceiptListViewModel(@NonNull Application application) {
        super(application);
        repository = ReceiptRepository.getInstance(application);
    }

    public LiveData<List<Receipt>> getReceipts(String groupType, String groupKey) {
        switch (groupType) {
            case GroupItem.TYPE_MONTH:
                long[] range = DateUtils.monthRange(groupKey);
                return repository.getByRange(range[0], range[1]);
            case GroupItem.TYPE_TAG:
                return repository.getByTag(groupKey);
            case GroupItem.TYPE_UNCLASSIFIED:
            default:
                return repository.getUnclassified();
        }
    }
}

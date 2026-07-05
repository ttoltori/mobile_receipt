package com.receipttagger.app.ui.home;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Transformations;

import com.receipttagger.app.data.model.Receipt;
import com.receipttagger.app.data.repository.ReceiptRepository;
import com.receipttagger.app.util.DateUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class HomeViewModel extends AndroidViewModel {

    private final ReceiptRepository repository;
    private final LiveData<List<Receipt>> allReceipts;

    private final LiveData<List<GroupItem>> monthGroups;
    private final LiveData<List<GroupItem>> tagGroups;
    private final LiveData<GroupItem> unclassifiedGroup;
    private final LiveData<String> thisMonthSummary;

    public HomeViewModel(@NonNull Application application) {
        super(application);
        repository = ReceiptRepository.getInstance(application);
        allReceipts = repository.getAllReceipts();

        monthGroups = Transformations.map(allReceipts, this::buildMonthGroups);
        tagGroups = Transformations.map(allReceipts, this::buildTagGroups);
        unclassifiedGroup = Transformations.map(allReceipts, this::buildUnclassifiedGroup);
        thisMonthSummary = Transformations.map(allReceipts, this::buildThisMonthSummary);
    }

    public LiveData<List<GroupItem>> getMonthGroups() {
        return monthGroups;
    }

    public LiveData<List<GroupItem>> getTagGroups() {
        return tagGroups;
    }

    public LiveData<GroupItem> getUnclassifiedGroup() {
        return unclassifiedGroup;
    }

    public LiveData<String> getThisMonthSummary() {
        return thisMonthSummary;
    }

    private List<GroupItem> buildMonthGroups(List<Receipt> receipts) {
        Map<String, int[]> countMap = new LinkedHashMap<>();
        Map<String, long[]> sumMap = new LinkedHashMap<>();
        List<String> orderedKeys = new ArrayList<>();

        if (receipts != null) {
            for (Receipt r : receipts) {
                String key = DateUtils.monthKey(r.capturedAt);
                if (!countMap.containsKey(key)) {
                    countMap.put(key, new int[]{0});
                    sumMap.put(key, new long[]{0});
                    orderedKeys.add(key);
                }
                countMap.get(key)[0] += 1;
                sumMap.get(key)[0] += r.amount;
            }
        }

        List<GroupItem> result = new ArrayList<>();
        for (String key : orderedKeys) {
            result.add(new GroupItem(GroupItem.TYPE_MONTH, key, DateUtils.monthTitle(key),
                    countMap.get(key)[0], sumMap.get(key)[0]));
        }
        return result;
    }

    private List<GroupItem> buildTagGroups(List<Receipt> receipts) {
        Map<String, int[]> countMap = new LinkedHashMap<>();
        Map<String, long[]> sumMap = new LinkedHashMap<>();

        if (receipts != null) {
            for (Receipt r : receipts) {
                if (r.tag == null || r.tag.trim().isEmpty()) {
                    continue;
                }
                String key = r.tag.trim();
                if (!countMap.containsKey(key)) {
                    countMap.put(key, new int[]{0});
                    sumMap.put(key, new long[]{0});
                }
                countMap.get(key)[0] += 1;
                sumMap.get(key)[0] += r.amount;
            }
        }

        List<GroupItem> result = new ArrayList<>();
        for (Map.Entry<String, int[]> entry : countMap.entrySet()) {
            String key = entry.getKey();
            result.add(new GroupItem(GroupItem.TYPE_TAG, key, key, entry.getValue()[0], sumMap.get(key)[0]));
        }
        result.sort((a, b) -> Integer.compare(b.count, a.count));
        return result;
    }

    private GroupItem buildUnclassifiedGroup(List<Receipt> receipts) {
        int count = 0;
        long sum = 0;
        if (receipts != null) {
            for (Receipt r : receipts) {
                if (r.tag == null || r.tag.trim().isEmpty()) {
                    count++;
                    sum += r.amount;
                }
            }
        }
        return new GroupItem(GroupItem.TYPE_UNCLASSIFIED, "", "미분류 영수증", count, sum);
    }

    private String buildThisMonthSummary(List<Receipt> receipts) {
        String currentKey = DateUtils.monthKey(System.currentTimeMillis());
        int count = 0;
        long sum = 0;
        if (receipts != null) {
            for (Receipt r : receipts) {
                if (DateUtils.monthKey(r.capturedAt).equals(currentKey)) {
                    count++;
                    sum += r.amount;
                }
            }
        }
        return count + "장 · " + com.receipttagger.app.util.MoneyFormatter.format(sum);
    }
}

package com.receipttagger.app.ui.list;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;

import com.receipttagger.app.R;
import com.receipttagger.app.data.model.Receipt;
import com.receipttagger.app.databinding.ActivityReceiptListBinding;
import com.receipttagger.app.ui.detail.ReceiptDetailActivity;
import com.receipttagger.app.util.InsetsUtils;
import com.receipttagger.app.util.MoneyFormatter;

import java.util.List;

public class ReceiptListActivity extends AppCompatActivity {

    public static final String EXTRA_GROUP_TYPE = "extra_group_type";
    public static final String EXTRA_GROUP_KEY = "extra_group_key";
    public static final String EXTRA_GROUP_TITLE = "extra_group_title";

    private ActivityReceiptListBinding binding;
    private ReceiptGridAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityReceiptListBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        String groupType = getIntent().getStringExtra(EXTRA_GROUP_TYPE);
        String groupKey = getIntent().getStringExtra(EXTRA_GROUP_KEY);
        String groupTitle = getIntent().getStringExtra(EXTRA_GROUP_TITLE);

        binding.textListTitle.setText(groupTitle);
        binding.buttonBack.setOnClickListener(v -> finish());

        adapter = new ReceiptGridAdapter(this::openDetail);
        binding.recyclerReceipts.setLayoutManager(new GridLayoutManager(this, 2));
        binding.recyclerReceipts.setAdapter(adapter);

        ReceiptListViewModel viewModel = new ViewModelProvider(this).get(ReceiptListViewModel.class);
        viewModel.getReceipts(groupType, groupKey).observe(this, this::renderReceipts);

        InsetsUtils.applyBottomPadding(binding.recyclerReceipts);
    }

    private void renderReceipts(List<Receipt> receipts) {
        adapter.submitList(receipts);
        int count = receipts == null ? 0 : receipts.size();
        long sum = 0;
        if (receipts != null) {
            for (Receipt r : receipts) {
                sum += r.amount;
            }
        }
        binding.textListSubtitle.setText(getString(R.string.list_subtitle_format, count, MoneyFormatter.format(sum)));

        boolean isEmpty = count == 0;
        binding.layoutEmptyState.setVisibility(isEmpty ? android.view.View.VISIBLE : android.view.View.GONE);
        binding.recyclerReceipts.setVisibility(isEmpty ? android.view.View.GONE : android.view.View.VISIBLE);
    }

    private void openDetail(Receipt receipt) {
        Intent intent = new Intent(this, ReceiptDetailActivity.class);
        intent.putExtra(ReceiptDetailActivity.EXTRA_RECEIPT_ID, receipt.id);
        startActivity(intent);
    }
}

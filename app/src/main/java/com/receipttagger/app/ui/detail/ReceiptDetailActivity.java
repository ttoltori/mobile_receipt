package com.receipttagger.app.ui.detail;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.bumptech.glide.Glide;
import com.google.android.material.snackbar.Snackbar;
import com.receipttagger.app.R;
import com.receipttagger.app.data.model.Receipt;
import com.receipttagger.app.databinding.ActivityReceiptDetailBinding;
import com.receipttagger.app.util.DateUtils;
import com.receipttagger.app.util.ImageStorage;
import com.receipttagger.app.util.InsetsUtils;
import com.receipttagger.app.util.MoneyFormatter;

import java.io.File;

public class ReceiptDetailActivity extends AppCompatActivity {

    public static final String EXTRA_RECEIPT_ID = "extra_receipt_id";

    private ActivityReceiptDetailBinding binding;
    private ReceiptDetailViewModel viewModel;
    private Receipt currentReceipt;

    private final Handler deleteHandler = new Handler(Looper.getMainLooper());
    private Runnable pendingDeleteRunnable;
    private Receipt pendingDeleteReceipt;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityReceiptDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        long receiptId = getIntent().getLongExtra(EXTRA_RECEIPT_ID, -1);
        viewModel = new ViewModelProvider(this).get(ReceiptDetailViewModel.class);

        binding.buttonBack.setOnClickListener(v -> finish());

        viewModel.getReceipt(receiptId).observe(this, receipt -> {
            if (receipt == null) {
                return;
            }
            currentReceipt = receipt;
            bindReceipt(receipt);
        });

        binding.buttonSave.setOnClickListener(v -> saveChanges());
        binding.buttonDelete.setOnClickListener(v -> confirmDelete());
        binding.buttonShare.setOnClickListener(v -> shareReceipt());

        InsetsUtils.applyBottomPadding(binding.contentContainer);
    }

    private void bindReceipt(Receipt receipt) {
        Glide.with(this).load(receipt.imagePath).into(binding.imageDetail);
        binding.editTag.setText(receipt.tag);
        binding.editAmount.setText(receipt.amount > 0 ? String.valueOf(receipt.amount) : "");
        binding.switchSubmitted.setChecked(receipt.isSubmitted);
        binding.textCapturedAt.setText(DateUtils.formatDateTime(receipt.capturedAt));
    }

    private void saveChanges() {
        if (currentReceipt == null) {
            return;
        }
        currentReceipt.tag = binding.editTag.getText().toString().trim();
        currentReceipt.amount = MoneyFormatter.parseDigitsOnly(binding.editAmount.getText().toString());
        currentReceipt.isSubmitted = binding.switchSubmitted.isChecked();
        viewModel.updateReceipt(currentReceipt);
        Toast.makeText(this, R.string.saved_message, Toast.LENGTH_SHORT).show();
    }

    private void confirmDelete() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_confirm_title)
                .setMessage(R.string.delete_confirm_message)
                .setPositiveButton(R.string.delete, (dialog, which) -> scheduleDelete())
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void scheduleDelete() {
        pendingDeleteReceipt = currentReceipt;
        pendingDeleteRunnable = () -> {
            viewModel.deleteReceipt(pendingDeleteReceipt);
            pendingDeleteReceipt = null;
            pendingDeleteRunnable = null;
            finish();
        };

        Snackbar.make(binding.getRoot(), R.string.delete_scheduled_message, Snackbar.LENGTH_LONG)
                .setAction(R.string.undo, v -> {
                    if (pendingDeleteRunnable != null) {
                        deleteHandler.removeCallbacks(pendingDeleteRunnable);
                        pendingDeleteRunnable = null;
                        pendingDeleteReceipt = null;
                    }
                })
                .show();

        deleteHandler.postDelayed(pendingDeleteRunnable, 3000);
    }

    private void shareReceipt() {
        if (currentReceipt == null || currentReceipt.imagePath == null) {
            return;
        }
        File file = new File(currentReceipt.imagePath);
        if (!file.exists()) {
            Toast.makeText(this, R.string.error_no_image, Toast.LENGTH_SHORT).show();
            return;
        }
        Uri uri = ImageStorage.getUriForFile(this, file);
        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("image/jpeg");
        shareIntent.putExtra(Intent.EXTRA_STREAM, uri);
        shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivity(Intent.createChooser(shareIntent, getString(R.string.share_title)));
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (pendingDeleteRunnable != null) {
            deleteHandler.removeCallbacks(pendingDeleteRunnable);
            if (pendingDeleteReceipt != null) {
                viewModel.deleteReceipt(pendingDeleteReceipt);
            }
            pendingDeleteRunnable = null;
            pendingDeleteReceipt = null;
        }
    }
}

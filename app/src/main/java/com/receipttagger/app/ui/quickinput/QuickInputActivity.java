package com.receipttagger.app.ui.quickinput;

import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.bumptech.glide.Glide;
import com.google.android.material.chip.Chip;
import com.receipttagger.app.R;
import com.receipttagger.app.data.model.TagHistory;
import com.receipttagger.app.databinding.ActivityQuickInputBinding;
import com.receipttagger.app.util.InsetsUtils;
import com.receipttagger.app.util.MoneyFormatter;
import com.receipttagger.app.util.TagAmountParser;

public class QuickInputActivity extends AppCompatActivity {

    public static final String EXTRA_IMAGE_PATH = "extra_image_path";

    private ActivityQuickInputBinding binding;
    private QuickInputViewModel viewModel;

    private String imagePath;
    private Long manualAmount;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityQuickInputBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        imagePath = getIntent().getStringExtra(EXTRA_IMAGE_PATH);
        viewModel = new ViewModelProvider(this).get(QuickInputViewModel.class);

        if (imagePath != null) {
            Glide.with(this).load(imagePath).into(binding.imagePreview);
        }

        binding.buttonBack.setOnClickListener(v -> finish());

        binding.editSmartInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                manualAmount = null;
                updatePreview();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        binding.buttonCalculator.setOnClickListener(v -> showAmountDialog());

        binding.buttonSave.setOnClickListener(v -> saveReceipt());

        viewModel.getTopTags().observe(this, this::renderTagSuggestions);

        InsetsUtils.applyBottomPadding(binding.contentContainer);

        updatePreview();
    }

    private void renderTagSuggestions(java.util.List<TagHistory> tags) {
        binding.chipGroupSuggestions.removeAllViews();
        if (tags == null) {
            return;
        }
        for (TagHistory tag : tags) {
            Chip chip = new Chip(this);
            chip.setText(tag.tagName);
            chip.setClickable(true);
            chip.setCheckable(false);
            chip.setOnClickListener(v -> applyTagSuggestion(tag.tagName));
            binding.chipGroupSuggestions.addView(chip);
        }
    }

    private void applyTagSuggestion(String tagName) {
        String current = binding.editSmartInput.getText().toString();
        TagAmountParser.ParsedResult parsed = TagAmountParser.parse(current);
        String amountSuffix = "";
        if (parsed.amount != null) {
            amountSuffix = " " + parsed.amount;
        }
        String newText = tagName + amountSuffix + " ";
        binding.editSmartInput.setText(newText);
        binding.editSmartInput.setSelection(newText.length());
        binding.editSmartInput.requestFocus();
    }

    private void updatePreview() {
        String text = binding.editSmartInput.getText().toString();
        TagAmountParser.ParsedResult parsed = TagAmountParser.parse(text);

        String tagPart = parsed.tag.isEmpty() ? getString(R.string.preview_tag_empty) : parsed.tag;
        long amount = manualAmount != null ? manualAmount : (parsed.amount != null ? parsed.amount : 0);

        String preview = getString(R.string.preview_format, tagPart, MoneyFormatter.format(amount));
        binding.textParsePreview.setText(preview);
    }

    private void showAmountDialog() {
        EditText editAmount = new EditText(this);
        editAmount.setInputType(InputType.TYPE_CLASS_NUMBER);
        editAmount.setHint(R.string.amount_dialog_hint);
        if (manualAmount != null) {
            editAmount.setText(String.valueOf(manualAmount));
        }

        new AlertDialog.Builder(this)
                .setTitle(R.string.amount_dialog_title)
                .setView(editAmount)
                .setPositiveButton(R.string.confirm, (dialog, which) -> {
                    long value = MoneyFormatter.parseDigitsOnly(editAmount.getText().toString());
                    manualAmount = value;
                    updatePreview();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void saveReceipt() {
        if (imagePath == null) {
            Toast.makeText(this, R.string.error_no_image, Toast.LENGTH_SHORT).show();
            return;
        }

        String text = binding.editSmartInput.getText().toString();
        TagAmountParser.ParsedResult parsed = TagAmountParser.parse(text);

        String tag = parsed.tag;
        long amount = manualAmount != null ? manualAmount : (parsed.amount != null ? parsed.amount : 0);

        binding.buttonSave.setEnabled(false);
        viewModel.saveReceipt(imagePath, tag, amount, id -> {
            Toast.makeText(this, R.string.saved_message, Toast.LENGTH_SHORT).show();
            finish();
        });
    }
}

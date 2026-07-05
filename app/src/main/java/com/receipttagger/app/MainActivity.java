package com.receipttagger.app;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.tabs.TabLayout;
import com.receipttagger.app.databinding.ActivityMainBinding;
import com.receipttagger.app.ui.home.CaptureSourceBottomSheet;
import com.receipttagger.app.ui.home.GroupAdapter;
import com.receipttagger.app.ui.home.GroupItem;
import com.receipttagger.app.ui.home.HomeViewModel;
import com.receipttagger.app.ui.list.ReceiptListActivity;
import com.receipttagger.app.ui.quickinput.QuickInputActivity;
import com.receipttagger.app.util.ImageStorage;
import com.receipttagger.app.util.InsetsUtils;

import java.io.File;
import java.io.IOException;

public class MainActivity extends AppCompatActivity implements CaptureSourceBottomSheet.Callback {

    private ActivityMainBinding binding;
    private HomeViewModel viewModel;
    private GroupAdapter groupAdapter;

    private File pendingCameraFile;
    private Uri pendingCameraUri;

    private ActivityResultLauncher<Uri> takePictureLauncher;
    private ActivityResultLauncher<PickVisualMediaRequest> pickMediaLauncher;
    private ActivityResultLauncher<String> requestCameraPermissionLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        viewModel = new ViewModelProvider(this).get(HomeViewModel.class);

        setupLaunchers();
        setupRecyclerView();
        setupTabs();
        setupClicks();
        observeData();

        InsetsUtils.applyBottomMargin(binding.fabCapture);
    }

    private void setupLaunchers() {
        takePictureLauncher = registerForActivityResult(
                new ActivityResultContracts.TakePicture(), success -> {
                    if (success && pendingCameraFile != null) {
                        try {
                            ImageStorage.compressInPlace(pendingCameraFile);
                            openQuickInput(pendingCameraFile.getAbsolutePath());
                        } catch (IOException e) {
                            Toast.makeText(this, "이미지 처리 중 오류가 발생했습니다.", Toast.LENGTH_SHORT).show();
                        }
                    } else if (pendingCameraFile != null && pendingCameraFile.exists()) {
                        pendingCameraFile.delete();
                    }
                });

        pickMediaLauncher = registerForActivityResult(
                new ActivityResultContracts.PickVisualMedia(), uri -> {
                    if (uri != null) {
                        com.receipttagger.app.util.AppExecutors.getInstance().diskIo(() -> {
                            try {
                                String path = ImageStorage.copyFromContentUri(this, uri);
                                com.receipttagger.app.util.AppExecutors.getInstance()
                                        .mainThread(() -> openQuickInput(path));
                            } catch (IOException e) {
                                com.receipttagger.app.util.AppExecutors.getInstance().mainThread(() ->
                                        Toast.makeText(this, "이미지를 불러올 수 없습니다.", Toast.LENGTH_SHORT).show());
                            }
                        });
                    }
                });

        requestCameraPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(), granted -> {
                    if (granted) {
                        launchCamera();
                    } else {
                        Toast.makeText(this, "카메라 권한이 필요합니다.", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void setupRecyclerView() {
        groupAdapter = new GroupAdapter(this::onGroupClick);
        binding.recyclerGroups.setLayoutManager(new LinearLayoutManager(this));
        binding.recyclerGroups.setAdapter(groupAdapter);
    }

    private void setupTabs() {
        binding.tabGroupType.addTab(binding.tabGroupType.newTab().setText(R.string.tab_month));
        binding.tabGroupType.addTab(binding.tabGroupType.newTab().setText(R.string.tab_tag));
        binding.tabGroupType.addTab(binding.tabGroupType.newTab().setText(R.string.tab_unclassified));

        binding.tabGroupType.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                updateGroupListForTab(tab.getPosition());
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });
    }

    private void setupClicks() {
        binding.fabCapture.setOnClickListener(v -> {
            CaptureSourceBottomSheet sheet = new CaptureSourceBottomSheet();
            sheet.setCallback(this);
            sheet.show(getSupportFragmentManager(), "capture_source");
        });
    }

    private void observeData() {
        viewModel.getThisMonthSummary().observe(this, summary ->
                binding.textThisMonthSummary.setText(getString(R.string.this_month_summary_format, summary)));

        viewModel.getMonthGroups().observe(this, groups -> {
            if (binding.tabGroupType.getSelectedTabPosition() == 0) {
                groupAdapter.submitList(groups);
                updateEmptyView(groups == null || groups.isEmpty());
            }
        });

        viewModel.getTagGroups().observe(this, groups -> {
            if (binding.tabGroupType.getSelectedTabPosition() == 1) {
                groupAdapter.submitList(groups);
                updateEmptyView(groups == null || groups.isEmpty());
            }
        });

        viewModel.getUnclassifiedGroup().observe(this, group -> {
            if (binding.tabGroupType.getSelectedTabPosition() == 2) {
                java.util.List<GroupItem> single = new java.util.ArrayList<>();
                if (group != null && group.count > 0) {
                    single.add(group);
                }
                groupAdapter.submitList(single);
                updateEmptyView(single.isEmpty());
            }
        });
    }

    private void updateGroupListForTab(int position) {
        if (position == 0) {
            java.util.List<GroupItem> value = viewModel.getMonthGroups().getValue();
            groupAdapter.submitList(value);
            updateEmptyView(value == null || value.isEmpty());
        } else if (position == 1) {
            java.util.List<GroupItem> value = viewModel.getTagGroups().getValue();
            groupAdapter.submitList(value);
            updateEmptyView(value == null || value.isEmpty());
        } else {
            GroupItem value = viewModel.getUnclassifiedGroup().getValue();
            java.util.List<GroupItem> single = new java.util.ArrayList<>();
            if (value != null && value.count > 0) {
                single.add(value);
            }
            groupAdapter.submitList(single);
            updateEmptyView(single.isEmpty());
        }
    }

    private void updateEmptyView(boolean isEmpty) {
        binding.layoutEmptyState.setVisibility(isEmpty ? android.view.View.VISIBLE : android.view.View.GONE);
        binding.recyclerGroups.setVisibility(isEmpty ? android.view.View.GONE : android.view.View.VISIBLE);
    }

    private void onGroupClick(GroupItem item) {
        Intent intent = new Intent(this, ReceiptListActivity.class);
        intent.putExtra(ReceiptListActivity.EXTRA_GROUP_TYPE, item.type);
        intent.putExtra(ReceiptListActivity.EXTRA_GROUP_KEY, item.key);
        intent.putExtra(ReceiptListActivity.EXTRA_GROUP_TITLE, item.title);
        startActivity(intent);
    }

    private void openQuickInput(String imagePath) {
        Intent intent = new Intent(this, QuickInputActivity.class);
        intent.putExtra(QuickInputActivity.EXTRA_IMAGE_PATH, imagePath);
        startActivity(intent);
    }

    @Override
    public void onCameraSelected() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            launchCamera();
        } else {
            requestCameraPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void launchCamera() {
        try {
            pendingCameraFile = ImageStorage.createNewImageFile(this);
            pendingCameraUri = ImageStorage.getUriForFile(this, pendingCameraFile);
            takePictureLauncher.launch(pendingCameraUri);
        } catch (IOException e) {
            Toast.makeText(this, "카메라를 실행할 수 없습니다.", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onGallerySelected() {
        pickMediaLauncher.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build());
    }
}

package com.receipttagger.app.ui.home;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.receipttagger.app.R;

public class CaptureSourceBottomSheet extends BottomSheetDialogFragment {

    public interface Callback {
        void onCameraSelected();

        void onGallerySelected();
    }

    private Callback callback;

    public void setCallback(Callback callback) {
        this.callback = callback;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                              @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.bottom_sheet_capture_source, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        view.findViewById(R.id.buttonCamera).setOnClickListener(v -> {
            dismiss();
            if (callback != null) {
                callback.onCameraSelected();
            }
        });

        view.findViewById(R.id.buttonGallery).setOnClickListener(v -> {
            dismiss();
            if (callback != null) {
                callback.onGallerySelected();
            }
        });
    }
}

package com.receipttagger.app.util;

import android.view.View;
import android.view.ViewGroup;

import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/**
 * targetSdk 35(Android 15) 이상에서는 엣지투엣지가 강제되어 화면 하단 시스템 내비게이션 바
 * 영역까지 컨텐츠가 그려진다. 하단에 고정된 버튼/영역이 내비게이션 바에 가려지지 않도록
 * WindowInsets 만큼 패딩/마진을 보정한다.
 */
public class InsetsUtils {

    public static void applyBottomPadding(View view) {
        int paddingLeft = view.getPaddingLeft();
        int paddingTop = view.getPaddingTop();
        int paddingRight = view.getPaddingRight();
        int basePaddingBottom = view.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(view, (v, insets) -> {
            int bottomInset = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom;
            v.setPadding(paddingLeft, paddingTop, paddingRight, basePaddingBottom + bottomInset);
            return insets;
        });
    }

    public static void applyBottomMargin(View view) {
        ViewGroup.MarginLayoutParams initialParams = (ViewGroup.MarginLayoutParams) view.getLayoutParams();
        int baseBottomMargin = initialParams.bottomMargin;

        ViewCompat.setOnApplyWindowInsetsListener(view, (v, insets) -> {
            int bottomInset = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom;
            ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) v.getLayoutParams();
            params.bottomMargin = baseBottomMargin + bottomInset;
            v.setLayoutParams(params);
            return insets;
        });
    }
}

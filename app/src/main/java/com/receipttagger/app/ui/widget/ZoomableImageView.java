package com.receipttagger.app.ui.widget;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Matrix;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;

import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatImageView;

/**
 * 핀치 줌(Pinch to zoom)과 패닝(Panning)을 지원하는 ImageView.
 * scaleType은 내부적으로 항상 MATRIX로 강제되며, 확대/이동은 Matrix로 직접 관리한다.
 */
public class ZoomableImageView extends AppCompatImageView {

    private static final float MIN_SCALE_MULTIPLIER = 1f;
    private static final float MAX_SCALE_MULTIPLIER = 5f;

    private static final float DOUBLE_TAP_SCALE_MULTIPLIER = 3f;
    private static final long ZOOM_ANIMATION_DURATION_MS = 220L;

    private final Matrix matrix = new Matrix();
    private final float[] matrixValues = new float[9];
    private final ScaleGestureDetector scaleGestureDetector;
    private final GestureDetector gestureDetector;
    private ValueAnimator zoomAnimator;

    private float lastTouchX;
    private float lastTouchY;
    private boolean isPanning = false;

    private int viewWidth;
    private int viewHeight;
    private float baseScale = 1f;
    private float drawableWidth;
    private float drawableHeight;

    public ZoomableImageView(Context context) {
        this(context, null);
    }

    public ZoomableImageView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        setScaleType(ScaleType.MATRIX);
        scaleGestureDetector = new ScaleGestureDetector(context, new ScaleListener());
        gestureDetector = new GestureDetector(context, new GestureListener());
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        viewWidth = w;
        viewHeight = h;
        resetToFit();
    }

    @Override
    public void setImageDrawable(@Nullable Drawable drawable) {
        super.setImageDrawable(drawable);
        resetToFit();
    }

    @Override
    public void setImageBitmap(Bitmap bitmap) {
        super.setImageBitmap(bitmap);
        resetToFit();
    }

    private void resetToFit() {
        Drawable drawable = getDrawable();
        if (drawable == null || viewWidth == 0 || viewHeight == 0) {
            return;
        }
        drawableWidth = drawable.getIntrinsicWidth();
        drawableHeight = drawable.getIntrinsicHeight();
        if (drawableWidth <= 0 || drawableHeight <= 0) {
            return;
        }

        baseScale = Math.min(viewWidth / drawableWidth, viewHeight / drawableHeight);
        float dx = (viewWidth - drawableWidth * baseScale) / 2f;
        float dy = (viewHeight - drawableHeight * baseScale) / 2f;

        matrix.reset();
        matrix.postScale(baseScale, baseScale);
        matrix.postTranslate(dx, dy);
        setImageMatrix(matrix);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        scaleGestureDetector.onTouchEvent(event);
        gestureDetector.onTouchEvent(event);

        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                lastTouchX = event.getX();
                lastTouchY = event.getY();
                isPanning = true;
                requestParentDisallowIntercept(true);
                break;

            case MotionEvent.ACTION_MOVE:
                if (isPanning && event.getPointerCount() == 1 && !scaleGestureDetector.isInProgress()) {
                    float dx = event.getX() - lastTouchX;
                    float dy = event.getY() - lastTouchY;
                    matrix.postTranslate(dx, dy);
                    clampTranslation();
                    setImageMatrix(matrix);
                    lastTouchX = event.getX();
                    lastTouchY = event.getY();
                }
                break;

            case MotionEvent.ACTION_POINTER_DOWN:
                isPanning = false;
                break;

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                isPanning = false;
                requestParentDisallowIntercept(false);
                break;

            case MotionEvent.ACTION_POINTER_UP:
                if (event.getPointerCount() - 1 <= 1) {
                    int remainingIndex = event.getActionIndex() == 0 ? 1 : 0;
                    if (remainingIndex < event.getPointerCount()) {
                        lastTouchX = event.getX(remainingIndex);
                        lastTouchY = event.getY(remainingIndex);
                    }
                    isPanning = true;
                }
                break;
            default:
                break;
        }
        return true;
    }

    private void requestParentDisallowIntercept(boolean disallow) {
        if (getParent() != null) {
            getParent().requestDisallowInterceptTouchEvent(disallow);
        }
    }

    private float getCurrentScale() {
        matrix.getValues(matrixValues);
        return matrixValues[Matrix.MSCALE_X];
    }

    private void clampTranslation() {
        matrix.getValues(matrixValues);
        clampValues(matrixValues);
        matrix.setValues(matrixValues);
    }

    private void clampValues(float[] values) {
        float scale = values[Matrix.MSCALE_X];
        float transX = values[Matrix.MTRANS_X];
        float transY = values[Matrix.MTRANS_Y];

        float scaledWidth = drawableWidth * scale;
        float scaledHeight = drawableHeight * scale;

        float minTransX;
        float maxTransX;
        if (scaledWidth <= viewWidth) {
            minTransX = maxTransX = (viewWidth - scaledWidth) / 2f;
        } else {
            minTransX = viewWidth - scaledWidth;
            maxTransX = 0f;
        }

        float minTransY;
        float maxTransY;
        if (scaledHeight <= viewHeight) {
            minTransY = maxTransY = (viewHeight - scaledHeight) / 2f;
        } else {
            minTransY = viewHeight - scaledHeight;
            maxTransY = 0f;
        }

        values[Matrix.MTRANS_X] = Math.min(Math.max(transX, minTransX), maxTransX);
        values[Matrix.MTRANS_Y] = Math.min(Math.max(transY, minTransY), maxTransY);
    }

    private void animateDoubleTapZoom(float focusX, float focusY) {
        if (drawableWidth <= 0 || drawableHeight <= 0) {
            return;
        }
        if (zoomAnimator != null && zoomAnimator.isRunning()) {
            zoomAnimator.cancel();
        }

        float[] startValues = new float[9];
        matrix.getValues(startValues);
        float currentScale = startValues[Matrix.MSCALE_X];

        boolean isZoomedIn = currentScale > baseScale * 1.05f;
        float targetScale = isZoomedIn ? baseScale : baseScale * DOUBLE_TAP_SCALE_MULTIPLIER;
        float scaleFactor = targetScale / currentScale;

        Matrix endMatrix = new Matrix(matrix);
        endMatrix.postScale(scaleFactor, scaleFactor, focusX, focusY);
        float[] endValues = new float[9];
        endMatrix.getValues(endValues);
        clampValues(endValues);

        zoomAnimator = ValueAnimator.ofFloat(0f, 1f);
        zoomAnimator.setDuration(ZOOM_ANIMATION_DURATION_MS);
        float[] frameValues = new float[9];
        zoomAnimator.addUpdateListener(animation -> {
            float fraction = (float) animation.getAnimatedValue();
            for (int i = 0; i < 9; i++) {
                frameValues[i] = startValues[i] + (endValues[i] - startValues[i]) * fraction;
            }
            matrix.setValues(frameValues);
            setImageMatrix(matrix);
        });
        zoomAnimator.start();
    }

    private class ScaleListener extends ScaleGestureDetector.SimpleOnScaleGestureListener {
        @Override
        public boolean onScale(ScaleGestureDetector detector) {
            if (drawableWidth <= 0 || drawableHeight <= 0) {
                return true;
            }

            float currentScale = getCurrentScale();
            float scaleFactor = detector.getScaleFactor();
            float newScale = currentScale * scaleFactor;

            float minAllowedScale = baseScale * MIN_SCALE_MULTIPLIER;
            float maxAllowedScale = baseScale * MAX_SCALE_MULTIPLIER;

            if (newScale < minAllowedScale) {
                scaleFactor = minAllowedScale / currentScale;
            } else if (newScale > maxAllowedScale) {
                scaleFactor = maxAllowedScale / currentScale;
            }

            matrix.postScale(scaleFactor, scaleFactor, detector.getFocusX(), detector.getFocusY());
            clampTranslation();
            setImageMatrix(matrix);
            return true;
        }
    }

    private class GestureListener extends GestureDetector.SimpleOnGestureListener {
        @Override
        public boolean onDoubleTap(MotionEvent e) {
            animateDoubleTapZoom(e.getX(), e.getY());
            return true;
        }
    }
}

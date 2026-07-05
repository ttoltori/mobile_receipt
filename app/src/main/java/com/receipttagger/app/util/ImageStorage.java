package com.receipttagger.app.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.net.Uri;

import androidx.core.content.FileProvider;
import androidx.exifinterface.media.ExifInterface;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class ImageStorage {

    private static final int MAX_DIMENSION = 1600;
    private static final int JPEG_QUALITY = 82;

    public static File createNewImageFile(Context context) throws IOException {
        File dir = new File(context.getFilesDir(), "receipts");
        if (!dir.exists()) {
            dir.mkdirs();
        }
        String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.KOREA).format(new Date());
        return new File(dir, "receipt_" + timestamp + ".jpg");
    }

    public static Uri getUriForFile(Context context, File file) {
        return FileProvider.getUriForFile(context, context.getPackageName() + ".fileprovider", file);
    }

    /**
     * 카메라로 촬영되어 이미 파일에 저장된 원본 이미지를 리사이즈/압축하여 같은 경로에 덮어쓴다.
     */
    public static void compressInPlace(File file) throws IOException {
        int sampleSize = calculateSampleSize(file.getAbsolutePath());
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = sampleSize;
        Bitmap bitmap = BitmapFactory.decodeFile(file.getAbsolutePath(), options);
        if (bitmap == null) {
            throw new IOException("이미지를 디코딩할 수 없습니다.");
        }

        int rotation = readRotationDegrees(file.getAbsolutePath());
        bitmap = rotateAndScale(bitmap, rotation);

        try (OutputStream out = new FileOutputStream(file)) {
            bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out);
        } finally {
            bitmap.recycle();
        }
    }

    /**
     * 갤러리 등 외부 Uri에서 이미지를 읽어 내부 저장소에 새 파일로 복사/압축한다.
     */
    public static String copyFromContentUri(Context context, Uri sourceUri) throws IOException {
        File destFile = createNewImageFile(context);

        BitmapFactory.Options boundsOptions = new BitmapFactory.Options();
        boundsOptions.inJustDecodeBounds = true;
        try (InputStream boundsStream = context.getContentResolver().openInputStream(sourceUri)) {
            BitmapFactory.decodeStream(boundsStream, null, boundsOptions);
        }

        int sampleSize = computeSampleSize(boundsOptions.outWidth, boundsOptions.outHeight);

        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = sampleSize;
        Bitmap bitmap;
        try (InputStream stream = context.getContentResolver().openInputStream(sourceUri)) {
            bitmap = BitmapFactory.decodeStream(stream, null, options);
        }
        if (bitmap == null) {
            throw new IOException("이미지를 불러올 수 없습니다.");
        }

        int rotation = 0;
        try (InputStream exifStream = context.getContentResolver().openInputStream(sourceUri)) {
            if (exifStream != null) {
                ExifInterface exif = new ExifInterface(exifStream);
                rotation = exifOrientationToDegrees(
                        exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL));
            }
        } catch (IOException ignored) {
            // EXIF 정보가 없어도 계속 진행
        }

        bitmap = rotateAndScale(bitmap, rotation);

        try (OutputStream out = new FileOutputStream(destFile)) {
            bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out);
        } finally {
            bitmap.recycle();
        }

        return destFile.getAbsolutePath();
    }

    private static int calculateSampleSize(String path) {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(path, options);
        return computeSampleSize(options.outWidth, options.outHeight);
    }

    private static int computeSampleSize(int width, int height) {
        int sampleSize = 1;
        int largerDimension = Math.max(width, height);
        while (largerDimension / sampleSize > MAX_DIMENSION * 2) {
            sampleSize *= 2;
        }
        return sampleSize;
    }

    private static Bitmap rotateAndScale(Bitmap source, int rotationDegrees) {
        Bitmap rotated = source;
        if (rotationDegrees != 0) {
            Matrix matrix = new Matrix();
            matrix.postRotate(rotationDegrees);
            rotated = Bitmap.createBitmap(source, 0, 0, source.getWidth(), source.getHeight(), matrix, true);
            if (rotated != source) {
                source.recycle();
            }
        }

        int width = rotated.getWidth();
        int height = rotated.getHeight();
        int largerDimension = Math.max(width, height);
        if (largerDimension <= MAX_DIMENSION) {
            return rotated;
        }

        float scale = (float) MAX_DIMENSION / largerDimension;
        int newWidth = Math.round(width * scale);
        int newHeight = Math.round(height * scale);
        Bitmap scaled = Bitmap.createScaledBitmap(rotated, newWidth, newHeight, true);
        if (scaled != rotated) {
            rotated.recycle();
        }
        return scaled;
    }

    private static int readRotationDegrees(String path) {
        try {
            ExifInterface exif = new ExifInterface(path);
            int orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            return exifOrientationToDegrees(orientation);
        } catch (IOException e) {
            return 0;
        }
    }

    private static int exifOrientationToDegrees(int orientation) {
        switch (orientation) {
            case ExifInterface.ORIENTATION_ROTATE_90:
                return 90;
            case ExifInterface.ORIENTATION_ROTATE_180:
                return 180;
            case ExifInterface.ORIENTATION_ROTATE_270:
                return 270;
            default:
                return 0;
        }
    }
}

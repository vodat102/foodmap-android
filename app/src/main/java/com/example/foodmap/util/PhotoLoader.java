package com.example.foodmap.util;

import android.annotation.SuppressLint;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;
import androidx.annotation.WorkerThread;

import java.io.IOException;

/** Đọc ảnh check-in đã thu nhỏ và xoay đúng chiều. */
@SuppressLint("ExifInterface") // Chỉ đọc góc xoay của JPEG do app tự chụp, không cần thêm thư viện.
public final class PhotoLoader {
    private static final String TAG = "PhotoLoader";

    private PhotoLoader() {
        // Lớp tiện ích: chỉ có hàm static, không tạo đối tượng.
    }

    /**
     * @param maxSide cạnh dài mong muốn (px); ảnh trả về có thể lớn hơn, nhưng chưa tới 2 lần
     * @return {@code null} nếu file không có, không phải ảnh hoặc máy không đủ bộ nhớ
     */
    @WorkerThread
    @Nullable
    public static Bitmap load(@NonNull String path, int maxSide) {
        // Lần 1 chỉ đọc kích thước, chưa cấp bộ nhớ cho ảnh.
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(path, options);
        if (options.outWidth <= 0 || options.outHeight <= 0) {
            return null;
        }

        options.inSampleSize = calculateInSampleSize(options.outWidth, options.outHeight, maxSide);
        options.inJustDecodeBounds = false;
        try {
            Bitmap bitmap = BitmapFactory.decodeFile(path, options);
            return bitmap == null ? null : rotate(bitmap, readRotationDegrees(path));
        } catch (OutOfMemoryError e) {
            Log.e(TAG, "Không đủ bộ nhớ để đọc ảnh", e);
            return null;
        }
    }

    /** Lũy thừa 2 lớn nhất mà cạnh dài sau khi chia vẫn không nhỏ hơn {@code maxSide}. */
    @VisibleForTesting
    static int calculateInSampleSize(int width, int height, int maxSide) {
        int longSide = Math.max(width, height);
        int sampleSize = 1;
        while (maxSide > 0 && longSide / (sampleSize * 2) >= maxSide) {
            sampleSize *= 2;
        }
        return sampleSize;
    }

    /** Camera thường lưu ảnh theo chiều cảm biến kèm góc xoay trong EXIF; BitmapFactory bỏ qua góc này. */
    private static int readRotationDegrees(@NonNull String path) {
        try {
            int orientation = new ExifInterface(path).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            return toDegrees(orientation);
        } catch (IOException e) {
            Log.w(TAG, "Không đọc được EXIF, giữ nguyên chiều ảnh", e);
            return 0;
        }
    }

    @VisibleForTesting
    static int toDegrees(int exifOrientation) {
        switch (exifOrientation) {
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

    @NonNull
    private static Bitmap rotate(@NonNull Bitmap bitmap, int degrees) {
        if (degrees == 0) {
            return bitmap;
        }
        Matrix matrix = new Matrix();
        matrix.postRotate(degrees);
        Bitmap rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(),
                matrix, true);
        if (rotated != bitmap) {
            // Ảnh chưa xoay không dùng nữa, trả bộ nhớ ngay.
            bitmap.recycle();
        }
        return rotated;
    }
}

package com.example.foodmap.ui.restaurant;

import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.util.LruCache;
import android.widget.ImageView;

import androidx.annotation.DrawableRes;
import androidx.annotation.MainThread;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.foodmap.R;
import com.example.foodmap.util.AppExecutors;

import java.io.IOException;
import java.io.InputStream;
import java.lang.ref.WeakReference;

/**
 * Nạp ảnh quán từ thư mục {@code assets/images/} trên luồng nền {@link AppExecutors#io()}.
 * Chặn path traversal, giảm mẫu bằng {@code inSampleSize}, gắn tag để tránh ghi đè sai
 * khi đổi quán nhanh hoặc View bị hủy, và luôn rơi về drawable mặc định khi lỗi/thiếu ảnh.
 *
 * <p>Ảnh đã đọc được giữ trong {@link LruCache}: nhiều quán dùng chung một hình theo loại món, và
 * cuộn danh sách không bị nháy hình thay thế.
 */
public final class AssetImageLoader {

    private static final String TAG = "AssetImageLoader";
    private static final String IMAGES_DIR = "images/";
    private static final int DEFAULT_MAX_WIDTH_PX = 1080;
    private static final int DEFAULT_MAX_HEIGHT_PX = 720;

    private static final int THUMBNAIL_MAX_PX = 240;
    private static final int CACHE_MAX_KB = 8 * 1024;

    /** Chỉ đọc và ghi trên main thread. Khóa gồm cả kích thước vì cùng một ảnh có bản nhỏ và bản lớn. */
    private static final LruCache<String, Bitmap> CACHE = new LruCache<>(CACHE_MAX_KB) {
        @Override
        protected int sizeOf(@NonNull String key, @NonNull Bitmap bitmap) {
            return bitmap.getByteCount() / 1024;
        }
    };

    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    private AssetImageLoader() {
    }

    /** Ảnh nhỏ của quán trong các danh sách. */
    @MainThread
    public static void loadThumbnail(@NonNull ImageView imageView, @Nullable String imageName) {
        load(imageView, imageName, R.drawable.ic_restaurant_placeholder,
                THUMBNAIL_MAX_PX, THUMBNAIL_MAX_PX);
    }

    @MainThread
    public static void load(
            @NonNull ImageView imageView,
            @Nullable String imageName,
            @DrawableRes int placeholderResId) {
        load(imageView, imageName, placeholderResId, DEFAULT_MAX_WIDTH_PX, DEFAULT_MAX_HEIGHT_PX);
    }

    @MainThread
    public static void load(
            @NonNull ImageView imageView,
            @Nullable String imageName,
            @DrawableRes int placeholderResId,
            int maxWidthPx,
            int maxHeightPx) {
        String safeName = sanitizeImageName(imageName);
        if (safeName == null) {
            imageView.setTag(null);
            showPlaceholder(imageView, placeholderResId);
            return;
        }

        String assetPath = IMAGES_DIR + safeName;
        imageView.setTag(assetPath);

        String cacheKey = assetPath + "@" + maxWidthPx + "x" + maxHeightPx;
        Bitmap cached = CACHE.get(cacheKey);
        if (cached != null) {
            showPhoto(imageView, cached);
            return;
        }
        showPlaceholder(imageView, placeholderResId);

        AssetManager assets = imageView.getContext().getApplicationContext().getAssets();
        WeakReference<ImageView> imageViewRef = new WeakReference<>(imageView);

        AppExecutors.io().execute(() -> {
            Bitmap bitmap = decodeFromAssets(assets, assetPath, maxWidthPx, maxHeightPx);
            MAIN_HANDLER.post(() -> {
                if (bitmap != null) {
                    CACHE.put(cacheKey, bitmap);
                }
                ImageView target = imageViewRef.get();
                if (target == null) {
                    return;
                }
                if (!assetPath.equals(target.getTag())) {
                    return;
                }
                if (bitmap != null) {
                    showPhoto(target, bitmap);
                } else {
                    showPlaceholder(target, placeholderResId);
                }
            });
        });
    }

    private static void showPhoto(@NonNull ImageView imageView, @NonNull Bitmap bitmap) {
        imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        imageView.setImageBitmap(bitmap);
    }

    /** Icon thay thế giữ đúng kích thước ở giữa khung; chỉ ảnh thật mới phóng to cho kín khung. */
    private static void showPlaceholder(@NonNull ImageView imageView, @DrawableRes int placeholderResId) {
        imageView.setScaleType(ImageView.ScaleType.CENTER);
        imageView.setImageResource(placeholderResId);
    }

    @Nullable
    private static String sanitizeImageName(@Nullable String imageName) {
        if (imageName == null) {
            return null;
        }
        String trimmed = imageName.trim();
        if (trimmed.isEmpty()
                || trimmed.contains("/")
                || trimmed.contains("\\")
                || trimmed.contains("..")) {
            return null;
        }
        return trimmed;
    }

    @Nullable
    private static Bitmap decodeFromAssets(
            @NonNull AssetManager assets,
            @NonNull String assetPath,
            int maxWidthPx,
            int maxHeightPx) {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;

        try (InputStream stream = assets.open(assetPath)) {
            BitmapFactory.decodeStream(stream, null, bounds);
        } catch (IOException e) {
            Log.w(TAG, "Không tìm thấy ảnh asset: " + assetPath);
            return null;
        }

        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            return null;
        }

        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = calculateInSampleSize(
                bounds.outWidth, bounds.outHeight, maxWidthPx, maxHeightPx);

        try (InputStream stream = assets.open(assetPath)) {
            return BitmapFactory.decodeStream(stream, null, options);
        } catch (IOException | OutOfMemoryError e) {
            Log.w(TAG, "Không giải mã được ảnh asset: " + assetPath, e);
            return null;
        }
    }

    private static int calculateInSampleSize(
            int width, int height, int reqWidth, int reqHeight) {
        int inSampleSize = 1;
        if (reqWidth <= 0 || reqHeight <= 0) {
            return inSampleSize;
        }
        if (height > reqHeight || width > reqWidth) {
            int halfHeight = height / 2;
            int halfWidth = width / 2;
            while ((halfHeight / inSampleSize) >= reqHeight
                    && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2;
            }
        }
        return inSampleSize;
    }
}

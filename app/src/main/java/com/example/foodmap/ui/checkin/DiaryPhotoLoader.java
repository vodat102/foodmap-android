package com.example.foodmap.ui.checkin;

import android.graphics.Bitmap;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;

import androidx.annotation.MainThread;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.foodmap.util.PhotoLoader;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Tải ảnh thu nhỏ cho Nhật ký và giữ lại các ảnh vừa xem.
 *
 * <p>Dùng luồng riêng, không dùng {@code AppExecutors.io()}: luồng đó chung với database, cuộn nhanh
 * sẽ làm hàng chục ảnh chen trước thao tác lưu hoặc xóa check-in.
 */
class DiaryPhotoLoader {

    interface Callback {
        /** Chạy trên main thread; {@code photo} là null khi không đọc được ảnh. */
        void onLoaded(@Nullable Bitmap photo);
    }

    /** Một lần tải. Hủy rồi thì callback không được gọi nữa. */
    static final class Request {
        private volatile boolean cancelled;

        void cancel() {
            cancelled = true;
        }
    }

    private final ExecutorService executor = Executors.newSingleThreadExecutor(
            task -> new Thread(task, "foodmap-diary-photo"));
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    /** Tối đa 1/8 bộ nhớ của app, tính theo KB. Đầy thì bỏ ảnh lâu chưa dùng nhất. */
    private final LruCache<String, Bitmap> cache =
            new LruCache<>((int) (Runtime.getRuntime().maxMemory() / 1024 / 8)) {
                @Override
                protected int sizeOf(String path, Bitmap photo) {
                    return photo.getByteCount() / 1024;
                }
            };

    @Nullable
    Bitmap getCached(@NonNull String path) {
        return cache.get(path);
    }

    @MainThread
    @NonNull
    Request load(@NonNull String path, int maxSide, @NonNull Callback callback) {
        Request request = new Request();
        executor.execute(() -> {
            if (request.cancelled) {
                // Thẻ đã cuộn qua trong lúc chờ: không tốn công đọc ảnh.
                return;
            }
            Bitmap photo = PhotoLoader.load(path, maxSide);
            if (photo != null) {
                cache.put(path, photo);
            }
            mainHandler.post(() -> {
                if (!request.cancelled) {
                    callback.onLoaded(photo);
                }
            });
        });
        return request;
    }

    void shutdown() {
        executor.shutdownNow();
    }
}

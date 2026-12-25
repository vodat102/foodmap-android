package com.example.foodmap.util;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.VisibleForTesting;
import androidx.annotation.WorkerThread;

import java.io.File;
import java.util.UUID;

/**
 * Quản lý file ảnh check-in trong {@code getFilesDir()/checkins}: bộ nhớ riêng của app, app khác
 * không đọc được và không cần xin quyền bộ nhớ. Room chỉ lưu đường dẫn đầy đủ của file.
 */
public class PhotoStorage {
    private static final String DIRECTORY = "checkins";

    private final File directory;

    public PhotoStorage(@NonNull Context context) {
        this(context.getFilesDir());
    }

    @VisibleForTesting
    PhotoStorage(@NonNull File filesDir) {
        directory = new File(filesDir, DIRECTORY);
    }

    /** Tạo thư mục ảnh nếu chưa có. CameraX không tự tạo thư mục khi lưu. */
    @WorkerThread
    public boolean prepareDirectory() {
        return directory.isDirectory() || directory.mkdirs();
    }

    /** Chỉ đặt tên, chưa tạo file. Tên là UUID nên hai lần chụp không ghi đè nhau. */
    @NonNull
    public File newPhotoFile() {
        return new File(directory, UUID.randomUUID() + ".jpg");
    }

    /**
     * Xóa một ảnh check-in. Bỏ qua file nằm ngoài thư mục ảnh.
     *
     * @return {@code true} nếu đã xóa
     */
    @WorkerThread
    public boolean delete(@NonNull File photo) {
        return directory.equals(photo.getParentFile()) && photo.delete();
    }
}

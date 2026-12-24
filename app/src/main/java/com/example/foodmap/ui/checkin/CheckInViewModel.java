package com.example.foodmap.ui.checkin;

import android.app.Application;
import android.graphics.Bitmap;
import android.util.Log;

import androidx.annotation.MainThread;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.foodmap.R;
import com.example.foodmap.util.AppExecutors;
import com.example.foodmap.util.PhotoLoader;
import com.example.foodmap.util.PhotoStorage;

import java.io.File;

/**
 * Trạng thái màn Chụp Check-in, giữ qua xoay màn hình: xem trước → đang chụp → xem lại.
 *
 * <p>ViewModel không giữ camera hay View. Fragment điều khiển CameraX rồi báo kết quả về đây.
 * Ảnh chưa lưu bị xóa khi chụp lại hoặc khi rời màn hình.
 */
public class CheckInViewModel extends AndroidViewModel {
    private static final String TAG = "CheckInViewModel";
    private static final int REVIEW_PHOTO_MAX_SIDE = 1280;

    public enum CaptureStatus { PREVIEW, CAPTURING, REVIEW }

    private final PhotoStorage photoStorage;
    private final MutableLiveData<CaptureStatus> status = new MutableLiveData<>(CaptureStatus.PREVIEW);
    private final MutableLiveData<Bitmap> photo = new MutableLiveData<>();
    private final MutableLiveData<Integer> errorMessage = new MutableLiveData<>();

    /** Ảnh đang xem lại; null khi chưa chụp. */
    @Nullable
    private File photoFile;
    private boolean cleared;

    public CheckInViewModel(@NonNull Application application) {
        super(application);
        photoStorage = new PhotoStorage(application);
        AppExecutors.io().execute(() -> {
            if (!photoStorage.prepareDirectory()) {
                Log.w(TAG, "Không tạo được thư mục ảnh check-in");
            }
        });
    }

    @NonNull
    public LiveData<CaptureStatus> getStatus() {
        return status;
    }

    /** Ảnh thu nhỏ để xem lại; null khi chưa đọc xong. */
    @NonNull
    public LiveData<Bitmap> getPhoto() {
        return photo;
    }

    /** Lỗi cần báo một lần; hiện xong thì gọi {@link #onErrorShown()}. */
    @NonNull
    public LiveData<Integer> getErrorMessage() {
        return errorMessage;
    }

    public void onErrorShown() {
        errorMessage.setValue(null);
    }

    /**
     * Bắt đầu một lần chụp.
     *
     * @return file để CameraX ghi ảnh, hoặc {@code null} nếu đang chụp dở hoặc đang xem lại ảnh
     */
    @MainThread
    @Nullable
    public File startCapture() {
        if (status.getValue() != CaptureStatus.PREVIEW) {
            return null;
        }
        status.setValue(CaptureStatus.CAPTURING);
        return photoStorage.newPhotoFile();
    }

    @MainThread
    public void onPhotoSaved(@NonNull File file) {
        if (cleared) {
            // Người dùng đã rời màn hình trước khi CameraX ghi xong.
            deleteInBackground(file);
            return;
        }
        photoFile = file;
        status.setValue(CaptureStatus.REVIEW);
        AppExecutors.io().execute(() -> {
            Bitmap bitmap = PhotoLoader.load(file.getPath(), REVIEW_PHOTO_MAX_SIDE);
            photo.postValue(bitmap);
            if (bitmap == null) {
                errorMessage.postValue(R.string.msg_photo_load_failed);
            }
        });
    }

    @MainThread
    public void onCaptureFailed(@NonNull File file) {
        deleteInBackground(file);
        if (!cleared) {
            status.setValue(CaptureStatus.PREVIEW);
            showError(R.string.msg_capture_failed);
        }
    }

    @MainThread
    public void retake() {
        if (status.getValue() != CaptureStatus.REVIEW) {
            return;
        }
        discardPhoto();
        status.setValue(CaptureStatus.PREVIEW);
    }

    public void showError(@StringRes int messageRes) {
        errorMessage.setValue(messageRes);
    }

    @Override
    protected void onCleared() {
        cleared = true;
        discardPhoto();
    }

    private void discardPhoto() {
        if (photoFile != null) {
            deleteInBackground(photoFile);
            photoFile = null;
        }
    }

    private void deleteInBackground(@NonNull File file) {
        // io() chạy lần lượt: việc đọc ảnh này (nếu có) đã xong, nên null luôn đến sau ảnh cũ.
        AppExecutors.io().execute(() -> {
            photoStorage.delete(file);
            photo.postValue(null);
        });
    }
}

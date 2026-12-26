package com.example.foodmap.ui.checkin;

import android.app.Application;
import android.graphics.Bitmap;
import android.location.Location;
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
import com.example.foodmap.util.LocationHelper;
import com.example.foodmap.util.PhotoLoader;
import com.example.foodmap.util.PhotoStorage;

import java.io.File;

/**
 * Trạng thái màn Chụp Check-in, giữ qua xoay màn hình: xem trước → đang chụp → xem lại.
 *
 * <p>ViewModel không giữ camera hay View. Fragment điều khiển CameraX rồi báo kết quả về đây.
 * Ảnh chưa lưu bị xóa khi chụp lại hoặc khi rời màn hình.
 *
 * <p>Giờ chụp và vị trí được app tự ghi lúc bấm chụp ({@link CaptureInfo}); không có hàm nào cho
 * giao diện sửa hai thông tin này.
 */
public class CheckInViewModel extends AndroidViewModel {
    private static final String TAG = "CheckInViewModel";
    private static final int REVIEW_PHOTO_MAX_SIDE = 1280;

    public enum CaptureStatus { PREVIEW, CAPTURING, REVIEW }

    private final PhotoStorage photoStorage;
    private final LocationHelper locationHelper;
    private final MutableLiveData<CaptureStatus> status = new MutableLiveData<>(CaptureStatus.PREVIEW);
    private final MutableLiveData<Bitmap> photo = new MutableLiveData<>();
    private final MutableLiveData<CaptureInfo> captureInfo = new MutableLiveData<>();
    private final MutableLiveData<Integer> errorMessage = new MutableLiveData<>();

    /** Ảnh đang xem lại; null khi chưa chụp. */
    @Nullable
    private File photoFile;
    private boolean cleared;

    public CheckInViewModel(@NonNull Application application) {
        super(application);
        photoStorage = new PhotoStorage(application);
        locationHelper = new LocationHelper(application);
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

    /** Giờ chụp và vị trí của ảnh hiện tại; null khi chưa chụp. */
    @NonNull
    public LiveData<CaptureInfo> getCaptureInfo() {
        return captureInfo;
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
     * Bắt đầu một lần chụp: ghi giờ chụp ngay và xin vị trí song song với việc chụp ảnh.
     *
     * @return file để CameraX ghi ảnh, hoặc {@code null} nếu đang chụp dở hoặc đang xem lại ảnh
     */
    @MainThread
    @Nullable
    public File startCapture() {
        if (status.getValue() != CaptureStatus.PREVIEW) {
            return null;
        }
        long capturedAt = System.currentTimeMillis();
        status.setValue(CaptureStatus.CAPTURING);
        requestLocation(capturedAt);
        return photoStorage.newPhotoFile();
    }

    private void requestLocation(long capturedAt) {
        CaptureInfo info = CaptureInfo.locating(capturedAt);
        // Đặt trước khi gọi: thiếu quyền hoặc tắt vị trí thì onError chạy ngay trong lời gọi này.
        captureInfo.setValue(info);
        locationHelper.getCurrentLocation(new LocationHelper.Callback() {
            @Override
            public void onSuccess(@NonNull Location location) {
                captureInfo.setValue(info.withLocation(location.getLatitude(), location.getLongitude(),
                        location.hasAccuracy() ? location.getAccuracy() : null));
            }

            @Override
            public void onError(@NonNull LocationHelper.Error error) {
                captureInfo.setValue(info.withoutLocation(error));
            }
        });
    }

    /** Hủy yêu cầu vị trí đang chạy, để kết quả của ảnh cũ không gắn nhầm vào ảnh sau. */
    private void discardCaptureInfo() {
        locationHelper.cancel();
        captureInfo.setValue(null);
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
            discardCaptureInfo();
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
        discardCaptureInfo();
        status.setValue(CaptureStatus.PREVIEW);
    }

    public void showError(@StringRes int messageRes) {
        errorMessage.setValue(messageRes);
    }

    @Override
    protected void onCleared() {
        cleared = true;
        discardPhoto();
        locationHelper.cancel();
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

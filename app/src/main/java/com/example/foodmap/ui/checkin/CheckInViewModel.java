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
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import com.example.foodmap.R;
import com.example.foodmap.data.repository.CheckInRepository;
import com.example.foodmap.data.repository.RestaurantRepository;
import com.example.foodmap.data.repository.RestaurantWithDistance;
import com.example.foodmap.util.AppExecutors;
import com.example.foodmap.util.LocationHelper;
import com.example.foodmap.util.PhotoLoader;
import com.example.foodmap.util.PhotoStorage;
import com.example.foodmap.util.Resource;

import java.io.File;
import java.util.List;

/**
 * Trạng thái màn Chụp Check-in, giữ qua xoay màn hình: xem trước → đang chụp → xem lại
 * → đang lưu → đã lưu.
 *
 * <p>ViewModel không giữ camera hay View. Fragment điều khiển CameraX rồi báo kết quả về đây.
 * Ảnh chưa lưu bị xóa khi chụp lại hoặc khi rời màn hình; từ lúc bắt đầu lưu thì không xóa nữa.
 *
 * <p>Giờ chụp và vị trí được app tự ghi lúc bấm chụp ({@link CaptureInfo}); không có hàm nào cho
 * giao diện sửa hai thông tin này.
 */
public class CheckInViewModel extends AndroidViewModel {
    private static final String TAG = "CheckInViewModel";
    private static final int REVIEW_PHOTO_MAX_SIDE = 1280;

    public enum CaptureStatus { PREVIEW, CAPTURING, REVIEW, SAVING, SAVED }

    private final PhotoStorage photoStorage;
    private final LocationHelper locationHelper;
    private final CheckInRepository checkInRepository;
    private final MediatorLiveData<CaptureStatus> status = new MediatorLiveData<>(CaptureStatus.PREVIEW);
    private final MutableLiveData<Bitmap> photo = new MutableLiveData<>();
    private final MutableLiveData<CaptureInfo> captureInfo = new MutableLiveData<>();
    /** Mọi quán, gần vị trí chụp nhất lên đầu; không có vị trí thì xếp theo đánh giá. */
    private final LiveData<Resource<List<RestaurantWithDistance>>> restaurants;
    private final MediatorLiveData<RestaurantChoice> restaurantChoice =
            new MediatorLiveData<>(RestaurantChoice.NONE);
    private final MediatorLiveData<Boolean> canSave = new MediatorLiveData<>(false);
    private final MutableLiveData<Boolean> captionError = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> ratingError = new MutableLiveData<>(false);
    private final MutableLiveData<Integer> errorMessage = new MutableLiveData<>();

    /** Ảnh đang xem lại; null khi chưa chụp. */
    @Nullable
    private File photoFile;
    private boolean cleared;

    public CheckInViewModel(@NonNull Application application) {
        super(application);
        photoStorage = new PhotoStorage(application);
        locationHelper = new LocationHelper(application);
        checkInRepository = new CheckInRepository(application);
        RestaurantRepository restaurantRepository = new RestaurantRepository(application);
        // Có vị trí hoặc chụp lại thì captureInfo đổi, danh sách quán được tính lại theo.
        restaurants = Transformations.switchMap(captureInfo, info ->
                restaurantRepository.getAllRestaurants(
                        info == null ? null : info.getLatitude(),
                        info == null ? null : info.getLongitude()));
        restaurantChoice.addSource(restaurants, this::updateSuggestion);
        canSave.addSource(status, value -> canSave.setValue(isReadyToSave()));
        canSave.addSource(photo, value -> canSave.setValue(isReadyToSave()));
        canSave.addSource(captureInfo, value -> canSave.setValue(isReadyToSave()));
        canSave.addSource(restaurants, value -> canSave.setValue(isReadyToSave()));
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

    @NonNull
    LiveData<Resource<List<RestaurantWithDistance>>> getRestaurants() {
        return restaurants;
    }

    @NonNull
    LiveData<RestaurantChoice> getRestaurantChoice() {
        return restaurantChoice;
    }

    /** @param restaurant null khi người dùng chọn không gắn quán */
    @MainThread
    void pickRestaurant(@Nullable RestaurantWithDistance restaurant) {
        restaurantChoice.setValue(RestaurantChoice.picked(restaurant));
    }

    /** Người dùng đã tự chọn thì giữ nguyên, kể cả khi vị trí về trễ hoặc chụp lại. */
    private void updateSuggestion(@NonNull Resource<List<RestaurantWithDistance>> result) {
        if (getChoice().isPickedByUser()) {
            return;
        }
        CaptureInfo info = captureInfo.getValue();
        List<RestaurantWithDistance> data = result.getData();
        restaurantChoice.setValue(info == null || data == null
                ? RestaurantChoice.NONE
                : RestaurantChoice.suggested(
                        RestaurantSuggester.suggest(data, info.getAccuracyMeters())));
    }

    @NonNull
    private RestaurantChoice getChoice() {
        RestaurantChoice choice = restaurantChoice.getValue();
        return choice == null ? RestaurantChoice.NONE : choice;
    }

    /**
     * Nút Lưu bật khi đã đọc được ảnh, đã biết kết quả vị trí (kể cả không có vị trí) và đã tính
     * xong gợi ý quán.
     */
    @NonNull
    public LiveData<Boolean> getCanSave() {
        return canSave;
    }

    /** {@code true} khi caption quá dài. */
    @NonNull
    public LiveData<Boolean> getCaptionError() {
        return captionError;
    }

    /** {@code true} khi chưa chọn số sao. */
    @NonNull
    public LiveData<Boolean> getRatingError() {
        return ratingError;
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

    private boolean isReadyToSave() {
        CaptureInfo info = captureInfo.getValue();
        Resource<List<RestaurantWithDistance>> restaurantList = restaurants.getValue();
        return status.getValue() == CaptureStatus.REVIEW && photoFile != null
                && photo.getValue() != null && info != null && !info.isLocating()
                && restaurantList != null
                && restaurantList.getStatus() != Resource.Status.LOADING;
    }

    /**
     * Kiểm tra rồi lưu check-in. Nhập sai thì báo lỗi ở từng ô và không lưu. Gọi lại trong lúc đang
     * lưu thì bỏ qua, nên bấm nhanh hai lần vẫn chỉ có một check-in.
     */
    @MainThread
    public void save(@NonNull String caption, int rating) {
        if (!isReadyToSave()) {
            return;
        }
        boolean captionValid = CheckInValidator.isCaptionValid(caption);
        boolean ratingValid = CheckInValidator.isRatingValid(rating);
        captionError.setValue(!captionValid);
        ratingError.setValue(!ratingValid);
        if (!captionValid || !ratingValid) {
            return;
        }

        CaptureInfo info = captureInfo.getValue();
        status.setValue(CaptureStatus.SAVING);
        LiveData<Resource<Long>> saveResult = checkInRepository.addCheckIn(photoFile.getPath(),
                info.getLatitude(), info.getLongitude(), info.getCapturedAt(),
                getChoice().getRestaurantId(), caption, rating);
        // Nghe kết quả ở đây, không ở Fragment: xoay màn hình không làm lưu lại lần nữa.
        status.addSource(saveResult, result -> {
            if (result.getStatus() == Resource.Status.LOADING) {
                return;
            }
            status.removeSource(saveResult);
            if (result.getStatus() == Resource.Status.SUCCESS) {
                status.setValue(CaptureStatus.SAVED);
            } else {
                status.setValue(CaptureStatus.REVIEW);
                showError(result.getMessageRes());
            }
        });
    }

    /** Chỉ để tắt lỗi khi đã sửa đúng; lỗi mới chỉ hiện khi bấm Lưu. */
    public void onCaptionChanged(@NonNull String caption) {
        if (CheckInValidator.isCaptionValid(caption)) {
            captionError.setValue(false);
        }
    }

    public void onRatingChanged(int rating) {
        if (CheckInValidator.isRatingValid(rating)) {
            ratingError.setValue(false);
        }
    }

    public void showError(@StringRes int messageRes) {
        errorMessage.setValue(messageRes);
    }

    @Override
    protected void onCleared() {
        cleared = true;
        CaptureStatus current = status.getValue();
        if (current != CaptureStatus.SAVING && current != CaptureStatus.SAVED) {
            // Đang lưu hoặc đã lưu thì ảnh thuộc về check-in trong Nhật ký, không được xóa.
            discardPhoto();
        }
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

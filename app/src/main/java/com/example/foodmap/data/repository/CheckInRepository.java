package com.example.foodmap.data.repository;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.annotation.VisibleForTesting;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.foodmap.R;
import com.example.foodmap.data.local.AppDatabase;
import com.example.foodmap.data.local.dao.CheckInDao;
import com.example.foodmap.data.local.entity.CheckIn;
import com.example.foodmap.util.AppExecutors;
import com.example.foodmap.util.PhotoStorage;
import com.example.foodmap.util.Resource;

import java.io.File;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.function.Supplier;

/**
 * Thêm, xem, sửa, xóa check-in. Mọi thao tác chạy nền và báo kết quả qua {@link Resource}.
 *
 * <p>Hàm thêm/sửa/xóa chạy ngay khi được gọi, kể cả khi chưa ai observe. ViewModel phải giữ
 * {@code LiveData} trả về: gọi lại hàm sau khi xoay màn hình là chạy thao tác thêm một lần nữa.
 *
 * <p>Nơi gọi phải kiểm tra độ dài caption và số sao trước khi gọi.
 */
public class CheckInRepository {
    private static final String TAG = "CheckInRepository";

    private final CheckInDao checkInDao;
    private final PhotoStorage photoStorage;
    private final Executor ioExecutor;

    public CheckInRepository(@NonNull Context context) {
        this(AppDatabase.getInstance(context).checkInDao(), new PhotoStorage(context),
                AppExecutors.io());
    }

    @VisibleForTesting
    CheckInRepository(@NonNull CheckInDao checkInDao, @NonNull PhotoStorage photoStorage,
                      @NonNull Executor ioExecutor) {
        this.checkInDao = checkInDao;
        this.photoStorage = photoStorage;
        this.ioExecutor = ioExecutor;
    }

    /**
     * Lưu check-in mới. Lưu thất bại thì file ảnh vẫn còn, để người dùng bấm lưu lại.
     *
     * @param latitude     null khi không có vị trí, cùng với {@code longitude}
     * @param capturedAt   lúc bấm chụp, epoch millis
     * @param restaurantId null khi không gắn quán
     * @return id của check-in vừa lưu
     */
    @NonNull
    public LiveData<Resource<Long>> addCheckIn(@NonNull String photoPath, @Nullable Double latitude,
                                               @Nullable Double longitude, long capturedAt,
                                               @Nullable Long restaurantId, @Nullable String caption,
                                               int rating) {
        return runOnIo(R.string.error_save_check_in, () -> {
            long now = System.currentTimeMillis();
            long id = checkInDao.insert(new CheckIn(photoPath, latitude, longitude, capturedAt,
                    restaurantId, normalizeCaption(caption), rating, now, now));
            return Resource.success(id);
        });
    }

    /** Nhật ký ăn uống: mới chụp nhất lên đầu, tự cập nhật khi dữ liệu đổi. */
    @NonNull
    public LiveData<Resource<List<CheckInWithRestaurant>>> getDiary() {
        MediatorLiveData<Resource<List<CheckInWithRestaurant>>> result =
                new MediatorLiveData<>(Resource.loading());
        result.addSource(checkInDao.getAllWithRestaurant(), data ->
                result.setValue(Resource.success(data != null ? data : Collections.emptyList())));
        return result;
    }

    /** Sửa caption và số sao. Ảnh, vị trí và giờ chụp không sửa được (spec 6.1). */
    @NonNull
    public LiveData<Resource<Void>> updateCheckIn(long id, @Nullable String caption, int rating) {
        return runOnIo(R.string.error_update_check_in, () -> {
            int updatedRows = checkInDao.updateCaptionAndRating(id, normalizeCaption(caption), rating,
                    System.currentTimeMillis());
            return updatedRows == 0
                    ? Resource.error(R.string.error_check_in_not_found)
                    : Resource.success(null);
        });
    }

    /** Xóa check-in và file ảnh. Check-in không còn tồn tại thì vẫn tính là thành công. */
    @NonNull
    public LiveData<Resource<Void>> deleteCheckIn(long id) {
        return runOnIo(R.string.error_delete_check_in, () -> {
            CheckIn checkIn = checkInDao.getById(id);
            if (checkIn != null) {
                // Bản ghi trước, file sau: app bị tắt giữa chừng thì chỉ thừa một file, không có
                // check-in nào trong Nhật ký bị mất ảnh.
                checkInDao.deleteById(id);
                if (!photoStorage.delete(new File(checkIn.getPhotoPath()))) {
                    Log.w(TAG, "Không xóa được file ảnh của check-in " + id);
                }
            }
            return Resource.success(null);
        });
    }

    @NonNull
    private <T> LiveData<Resource<T>> runOnIo(@StringRes int errorMessageRes,
                                              @NonNull Supplier<Resource<T>> action) {
        MutableLiveData<Resource<T>> result = new MutableLiveData<>(Resource.loading());
        ioExecutor.execute(() -> {
            try {
                result.postValue(action.get());
            } catch (RuntimeException e) {
                // Ví dụ: máy hết bộ nhớ, hoặc restaurantId không có trong bảng restaurants.
                Log.e(TAG, "Thao tác với check-in thất bại", e);
                result.postValue(Resource.error(errorMessageRes));
            }
        });
        return result;
    }

    /** Caption rỗng hoặc chỉ có khoảng trắng được lưu là null, để màn hình chỉ cần kiểm tra null. */
    @Nullable
    private static String normalizeCaption(@Nullable String caption) {
        String trimmed = caption == null ? "" : caption.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}

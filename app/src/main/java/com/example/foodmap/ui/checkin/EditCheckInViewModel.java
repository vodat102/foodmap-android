package com.example.foodmap.ui.checkin;

import android.app.Application;

import androidx.annotation.MainThread;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.foodmap.data.repository.CheckInRepository;
import com.example.foodmap.util.Resource;

/** Trạng thái của một lần sửa check-in, giữ qua xoay màn hình: đang sửa → đang lưu → đã lưu. */
public class EditCheckInViewModel extends AndroidViewModel {

    public enum Status { EDITING, SAVING, SAVED }

    private final CheckInRepository checkInRepository;
    private final MediatorLiveData<Status> status = new MediatorLiveData<>(Status.EDITING);
    private final MutableLiveData<Boolean> captionError = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> ratingError = new MutableLiveData<>(false);
    private final MutableLiveData<Integer> errorMessage = new MutableLiveData<>();

    public EditCheckInViewModel(@NonNull Application application) {
        super(application);
        checkInRepository = new CheckInRepository(application);
    }

    @NonNull
    public LiveData<Status> getStatus() {
        return status;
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

    /** Nhập sai thì báo lỗi ở từng ô và không lưu. Gọi lại trong lúc đang lưu thì bỏ qua. */
    @MainThread
    public void save(long checkInId, @NonNull String caption, int rating) {
        if (status.getValue() != Status.EDITING) {
            return;
        }
        boolean captionValid = CheckInValidator.isCaptionValid(caption);
        boolean ratingValid = CheckInValidator.isRatingValid(rating);
        captionError.setValue(!captionValid);
        ratingError.setValue(!ratingValid);
        if (!captionValid || !ratingValid) {
            return;
        }

        status.setValue(Status.SAVING);
        LiveData<Resource<Void>> updateResult =
                checkInRepository.updateCheckIn(checkInId, caption, rating);
        // Nghe kết quả ở đây, không ở Fragment: xoay màn hình không làm lưu lại lần nữa.
        status.addSource(updateResult, result -> {
            if (result.getStatus() == Resource.Status.LOADING) {
                return;
            }
            status.removeSource(updateResult);
            if (result.getStatus() == Resource.Status.SUCCESS) {
                status.setValue(Status.SAVED);
            } else {
                status.setValue(Status.EDITING);
                errorMessage.setValue(result.getMessageRes());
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
}

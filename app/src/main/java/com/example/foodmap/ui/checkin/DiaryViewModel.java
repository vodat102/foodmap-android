package com.example.foodmap.ui.checkin;

import android.app.Application;

import androidx.annotation.MainThread;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;

import com.example.foodmap.R;
import com.example.foodmap.data.repository.CheckInRepository;
import com.example.foodmap.data.repository.CheckInWithRestaurant;
import com.example.foodmap.util.Resource;

import java.util.List;

/** Dữ liệu màn Nhật ký, giữ qua xoay màn hình cùng với các ảnh đã tải. */
public class DiaryViewModel extends AndroidViewModel {
    private final CheckInRepository checkInRepository;
    private final LiveData<Resource<List<CheckInWithRestaurant>>> diary;
    private final MediatorLiveData<Integer> message = new MediatorLiveData<>();
    private final DiaryPhotoLoader photoLoader = new DiaryPhotoLoader();

    public DiaryViewModel(@NonNull Application application) {
        super(application);
        checkInRepository = new CheckInRepository(application);
        diary = checkInRepository.getDiary();
    }

    /** Mới chụp nhất lên đầu, tự cập nhật khi thêm, sửa hoặc xóa check-in. */
    @NonNull
    public LiveData<Resource<List<CheckInWithRestaurant>>> getDiary() {
        return diary;
    }

    /** Kết quả xóa cần báo một lần; hiện xong thì gọi {@link #onMessageShown()}. */
    @NonNull
    public LiveData<Integer> getMessage() {
        return message;
    }

    public void onMessageShown() {
        message.setValue(null);
    }

    /** Xóa check-in cùng file ảnh. Chỉ gọi sau khi người dùng đã xác nhận. */
    @MainThread
    public void deleteCheckIn(long checkInId) {
        LiveData<Resource<Void>> deleteResult = checkInRepository.deleteCheckIn(checkInId);
        message.addSource(deleteResult, result -> {
            if (result.getStatus() == Resource.Status.LOADING) {
                return;
            }
            message.removeSource(deleteResult);
            message.setValue(result.getStatus() == Resource.Status.SUCCESS
                    ? R.string.diary_check_in_deleted
                    : result.getMessageRes());
        });
    }

    @NonNull
    DiaryPhotoLoader getPhotoLoader() {
        return photoLoader;
    }

    @Override
    protected void onCleared() {
        photoLoader.shutdown();
    }
}

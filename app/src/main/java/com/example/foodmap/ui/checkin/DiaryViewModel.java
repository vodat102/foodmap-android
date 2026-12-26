package com.example.foodmap.ui.checkin;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.example.foodmap.data.repository.CheckInRepository;
import com.example.foodmap.data.repository.CheckInWithRestaurant;
import com.example.foodmap.util.Resource;

import java.util.List;

/** Dữ liệu màn Nhật ký, giữ qua xoay màn hình cùng với các ảnh đã tải. */
public class DiaryViewModel extends AndroidViewModel {
    private final LiveData<Resource<List<CheckInWithRestaurant>>> diary;
    private final DiaryPhotoLoader photoLoader = new DiaryPhotoLoader();

    public DiaryViewModel(@NonNull Application application) {
        super(application);
        diary = new CheckInRepository(application).getDiary();
    }

    /** Mới chụp nhất lên đầu, tự cập nhật khi thêm, sửa hoặc xóa check-in. */
    @NonNull
    public LiveData<Resource<List<CheckInWithRestaurant>>> getDiary() {
        return diary;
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

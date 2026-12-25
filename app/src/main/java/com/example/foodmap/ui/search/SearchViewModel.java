package com.example.foodmap.ui.search;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;

import com.example.foodmap.data.repository.RestaurantRepository;
import com.example.foodmap.util.TextNormalizer;

import java.util.Collections;
import java.util.List;

/**
 * Quản lý trạng thái tìm kiếm theo tên món (S2-03).
 * Kế thừa AndroidViewModel để không giữ tham chiếu trực tiếp tới Fragment/Activity.
 */
public class SearchViewModel extends AndroidViewModel {

    public enum Status {
        IDLE,     // Chưa nhập từ khóa
        LOADING,
        SUCCESS,  // Có kết quả (size > 0)
        EMPTY,    // Đã tìm nhưng 0 kết quả
        ERROR
    }

    public static class UiState {
        @NonNull public final Status status;
        @NonNull public final List<SearchResultItem> items;
        public final int errorResId; // 0 nếu không lỗi

        public UiState(@NonNull Status status, @NonNull List<SearchResultItem> items, int errorResId) {
            this.status = status;
            this.items = items;
            this.errorResId = errorResId;
        }
    }

    private final RestaurantRepository restaurantRepository;
    private final MediatorLiveData<UiState> uiState = new MediatorLiveData<>();
    @Nullable
    private LiveData<?> currentSource;
    @Nullable
    private String lastNormalizedQuery;
    private String lastRawQuery = "";

    public SearchViewModel(@NonNull Application application) {
        super(application);
        this.restaurantRepository = new RestaurantRepository(application);
        uiState.setValue(new UiState(Status.IDLE, Collections.emptyList(), 0));
    }

    @NonNull
    public LiveData<UiState> getUiState() {
        return uiState;
    }

    @NonNull
    public String getLastRawQuery() {
        return lastRawQuery;
    }

    public void retry() {
        String raw = lastRawQuery;
        lastNormalizedQuery = null; // ép chạy lại truy vấn
        search(raw);
    }

    public void search(@Nullable String rawQuery) {
        String safeRaw = rawQuery == null ? "" : rawQuery;
        lastRawQuery = safeRaw;
        String normalized = TextNormalizer.normalize(safeRaw);

        // Nếu xóa trắng ô tìm kiếm -> về trạng thái gợi ý ban đầu
        if (normalized.isEmpty()) {
            detachCurrentSource();
            lastNormalizedQuery = "";
            uiState.setValue(new UiState(Status.IDLE, Collections.emptyList(), 0));
            return;
        }

        // Tránh truy vấn lặp lại cùng từ khóa (vd khi Fragment tạo lại lúc xoay máy)
        UiState existing = uiState.getValue();
        if (normalized.equals(lastNormalizedQuery)
                && existing != null
                && existing.status != Status.ERROR) {
            return;
        }
        lastNormalizedQuery = normalized;

        detachCurrentSource();
        uiState.setValue(new UiState(Status.LOADING, Collections.emptyList(), 0));

        // TODO: Thay lời gọi bên dưới bằng đúng tên hàm + kiểu trả về trong Repository của S2-01!
        // Luồng chuẩn:
        // 1. Gọi restaurantRepository.<tên_hàm_tìm_quán_theo_tên_món>(normalized)
        //    (nếu S2-01 đã trả LiveData<Resource<List<...>>>).
        // 2. Bên trong uiState.addSource(source, resource -> { ... }):
        //    - Nếu LOADING -> uiState.setValue(new UiState(Status.LOADING, emptyList, 0))
        //    - Nếu ERROR   -> uiState.setValue(new UiState(Status.ERROR, emptyList, resource.errorResId))
        //    - Nếu SUCCESS -> map sang List<SearchResultItem> (gộp theo restaurantId nếu có món trùng);
        //                     nếu rỗng -> Status.EMPTY, ngược lại -> Status.SUCCESS.
    }

    private void detachCurrentSource() {
        if (currentSource != null) {
            uiState.removeSource(currentSource);
            currentSource = null;
        }
    }

    @Override
    protected void onCleared() {
        detachCurrentSource();
        super.onCleared();
    }
}
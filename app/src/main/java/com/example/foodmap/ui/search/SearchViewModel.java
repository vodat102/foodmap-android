package com.example.foodmap.ui.search;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;

import com.example.foodmap.R;
import com.example.foodmap.data.local.entity.Restaurant;
import com.example.foodmap.data.repository.RestaurantRepository;
import com.example.foodmap.data.repository.RestaurantWithDistance;
import com.example.foodmap.util.Resource;
import com.example.foodmap.util.TextNormalizer;

import java.util.ArrayList;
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
        @NonNull
        public final Status status;
        @NonNull
        public final List<SearchResultItem> items;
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

        // Nếu xóa trắng ô tìm kiếm (hoặc chỉ toàn khoảng trắng/dấu câu) -> về gợi ý ban đầu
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

        LiveData<Resource<List<RestaurantWithDistance>>> source =
                restaurantRepository.searchAndFilterRestaurants(
                        safeRaw, null, null, null, null, null, null);
        currentSource = source;

        uiState.addSource(source, resource -> {
            if (resource == null) {
                return;
            }
            switch (resource.getStatus()) {
                case LOADING:
                    uiState.setValue(new UiState(Status.LOADING, Collections.emptyList(), 0));
                    break;
                case ERROR:
                    int errorRes = resource.getMessageRes() != Resource.NO_MESSAGE
                            ? resource.getMessageRes()
                            : R.string.search_error_generic;
                    uiState.setValue(new UiState(Status.ERROR, Collections.emptyList(), errorRes));
                    break;
                case SUCCESS:
                    List<SearchResultItem> items = mapResults(resource.getData());
                    Status nextStatus = items.isEmpty() ? Status.EMPTY : Status.SUCCESS;
                    uiState.setValue(new UiState(nextStatus, items, 0));
                    break;
            }
        });
    }

    @NonNull
    private List<SearchResultItem> mapResults(@Nullable List<RestaurantWithDistance> data) {
        if (data == null || data.isEmpty()) {
            return Collections.emptyList();
        }
        List<SearchResultItem> items = new ArrayList<>(data.size());
        for (RestaurantWithDistance entry : data) {
            if (entry == null || entry.getRestaurant() == null) {
                continue;
            }
            Restaurant r = entry.getRestaurant();
            items.add(new SearchResultItem(
                    r.getId(),
                    r.getName() != null ? r.getName() : "",
                    r.getAddress() != null ? r.getAddress() : "",
                    "",
                    r.getPriceMin(),
                    r.getPriceMax(),
                    r.getRating(),
                    r.getImageName()));
        }
        return items;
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
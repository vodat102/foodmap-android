package com.example.foodmap.ui.search;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.foodmap.R;
import com.example.foodmap.data.local.entity.Restaurant;
import com.example.foodmap.data.repository.RestaurantRepository;
import com.example.foodmap.data.repository.RestaurantWithDistance;
import com.example.foodmap.util.Resource;
import com.example.foodmap.util.TextNormalizer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Quản lý trạng thái tìm kiếm theo tên món (S2-03) và bộ lọc 3 tiêu chí (S2-04).
 * Kế thừa AndroidViewModel để không giữ tham chiếu trực tiếp tới Fragment/Activity.
 */
public class SearchViewModel extends AndroidViewModel {

    public enum Status {
        IDLE,     // Chưa nhập từ khóa và không bật bộ lọc
        LOADING,
        SUCCESS,  // Có kết quả (size > 0)
        EMPTY,    // Đã tìm/lọc nhưng 0 kết quả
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
    private final MutableLiveData<FilterCriteria> filterCriteria =
            new MutableLiveData<>(FilterCriteria.empty());

    @Nullable
    private LiveData<Resource<List<RestaurantWithDistance>>> currentSource;

    private String lastRawQuery = "";
    @NonNull
    private FilterCriteria currentFilter = FilterCriteria.empty();
    @Nullable
    private Double userLat;
    @Nullable
    private Double userLng;

    private boolean hasLastQueryKey = false;
    @Nullable
    private String lastNormalizedQuery;
    @Nullable
    private FilterCriteria lastAppliedFilter;
    @Nullable
    private Double lastUserLat;
    @Nullable
    private Double lastUserLng;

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
    public LiveData<FilterCriteria> getFilterCriteria() {
        return filterCriteria;
    }

    @NonNull
    public FilterCriteria getCurrentFilter() {
        return currentFilter;
    }

    @NonNull
    public String getLastRawQuery() {
        return lastRawQuery;
    }

    public boolean hasLocation() {
        return userLat != null && userLng != null
                && Double.isFinite(userLat) && Double.isFinite(userLng);
    }

    public void setLocation(@Nullable Double lat, @Nullable Double lng) {
        Double safeLat = null;
        Double safeLng = null;
        if (lat != null && lng != null && Double.isFinite(lat) && Double.isFinite(lng)) {
            safeLat = lat;
            safeLng = lng;
        }

        if (Objects.equals(userLat, safeLat) && Objects.equals(userLng, safeLng)) {
            return;
        }

        userLat = safeLat;
        userLng = safeLng;

        if (!hasLocation() && currentFilter.getMaxDistanceKm() != null) {
            currentFilter = currentFilter.withoutDistance();
            filterCriteria.setValue(currentFilter);
        }

        if (!lastRawQuery.trim().isEmpty() || currentFilter.isActive()) {
            executeQuery(lastRawQuery, true);
        }
    }

    public void applyFilters(@Nullable FilterCriteria rawCriteria) {
        FilterCriteria safe = rawCriteria == null ? FilterCriteria.empty() : rawCriteria;
        if (!hasLocation()) {
            safe = safe.withoutDistance();
        }
        currentFilter = safe;
        filterCriteria.setValue(safe);
        executeQuery(lastRawQuery, false);
    }

    public void clearFilters() {
        applyFilters(FilterCriteria.empty());
    }

    public void retry() {
        executeQuery(lastRawQuery, true);
    }

    public void search(@Nullable String rawQuery) {
        executeQuery(rawQuery, false);
    }

    private void executeQuery(@Nullable String rawQuery, boolean forceReload) {
        String safeRaw = rawQuery == null ? "" : rawQuery;
        lastRawQuery = safeRaw;
        String trimmed = safeRaw.trim();
        String normalized = TextNormalizer.normalize(safeRaw);
        FilterCriteria criteria = currentFilter;

        // Ca A: chưa nhập từ khóa và không bật bộ lọc -> IDLE
        if (trimmed.isEmpty() && !criteria.isActive()) {
            detachCurrentSource();
            recordQueryKey(normalized, criteria);
            uiState.setValue(new UiState(Status.IDLE, Collections.emptyList(), 0));
            return;
        }

        // Ca B: người dùng gõ toàn dấu câu (vd "---", "()") -> trả EMPTY,
        // tuyệt đối không truyền null xuống Repository làm trả về toàn bộ quán.
        // Hủy khóa chống lặp để khi xóa/đổi từ khóa (vd quay lại "" lúc đang bật bộ lọc)
        // không bị return sớm và kẹt ở EMPTY.
        if (!trimmed.isEmpty() && normalized.isEmpty()) {
            detachCurrentSource();
            hasLastQueryKey = false;
            uiState.setValue(new UiState(Status.EMPTY, Collections.emptyList(), 0));
            return;
        }

        // Chống truy vấn lặp khi normalized, criteria, userLat, userLng đều không đổi
        // và trạng thái hiện tại != ERROR
        UiState existing = uiState.getValue();
        if (!forceReload
                && hasLastQueryKey
                && Objects.equals(normalized, lastNormalizedQuery)
                && Objects.equals(criteria, lastAppliedFilter)
                && Objects.equals(userLat, lastUserLat)
                && Objects.equals(userLng, lastUserLng)
                && existing != null
                && existing.status != Status.ERROR) {
            return;
        }

        recordQueryKey(normalized, criteria);
        detachCurrentSource();
        uiState.setValue(new UiState(Status.LOADING, Collections.emptyList(), 0));

        // Ca C: trimmed rỗng nhưng có bộ lọc -> truyền null cho keyword để lọc toàn bộ quán
        String keywordArg = trimmed.isEmpty() ? null : safeRaw;
        LiveData<Resource<List<RestaurantWithDistance>>> source =
                restaurantRepository.searchAndFilterRestaurants(
                        keywordArg,
                        userLat,
                        userLng,
                        criteria.getMaxDistanceKm(),
                        criteria.getMinPrice(),
                        criteria.getMaxPrice(),
                        criteria.getMinRating());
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

    private void recordQueryKey(@NonNull String normalized, @NonNull FilterCriteria criteria) {
        hasLastQueryKey = true;
        lastNormalizedQuery = normalized;
        lastAppliedFilter = criteria;
        lastUserLat = userLat;
        lastUserLng = userLng;
    }

    @NonNull
    private List<SearchResultItem> mapResults(@Nullable List<RestaurantWithDistance> data) {
        if (data == null || data.isEmpty()) {
            return Collections.emptyList();
        }
        List<SearchResultItem> items = new ArrayList<>(data.size());
        for (RestaurantWithDistance entry : data) {
            if (entry == null) {
                continue;
            }
            Restaurant r = entry.getRestaurant();
            items.add(new SearchResultItem(
                    r.getId(),
                    r.getName(),
                    r.getAddress(),
                    "",
                    r.getPriceMin(),
                    r.getPriceMax(),
                    r.getRating(),
                    r.getImageName(),
                    entry.getDistanceKm()));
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
    }
}
package com.example.foodmap.ui.restaurant;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;

import com.example.foodmap.R;
import com.example.foodmap.data.repository.FavoriteRepository;
import com.example.foodmap.data.repository.RestaurantDetail;
import com.example.foodmap.data.repository.RestaurantRepository;
import com.example.foodmap.util.Resource;

/**
 * ViewModel cho màn Chi tiết quán (S2-05) và trạng thái Yêu thích (S2-06).
 */
public class RestaurantDetailViewModel extends AndroidViewModel {

    private final RestaurantRepository restaurantRepository;
    private final FavoriteRepository favoriteRepository;
    private final MediatorLiveData<Resource<RestaurantDetail>> detailState =
            new MediatorLiveData<>();

    @Nullable
    private LiveData<Resource<RestaurantDetail>> currentSource;
    private long currentRestaurantId = -1L;
    private boolean hasLoadedId = false;

    private long favoriteRestaurantId = -1L;
    @Nullable
    private LiveData<Boolean> isFavorite;

    public RestaurantDetailViewModel(@NonNull Application application) {
        super(application);
        this.restaurantRepository = new RestaurantRepository(application);
        this.favoriteRepository = new FavoriteRepository(application);
    }

    @NonNull
    public LiveData<Resource<RestaurantDetail>> getDetailState() {
        return detailState;
    }

    public void loadRestaurant(long restaurantId) {
        Resource<RestaurantDetail> existing = detailState.getValue();
        if (hasLoadedId
                && currentRestaurantId == restaurantId
                && existing != null
                && existing.getStatus() != Resource.Status.ERROR) {
            return;
        }

        currentRestaurantId = restaurantId;
        hasLoadedId = true;
        detachCurrentSource();

        if (restaurantId <= 0L) {
            detailState.setValue(Resource.error(R.string.error_restaurant_not_found));
            return;
        }

        detailState.setValue(Resource.loading());
        LiveData<Resource<RestaurantDetail>> source =
                restaurantRepository.getRestaurantDetail(restaurantId);
        currentSource = source;
        detailState.addSource(source, resource -> {
            if (resource != null) {
                detailState.setValue(resource);
            }
        });
    }

    public void retry() {
        long targetId = currentRestaurantId;
        hasLoadedId = false;
        loadRestaurant(targetId);
    }

    @NonNull
    public LiveData<Boolean> isFavorite(long restaurantId) {
        if (isFavorite == null || favoriteRestaurantId != restaurantId) {
            favoriteRestaurantId = restaurantId;
            isFavorite = favoriteRepository.isFavorite(restaurantId);
        }
        return isFavorite;
    }

    public void addFavorite(long restaurantId) {
        favoriteRepository.addFavorite(restaurantId);
    }

    public void removeFavorite(long restaurantId) {
        favoriteRepository.removeFavorite(restaurantId);
    }

    private void detachCurrentSource() {
        if (currentSource != null) {
            detailState.removeSource(currentSource);
            currentSource = null;
        }
    }

    @Override
    protected void onCleared() {
        detachCurrentSource();
    }
}
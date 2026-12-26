package com.example.foodmap.ui.restaurant;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.example.foodmap.data.repository.FavoriteRepository;

public class RestaurantDetailViewModel extends AndroidViewModel {
    private final FavoriteRepository favoriteRepository;
    private long loadedRestaurantId = -1L;
    private LiveData<Boolean> isFavorite;

    public RestaurantDetailViewModel(@NonNull Application application) {
        super(application);
        this.favoriteRepository = new FavoriteRepository(application);
    }

    @NonNull
    public LiveData<Boolean> isFavorite(long restaurantId) {
        if (isFavorite == null || loadedRestaurantId != restaurantId) {
            loadedRestaurantId = restaurantId;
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
}
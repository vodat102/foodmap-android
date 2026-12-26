package com.example.foodmap.ui.favorite;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.example.foodmap.data.local.entity.Restaurant;
import com.example.foodmap.data.repository.FavoriteRepository;

import java.util.List;

public class FavoriteViewModel extends AndroidViewModel {
    private final FavoriteRepository favoriteRepository;
    private final LiveData<List<Restaurant>> favoriteRestaurants;

    public FavoriteViewModel(@NonNull Application application) {
        super(application);
        this.favoriteRepository = new FavoriteRepository(application);
        this.favoriteRestaurants = favoriteRepository.getFavoriteRestaurants();
    }

    public LiveData<List<Restaurant>> getFavoriteRestaurants() {
        return favoriteRestaurants;
    }

    public void removeFavorite(long restaurantId) {
        favoriteRepository.removeFavorite(restaurantId);
    }
}
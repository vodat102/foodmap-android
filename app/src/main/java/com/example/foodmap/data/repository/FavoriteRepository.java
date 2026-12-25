package com.example.foodmap.data.repository;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;

import com.example.foodmap.data.local.AppDatabase;
import com.example.foodmap.data.local.dao.FavoriteDao;
import com.example.foodmap.data.local.entity.Favorite;
import com.example.foodmap.data.local.entity.Restaurant;
import com.example.foodmap.util.AppExecutors;

import java.util.List;

public class FavoriteRepository {
    private final FavoriteDao favoriteDao;

    public FavoriteRepository(@NonNull Context context) {
        AppDatabase db = AppDatabase.getInstance(context.getApplicationContext());
        this.favoriteDao = db.favoriteDao();
    }

    public LiveData<List<Favorite>> getAllFavorites() {
        return favoriteDao.getAllFavorites();
    }

    // Dùng nếu FavoriteDao đã có query JOIN bảng restaurants ORDER BY savedAt DESC
    public LiveData<List<Restaurant>> getFavoriteRestaurants() {
        return favoriteDao.getFavoriteRestaurants();
    }

    // Kiểm tra trạng thái yêu thích theo thời gian thực để đổi icon trái tim
    public LiveData<Boolean> isFavorite(long restaurantId) {
        return favoriteDao.isFavorite(restaurantId);
    }

    public void addFavorite(long restaurantId) {
        AppExecutors.io().execute(() -> {
            Favorite favorite = new Favorite(restaurantId, System.currentTimeMillis());
            favoriteDao.insertFavorite(favorite);
        });
    }

    public void removeFavorite(long restaurantId) {
        AppExecutors.io().execute(() -> {
            Favorite favorite = new Favorite(restaurantId, 0L);
            favoriteDao.deleteFavorite(favorite);
        });
    }

    public void toggleFavorite(long restaurantId, boolean currentlyFavorite) {
        if (currentlyFavorite) {
            removeFavorite(restaurantId);
        } else {
            addFavorite(restaurantId);
        }
    }
}
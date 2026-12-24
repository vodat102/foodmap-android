package com.example.foodmap.data.repository;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.foodmap.data.local.entity.Restaurant;

/**
 * Bọc Restaurant kèm khoảng cách tính động từ vị trí người dùng (km).
 * distanceKm == null khi chưa có quyền vị trí hoặc GPS tắt (ẩn số km trên UI).
 */
public class RestaurantWithDistance {
    @NonNull
    private final Restaurant restaurant;
    @Nullable
    private final Double distanceKm;

    public RestaurantWithDistance(@NonNull Restaurant restaurant, @Nullable Double distanceKm) {
        this.restaurant = restaurant;
        this.distanceKm = distanceKm;
    }

    @NonNull
    public Restaurant getRestaurant() {
        return restaurant;
    }

    @Nullable
    public Double getDistanceKm() {
        return distanceKm;
    }

    public boolean hasDistance() {
        return distanceKm != null;
    }
}
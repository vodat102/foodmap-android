package com.example.foodmap.data.repository;

import androidx.annotation.NonNull;

import com.example.foodmap.data.local.entity.Restaurant;

import java.util.Collections;
import java.util.List;

/**
 * Dữ liệu đầy đủ cho màn Chi tiết quán (thông tin quán + danh sách món kèm giá).
 */
public class RestaurantDetail {
    @NonNull
    private final Restaurant restaurant;
    @NonNull
    private final List<MenuItem> menu;

    public RestaurantDetail(@NonNull Restaurant restaurant, @NonNull List<MenuItem> menu) {
        this.restaurant = restaurant;
        this.menu = Collections.unmodifiableList(menu);
    }

    @NonNull
    public Restaurant getRestaurant() {
        return restaurant;
    }

    @NonNull
    public List<MenuItem> getMenu() {
        return menu;
    }

    /**
     * Một món trong thực đơn quán; price lấy từ RestaurantFood.price (VND).
     */
    public static class MenuItem {
        private final long foodId;
        @NonNull
        private final String foodName;
        @NonNull
        private final String category;
        private final int price;

        public MenuItem(long foodId, @NonNull String foodName, @NonNull String category, int price) {
            this.foodId = foodId;
            this.foodName = foodName;
            this.category = category;
            this.price = price;
        }

        public long getFoodId() {
            return foodId;
        }

        @NonNull
        public String getFoodName() {
            return foodName;
        }

        @NonNull
        public String getCategory() {
            return category;
        }

        public int getPrice() {
            return price;
        }
    }
}
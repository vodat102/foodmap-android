package com.example.foodmap.data.repository;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Embedded;

import com.example.foodmap.data.local.entity.CheckIn;

/** Một check-in kèm tên quán, cho màn Nhật ký. Đây là kết quả truy vấn, không phải bảng mới. */
public class CheckInWithRestaurant {
    @Embedded
    @NonNull
    private final CheckIn checkIn;

    /** null khi check-in không gắn quán. */
    @Nullable
    private final String restaurantName;

    public CheckInWithRestaurant(@NonNull CheckIn checkIn, @Nullable String restaurantName) {
        this.checkIn = checkIn;
        this.restaurantName = restaurantName;
    }

    @NonNull
    public CheckIn getCheckIn() {
        return checkIn;
    }

    @Nullable
    public String getRestaurantName() {
        return restaurantName;
    }
}

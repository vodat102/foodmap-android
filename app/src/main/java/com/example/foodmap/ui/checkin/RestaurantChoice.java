package com.example.foodmap.ui.checkin;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.foodmap.data.repository.RestaurantWithDistance;

/**
 * Quán gắn với check-in đang tạo và nguồn gốc của lựa chọn. Cần phân biệt app gợi ý hay người dùng
 * tự chọn, vì gợi ý không được đè lên lựa chọn của người dùng.
 */
final class RestaurantChoice {
    /** Chưa có gợi ý và người dùng chưa chọn. */
    static final RestaurantChoice NONE = new RestaurantChoice(null, false);

    @Nullable
    private final RestaurantWithDistance restaurant;
    private final boolean pickedByUser;

    private RestaurantChoice(@Nullable RestaurantWithDistance restaurant, boolean pickedByUser) {
        this.restaurant = restaurant;
        this.pickedByUser = pickedByUser;
    }

    @NonNull
    static RestaurantChoice suggested(@Nullable RestaurantWithDistance restaurant) {
        return restaurant == null ? NONE : new RestaurantChoice(restaurant, false);
    }

    /** @param restaurant null khi người dùng chọn không gắn quán */
    @NonNull
    static RestaurantChoice picked(@Nullable RestaurantWithDistance restaurant) {
        return new RestaurantChoice(restaurant, true);
    }

    /**
     * Lựa chọn sau khi có gợi ý mới. Người dùng đã tự chọn thì giữ nguyên, kể cả chọn không gắn quán.
     *
     * @param suggestion null khi không có quán nào nên gợi ý
     */
    @NonNull
    RestaurantChoice withSuggestion(@Nullable RestaurantWithDistance suggestion) {
        return pickedByUser ? this : suggested(suggestion);
    }

    @Nullable
    RestaurantWithDistance getRestaurant() {
        return restaurant;
    }

    /** Giá trị lưu vào check-in; null là không gắn quán. */
    @Nullable
    Long getRestaurantId() {
        return restaurant == null ? null : restaurant.getRestaurant().getId();
    }

    boolean isPickedByUser() {
        return pickedByUser;
    }
}

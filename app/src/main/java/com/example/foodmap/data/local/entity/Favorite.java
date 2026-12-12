package com.example.foodmap.data.local.entity;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "favorites",
        foreignKeys = @ForeignKey(
                entity = Restaurant.class,
                parentColumns = "id",
                childColumns = "restaurantId",
                onDelete = ForeignKey.CASCADE //Xóa dòng bảng cha thì xóa dòng có khóa ngoại tương ứng (xóa dữ liệu thừa tiết kiệm bộ nhớ)
        )
)
public class Favorite {
    @PrimaryKey
    private long restaurantId;

    private long savedAt;

    public Favorite(long restaurantId, long savedAt) {
        this.restaurantId = restaurantId;
        this.savedAt = savedAt;
    }

    public long getRestaurantId() {
        return restaurantId;
    }

    public long getSavedAt() {
        return savedAt;
    }

    public void setRestaurantId(long restaurantId) {
        this.restaurantId = restaurantId;
    }

    public void setSavedAt(long savedAt) {
        this.savedAt = savedAt;
    }
}

package com.example.foodmap.data.local.entity;

import androidx.annotation.NonNull;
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

    @NonNull
    private long saveAt;



    public Favorite(long restaurantId, long saveAt) {
        this.restaurantId = restaurantId;
        this.saveAt = saveAt;
    }

    public long getRestaurantId() {
        return restaurantId;
    }

    public long getSaveAt() {
        return saveAt;
    }

    public void setRestaurantId(long restaurantId) {
        this.restaurantId = restaurantId;
    }

    public void setSaveAt(long saveAt) {
        this.saveAt = saveAt;
    }
}

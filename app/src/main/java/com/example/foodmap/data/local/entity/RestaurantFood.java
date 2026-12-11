package com.example.foodmap.data.local.entity;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Ignore;
import androidx.room.Index;

@Entity(
        tableName = "restaurant_foods",
        primaryKeys = {"restaurantId", "foodId"},
        foreignKeys = {
                @ForeignKey(
                        entity = Restaurant.class,
                        parentColumns = "id",
                        childColumns = "restaurantId",
                        onDelete = ForeignKey.CASCADE
                ),
                @ForeignKey(
                        entity = Food.class,
                        parentColumns = "id",
                        childColumns = "foodId",
                        onDelete = ForeignKey.CASCADE
                )
        },
        indices = {
                @Index("foodId")
        }
)
public class RestaurantFood {
    private long restaurantId;
    private long foodId;
    private int price;
    public RestaurantFood(){

    }
    @Ignore
    public RestaurantFood(long restaurantId, long foodId, int price) {
        this.restaurantId = restaurantId;
        this.foodId = foodId;
        this.price = price;
    }

    public long getRestaurantId() {
        return restaurantId;
    }

    public long getFoodId() {
        return foodId;
    }

    public int getPrice() {
        return price;
    }

    public void setRestaurantId(long restaurantId) {
        this.restaurantId = restaurantId;
    }

    public void setFoodId(long foodId) {
        this.foodId = foodId;
    }

    public void setPrice(int price) {
        this.price = price;
    }
}

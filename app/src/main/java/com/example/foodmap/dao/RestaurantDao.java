package com.example.foodmap.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.example.foodmap.entity.Restaurant;
import com.example.foodmap.entity.RestaurantFood;

import java.util.List;

@Dao
public interface RestaurantDao {
    // 1. Nạp dữ liệu Seed
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAllRestaurants(List<Restaurant> restaurants);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAllRestaurantFoods(List<RestaurantFood> restaurantFoods);

    // Kiểm tra xem DB đã có dữ liệu chưa (hỗ trợ SeedLoader chỉ nạp 1 lần)
    @Query("SELECT COUNT(*) FROM restaurants")
    int getRestaurantCount();

    // 2. Truy vấn cơ bản
    @Query("SELECT * FROM restaurants")
    LiveData<List<Restaurant>> getAllRestaurants();

    @Query("SELECT * FROM restaurants WHERE id = :restaurantId LIMIT 1")
    LiveData<Restaurant> getRestaurantById(long restaurantId);

    // Lấy danh sách quán bán một món cụ thể hoặc thuộc một danh mục
    @Query("SELECT DISTINCT r.* FROM restaurants r " +
            "INNER JOIN restaurant_foods rf ON r.id = rf.restaurantId " +
            "INNER JOIN foods f ON rf.foodId = f.id " +
            "WHERE f.category = :category")
    LiveData<List<Restaurant>> getRestaurantsByCategory(String category);

    // 3. Truy vấn tìm kiếm theo tên món & lọc đa tiêu chí (Giá + Rating)
    // Trả về List thường (không bọc LiveData) để Repository có thể lọc tiếp theo khoảng cách (Haversine) trên luồng nền
    @Query("SELECT DISTINCT r.* FROM restaurants r " +
            "LEFT JOIN restaurant_foods rf ON r.id = rf.restaurantId " +
            "LEFT JOIN foods f ON rf.foodId = f.id " +
            "WHERE (:normalizedKeyword IS NULL OR :normalizedKeyword = '' " +
            "       OR f.nameNormalized LIKE '%' || :normalizedKeyword || '%' " +
            "       OR r.nameNormalized LIKE '%' || :normalizedKeyword || '%') " +
            "AND (:minPrice IS NULL OR r.priceMax >= :minPrice) " +
            "AND (:maxPrice IS NULL OR r.priceMin <= :maxPrice) " +
            "AND (:minRating IS NULL OR r.rating >= :minRating)")
    List<Restaurant> searchAndFilterRestaurants(
            String normalizedKeyword,
            Integer minPrice,
            Integer maxPrice,
            Double minRating
    );
}

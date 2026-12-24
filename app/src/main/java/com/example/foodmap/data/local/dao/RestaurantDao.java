package com.example.foodmap.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.example.foodmap.data.local.entity.Restaurant;
import com.example.foodmap.data.local.entity.RestaurantFood;
import com.example.foodmap.data.repository.RestaurantDetail;

import java.util.List;

@Dao
public interface RestaurantDao {
    // 1. Nạp dữ liệu Seed
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    void insertAllRestaurants(List<Restaurant> restaurants);

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    void insertAllRestaurantFoods(List<RestaurantFood> restaurantFoods);

    // Kiểm tra xem DB đã có dữ liệu chưa (hỗ trợ SeedLoader chỉ nạp 1 lần)
    @Query("SELECT COUNT(*) FROM restaurants")
    int getRestaurantCount();

    // 2. Truy vấn cơ bản
    @Query("SELECT * FROM restaurants")
    LiveData<List<Restaurant>> getAllRestaurants();

    @Query("SELECT * FROM restaurants WHERE id = :restaurantId LIMIT 1")
    LiveData<Restaurant> getRestaurantById(long restaurantId);

    // Lấy danh sách quán bán theo danh mục món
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
    // Lấy danh sách quán có phục vụ một món ăn cụ thể theo foodId
    @Query("SELECT DISTINCT r.* FROM restaurants r " +
            "INNER JOIN restaurant_foods rf ON r.id = rf.restaurantId " +
            "WHERE rf.foodId = :foodId")
    LiveData<List<Restaurant>> getRestaurantsByFood(long foodId);

    // Lấy thực đơn (món + giá tại quán) cho màn Chi tiết quán (S2-05)
    @Query("SELECT f.id AS foodId, f.name AS foodName, f.category AS category, rf.price AS price " +
            "FROM restaurant_foods rf " +
            "INNER JOIN foods f ON rf.foodId = f.id " +
            "WHERE rf.restaurantId = :restaurantId " +
            "ORDER BY f.category ASC, f.name ASC")
    LiveData<List<RestaurantDetail.MenuItem>> getMenuByRestaurantId(long restaurantId);
}

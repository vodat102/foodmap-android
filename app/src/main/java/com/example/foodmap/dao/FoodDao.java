/*
DAO: gồm nhiều câu lệnh truy vấn (thêm, lấy, hoặc lọc dữ liệu) để cung cấp đúng phần dữ liệu
cho vào các màn hình, mỗi lệnh có một chức năng lấy dữ liệu riêng, đảm bảo dữ liệu cho các
màn hình hoạt động
Dữ liệu đi theo luồng:
SQLite Database ➔ DAO ➔ Repository ➔ ViewModel ➔ Màn hình (Activity / Fragment)
 */
package com.example.foodmap.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import com.example.foodmap.entity.Food;

import java.nio.channels.SelectableChannel;
import java.util.List;

@Dao
public interface FoodDao {
    //Dùng cho SeedLoader nạp dữ liệu mẫu, đổ toàn bộ món ăn vào bảng foods trong SQLite.
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<Food> foods);

    //Lấy toàn bộ món ăn
    @Query("SELECT * FROM foods ORDER BY name ASC")
    LiveData<List<Food>> getAllFoods();

    //Lấy danh sách các danh mục món ăn (không trùng lặp) để hiển thị ở trang chủ
    @Query("SELECT DISTINCT category FROM foods ORDER BY category ASC")
    LiveData<List<String>> getAllCategories();

    //Lọc món theo danh mục món ăn(tận dụng @Index("categories"))
    @Query("SELECT * FROM foods WHERE category = :category ORDER BY name ASC")
    LiveData<List<Food>> getFoodByCategory(String category);

    //Tìm món ăn theo tên đã bỏ dấu (nameNormalized)
    @Query("SELECT * FROM foods WHERE nameNormalized LIKE '%' || :normalizedKeyword || '%' ORDER BY name ASC")
    LiveData<List<Food>> searchFoodsByName(String normalizedKeyword);
}

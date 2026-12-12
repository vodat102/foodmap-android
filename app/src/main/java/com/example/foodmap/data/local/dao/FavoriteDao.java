package com.example.foodmap.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.example.foodmap.data.local.entity.Favorite;
import com.example.foodmap.data.local.entity.Restaurant;

import java.util.List;

@Dao
public interface FavoriteDao {
    //Lưu một quán vào danh sách yêu thích
    @Insert(onConflict = OnConflictStrategy.IGNORE)
//Nhãn @Insert ra lệnh cho Room: "Hãy tự động sinh ra đoạn code SQL (INSERT INTO favorites ...) để lưu dữ liệu cho hàm nằm ngay bên dưới".
    void insertFavorite(Favorite favorite);

    //Xóa một bản yêu thích theo đối tượng
    @Delete
    void deleteFavorite(Favorite favorite);

    //Xóa quán khỏi danh sách yêu thích
    @Query("DELETE FROM favorites WHERE restaurantId = :restaurantId")
    void deleteByRestaurantId(long restaurantId);

    //Tìm xem quán đã được lưu trong bảng favorite chưa theo thời gian thực để cập nhật icon tim trên UI
    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE restaurantId = :restaurantId)")
    LiveData<Boolean> isFavorite(long restaurantId);

    //Kiểm tra đồng bộ trong background thread trước khi thực hiện thao tác toggle lưu/bỏ lưu.
    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE restaurantId = :restaurantId)")
    boolean isFavoriteSync(long restaurantId);

    //Lấy toàn bộ danh sách bản ghi yêu thích, sắp xếp quán mới lưu lên đầu.
    @Query("SELECT * FROM favorites ORDER BY savedAt DESC")
    LiveData<List<Favorite>> getAllFavorites();

    //Lấy trực tiếp thông tin chi tiết các quán đã yêu thích
    @Query("SELECT r.* FROM restaurants r "
            + "INNER JOIN favorites f ON r.id = f.restaurantId "
            + "ORDER BY f.savedAt DESC")
    LiveData<List<Restaurant>> getFavoriteRestaurants();
}

package com.example.foodmap.data.local.dao;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.example.foodmap.data.local.entity.CheckIn;
import com.example.foodmap.data.repository.CheckInWithRestaurant;

import java.util.List;

/**
 * Truy cập bảng {@code check_ins}.
 *
 * <p><b>Cố ý không có {@code @Update}</b>: {@code @Update} ghi đè mọi cột, kể cả ảnh, vị trí và
 * thời gian chụp. Thay vào đó chỉ có {@link #updateCaptionAndRating}, nên ở tầng dữ liệu không có
 * cách nào sửa {@code photoPath}, {@code latitude}, {@code longitude}, {@code capturedAt} (spec 6.1).
 *
 * <p>Hàm trả {@link LiveData} thì Room tự chạy nền. Các hàm còn lại chạy đồng bộ: Repository phải
 * gọi chúng trên Executor, không gọi trên main thread (Room sẽ báo lỗi).
 */
@Dao
public interface CheckInDao {

    /** Thêm check-in mới, trả về id Room vừa sinh. */
    @Insert
    long insert(CheckIn checkIn);

    /** Nhật ký ăn uống: mới chụp nhất lên đầu. Tự cập nhật khi bảng thay đổi. */
    @Query("SELECT * FROM check_ins ORDER BY capturedAt DESC")
    LiveData<List<CheckIn>> getAll();

    /**
     * Như {@link #getAll()} nhưng kèm tên quán. Dùng LEFT JOIN để check-in không gắn quán vẫn có
     * trong danh sách, khi đó {@code restaurantName} là null.
     */
    @Query("SELECT check_ins.*, restaurants.name AS restaurantName FROM check_ins "
            + "LEFT JOIN restaurants ON restaurants.id = check_ins.restaurantId "
            + "ORDER BY check_ins.capturedAt DESC")
    LiveData<List<CheckInWithRestaurant>> getAllWithRestaurant();

    /** Lấy một check-in, ví dụ để biết {@code photoPath} trước khi xóa file ảnh. null nếu không có. */
    @Nullable
    @Query("SELECT * FROM check_ins WHERE id = :id")
    CheckIn getById(long id);

    /**
     * Sửa check-in: chỉ đổi caption, số sao và thời điểm sửa.
     *
     * @return số dòng đã cập nhật (0 nếu id không tồn tại)
     */
    @Query("UPDATE check_ins SET caption = :caption, rating = :rating, updatedAt = :updatedAt "
            + "WHERE id = :id")
    int updateCaptionAndRating(long id, @Nullable String caption, int rating, long updatedAt);

    /**
     * Xóa bản ghi. File ảnh không tự mất: Repository phải xóa file {@code photoPath} (S3-06).
     *
     * @return số dòng đã xóa (0 nếu id không tồn tại)
     */
    @Query("DELETE FROM check_ins WHERE id = :id")
    int deleteById(long id);
}

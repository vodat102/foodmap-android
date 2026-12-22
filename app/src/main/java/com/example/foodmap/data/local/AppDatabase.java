package com.example.foodmap.data.local;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import com.example.foodmap.data.local.dao.CheckInDao;
import com.example.foodmap.data.local.dao.FavoriteDao;
import com.example.foodmap.data.local.dao.FoodDao;
import com.example.foodmap.data.local.dao.RestaurantDao;
import com.example.foodmap.data.local.entity.CheckIn;
import com.example.foodmap.data.local.entity.Favorite;
import com.example.foodmap.data.local.entity.Food;
import com.example.foodmap.data.local.entity.Restaurant;
import com.example.foodmap.data.local.entity.RestaurantFood;

/**
 * Database Room của app: gom 5 entity và cung cấp các DAO. Xem {@code docs/database-design.md}.
 *
 * <p>Đổi lược đồ: theo quy tắc ở mục 7 của tài liệu trên. <b>Không</b> thêm
 * {@code fallbackToDestructiveMigration()} (mất dữ liệu người dùng mà không báo) và
 * {@code allowMainThreadQueries()} (làm đứng giao diện).
 */
@Database(
        entities = {
                Restaurant.class,
                Food.class,
                RestaurantFood.class,
                CheckIn.class,
                Favorite.class
        },
        version = 1,
        exportSchema = true
)
public abstract class AppDatabase extends RoomDatabase {

    private static final String DATABASE_NAME = "foodmap.db";

    /** {@code volatile}: luồng này gán xong thì luồng khác thấy ngay đối tượng đã tạo đầy đủ. */
    private static volatile AppDatabase instance;

    public abstract RestaurantDao restaurantDao();

    public abstract FoodDao foodDao();

    public abstract CheckInDao checkInDao();

    public abstract FavoriteDao favoriteDao();

    /**
     * Đối tượng database dùng chung cho cả app (singleton). Nhiều đối tượng cùng mở một file thì
     * {@code LiveData} của đối tượng này không biết thay đổi do đối tượng kia ghi.
     *
     * <p>File database chỉ thật sự được mở ở lần truy vấn đầu tiên.
     */
    @NonNull
    public static AppDatabase getInstance(@NonNull Context context) {
        if (instance == null) {
            synchronized (AppDatabase.class) {
                // Kiểm tra lại: luồng khác có thể đã tạo xong trong lúc luồng này chờ khóa.
                if (instance == null) {
                    // Application context sống suốt vòng đời app, nên không giữ lại Activity đã đóng.
                    instance = Room.databaseBuilder(
                            context.getApplicationContext(),
                            AppDatabase.class,
                            DATABASE_NAME
                    ).build();
                }
            }
        }
        return instance;
    }
}

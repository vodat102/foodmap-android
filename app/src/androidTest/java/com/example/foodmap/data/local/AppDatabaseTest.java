package com.example.foodmap.data.local;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.database.sqlite.SQLiteConstraintException;

import androidx.room.Room;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.foodmap.data.local.entity.CheckIn;
import com.example.foodmap.data.local.entity.Favorite;
import com.example.foodmap.data.local.entity.Food;
import com.example.foodmap.data.local.entity.Restaurant;
import com.example.foodmap.data.local.entity.RestaurantFood;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Collections;
import java.util.List;

/**
 * Chạy trên emulator/máy thật: {@code gradlew.bat connectedDebugAndroidTest}.
 *
 * <p>Dùng database trong bộ nhớ (trừ test singleton), nên mỗi test bắt đầu với database rỗng.
 * Test chạy ở luồng riêng của JUnit, không phải main thread, nên gọi DAO đồng bộ trực tiếp được.
 */
@RunWith(AndroidJUnit4.class)
public class AppDatabaseTest {

    private static final long RESTAURANT_ID = 1L;
    private static final long FOOD_ID = 10L;

    private Context context;
    private AppDatabase db;

    @Before
    public void openDatabase() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase.class).build();
    }

    @After
    public void closeDatabase() {
        db.close();
    }

    @Test
    public void getInstance_opensFileDatabaseAndReturnsSameObject() {
        AppDatabase first = AppDatabase.getInstance(context);

        assertSame(first, AppDatabase.getInstance(context));
        assertEquals(1, first.getOpenHelper().getWritableDatabase().getVersion());
        assertTrue(context.getDatabasePath("foodmap.db").exists());
    }

    @Test
    public void syncDaoCallOnMainThread_throws() {
        Throwable[] thrown = new Throwable[1];

        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            try {
                db.restaurantDao().getRestaurantCount();
            } catch (IllegalStateException e) {
                thrown[0] = e;
            }
        });

        assertNotNull("Room phải chặn truy vấn trên main thread", thrown[0]);
    }

    @Test
    public void checkIn_insertThenRead_keepsNullLocation() {
        long id = db.checkInDao().insert(checkIn(null));

        CheckIn saved = db.checkInDao().getById(id);
        assertNotNull(saved);
        assertEquals("photo.jpg", saved.getPhotoPath());
        assertNull(saved.getLatitude());
        assertNull(saved.getLongitude());
        assertNull(saved.getRestaurantId());
        assertEquals(1000L, saved.getCapturedAt());
    }

    @Test
    public void checkIn_update_changesOnlyCaptionRatingAndUpdatedAt() {
        long id = db.checkInDao().insert(checkIn(null));

        assertEquals(1, db.checkInDao().updateCaptionAndRating(id, "Rất ngon", 5, 2000L));

        CheckIn updated = db.checkInDao().getById(id);
        assertNotNull(updated);
        assertEquals("Rất ngon", updated.getCaption());
        assertEquals(5, updated.getRating());
        assertEquals(2000L, updated.getUpdatedAt());
        assertEquals("photo.jpg", updated.getPhotoPath());
        assertEquals(1000L, updated.getCapturedAt());
        assertEquals(1000L, updated.getCreatedAt());
    }

    @Test
    public void checkIn_delete_removesRow() {
        long id = db.checkInDao().insert(checkIn(null));

        assertEquals(1, db.checkInDao().deleteById(id));

        assertNull(db.checkInDao().getById(id));
    }

    @Test
    public void checkIn_withUnknownRestaurant_isRejected() {
        assertThrows(SQLiteConstraintException.class,
                () -> db.checkInDao().insert(checkIn(999L)));
    }

    @Test
    public void deleteRestaurant_keepsCheckInButRemovesFavorite() {
        insertRestaurant();
        long checkInId = db.checkInDao().insert(checkIn(RESTAURANT_ID));
        db.favoriteDao().insertFavorite(new Favorite(RESTAURANT_ID, 1000L));
        assertTrue(db.favoriteDao().isFavoriteSync(RESTAURANT_ID));

        // RestaurantDao không có hàm xóa (dữ liệu chỉ đọc), nên xóa bằng SQL để thử khóa ngoại.
        db.getOpenHelper().getWritableDatabase()
                .execSQL("DELETE FROM restaurants WHERE id = " + RESTAURANT_ID);

        CheckIn kept = db.checkInDao().getById(checkInId);
        assertNotNull("SET_NULL: check-in phải còn", kept);
        assertNull(kept.getRestaurantId());
        assertFalse("CASCADE: yêu thích phải mất", db.favoriteDao().isFavoriteSync(RESTAURANT_ID));
    }

    @Test
    public void search_findsRestaurantByNormalizedFoodName() {
        insertRestaurant();
        db.foodDao().insertAll(Collections.singletonList(
                new Food(FOOD_ID, "Bún bò", "bun bo", "Bún/Phở")));
        db.restaurantDao().insertAllRestaurantFoods(Collections.singletonList(
                new RestaurantFood(RESTAURANT_ID, FOOD_ID, 40000)));

        List<Restaurant> found =
                db.restaurantDao().searchAndFilterRestaurants("bun bo", null, null, null);
        List<Restaurant> tooCheap =
                db.restaurantDao().searchAndFilterRestaurants("bun bo", null, 10000, null);

        assertEquals(1, found.size());
        assertEquals(RESTAURANT_ID, found.get(0).getId());
        assertTrue(tooCheap.isEmpty());
    }

    private void insertRestaurant() {
        db.restaurantDao().insertAllRestaurants(Collections.singletonList(new Restaurant(
                RESTAURANT_ID, "Quán A", "quan a", "Linh Trung, Thủ Đức",
                10.87, 106.803, 40000, 45000, 4.3, 360, 1290, null)));
    }

    private static CheckIn checkIn(Long restaurantId) {
        return new CheckIn("photo.jpg", null, null, 1000L, restaurantId, "Ngon", 4, 1000L, 1000L);
    }
}

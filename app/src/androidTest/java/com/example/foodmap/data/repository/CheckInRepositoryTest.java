package com.example.foodmap.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;
import androidx.room.Room;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.foodmap.R;
import com.example.foodmap.data.local.AppDatabase;
import com.example.foodmap.data.local.entity.CheckIn;
import com.example.foodmap.data.local.entity.Restaurant;
import com.example.foodmap.util.AppExecutors;
import com.example.foodmap.util.PhotoStorage;
import com.example.foodmap.util.Resource;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;
import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Chạy trên emulator/máy thật: {@code gradlew.bat connectedDebugAndroidTest}. Dùng database trong bộ
 * nhớ và luồng nền thật của app; mỗi test tự dọn file ảnh nó tạo.
 */
@RunWith(AndroidJUnit4.class)
public class CheckInRepositoryTest {
    private static final long RESTAURANT_ID = 1L;
    private static final long UNKNOWN_ID = 999L;
    private static final long TIMEOUT_SECONDS = 5;

    private AppDatabase db;
    private CheckInRepository repository;
    private File photo;

    @Before
    public void setUp() throws IOException {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase.class).build();
        PhotoStorage photoStorage = new PhotoStorage(context);
        repository = new CheckInRepository(db.checkInDao(), photoStorage, AppExecutors.io());

        assertTrue(photoStorage.prepareDirectory());
        photo = photoStorage.newPhotoFile();
        assertTrue(photo.createNewFile());
    }

    @After
    public void tearDown() {
        db.close();
        photo.delete();
    }

    @Test
    public void add_savesAllFieldsAndSetsTimestamps() throws InterruptedException {
        insertRestaurant();
        long before = System.currentTimeMillis();

        Resource<Long> result = await(repository.addCheckIn(
                photo.getPath(), 10.87, 106.803, 1000L, RESTAURANT_ID, "  Rất ngon ", 5));

        assertEquals(Resource.Status.SUCCESS, result.getStatus());
        CheckIn saved = getSaved(result);
        assertEquals(photo.getPath(), saved.getPhotoPath());
        assertEquals(Double.valueOf(10.87), saved.getLatitude());
        assertEquals(Double.valueOf(106.803), saved.getLongitude());
        assertEquals(1000L, saved.getCapturedAt());
        assertEquals(Long.valueOf(RESTAURANT_ID), saved.getRestaurantId());
        assertEquals("Rất ngon", saved.getCaption());
        assertEquals(5, saved.getRating());
        assertTrue(saved.getCreatedAt() >= before);
        assertEquals(saved.getCreatedAt(), saved.getUpdatedAt());
    }

    @Test
    public void add_withoutLocationRestaurantAndCaption_savesNulls() throws InterruptedException {
        CheckIn saved = getSaved(await(repository.addCheckIn(
                photo.getPath(), null, null, 1000L, null, "   ", 3)));

        assertNull(saved.getLatitude());
        assertNull(saved.getLongitude());
        assertNull(saved.getRestaurantId());
        assertNull(saved.getCaption());
    }

    @Test
    public void add_unknownRestaurant_returnsErrorAndKeepsPhoto() throws InterruptedException {
        Resource<Long> result = await(repository.addCheckIn(
                photo.getPath(), null, null, 1000L, UNKNOWN_ID, null, 3));

        assertError(R.string.error_save_check_in, result);
        assertTrue(photo.exists());
    }

    @Test
    public void diary_empty_isSuccessWithEmptyList() throws InterruptedException {
        Resource<List<CheckInWithRestaurant>> result = await(repository.getDiary());

        assertEquals(Resource.Status.SUCCESS, result.getStatus());
        assertNotNull(result.getData());
        assertTrue(result.getData().isEmpty());
    }

    @Test
    public void diary_newestFirst_includesCheckInWithoutRestaurant() throws InterruptedException {
        insertRestaurant();
        await(repository.addCheckIn(photo.getPath(), null, null, 1000L, RESTAURANT_ID, null, 4));
        await(repository.addCheckIn(photo.getPath(), null, null, 2000L, null, null, 3));

        List<CheckInWithRestaurant> diary = await(repository.getDiary()).getData();

        assertNotNull(diary);
        assertEquals(2, diary.size());
        assertEquals(2000L, diary.get(0).getCheckIn().getCapturedAt());
        assertNull(diary.get(0).getRestaurantName());
        assertEquals(1000L, diary.get(1).getCheckIn().getCapturedAt());
        assertEquals("Quán A", diary.get(1).getRestaurantName());
    }

    @Test
    public void update_changesOnlyCaptionRatingAndUpdatedAt() throws InterruptedException {
        CheckIn before = getSaved(await(repository.addCheckIn(
                photo.getPath(), 10.87, 106.803, 1000L, null, "Cũ", 2)));

        Resource<Void> result = await(repository.updateCheckIn(before.getId(), "Mới", 5));

        assertEquals(Resource.Status.SUCCESS, result.getStatus());
        CheckIn after = db.checkInDao().getById(before.getId());
        assertEquals("Mới", after.getCaption());
        assertEquals(5, after.getRating());
        assertTrue(after.getUpdatedAt() >= before.getUpdatedAt());
        assertEquals(before.getPhotoPath(), after.getPhotoPath());
        assertEquals(before.getLatitude(), after.getLatitude());
        assertEquals(before.getLongitude(), after.getLongitude());
        assertEquals(before.getCapturedAt(), after.getCapturedAt());
        assertEquals(before.getCreatedAt(), after.getCreatedAt());
    }

    @Test
    public void update_missingCheckIn_returnsNotFound() throws InterruptedException {
        assertError(R.string.error_check_in_not_found,
                await(repository.updateCheckIn(UNKNOWN_ID, "Mới", 5)));
    }

    @Test
    public void delete_removesRowAndPhoto() throws InterruptedException {
        long id = getSaved(await(repository.addCheckIn(
                photo.getPath(), null, null, 1000L, null, null, 3))).getId();

        Resource<Void> result = await(repository.deleteCheckIn(id));

        assertEquals(Resource.Status.SUCCESS, result.getStatus());
        assertNull(db.checkInDao().getById(id));
        assertFalse(photo.exists());
    }

    @Test
    public void delete_photoAlreadyMissing_stillRemovesRow() throws InterruptedException {
        long id = getSaved(await(repository.addCheckIn(
                photo.getPath(), null, null, 1000L, null, null, 3))).getId();
        assertTrue(photo.delete());

        assertEquals(Resource.Status.SUCCESS, await(repository.deleteCheckIn(id)).getStatus());
        assertNull(db.checkInDao().getById(id));
    }

    @Test
    public void delete_missingCheckIn_isSuccess() throws InterruptedException {
        assertEquals(Resource.Status.SUCCESS,
                await(repository.deleteCheckIn(UNKNOWN_ID)).getStatus());
    }

    private CheckIn getSaved(Resource<Long> result) {
        assertNotNull(result.getData());
        CheckIn saved = db.checkInDao().getById(result.getData());
        assertNotNull(saved);
        return saved;
    }

    private void insertRestaurant() {
        db.restaurantDao().insertAllRestaurants(Collections.singletonList(new Restaurant(
                RESTAURANT_ID, "Quán A", "quan a", "Linh Trung, Thủ Đức",
                10.87, 106.803, 40000, 45000, 4.3, 360, 1290, null)));
    }

    private static void assertError(int messageRes, Resource<?> result) {
        assertEquals(Resource.Status.ERROR, result.getStatus());
        assertEquals(messageRes, result.getMessageRes());
    }

    /** Chờ kết quả đầu tiên khác LOADING. Phải observe trên main thread. */
    private static <T> Resource<T> await(LiveData<Resource<T>> liveData) throws InterruptedException {
        AtomicReference<Resource<T>> result = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Observer<Resource<T>> observer = value -> {
            if (value.getStatus() != Resource.Status.LOADING && done.getCount() > 0) {
                result.set(value);
                done.countDown();
            }
        };
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> liveData.observeForever(observer));
        boolean finished = done.await(TIMEOUT_SECONDS, TimeUnit.SECONDS);
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> liveData.removeObserver(observer));
        assertTrue("Không có kết quả sau " + TIMEOUT_SECONDS + " giây", finished);
        return result.get();
    }
}

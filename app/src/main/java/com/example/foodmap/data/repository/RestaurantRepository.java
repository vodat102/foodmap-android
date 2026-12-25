package com.example.foodmap.data.repository;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.foodmap.R;
import com.example.foodmap.data.local.AppDatabase;
import com.example.foodmap.data.local.dao.RestaurantDao;
import com.example.foodmap.data.local.entity.Restaurant;
import com.example.foodmap.util.AppExecutors;
import com.example.foodmap.util.DistanceCalculator;
import com.example.foodmap.util.Resource;
import com.example.foodmap.util.TextNormalizer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Executor;

public class RestaurantRepository {
    private static final String TAG = "RestaurantRepository";

    private final RestaurantDao restaurantDao;
    private final Executor ioExecutor;

    public RestaurantRepository(@NonNull Context context) {
        AppDatabase db = AppDatabase.getInstance(context.getApplicationContext());
        this.restaurantDao = db.restaurantDao();
        this.ioExecutor = AppExecutors.io();
    }

    @VisibleForTesting
    RestaurantRepository(@NonNull RestaurantDao restaurantDao, @NonNull Executor ioExecutor) {
        this.restaurantDao = restaurantDao;
        this.ioExecutor = ioExecutor;
    }

    /**
     * Lấy toàn bộ quán ăn (dùng cho Trang chủ S2-02 và gợi ý quán S3-02).
     * Có vị trí → sắp tăng dần theo khoảng cách. Không có → sắp giảm dần theo rating.
     */
    @NonNull
    public LiveData<Resource<List<RestaurantWithDistance>>> getAllRestaurants(
            @Nullable Double userLat,
            @Nullable Double userLng) {
        return wrapWithDistance(restaurantDao.getAllRestaurants(), userLat, userLng, null);
    }

    /**
     * Lấy danh sách quán bán theo danh mục món (phục vụ Trang chủ S2-02).
     */
    @NonNull
    public LiveData<Resource<List<RestaurantWithDistance>>> getRestaurantsByCategory(
            @NonNull String category,
            @Nullable Double userLat,
            @Nullable Double userLng) {
        return wrapWithDistance(
                restaurantDao.getRestaurantsByCategory(category.trim()),
                userLat, userLng, null);
    }

    /**
     * Lấy danh sách quán có phục vụ một món ăn cụ thể theo foodId.
     */
    @NonNull
    public LiveData<Resource<List<RestaurantWithDistance>>> getRestaurantsByFood(
            long foodId,
            @Nullable Double userLat,
            @Nullable Double userLng) {
        return wrapWithDistance(
                restaurantDao.getRestaurantsByFood(foodId),
                userLat, userLng, null);
    }

    /**
     * Tìm kiếm theo tên món/tên quán (có dấu/không dấu) kết hợp lọc 3 tiêu chí:
     * khoảng cách (tính bằng Java), khoảng giá (giao nhau) và rating tối thiểu.
     * Phục vụ S2-03 và S2-04.
     */
    @NonNull
    public LiveData<Resource<List<RestaurantWithDistance>>> searchAndFilterRestaurants(
            @Nullable String keyword,
            @Nullable Double userLat,
            @Nullable Double userLng,
            @Nullable Double maxDistanceKm,
            @Nullable Integer minPrice,
            @Nullable Integer maxPrice,
            @Nullable Double minRating) {

        MutableLiveData<Resource<List<RestaurantWithDistance>>> result = new MutableLiveData<>();
        if (minPrice != null && maxPrice != null && minPrice > maxPrice) {
            result.setValue(Resource.error(R.string.error_invalid_price_range));
            return result;
        }

        String normalizedKeyword = keyword == null ? "" : TextNormalizer.normalize(keyword);
        result.setValue(Resource.loading());

        ioExecutor.execute(() -> {
            try {
                // Gọi thẳng hàm đồng bộ searchAndFilterRestaurants trong RestaurantDao của bạn
                List<Restaurant> raw = restaurantDao.searchAndFilterRestaurants(
                        normalizedKeyword.isEmpty() ? null : normalizedKeyword,
                        minPrice,
                        maxPrice,
                        minRating);

                List<RestaurantWithDistance> filtered = applyDistanceFilterAndSort(
                        raw, userLat, userLng, maxDistanceKm);
                result.postValue(Resource.success(filtered));
            } catch (RuntimeException e) {
                Log.e(TAG, "Lỗi khi tìm kiếm/lọc quán", e);
                result.postValue(Resource.error(R.string.error_load_restaurants));
            }
        });
        return result;
    }

    /**
     * Lấy chi tiết 1 quán kèm thực đơn (phục vụ S2-05).
     * Gộp 2 nguồn LiveData từ RestaurantDao bằng MediatorLiveData.
     */
    @NonNull
    public LiveData<Resource<RestaurantDetail>> getRestaurantDetail(long restaurantId) {
        MediatorLiveData<Resource<RestaurantDetail>> result = new MediatorLiveData<>();
        result.setValue(Resource.loading());

        LiveData<Restaurant> restaurantSource = restaurantDao.getRestaurantById(restaurantId);
        LiveData<List<RestaurantDetail.MenuItem>> menuSource =
                restaurantDao.getMenuByRestaurantId(restaurantId);

        final Restaurant[] latestRestaurant = new Restaurant[1];
        final boolean[] hasRestaurant = new boolean[1];
        final List<RestaurantDetail.MenuItem>[] latestMenu = new List[1];
        final boolean[] hasMenu = new boolean[1];

        Runnable emit = () -> {
            if (!hasRestaurant[0]) {
                return;
            }
            if (latestRestaurant[0] == null) {
                result.setValue(Resource.error(R.string.error_restaurant_not_found));
                return;
            }
            if (!hasMenu[0]) {
                return;
            }
            List<RestaurantDetail.MenuItem> menu =
                    latestMenu[0] != null ? latestMenu[0] : Collections.emptyList();
            result.setValue(Resource.success(new RestaurantDetail(latestRestaurant[0], menu)));
        };

        result.addSource(restaurantSource, restaurant -> {
            latestRestaurant[0] = restaurant;
            hasRestaurant[0] = true;
            emit.run();
        });

        result.addSource(menuSource, menu -> {
            latestMenu[0] = menu;
            hasMenu[0] = true;
            emit.run();
        });

        return result;
    }

    @NonNull
    private LiveData<Resource<List<RestaurantWithDistance>>> wrapWithDistance(
            @NonNull LiveData<List<Restaurant>> source,
            @Nullable Double userLat,
            @Nullable Double userLng,
            @Nullable Double maxDistanceKm) {
        MediatorLiveData<Resource<List<RestaurantWithDistance>>> result = new MediatorLiveData<>();
        result.setValue(Resource.loading());
        result.addSource(source, raw -> result.setValue(
                Resource.success(applyDistanceFilterAndSort(raw, userLat, userLng, maxDistanceKm))
        ));
        return result;
    }

    /**
     * Hàm thuần Java tính khoảng cách bằng Haversine, lọc bán kính và sắp xếp.
     * Tách riêng để viết unit test JUnit không cần Room/Emulator (S4-04).
     */
    @VisibleForTesting
    @NonNull
    static List<RestaurantWithDistance> applyDistanceFilterAndSort(
            @Nullable List<Restaurant> restaurants,
            @Nullable Double userLat,
            @Nullable Double userLng,
            @Nullable Double maxDistanceKm) {

        if (restaurants == null || restaurants.isEmpty()) {
            return Collections.emptyList();
        }

        boolean hasLocation = userLat != null && userLng != null
                && Double.isFinite(userLat) && Double.isFinite(userLng);
        boolean filterByDistance = hasLocation && maxDistanceKm != null && maxDistanceKm > 0.0;

        List<RestaurantWithDistance> items = new ArrayList<>();
        for (Restaurant r : restaurants) {
            if (r == null) {
                continue;
            }
            Double distanceKm = null;
            if (hasLocation) {
                // Khớp DistanceCalculator.distanceKm(...) ở PR #59 (trả đơn vị km)
                distanceKm = DistanceCalculator.distanceKm(
                        userLat, userLng, r.getLatitude(), r.getLongitude());
                if (filterByDistance && distanceKm > maxDistanceKm) {
                    continue;
                }
            }
            items.add(new RestaurantWithDistance(r, distanceKm));
        }

        Collections.sort(items, (a, b) -> {
            if (hasLocation) {
                int byDistance = Double.compare(
                        a.getDistanceKm() != null ? a.getDistanceKm() : Double.MAX_VALUE,
                        b.getDistanceKm() != null ? b.getDistanceKm() : Double.MAX_VALUE);
                if (byDistance != 0) {
                    return byDistance;
                }
            }
            int byRating = Double.compare(b.getRestaurant().getRating(), a.getRestaurant().getRating());
            if (byRating != 0) {
                return byRating;
            }
            String nameA = a.getRestaurant().getName() != null ? a.getRestaurant().getName() : "";
            String nameB = b.getRestaurant().getName() != null ? b.getRestaurant().getName() : "";
            return nameA.compareToIgnoreCase(nameB);
        });

        return items;
    }
}
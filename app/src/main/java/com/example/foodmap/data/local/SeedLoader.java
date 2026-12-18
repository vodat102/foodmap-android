package com.example.foodmap.data.local;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;

import com.example.foodmap.data.local.entity.Food;
import com.example.foodmap.data.local.entity.Restaurant;
import com.example.foodmap.data.local.entity.RestaurantFood;
import com.example.foodmap.util.AppExecutors;
import com.google.gson.Gson;
import com.google.gson.JsonParseException;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

public final class SeedLoader {
    private static final String TAG = "SeedLoader";
    private static final String SEED_ASSET_PATH = "foodmap_seed.json";
    private static final Pattern TIME_PATTERN = Pattern.compile("^\\d{2}:\\d{2}$");
    private static final Pattern DIACRITICS_PATTERN = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");

    private SeedLoader() {
        // Utility class
    }

    /**
     * Nạp dữ liệu mẫu từ assets/foodmap_seed.json vào Room trên luồng nền
     * nếu bảng restaurants đang trống. Lỗi đọc/parse JSON không làm crash app.
     */
    public static void seedIfNeeded(@NonNull Context context) {
        final Context appContext = context.getApplicationContext();
        AppExecutors.io().execute(() -> {
            try {
                AppDatabase db = AppDatabase.getInstance(appContext);
                if (db.restaurantDao().getRestaurantCount() > 0) {
                    return;
                }

                ParsedSeed parsed;
                try (InputStream is = appContext.getAssets().open(SEED_ASSET_PATH);
                     Reader reader = new InputStreamReader(is, StandardCharsets.UTF_8)) {
                    parsed = parseAndValidate(reader);
                }

                db.runInTransaction(() -> {
                    // [CHECK 1] Đối chiếu đúng tên hàm insert trong RestaurantDao và FoodDao
                    db.restaurantDao().insertAllRestaurants(parsed.restaurants);
                    db.foodDao().insertAll(parsed.foods);
                    db.restaurantDao().insertAllRestaurantFoods(parsed.restaurantFoods);
                });
            } catch (IOException | JsonParseException | IllegalArgumentException e) {
                Log.e(TAG, "Không thể nạp dữ liệu seed từ " + SEED_ASSET_PATH, e);
            } catch (RuntimeException e) {
                Log.e(TAG, "Lỗi khi ghi dữ liệu seed vào Room", e);
            }
        });
    }

    @VisibleForTesting
    static ParsedSeed parseAndValidate(@NonNull Reader reader) {
        SeedPayload payload = new Gson().fromJson(reader, SeedPayload.class);
        if (payload == null) {
            throw new IllegalArgumentException("Nội dung JSON rỗng");
        }
        if (payload.foods == null || payload.foods.isEmpty()) {
            throw new IllegalArgumentException("Danh sách foods rỗng hoặc thiếu");
        }
        if (payload.restaurants == null || payload.restaurants.isEmpty()) {
            throw new IllegalArgumentException("Danh sách restaurants rỗng hoặc thiếu");
        }

        // 1. Parse & kiểm tra foods
        List<Food> foods = new ArrayList<>();
        Set<Long> foodIds = new HashSet<>(); // [CHECK 2] Đổi Long/Integer theo kiểu id trong Food.java
        for (FoodSeed item : payload.foods) {
            if (item == null || item.id <= 0) {
                throw new IllegalArgumentException("Food thiếu hoặc sai id");
            }
            if (isBlank(item.name) || isBlank(item.category)) {
                throw new IllegalArgumentException("Food id=" + item.id + " thiếu name/category");
            }
            if (!foodIds.add(item.id)) {
                throw new IllegalArgumentException("Trùng food id=" + item.id);
            }
            // [CHECK 3] Đối chiếu thứ tự tham số constructor Food.java (và dùng TextNormalizer nếu repo đã có)
            foods.add(new Food(
                    item.id,
                    item.name.trim(),
                    normalizeText(item.name),
                    item.category.trim()
            ));
        }

        // 2. Parse & kiểm tra restaurants + menu (restaurant_foods)
        List<Restaurant> restaurants = new ArrayList<>();
        List<RestaurantFood> restaurantFoods = new ArrayList<>();
        Set<Long> restaurantIds = new HashSet<>();
        Set<String> menuPairs = new HashSet<>();

        for (RestaurantSeed item : payload.restaurants) {
            if (item == null || item.id <= 0) {
                throw new IllegalArgumentException("Restaurant thiếu hoặc sai id");
            }
            if (isBlank(item.name) || isBlank(item.address)) {
                throw new IllegalArgumentException("Restaurant id=" + item.id + " thiếu name/address");
            }
            if (!restaurantIds.add(item.id)) {
                throw new IllegalArgumentException("Trùng restaurant id=" + item.id);
            }
            if (!Double.isFinite(item.latitude) || item.latitude < -90.0 || item.latitude > 90.0
                    || !Double.isFinite(item.longitude) || item.longitude < -180.0 || item.longitude > 180.0) {
                throw new IllegalArgumentException("Tọa độ không hợp lệ ở restaurant id=" + item.id);
            }
            if (item.priceMin < 0 || item.priceMax < item.priceMin) {
                throw new IllegalArgumentException("Khoảng giá không hợp lệ ở restaurant id=" + item.id);
            }
            if (!Double.isFinite(item.rating) || item.rating < 1.0 || item.rating > 5.0) {
                throw new IllegalArgumentException("Rating không hợp lệ ở restaurant id=" + item.id);
            }

            int openMinutes = parseMinutes(item.open);
            int closeMinutes = parseMinutes(item.close); // Cho phép closeMinutes < openMinutes (quán qua đêm)

            if (item.menu == null || item.menu.isEmpty()) {
                throw new IllegalArgumentException("Menu rỗng ở restaurant id=" + item.id);
            }
            for (MenuItemSeed menuItem : item.menu) {
                if (menuItem == null || !foodIds.contains(menuItem.foodId)) {
                    throw new IllegalArgumentException("foodId không tồn tại trong menu restaurant id=" + item.id);
                }
                if (menuItem.price < 0) {
                    throw new IllegalArgumentException("Giá món âm ở restaurant id=" + item.id);
                }
                String pairKey = item.id + ":" + menuItem.foodId;
                if (!menuPairs.add(pairKey)) {
                    throw new IllegalArgumentException("Trùng món trong menu restaurant id=" + item.id);
                }
                restaurantFoods.add(new RestaurantFood(item.id, menuItem.foodId, menuItem.price));
            }

            String imageName = isBlank(item.image) ? null : item.image.trim();
            // [CHECK 3] Đối chiếu thứ tự tham số constructor Restaurant.java
            restaurants.add(new Restaurant(
                    item.id,
                    item.name.trim(),
                    normalizeText(item.name),
                    item.address.trim(),
                    item.latitude,
                    item.longitude,
                    item.priceMin,
                    item.priceMax,
                    item.rating,
                    openMinutes,
                    closeMinutes,
                    imageName
            ));
        }

        return new ParsedSeed(restaurants, foods, restaurantFoods);
    }

    @VisibleForTesting
    static int parseMinutes(@Nullable String hhmm) {
        if (hhmm == null) {
            throw new IllegalArgumentException("Giờ mở/đóng bị null");
        }
        String trimmed = hhmm.trim();
        if (!TIME_PATTERN.matcher(trimmed).matches()) {
            throw new IllegalArgumentException("Sai định dạng giờ HH:mm: " + hhmm);
        }
        String[] parts = trimmed.split(":");
        int hour = Integer.parseInt(parts[0]);
        int minute = Integer.parseInt(parts[1]);
        if (hour < 0 || hour > 23 || minute < 0 || minute > 59) {
            throw new IllegalArgumentException("Giờ ngoài phạm vi 00:00–23:59: " + hhmm);
        }
        return hour * 60 + minute;
    }

    @VisibleForTesting
    static String normalizeText(@NonNull String input) {
        String normalized = Normalizer.normalize(input.trim(), Normalizer.Form.NFD);
        return DIACRITICS_PATTERN.matcher(normalized)
                .replaceAll("")
                .replace('đ', 'd')
                .replace('Đ', 'D')
                .toLowerCase(Locale.ROOT);
    }

    private static boolean isBlank(@Nullable String value) {
        return value == null || value.trim().isEmpty();
    }

    // Các lớp DTO ánh xạ trực tiếp từ app/src/main/assets/foodmap_seed.json
    private static final class SeedPayload {
        int seedVersion;
        List<FoodSeed> foods;
        List<RestaurantSeed> restaurants;
    }

    private static final class FoodSeed {
        long id;
        String name;
        String category;
    }

    private static final class RestaurantSeed {
        long id;
        String name;
        String address;
        double latitude;
        double longitude;
        int priceMin;
        int priceMax;
        double rating;
        String open;
        String close;
        @Nullable
        String image;
        List<MenuItemSeed> menu;
    }

    private static final class MenuItemSeed {
        long foodId;
        int price;
    }

    @VisibleForTesting
    static final class ParsedSeed {
        final List<Restaurant> restaurants;
        final List<Food> foods;
        final List<RestaurantFood> restaurantFoods;

        ParsedSeed(List<Restaurant> restaurants, List<Food> foods, List<RestaurantFood> restaurantFoods) {
            this.restaurants = restaurants;
            this.foods = foods;
            this.restaurantFoods = restaurantFoods;
        }
    }
}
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
import com.example.foodmap.util.TextNormalizer;
import com.google.gson.Gson;
import com.google.gson.JsonParseException;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.regex.Pattern;

public final class SeedLoader {
    private static final String TAG = "SeedLoader";
    private static final String SEED_ASSET_PATH = "foodmap_seed.json";
    private static final Pattern TIME_PATTERN = Pattern.compile("^\\d{2}:\\d{2}$");

    private SeedLoader() {
        // Utility class
    }

    /**
     * Nạp dữ liệu mẫu từ assets/foodmap_seed.json vào Room trên luồng nền
     * nếu bảng restaurants đang trống. Bản ghi lỗi bị bỏ qua và ghi log;
     * lỗi đọc/parse JSON hủy toàn bộ lần nạp nhưng không làm crash app.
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
                    parsed = parseAndValidate(reader, msg -> Log.w(TAG, msg));
                }

                if (parsed.restaurants.isEmpty()) {
                    Log.w(TAG, "Không có quán hợp lệ để nạp từ " + SEED_ASSET_PATH);
                    return;
                }

                db.runInTransaction(() -> {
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
    static ParsedSeed parseAndValidate(@NonNull Reader reader, @NonNull Consumer<String> onWarning) {
        SeedPayload payload = new Gson().fromJson(reader, SeedPayload.class);
        if (payload == null) {
            throw new IllegalArgumentException("Nội dung JSON rỗng");
        }
        if (payload.foods == null) {
            throw new IllegalArgumentException("Thiếu danh sách foods trong JSON");
        }
        if (payload.restaurants == null) {
            throw new IllegalArgumentException("Thiếu danh sách restaurants trong JSON");
        }

        // 1. Parse & kiểm tra từng food (lỗi thì bỏ qua + ghi log)
        List<Food> foods = new ArrayList<>();
        Set<Long> foodIds = new HashSet<>();
        for (int i = 0; i < payload.foods.size(); i++) {
            FoodSeed item = payload.foods.get(i);
            if (item == null || item.id <= 0) {
                onWarning.accept("Bỏ qua food vị trí " + i + ": thiếu hoặc sai id");
                continue;
            }
            if (isBlank(item.name) || isBlank(item.category)) {
                onWarning.accept("Bỏ qua food id=" + item.id + ": thiếu name/category");
                continue;
            }
            String normalizedName = TextNormalizer.normalize(item.name);
            if (normalizedName.isEmpty()) {
                onWarning.accept("Bỏ qua food id=" + item.id + ": name không còn ký tự hợp lệ");
                continue;
            }
            if (foodIds.contains(item.id)) {
                onWarning.accept("Bỏ qua food id=" + item.id + ": trùng id");
                continue;
            }
            foodIds.add(item.id);
            foods.add(new Food(
                    item.id,
                    item.name.trim(),
                    normalizedName,
                    item.category.trim()
            ));
        }

        // 2. Parse & kiểm tra từng restaurant + menu (lỗi thì bỏ qua + ghi log)
        List<Restaurant> restaurants = new ArrayList<>();
        List<RestaurantFood> restaurantFoods = new ArrayList<>();
        Set<Long> restaurantIds = new HashSet<>();

        for (int i = 0; i < payload.restaurants.size(); i++) {
            RestaurantSeed item = payload.restaurants.get(i);
            if (item == null || item.id <= 0) {
                onWarning.accept("Bỏ qua restaurant vị trí " + i + ": thiếu hoặc sai id");
                continue;
            }
            if (isBlank(item.name) || isBlank(item.address)) {
                onWarning.accept("Bỏ qua restaurant id=" + item.id + ": thiếu name/address");
                continue;
            }
            String normalizedName = TextNormalizer.normalize(item.name);
            if (normalizedName.isEmpty()) {
                onWarning.accept("Bỏ qua restaurant id=" + item.id + ": name không còn ký tự hợp lệ");
                continue;
            }
            if (restaurantIds.contains(item.id)) {
                onWarning.accept("Bỏ qua restaurant id=" + item.id + ": trùng id");
                continue;
            }
            if (!Double.isFinite(item.latitude) || item.latitude < -90.0 || item.latitude > 90.0
                    || !Double.isFinite(item.longitude) || item.longitude < -180.0 || item.longitude > 180.0) {
                onWarning.accept("Bỏ qua restaurant id=" + item.id + ": tọa độ không hợp lệ");
                continue;
            }
            if (item.priceMin < 0 || item.priceMax < item.priceMin) {
                onWarning.accept("Bỏ qua restaurant id=" + item.id + ": khoảng giá không hợp lệ");
                continue;
            }
            if (!Double.isFinite(item.rating) || item.rating < 0.0 || item.rating > 5.0) {
                onWarning.accept("Bỏ qua restaurant id=" + item.id + ": rating ngoài khoảng 0–5");
                continue;
            }

            int openMinutes;
            int closeMinutes;
            try {
                openMinutes = parseMinutes(item.open);
                closeMinutes = parseMinutes(item.close); // Cho phép closeMinutes < openMinutes (quán qua đêm)
            } catch (IllegalArgumentException e) {
                onWarning.accept("Bỏ qua restaurant id=" + item.id + ": " + e.getMessage());
                continue;
            }

            if (item.menu == null || item.menu.isEmpty()) {
                onWarning.accept("Bỏ qua restaurant id=" + item.id + ": menu rỗng");
                continue;
            }

            List<RestaurantFood> validMenu = new ArrayList<>();
            Set<String> restaurantMenuPairs = new HashSet<>();
            for (MenuItemSeed menuItem : item.menu) {
                if (menuItem == null || !foodIds.contains(menuItem.foodId)) {
                    onWarning.accept("Bỏ qua món trong menu restaurant id=" + item.id + ": foodId không tồn tại");
                    continue;
                }
                if (menuItem.price <= 0) {
                    onWarning.accept("Bỏ qua món foodId=" + menuItem.foodId
                            + " trong menu restaurant id=" + item.id + ": giá phải > 0");
                    continue;
                }
                String pairKey = item.id + ":" + menuItem.foodId;
                if (!restaurantMenuPairs.add(pairKey)) {
                    onWarning.accept("Bỏ qua món foodId=" + menuItem.foodId
                            + " trong menu restaurant id=" + item.id + ": trùng món trong menu");
                    continue;
                }
                validMenu.add(new RestaurantFood(item.id, menuItem.foodId, menuItem.price));
            }

            if (validMenu.isEmpty()) {
                onWarning.accept("Bỏ qua restaurant id=" + item.id + ": không còn món hợp lệ trong menu");
                continue;
            }

            restaurantIds.add(item.id);
            restaurantFoods.addAll(validMenu);

            String imageName = isBlank(item.image) ? null : item.image.trim();
            restaurants.add(new Restaurant(
                    item.id,
                    item.name.trim(),
                    normalizedName,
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

    private static boolean isBlank(@Nullable String value) {
        return value == null || value.trim().isEmpty();
    }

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
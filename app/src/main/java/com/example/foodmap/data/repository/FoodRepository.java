package com.example.foodmap.data.repository;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;

import com.example.foodmap.data.local.AppDatabase;
import com.example.foodmap.data.local.dao.FoodDao;
import com.example.foodmap.data.local.entity.Food;
import com.example.foodmap.util.Resource;
import com.example.foodmap.util.TextNormalizer;

import java.util.Collections;
import java.util.List;

public class FoodRepository {
    private final FoodDao foodDao;

    public FoodRepository(@NonNull Context context) {
        AppDatabase db = AppDatabase.getInstance(context.getApplicationContext());
        this.foodDao = db.foodDao();
    }

    @VisibleForTesting
    FoodRepository(@NonNull FoodDao foodDao) {
        this.foodDao = foodDao;
    }

    /**
     * Lấy toàn bộ danh sách món ăn.
     */
    @NonNull
    public LiveData<Resource<List<Food>>> getAllFoods() {
        return wrapList(foodDao.getAllFoods());
    }

    /**
     * Lấy danh sách tên danh mục món duy nhất (phục vụ màn Trang chủ S2-02).
     */
    @NonNull
    public LiveData<Resource<List<String>>> getAllCategories() {
        return wrapList(foodDao.getAllCategories());
    }

    /**
     * Lấy danh sách món theo một danh mục cụ thể.
     * Khớp tên hàm getFoodByCategory trong FoodDao của bạn.
     */
    @NonNull
    public LiveData<Resource<List<Food>>> getFoodsByCategory(@NonNull String category) {
        return wrapList(foodDao.getFoodByCategory(category.trim()));
    }

    /**
     * Tìm món theo tên (hỗ trợ cả có dấu và không dấu nhờ TextNormalizer).
     * Từ khóa rỗng trả về toàn bộ danh sách món.
     */
    @NonNull
    public LiveData<Resource<List<Food>>> searchFoodsByName(@Nullable String keyword) {
        String normalized = keyword == null ? "" : TextNormalizer.normalize(keyword);
        if (normalized.isEmpty()) {
            return getAllFoods();
        }
        // FoodDao đã tự bọc '%' || :normalizedKeyword || '%' trong SQL
        return wrapList(foodDao.searchFoodsByName(normalized));
    }

    /**
     * Bọc LiveData<List<T>> từ Room thành LiveData<Resource<List<T>>>.
     * Room tự chạy query trên background thread nên không cần AppExecutors.io().
     */
    @NonNull
    private <T> LiveData<Resource<List<T>>> wrapList(@NonNull LiveData<List<T>> source) {
        MediatorLiveData<Resource<List<T>>> result = new MediatorLiveData<>();
        result.setValue(Resource.loading());
        result.addSource(source, data ->
                result.setValue(Resource.success(data != null ? data : Collections.emptyList()))
        );
        return result;
    }
}
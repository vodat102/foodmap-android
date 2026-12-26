package com.example.foodmap.ui.home;

import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.foodmap.data.repository.FoodRepository;
import com.example.foodmap.data.repository.RestaurantRepository;
import com.example.foodmap.data.repository.RestaurantWithDistance;
import com.example.foodmap.util.Resource;

import java.util.List;
import java.util.Objects;

public class HomeViewModel extends AndroidViewModel {

    public enum LocationState {
        LOADING,
        AVAILABLE,
        PERMISSION_DENIED,
        PERMISSION_PERMANENTLY_DENIED,
        GPS_OFF,
        ERROR
    }

    private static final String PREFS_NAME = "foodmap_home_prefs";
    private static final String KEY_LOCATION_PERMISSION_BLOCKED = "location_permission_blocked";

    private final FoodRepository foodRepository;
    private final RestaurantRepository restaurantRepository;
    private final SharedPreferences prefs;

    private final LiveData<Resource<List<String>>> categoriesLiveData;
    private final MediatorLiveData<Resource<List<RestaurantWithDistance>>> restaurantsLiveData =
            new MediatorLiveData<>();
    private final MutableLiveData<LocationState> locationStateLiveData =
            new MutableLiveData<>(LocationState.LOADING);
    private final MutableLiveData<String> selectedCategoryLiveData =
            new MutableLiveData<>(null); // null = Tất cả

    @Nullable
    private LiveData<Resource<List<RestaurantWithDistance>>> currentSource;
    @Nullable
    private Double currentLat;
    @Nullable
    private Double currentLng;
    private boolean hasRequestedLocationOnce = false;
    private boolean rationaleBeforeLocationRequest = false;
    private boolean locationPermissionBlocked = false;
    private boolean hasLoadedRestaurants = false;
    private boolean shouldScrollToTop = false;

    public HomeViewModel(@NonNull Application application) {
        super(application);
        this.foodRepository = new FoodRepository(application);
        this.restaurantRepository = new RestaurantRepository(application);
        this.categoriesLiveData = foodRepository.getAllCategories();
        this.prefs = application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        this.locationPermissionBlocked =
                prefs.getBoolean(KEY_LOCATION_PERMISSION_BLOCKED, false);
    }

    public LiveData<Resource<List<String>>> getCategories() {
        return categoriesLiveData;
    }

    public LiveData<Resource<List<RestaurantWithDistance>>> getRestaurants() {
        return restaurantsLiveData;
    }

    public LiveData<LocationState> getLocationState() {
        return locationStateLiveData;
    }

    public LiveData<String> getSelectedCategory() {
        return selectedCategoryLiveData;
    }

    public boolean hasRequestedLocationOnce() {
        return hasRequestedLocationOnce;
    }

    public void markLocationRequested() {
        hasRequestedLocationOnce = true;
    }
    public boolean getRationaleBeforeLocationRequest() {
        return rationaleBeforeLocationRequest;
    }

    public boolean isLocationPermissionBlocked() {
        return locationPermissionBlocked;
    }

    public void recordLocationPermissionRequest(boolean rationaleBefore) {
        hasRequestedLocationOnce = true;
        rationaleBeforeLocationRequest = rationaleBefore;
    }

    public void setLocationPermissionBlocked(boolean blocked) {
        if (locationPermissionBlocked == blocked) {
            return;
        }
        locationPermissionBlocked = blocked;
        prefs.edit().putBoolean(KEY_LOCATION_PERMISSION_BLOCKED, blocked).apply();
    }

    public void setLocationState(@NonNull LocationState newState) {
        if (locationStateLiveData.getValue() != newState) {
            locationStateLiveData.setValue(newState);
        }
    }

    public boolean consumeShouldScrollToTop() {
        boolean scroll = shouldScrollToTop;
        shouldScrollToTop = false;
        return scroll;
    }

    public void selectCategory(@Nullable String category) {
        String current = selectedCategoryLiveData.getValue();
        if (hasLoadedRestaurants && Objects.equals(current, category)) {
            return;
        }
        selectedCategoryLiveData.setValue(category);
        shouldScrollToTop = true;
        reloadRestaurants();
    }

    public void updateLocation(
            @Nullable Double lat,
            @Nullable Double lng,
            @NonNull LocationState newState,
            boolean forceReload) {
        boolean hadCoords = currentLat != null && currentLng != null;
        boolean hasCoords = lat != null && lng != null;
        boolean sameCoords = Objects.equals(currentLat, lat) && Objects.equals(currentLng, lng);

        currentLat = lat;
        currentLng = lng;
        locationStateLiveData.setValue(newState);

        if (!forceReload && hasLoadedRestaurants && sameCoords) {
            return;
        }
        if (hadCoords != hasCoords) {
            shouldScrollToTop = true;
        }
        reloadRestaurants();
    }

    public void reloadRestaurants() {
        if (currentSource != null) {
            restaurantsLiveData.removeSource(currentSource);
        }
        hasLoadedRestaurants = true;
        restaurantsLiveData.setValue(Resource.loading());

        String category = selectedCategoryLiveData.getValue();
        if (category == null || category.isEmpty()) {
            currentSource = restaurantRepository.getAllRestaurants(currentLat, currentLng);
        } else {
            currentSource = restaurantRepository.getRestaurantsByCategory(
                    category, currentLat, currentLng);
        }
        restaurantsLiveData.addSource(currentSource, restaurantsLiveData::setValue);
    }
}
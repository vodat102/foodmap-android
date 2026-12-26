package com.example.foodmap.ui.search;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Objects;

public class SearchResultItem {
    private final long restaurantId;
    @NonNull
    private final String restaurantName;
    @NonNull
    private final String address;
    @NonNull
    private final String matchedFoods;
    private final int priceMin;
    private final int priceMax;
    private final double rating;
    @Nullable
    private final String imageName;
    @Nullable
    private final Double distanceKm;

    public SearchResultItem(
            long restaurantId,
            @NonNull String restaurantName,
            @NonNull String address,
            @NonNull String matchedFoods,
            int priceMin,
            int priceMax,
            double rating,
            @Nullable String imageName,
            @Nullable Double distanceKm) {
        this.restaurantId = restaurantId;
        this.restaurantName = restaurantName;
        this.address = address;
        this.matchedFoods = matchedFoods;
        this.priceMin = priceMin;
        this.priceMax = priceMax;
        this.rating = rating;
        this.imageName = imageName;
        this.distanceKm = distanceKm;
    }

    public long getRestaurantId() { return restaurantId; }
    @NonNull public String getRestaurantName() { return restaurantName; }
    @NonNull public String getAddress() { return address; }
    @NonNull public String getMatchedFoods() { return matchedFoods; }
    public int getPriceMin() { return priceMin; }
    public int getPriceMax() { return priceMax; }
    public double getRating() { return rating; }
    @Nullable public String getImageName() { return imageName; }
    @Nullable public Double getDistanceKm() { return distanceKm; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof SearchResultItem)) return false;
        SearchResultItem that = (SearchResultItem) o;
        return restaurantId == that.restaurantId
                && priceMin == that.priceMin
                && priceMax == that.priceMax
                && Double.compare(that.rating, rating) == 0
                && restaurantName.equals(that.restaurantName)
                && address.equals(that.address)
                && matchedFoods.equals(that.matchedFoods)
                && Objects.equals(imageName, that.imageName)
                && Objects.equals(distanceKm, that.distanceKm);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                restaurantId, restaurantName, address, matchedFoods,
                priceMin, priceMax, rating, imageName, distanceKm);
    }
}

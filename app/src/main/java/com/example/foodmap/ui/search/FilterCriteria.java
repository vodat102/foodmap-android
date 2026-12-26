package com.example.foodmap.ui.search;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Objects;

/**
 * Bộ lọc bất biến 3 tiêu chí theo phạm vi MVP (ADR-002):
 * khoảng giá (VND), đánh giá tối thiểu (rating) và khoảng cách tối đa (km).
 */
public final class FilterCriteria {

    private static final FilterCriteria EMPTY = new FilterCriteria(null, null, null, null);

    @Nullable
    private final Integer minPrice;
    @Nullable
    private final Integer maxPrice;
    @Nullable
    private final Double minRating;
    @Nullable
    private final Double maxDistanceKm;

    public FilterCriteria(
            @Nullable Integer minPrice,
            @Nullable Integer maxPrice,
            @Nullable Double minRating,
            @Nullable Double maxDistanceKm) {
        this.minPrice = minPrice;
        this.maxPrice = maxPrice;
        this.minRating = minRating;
        this.maxDistanceKm = maxDistanceKm;
    }

    @NonNull
    public static FilterCriteria empty() {
        return EMPTY;
    }

    @Nullable
    public Integer getMinPrice() {
        return minPrice;
    }

    @Nullable
    public Integer getMaxPrice() {
        return maxPrice;
    }

    @Nullable
    public Double getMinRating() {
        return minRating;
    }

    @Nullable
    public Double getMaxDistanceKm() {
        return maxDistanceKm;
    }

    public boolean hasPriceFilter() {
        return minPrice != null || maxPrice != null;
    }

    public boolean isActive() {
        return getActiveCount() > 0;
    }

    public int getActiveCount() {
        int count = 0;
        if (hasPriceFilter()) {
            count++;
        }
        if (minRating != null) {
            count++;
        }
        if (maxDistanceKm != null) {
            count++;
        }
        return count;
    }

    @NonNull
    public FilterCriteria withoutDistance() {
        if (maxDistanceKm == null) {
            return this;
        }
        return new FilterCriteria(minPrice, maxPrice, minRating, null);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof FilterCriteria)) {
            return false;
        }
        FilterCriteria that = (FilterCriteria) o;
        return Objects.equals(minPrice, that.minPrice)
                && Objects.equals(maxPrice, that.maxPrice)
                && Objects.equals(minRating, that.minRating)
                && Objects.equals(maxDistanceKm, that.maxDistanceKm);
    }

    @Override
    public int hashCode() {
        return Objects.hash(minPrice, maxPrice, minRating, maxDistanceKm);
    }
}

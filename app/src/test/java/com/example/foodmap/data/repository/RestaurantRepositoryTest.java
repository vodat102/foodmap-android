package com.example.foodmap.data.repository;

import com.example.foodmap.data.local.entity.Restaurant;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class RestaurantRepositoryTest {

    // Tọa độ tham chiếu quanh KTX Khu A / ĐHQG Thủ Đức
    private static final double USER_LAT = 10.8750;
    private static final double USER_LNG = 106.8010;

    @Test
    public void applyDistanceFilterAndSort_nullOrEmpty_returnsEmptyList() {
        assertTrue(RestaurantRepository.applyDistanceFilterAndSort(
                null, USER_LAT, USER_LNG, null).isEmpty());
        assertTrue(RestaurantRepository.applyDistanceFilterAndSort(
                Collections.emptyList(), USER_LAT, USER_LNG, 5.0).isEmpty());
    }

    @Test
    public void applyDistanceFilterAndSort_withLocation_sortsAscendingByDistance() {
        Restaurant far = restaurant(1L, "Quán Xa", 10.8500, 106.7750, 4.9);
        Restaurant near = restaurant(2L, "Quán Gần", 10.8760, 106.8015, 4.0);

        List<RestaurantWithDistance> result = RestaurantRepository.applyDistanceFilterAndSort(
                Arrays.asList(far, near), USER_LAT, USER_LNG, null);

        assertEquals(2, result.size());
        assertEquals(2L, result.get(0).getRestaurant().getId());
        assertEquals(1L, result.get(1).getRestaurant().getId());
        assertNotNull(result.get(0).getDistanceKm());
        assertTrue(result.get(0).getDistanceKm() < result.get(1).getDistanceKm());
    }

    @Test
    public void applyDistanceFilterAndSort_withMaxDistance_filtersOutFarRestaurants() {
        Restaurant inside = restaurant(1L, "Trong Bán Kính", 10.8760, 106.8015, 4.2);
        Restaurant outside = restaurant(2L, "Ngoài Bán Kính", 10.8450, 106.7780, 4.8);

        List<RestaurantWithDistance> result = RestaurantRepository.applyDistanceFilterAndSort(
                Arrays.asList(outside, inside), USER_LAT, USER_LNG, 2.0);

        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).getRestaurant().getId());
    }

    @Test
    public void applyDistanceFilterAndSort_atExactMaxDistanceBoundary_keepsRestaurant() {
        Restaurant onBoundary = restaurant(1L, "Đúng Biên", 10.8760, 106.8015, 4.2);
        double exactDistanceKm = com.example.foodmap.util.DistanceCalculator.distanceKm(
                USER_LAT, USER_LNG, onBoundary.getLatitude(), onBoundary.getLongitude());

        List<RestaurantWithDistance> result = RestaurantRepository.applyDistanceFilterAndSort(
                Collections.singletonList(onBoundary), USER_LAT, USER_LNG, exactDistanceKm);

        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).getRestaurant().getId());
    }

    @Test
    public void applyDistanceFilterAndSort_noLocation_ignoresRadiusAndSortsByRatingDesc() {
        Restaurant lowRating = restaurant(1L, "Quán 3.8", 10.8760, 106.8015, 3.8);
        Restaurant highRating = restaurant(2L, "Quán 4.7", 10.8450, 106.7780, 4.7);

        List<RestaurantWithDistance> result = RestaurantRepository.applyDistanceFilterAndSort(
                Arrays.asList(lowRating, highRating), null, null, 1.0);

        assertEquals(2, result.size());
        assertEquals(2L, result.get(0).getRestaurant().getId());
        assertNull(result.get(0).getDistanceKm());
        assertFalse(result.get(0).hasDistance());
    }

    private static Restaurant restaurant(long id, String name, double lat, double lng, double rating) {
        // Đối chiếu lại constructor của Restaurant.java nếu thứ tự tham số khác
        return new Restaurant(
                id,
                name,
                name.toLowerCase(),
                "Thủ Đức, TP.HCM",
                lat,
                lng,
                25000,
                50000,
                rating,
                420,
                1260,
                null
        );
    }
}
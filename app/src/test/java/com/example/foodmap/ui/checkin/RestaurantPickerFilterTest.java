package com.example.foodmap.ui.checkin;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.example.foodmap.data.local.entity.Restaurant;
import com.example.foodmap.data.repository.RestaurantWithDistance;
import com.example.foodmap.util.TextNormalizer;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

public class RestaurantPickerFilterTest {
    private static final List<RestaurantWithDistance> RESTAURANTS = Arrays.asList(
            restaurant(1, "Bún bò Huế O Xuân"),
            restaurant(2, "Cơm tấm Phúc Lộc Thọ"),
            restaurant(3, "Bún đậu Mẹt"));

    @Test
    public void filterByName_blankKeyword_returnsAll() {
        assertEquals(RESTAURANTS, RestaurantPickerFragment.filterByName(RESTAURANTS, ""));
        assertEquals(RESTAURANTS, RestaurantPickerFragment.filterByName(RESTAURANTS, "  "));
    }

    @Test
    public void filterByName_ignoresAccentsAndCase_keepsOrder() {
        List<RestaurantWithDistance> result =
                RestaurantPickerFragment.filterByName(RESTAURANTS, "BUN");
        assertEquals(2, result.size());
        assertEquals(1, result.get(0).getRestaurant().getId());
        assertEquals(3, result.get(1).getRestaurant().getId());
        assertEquals(1, RestaurantPickerFragment.filterByName(RESTAURANTS, "bún đậu").size());
    }

    @Test
    public void filterByName_noMatch_returnsEmpty() {
        assertTrue(RestaurantPickerFragment.filterByName(RESTAURANTS, "pizza").isEmpty());
    }

    private static RestaurantWithDistance restaurant(long id, String name) {
        return new RestaurantWithDistance(new Restaurant(id, name, TextNormalizer.normalize(name),
                "Thủ Đức", 10.87, 106.80, 25_000, 50_000, 4.5, 420, 1260, null), null);
    }
}

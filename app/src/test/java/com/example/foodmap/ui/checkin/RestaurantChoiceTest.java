package com.example.foodmap.ui.checkin;

import static org.junit.Assert.assertEquals;

import com.example.foodmap.data.local.entity.Restaurant;
import com.example.foodmap.data.repository.RestaurantWithDistance;

import org.junit.Test;

public class RestaurantChoiceTest {
    private static final RestaurantWithDistance RESTAURANT_A = restaurant(1);
    private static final RestaurantWithDistance RESTAURANT_B = restaurant(2);

    @Test
    public void withSuggestion_keepsRestaurantPickedByUser() {
        RestaurantChoice picked = RestaurantChoice.picked(RESTAURANT_A);

        assertRestaurant(1L, true, picked.withSuggestion(RESTAURANT_B));
        // Chụp lại: gợi ý bị xóa trong lúc chờ vị trí mới, rồi có gợi ý mới.
        assertRestaurant(1L, true, picked.withSuggestion(null).withSuggestion(RESTAURANT_B));
    }

    @Test
    public void withSuggestion_keepsNoRestaurantPickedByUser() {
        assertRestaurant(null, true, RestaurantChoice.picked(null).withSuggestion(RESTAURANT_B));
    }

    @Test
    public void withSuggestion_replacesOldSuggestion() {
        assertRestaurant(1L, false, RestaurantChoice.NONE.withSuggestion(RESTAURANT_A));
        assertRestaurant(2L, false,
                RestaurantChoice.suggested(RESTAURANT_A).withSuggestion(RESTAURANT_B));
    }

    @Test
    public void withSuggestion_noSuggestion_clearsOldSuggestion() {
        assertRestaurant(null, false,
                RestaurantChoice.suggested(RESTAURANT_A).withSuggestion(null));
    }

    private static void assertRestaurant(Long expectedId, boolean expectedPickedByUser,
                                         RestaurantChoice choice) {
        assertEquals(expectedId, choice.getRestaurantId());
        assertEquals(expectedPickedByUser, choice.isPickedByUser());
    }

    private static RestaurantWithDistance restaurant(long id) {
        return new RestaurantWithDistance(new Restaurant(id, "Quán " + id, "quan " + id, "Thủ Đức",
                10.87, 106.80, 25_000, 50_000, 4.5, 420, 1260, null), 0.05);
    }
}

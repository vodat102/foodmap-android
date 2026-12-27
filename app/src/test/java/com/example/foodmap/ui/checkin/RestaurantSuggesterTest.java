package com.example.foodmap.ui.checkin;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import com.example.foodmap.data.local.entity.Restaurant;
import com.example.foodmap.data.repository.RestaurantWithDistance;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class RestaurantSuggesterTest {
    private static final Float GOOD_ACCURACY = 10f;

    @Test
    public void suggest_emptyList_returnsNull() {
        assertNull(RestaurantSuggester.suggest(Collections.emptyList(), GOOD_ACCURACY));
    }

    @Test
    public void suggest_picksNearest_whateverTheOrder() {
        List<RestaurantWithDistance> restaurants =
                Arrays.asList(at(1, 0.15), at(2, 0.012), at(3, 0.08));
        RestaurantWithDistance suggestion = RestaurantSuggester.suggest(restaurants, GOOD_ACCURACY);
        assertNotNull(suggestion);
        assertEquals(2, suggestion.getRestaurant().getId());
    }

    @Test
    public void suggest_respectsMaxDistance() {
        assertNotNull(RestaurantSuggester.suggest(oneAt(0.2), GOOD_ACCURACY));
        assertNull(RestaurantSuggester.suggest(oneAt(0.201), GOOD_ACCURACY));
    }

    @Test
    public void suggest_respectsMaxAccuracy() {
        assertNotNull(RestaurantSuggester.suggest(oneAt(0.01), 100f));
        assertNull(RestaurantSuggester.suggest(oneAt(0.01), 101f));
        assertNull(RestaurantSuggester.suggest(oneAt(0.01), 2000f));
    }

    @Test
    public void suggest_invalidAccuracy_returnsNull() {
        assertNull(RestaurantSuggester.suggest(oneAt(0.01), Float.NaN));
        assertNull(RestaurantSuggester.suggest(oneAt(0.01), -1f));
        assertNull(RestaurantSuggester.suggest(oneAt(0.01), Float.POSITIVE_INFINITY));
        assertNotNull(RestaurantSuggester.suggest(oneAt(0.01), 0f));
    }

    @Test
    public void suggest_skipsInvalidDistances() {
        List<RestaurantWithDistance> restaurants = Arrays.asList(at(1, Double.NaN), at(2, -1.0),
                at(3, Double.NEGATIVE_INFINITY), at(4, Double.POSITIVE_INFINITY), at(5, 0.1));
        RestaurantWithDistance suggestion = RestaurantSuggester.suggest(restaurants, GOOD_ACCURACY);
        assertNotNull(suggestion);
        assertEquals(5, suggestion.getRestaurant().getId());
        assertNotNull(RestaurantSuggester.suggest(oneAt(0.0), GOOD_ACCURACY));
    }

    @Test
    public void suggest_unknownAccuracy_returnsNull() {
        assertNull(RestaurantSuggester.suggest(oneAt(0.01), null));
    }

    @Test
    public void suggest_noDistance_returnsNull() {
        assertNull(RestaurantSuggester.suggest(oneAt(null), GOOD_ACCURACY));
    }

    private static List<RestaurantWithDistance> oneAt(Double distanceKm) {
        return Collections.singletonList(at(1, distanceKm));
    }

    private static RestaurantWithDistance at(long id, Double distanceKm) {
        Restaurant restaurant = new Restaurant(id, "Quán " + id, "quan " + id, "Thủ Đức",
                10.87, 106.80, 25_000, 50_000, 4.5, 420, 1260, null);
        return new RestaurantWithDistance(restaurant, distanceKm);
    }
}

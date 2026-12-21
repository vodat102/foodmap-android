package com.example.foodmap.data.local;

import com.example.foodmap.util.TextNormalizer;
import com.google.gson.JsonParseException;

import org.junit.Test;

import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class SeedLoaderTest {

    @Test
    public void parseAndValidate_punctuationAndZeroRating_matchesTextNormalizer() {
        String json = "{"
                + "\"seedVersion\":1,"
                + "\"foods\":[{\"id\":1,\"name\":\"Bún/Phở (đặc biệt)\",\"category\":\"Bún/Phở\"}],"
                + "\"restaurants\":[{"
                + "\"id\":1,\"name\":\"Cơm tấm Ngô Quyền - KTX Khu A\",\"address\":\"Linh Trung, Thủ Đức\","
                + "\"latitude\":10.875,\"longitude\":106.801,"
                + "\"priceMin\":30000,\"priceMax\":45000,\"rating\":0.0,"
                + "\"open\":\"16:00\",\"close\":\"01:00\",\"image\":null,"
                + "\"menu\":[{\"foodId\":1,\"price\":40000}]"
                + "}]}";

        List<String> warnings = new ArrayList<>();
        SeedLoader.ParsedSeed result = SeedLoader.parseAndValidate(new StringReader(json), warnings::add);

        assertTrue(warnings.isEmpty());
        assertEquals(1, result.foods.size());
        assertEquals(TextNormalizer.normalize("Bún/Phở (đặc biệt)"), result.foods.get(0).getNameNormalized());
        assertEquals("bun pho dac biet", result.foods.get(0).getNameNormalized());

        assertEquals(1, result.restaurants.size());
        assertEquals(TextNormalizer.normalize("Cơm tấm Ngô Quyền - KTX Khu A"),
                result.restaurants.get(0).getNameNormalized());
        assertTrue(result.restaurants.get(0).getNameNormalized().contains("com tam ngo quyen ktx"));
        assertEquals(960, result.restaurants.get(0).getOpenMinutes());
        assertEquals(60, result.restaurants.get(0).getCloseMinutes());
        assertNull(result.restaurants.get(0).getImageName());
        assertEquals(1, result.restaurantFoods.size());
    }

    @Test
    public void parseAndValidate_invalidRestaurantSkipped_validRestaurantStillLoaded() {
        String json = "{"
                + "\"seedVersion\":1,"
                + "\"foods\":[{\"id\":1,\"name\":\"Cơm tấm\",\"category\":\"Cơm\"}],"
                + "\"restaurants\":["
                + "{\"id\":1,\"name\":\"Quán Hợp Lệ\",\"address\":\"Thủ Đức\","
                + "\"latitude\":10.87,\"longitude\":106.80,"
                + "\"priceMin\":30000,\"priceMax\":35000,\"rating\":4.5,"
                + "\"open\":\"06:30\",\"close\":\"21:00\",\"image\":null,"
                + "\"menu\":[{\"foodId\":1,\"price\":35000}]},"
                + "{\"id\":2,\"name\":\"Quán Sai Rating\",\"address\":\"Thủ Đức\","
                + "\"latitude\":10.87,\"longitude\":106.80,"
                + "\"priceMin\":30000,\"priceMax\":35000,\"rating\":6.0,"
                + "\"open\":\"06:30\",\"close\":\"21:00\",\"image\":null,"
                + "\"menu\":[{\"foodId\":1,\"price\":35000}]},"
                + "{\"id\":3,\"name\":\"Quán Sai Giờ\",\"address\":\"Thủ Đức\","
                + "\"latitude\":10.87,\"longitude\":106.80,"
                + "\"priceMin\":30000,\"priceMax\":35000,\"rating\":4.0,"
                + "\"open\":\"25:00\",\"close\":\"21:00\",\"image\":null,"
                + "\"menu\":[{\"foodId\":1,\"price\":35000}]}"
                + "]}";

        List<String> warnings = new ArrayList<>();
        SeedLoader.ParsedSeed result = SeedLoader.parseAndValidate(new StringReader(json), warnings::add);

        assertEquals(1, result.restaurants.size());
        assertEquals(1L, result.restaurants.get(0).getId());
        assertEquals(1, result.restaurantFoods.size());
        assertEquals(2, warnings.size());
    }

    @Test
    public void parseAndValidate_zeroPriceAndMissingFood_skipsInvalidMenuItems() {
        String json = "{"
                + "\"seedVersion\":1,"
                + "\"foods\":[{\"id\":1,\"name\":\"Cơm tấm\",\"category\":\"Cơm\"}],"
                + "\"restaurants\":[{"
                + "\"id\":1,\"name\":\"Quán A\",\"address\":\"Thủ Đức\","
                + "\"latitude\":10.87,\"longitude\":106.80,"
                + "\"priceMin\":30000,\"priceMax\":35000,\"rating\":4.0,"
                + "\"open\":\"06:30\",\"close\":\"21:00\",\"image\":null,"
                + "\"menu\":["
                + "{\"foodId\":999,\"price\":30000},"
                + "{\"foodId\":1,\"price\":0},"
                + "{\"foodId\":1,\"price\":35000}"
                + "]}]}";

        List<String> warnings = new ArrayList<>();
        SeedLoader.ParsedSeed result = SeedLoader.parseAndValidate(new StringReader(json), warnings::add);

        assertEquals(1, result.restaurants.size());
        assertEquals(1, result.restaurantFoods.size());
        assertEquals(2, warnings.size());
    }

    @Test
    public void parseAndValidate_onlyInvalidMenuItems_skipsRestaurant() {
        String json = "{"
                + "\"seedVersion\":1,"
                + "\"foods\":[{\"id\":1,\"name\":\"Cơm tấm\",\"category\":\"Cơm\"}],"
                + "\"restaurants\":[{"
                + "\"id\":1,\"name\":\"Quán A\",\"address\":\"Thủ Đức\","
                + "\"latitude\":10.87,\"longitude\":106.80,"
                + "\"priceMin\":30000,\"priceMax\":35000,\"rating\":4.0,"
                + "\"open\":\"06:30\",\"close\":\"21:00\",\"image\":null,"
                + "\"menu\":[{\"foodId\":999,\"price\":30000}]"
                + "}]}";

        List<String> warnings = new ArrayList<>();
        SeedLoader.ParsedSeed result = SeedLoader.parseAndValidate(new StringReader(json), warnings::add);

        assertEquals(1, result.foods.size());
        assertEquals(0, result.restaurants.size());
        assertEquals(0, result.restaurantFoods.size());
        assertEquals(2, warnings.size());
    }

    @Test(expected = JsonParseException.class)
    public void parseAndValidate_malformedJson_throws() {
        SeedLoader.parseAndValidate(new StringReader("{bad json"), msg -> { });
    }

    @Test
    public void parseMinutes_validTimes_returnsMinutesFromMidnight() {
        assertEquals(390, SeedLoader.parseMinutes("06:30"));
        assertEquals(1260, SeedLoader.parseMinutes("21:00"));
        assertEquals(1439, SeedLoader.parseMinutes("23:59"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void parseMinutes_invalidFormat_throws() {
        SeedLoader.parseMinutes("25:00");
    }
}
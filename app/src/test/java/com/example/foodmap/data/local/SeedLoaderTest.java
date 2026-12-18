package com.example.foodmap.data.local;

import org.junit.Test;

import java.io.StringReader;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class SeedLoaderTest {

    @Test
    public void parseAndValidate_validOvernightAndVietnameseName_succeeds() {
        String json = "{"
                + "\"seedVersion\":1,"
                + "\"foods\":[{\"id\":1,\"name\":\"Bún bò đặc biệt\",\"category\":\"Bún/Phở\"}],"
                + "\"restaurants\":[{"
                + "\"id\":1,\"name\":\"Quán Đêm 178\",\"address\":\"178 Hoàng Diệu 2\","
                + "\"latitude\":10.8541,\"longitude\":106.7702,"
                + "\"priceMin\":35000,\"priceMax\":45000,\"rating\":4.5,"
                + "\"open\":\"16:00\",\"close\":\"01:00\",\"image\":null,"
                + "\"menu\":[{\"foodId\":1,\"price\":40000}]"
                + "}]}";

        SeedLoader.ParsedSeed result = SeedLoader.parseAndValidate(new StringReader(json));

        assertEquals(1, result.foods.size());
        assertEquals("bun bo dac biet", result.foods.get(0).getNameNormalized());
        assertEquals(1, result.restaurants.size());
        assertEquals("quan dem 178", result.restaurants.get(0).getNameNormalized());
        assertEquals(960, result.restaurants.get(0).getOpenMinutes());
        assertEquals(60, result.restaurants.get(0).getCloseMinutes());
        assertNull(result.restaurants.get(0).getImageName());
        assertEquals(1, result.restaurantFoods.size());
    }

    @Test(expected = IllegalArgumentException.class)
    public void parseAndValidate_missingFoodReference_throws() {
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

        SeedLoader.parseAndValidate(new StringReader(json));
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
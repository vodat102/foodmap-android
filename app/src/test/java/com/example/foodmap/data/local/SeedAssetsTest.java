package com.example.foodmap.data.local;

import com.example.foodmap.data.local.entity.Restaurant;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** Kiểm tra file seed thật đi kèm app. Gradle chạy unit test với thư mục hiện tại là module app. */
public class SeedAssetsTest {
    private static final File ASSETS = new File("src/main/assets");

    @Test
    public void realSeed_hasNoInvalidRecord() throws IOException {
        List<String> warnings = new ArrayList<>();

        SeedLoader.ParsedSeed seed = parseRealSeed(warnings);

        assertTrue(warnings.toString(), warnings.isEmpty());
        assertEquals(35, seed.restaurants.size());
        assertEquals(50, seed.foods.size());
    }

    @Test
    public void everyRestaurant_hasExistingImage() throws IOException {
        for (Restaurant restaurant : parseRealSeed(new ArrayList<>()).restaurants) {
            String imageName = restaurant.getImageName();
            assertNotNull(restaurant.getName(), imageName);
            assertTrue(restaurant.getName() + ": " + imageName,
                    new File(ASSETS, "images/" + imageName).isFile());
        }
    }

    private static SeedLoader.ParsedSeed parseRealSeed(List<String> warnings) throws IOException {
        File seed = new File(ASSETS, "foodmap_seed.json");
        try (Reader reader = Files.newBufferedReader(seed.toPath(), StandardCharsets.UTF_8)) {
            return SeedLoader.parseAndValidate(reader, warnings::add);
        }
    }
}

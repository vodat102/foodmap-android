package com.example.foodmap.ui.restaurant;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class RestaurantFormattersTest {

    @Test
    public void formatVnd_usesDotThousandsSeparator() {
        assertEquals("0đ", RestaurantFormatters.formatVnd(0));
        assertEquals("40.000đ", RestaurantFormatters.formatVnd(40_000));
        assertEquals("1.250.000đ", RestaurantFormatters.formatVnd(1_250_000));
    }

    @Test
    public void formatPriceRange_differentAndEqualPrices() {
        assertEquals("25.000 – 45.000đ", RestaurantFormatters.formatPriceRange(25_000, 45_000));
        assertEquals("30.000đ", RestaurantFormatters.formatPriceRange(30_000, 30_000));
    }

    @Test
    public void formatMinutesOfDay_validAndOutOfRange() {
        assertEquals("00:00", RestaurantFormatters.formatMinutesOfDay(0));
        assertEquals("06:00", RestaurantFormatters.formatMinutesOfDay(360));
        assertEquals("23:59", RestaurantFormatters.formatMinutesOfDay(1439));
        assertEquals("24:00", RestaurantFormatters.formatMinutesOfDay(1440));
        assertNull(RestaurantFormatters.formatMinutesOfDay(-1));
        assertNull(RestaurantFormatters.formatMinutesOfDay(1441));
    }

    @Test
    public void isOvernight_checksCloseBeforeOpen() {
        assertTrue(RestaurantFormatters.isOvernight(960, 60));
        assertFalse(RestaurantFormatters.isOvernight(360, 1290));
        assertFalse(RestaurantFormatters.isOvernight(360, 360));
    }

    @Test
    public void formatRating_oneDecimalPlace() {
        assertEquals("4,5", RestaurantFormatters.formatRating(4.5));
        assertEquals("4,0", RestaurantFormatters.formatRating(4));
    }

    @Test
    public void formatDistance_metersBelowOneKm() {
        assertEquals("47 m", RestaurantFormatters.formatDistance(0.047));
        assertEquals("999 m", RestaurantFormatters.formatDistance(0.9994));
        // Làm tròn lên đủ 1000 m thì chuyển sang km, không hiện "1000 m".
        assertEquals("1,0 km", RestaurantFormatters.formatDistance(0.9996));
        assertEquals("2,5 km", RestaurantFormatters.formatDistance(2.46));
    }
}

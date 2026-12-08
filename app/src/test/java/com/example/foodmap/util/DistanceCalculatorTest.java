package com.example.foodmap.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/**
 * Giá trị mong đợi tính theo Haversine với bán kính 6371 km.
 * 1 độ trên kinh tuyến / xích đạo = 2π · 6371 / 360 ≈ 111.195 km.
 */
public class DistanceCalculatorTest {

    /** Sai số cho phép (km). */
    private static final double DELTA = 0.01;

    @Test
    public void samePoint_isZero() {
        assertEquals(0.0, DistanceCalculator.distanceKm(10.87, 106.803, 10.87, 106.803), 1e-9);
    }

    @Test
    public void oneDegreeLongitudeOnEquator() {
        assertEquals(111.195, DistanceCalculator.distanceKm(0, 0, 0, 1), DELTA);
    }

    @Test
    public void oneDegreeLatitude() {
        assertEquals(111.195, DistanceCalculator.distanceKm(0, 0, 1, 0), DELTA);
    }

    @Test
    public void antipodalPoints_isHalfCircumference() {
        // π · 6371 ≈ 20015.087 km
        assertEquals(20015.087, DistanceCalculator.distanceKm(0, 0, 0, 180), DELTA);
        assertEquals(20015.087, DistanceCalculator.distanceKm(90, 0, -90, 0), DELTA);
    }

    @Test
    public void londonToParis() {
        // Khoảng cách đường chim bay London – Paris thường được nêu là khoảng 344 km.
        assertEquals(343.556, DistanceCalculator.distanceKm(51.5074, -0.1278, 48.8566, 2.3522), DELTA);
    }

    @Test
    public void hanoiToHoChiMinhCity() {
        assertEquals(1143.504, DistanceCalculator.distanceKm(21.0285, 105.8542, 10.7769, 106.7009), DELTA);
    }

    @Test
    public void shortDistanceNearCampus_about1Km() {
        // Lệch 0.009 độ vĩ ≈ 1 km: đúng cỡ bán kính lọc nhỏ nhất (1 km).
        assertEquals(1.001, DistanceCalculator.distanceKm(10.8700, 106.8030, 10.8790, 106.8030), DELTA);
    }

    @Test
    public void crossingDateLine_takesShortWay() {
        // 179.5° và -179.5° chỉ cách nhau 1 độ kinh, không phải 359 độ.
        assertEquals(111.195, DistanceCalculator.distanceKm(0, 179.5, 0, -179.5), DELTA);
    }

    @Test
    public void isSymmetric() {
        double ab = DistanceCalculator.distanceKm(21.0285, 105.8542, 10.7769, 106.7009);
        double ba = DistanceCalculator.distanceKm(10.7769, 106.7009, 21.0285, 105.8542);
        assertEquals(ab, ba, 1e-9);
    }

    @Test(expected = IllegalArgumentException.class)
    public void latitudeOutOfRange_throws() {
        DistanceCalculator.distanceKm(91, 0, 0, 0);
    }

    @Test(expected = IllegalArgumentException.class)
    public void longitudeOutOfRange_throws() {
        DistanceCalculator.distanceKm(0, 0, 0, -181);
    }

    @Test(expected = IllegalArgumentException.class)
    public void nanCoordinate_throws() {
        DistanceCalculator.distanceKm(Double.NaN, 0, 0, 0);
    }
}

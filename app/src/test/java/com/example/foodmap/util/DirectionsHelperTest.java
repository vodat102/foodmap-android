package com.example.foodmap.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Locale;

public class DirectionsHelperTest {

    @Test
    public void campusCoordinates_validAndFormattedWithDotUnderViLocale() {
        Locale previous = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("vi-VN"));
            assertTrue(DirectionsHelper.isValidCoordinates(10.8700, 106.8030));
            assertEquals(
                    "google.navigation:q=10.870000,106.803000",
                    DirectionsHelper.buildNavigationUriString(10.8700, 106.8030));
            assertEquals(
                    "https://www.google.com/maps/dir/?api=1&destination=10.870000,106.803000",
                    DirectionsHelper.buildBrowserDirectionsUrl(10.8700, 106.8030));
        } finally {
            Locale.setDefault(previous);
        }
    }

    @Test
    public void boundaryCoordinates_areValid() {
        assertTrue(DirectionsHelper.isValidCoordinates(90.0, 180.0));
        assertEquals(
                "google.navigation:q=90.000000,180.000000",
                DirectionsHelper.buildNavigationUriString(90.0, 180.0));
        assertEquals(
                "https://www.google.com/maps/dir/?api=1&destination=90.000000,180.000000",
                DirectionsHelper.buildBrowserDirectionsUrl(90.0, 180.0));

        assertTrue(DirectionsHelper.isValidCoordinates(-90.0, -180.0));
        assertEquals(
                "google.navigation:q=-90.000000,-180.000000",
                DirectionsHelper.buildNavigationUriString(-90.0, -180.0));
        assertEquals(
                "https://www.google.com/maps/dir/?api=1&destination=-90.000000,-180.000000",
                DirectionsHelper.buildBrowserDirectionsUrl(-90.0, -180.0));

        assertTrue(DirectionsHelper.isValidCoordinates(0.0, 0.0));
        assertEquals(
                "google.navigation:q=0.000000,0.000000",
                DirectionsHelper.buildNavigationUriString(0.0, 0.0));
        assertEquals(
                "https://www.google.com/maps/dir/?api=1&destination=0.000000,0.000000",
                DirectionsHelper.buildBrowserDirectionsUrl(0.0, 0.0));
    }

    @Test
    public void nullCoordinates_areInvalidAndReturnNull() {
        assertInvalid(null, 106.8030);
        assertInvalid(10.8700, null);
        assertInvalid(null, null);
    }

    @Test
    public void nonFiniteCoordinates_areInvalidAndReturnNull() {
        assertInvalid(Double.NaN, 106.8030);
        assertInvalid(10.8700, Double.NaN);
        assertInvalid(Double.POSITIVE_INFINITY, 106.8030);
        assertInvalid(10.8700, Double.POSITIVE_INFINITY);
        assertInvalid(Double.NEGATIVE_INFINITY, 106.8030);
        assertInvalid(10.8700, Double.NEGATIVE_INFINITY);
    }

    @Test
    public void outOfRangeCoordinates_areInvalidAndReturnNull() {
        assertInvalid(90.1, 0.0);
        assertInvalid(-91.0, 0.0);
        assertInvalid(0.0, 180.1);
        assertInvalid(0.0, -181.0);
    }

    private void assertInvalid(Double lat, Double lng) {
        assertFalse(DirectionsHelper.isValidCoordinates(lat, lng));
        assertNull(DirectionsHelper.buildNavigationUriString(lat, lng));
        assertNull(DirectionsHelper.buildBrowserDirectionsUrl(lat, lng));
    }
}

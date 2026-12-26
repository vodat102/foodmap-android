package com.example.foodmap.ui.checkin;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.example.foodmap.util.LocationHelper;

import org.junit.Test;

public class CaptureInfoTest {
    private static final long CAPTURED_AT = 1_766_700_000_000L;

    @Test
    public void locating_hasTimeButNoLocationYet() {
        CaptureInfo info = CaptureInfo.locating(CAPTURED_AT);
        assertEquals(CAPTURED_AT, info.getCapturedAt());
        assertTrue(info.isLocating());
        assertFalse(info.hasLocation());
        assertNull(info.getLocationError());
    }

    @Test
    public void withLocation_keepsCaptureTime() {
        CaptureInfo info = CaptureInfo.locating(CAPTURED_AT).withLocation(10.8700, 106.8030, 20f);
        assertEquals(CAPTURED_AT, info.getCapturedAt());
        assertFalse(info.isLocating());
        assertTrue(info.hasLocation());
        assertEquals(Double.valueOf(10.8700), info.getLatitude());
        assertEquals(Double.valueOf(106.8030), info.getLongitude());
        assertEquals(Float.valueOf(20f), info.getAccuracyMeters());
        assertNull(info.getLocationError());
    }

    @Test
    public void withLocation_accuracyCanBeUnknown() {
        CaptureInfo info = CaptureInfo.locating(CAPTURED_AT).withLocation(10.8700, 106.8030, null);
        assertTrue(info.hasLocation());
        assertNull(info.getAccuracyMeters());
    }

    @Test
    public void withoutLocation_hasNullCoordinatesNotZero() {
        CaptureInfo info = CaptureInfo.locating(CAPTURED_AT)
                .withoutLocation(LocationHelper.Error.PERMISSION_DENIED);
        assertEquals(CAPTURED_AT, info.getCapturedAt());
        assertFalse(info.isLocating());
        assertFalse(info.hasLocation());
        assertNull(info.getLatitude());
        assertNull(info.getLongitude());
        assertEquals(LocationHelper.Error.PERMISSION_DENIED, info.getLocationError());
    }
}

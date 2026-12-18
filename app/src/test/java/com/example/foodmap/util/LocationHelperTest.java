package com.example.foodmap.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

/**
 * Kiểm tra phần quyết định của {@link LocationHelper}. Phần gọi Fused Location cần Google Play
 * services nên được thử trên emulator (xem mô tả PR S1-12).
 */
public class LocationHelperTest {

    @Test
    public void noPermission_isPermissionDenied() {
        assertEquals(LocationHelper.Error.PERMISSION_DENIED,
                LocationHelper.checkPreconditions(false, true));
    }

    @Test
    public void noPermissionAndLocationOff_reportsPermissionFirst() {
        // Chưa có quyền thì bật vị trí cũng vô ích, nên báo thiếu quyền trước.
        assertEquals(LocationHelper.Error.PERMISSION_DENIED,
                LocationHelper.checkPreconditions(false, false));
    }

    @Test
    public void permissionButLocationOff_isLocationDisabled() {
        assertEquals(LocationHelper.Error.LOCATION_DISABLED,
                LocationHelper.checkPreconditions(true, false));
    }

    @Test
    public void permissionAndLocationOn_isReady() {
        assertNull(LocationHelper.checkPreconditions(true, true));
    }

    @Test
    public void limits_matchCheckInRules() {
        assertEquals(30_000, LocationHelper.MAX_LOCATION_AGE_MILLIS);
        assertEquals(10_000, LocationHelper.TIMEOUT_MILLIS);
    }
}

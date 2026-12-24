package com.example.foodmap.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class PermissionStatusTest {

    @Test
    public void granted_isGrantedWhateverTheHistory() {
        assertEquals(PermissionStatus.GRANTED, PermissionStatus.resolve(true, false, false));
        assertEquals(PermissionStatus.GRANTED, PermissionStatus.resolve(true, false, true));
        assertEquals(PermissionStatus.GRANTED, PermissionStatus.resolve(true, true, true));
    }

    @Test
    public void neverAsked_isNotRequested() {
        assertEquals(PermissionStatus.NOT_REQUESTED, PermissionStatus.resolve(false, false, false));
    }

    @Test
    public void deniedOnce_isDenied() {
        assertEquals(PermissionStatus.DENIED, PermissionStatus.resolve(false, true, true));
    }

    @Test
    public void deniedInEarlierVisit_isDeniedWithoutAskingAgain() {
        assertEquals(PermissionStatus.DENIED, PermissionStatus.resolve(false, true, false));
    }

    @Test
    public void askedAndNoRationale_isPermanentlyDenied() {
        assertEquals(PermissionStatus.PERMANENTLY_DENIED,
                PermissionStatus.resolve(false, false, true));
    }
}

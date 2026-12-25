package com.example.foodmap.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PermissionStatusTest {

    @Test
    public void granted_isGrantedWhateverTheHistory() {
        assertEquals(PermissionStatus.GRANTED, PermissionStatus.resolve(true, false, false, false));
        assertEquals(PermissionStatus.GRANTED, PermissionStatus.resolve(true, false, true, false));
        assertEquals(PermissionStatus.GRANTED, PermissionStatus.resolve(true, true, false, false));
        assertEquals(PermissionStatus.GRANTED, PermissionStatus.resolve(true, true, true, true));
    }

    @Test
    public void notAskedInThisVisit_isNotRequested() {
        assertEquals(PermissionStatus.NOT_REQUESTED,
                PermissionStatus.resolve(false, false, false, false));
        assertEquals(PermissionStatus.NOT_REQUESTED,
                PermissionStatus.resolve(false, false, false, true));
    }

    @Test
    public void deniedOnce_isDenied() {
        assertEquals(PermissionStatus.DENIED, PermissionStatus.resolve(false, true, true, false));
    }

    @Test
    public void deniedInEarlierVisit_isDeniedWithoutAskingAgain() {
        assertEquals(PermissionStatus.DENIED, PermissionStatus.resolve(false, true, false, false));
    }

    @Test
    public void dialogDismissed_isDeniedNotPermanentlyDenied() {
        assertEquals(PermissionStatus.DENIED, PermissionStatus.resolve(false, false, true, false));
    }

    @Test
    public void askedWhileBlocked_isPermanentlyDenied() {
        assertEquals(PermissionStatus.PERMANENTLY_DENIED,
                PermissionStatus.resolve(false, false, true, true));
    }

    @Test
    public void result_secondDenial_isBlocked() {
        assertTrue(PermissionStatus.isBlockedByResult(false, true, false));
    }

    @Test
    public void result_firstDenial_isNotBlocked() {
        assertFalse(PermissionStatus.isBlockedByResult(false, false, true));
    }

    @Test
    public void result_dialogDismissed_isNotBlocked() {
        // Bấm Back ở lần hỏi đầu, rồi ở lần hỏi sau khi đã từ chối một lần.
        assertFalse(PermissionStatus.isBlockedByResult(false, false, false));
        assertFalse(PermissionStatus.isBlockedByResult(false, true, true));
    }

    @Test
    public void result_granted_isNotBlocked() {
        assertFalse(PermissionStatus.isBlockedByResult(true, true, false));
    }
}

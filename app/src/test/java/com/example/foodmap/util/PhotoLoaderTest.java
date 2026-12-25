package com.example.foodmap.util;

import static org.junit.Assert.assertEquals;

import android.media.ExifInterface;

import org.junit.Test;

public class PhotoLoaderTest {

    @Test
    public void sampleSize_photoSmallerThanTarget_isNotReduced() {
        assertEquals(1, PhotoLoader.calculateInSampleSize(800, 600, 1280));
    }

    @Test
    public void sampleSize_lessThanTwiceTarget_isNotReduced() {
        assertEquals(1, PhotoLoader.calculateInSampleSize(1920, 1440, 1280));
    }

    @Test
    public void sampleSize_isPowerOfTwoAndKeepsLongSideAtLeastTarget() {
        assertEquals(2, PhotoLoader.calculateInSampleSize(2560, 1920, 1280));
        assertEquals(4, PhotoLoader.calculateInSampleSize(1920, 1440, 300));
    }

    @Test
    public void sampleSize_portraitUsesLongSide() {
        assertEquals(4, PhotoLoader.calculateInSampleSize(1440, 1920, 300));
    }

    @Test
    public void sampleSize_invalidTarget_isNotReduced() {
        assertEquals(1, PhotoLoader.calculateInSampleSize(1920, 1440, 0));
    }

    @Test
    public void toDegrees_mapsExifOrientation() {
        assertEquals(0, PhotoLoader.toDegrees(ExifInterface.ORIENTATION_NORMAL));
        assertEquals(90, PhotoLoader.toDegrees(ExifInterface.ORIENTATION_ROTATE_90));
        assertEquals(180, PhotoLoader.toDegrees(ExifInterface.ORIENTATION_ROTATE_180));
        assertEquals(270, PhotoLoader.toDegrees(ExifInterface.ORIENTATION_ROTATE_270));
        assertEquals(0, PhotoLoader.toDegrees(ExifInterface.ORIENTATION_UNDEFINED));
    }
}

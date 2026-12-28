package com.example.foodmap.util;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Locale;

/**
 * Tiện ích mở chỉ đường tới quán ăn qua Google Maps (Intent) với fallback trình duyệt web.
 *
 * <p>Tuân thủ ADR-002: không dùng Google Maps SDK và không cần API key.
 */
public final class DirectionsHelper {

    private static final String TAG = "DirectionsHelper";

    public static final String GOOGLE_MAPS_PACKAGE = "com.google.android.apps.maps";

    public enum DirectionsResult {
        OPENED_MAPS,
        OPENED_BROWSER,
        INVALID_COORDINATES,
        NO_APP_AVAILABLE
    }

    private DirectionsHelper() {
        // Lớp tiện ích: chỉ có hàm static, không tạo đối tượng.
    }

    public static boolean isValidCoordinates(@Nullable Double lat, @Nullable Double lng) {
        return lat != null
                && lng != null
                && Double.isFinite(lat)
                && Double.isFinite(lng)
                && lat >= -90.0
                && lat <= 90.0
                && lng >= -180.0
                && lng <= 180.0;
    }

    @Nullable
    public static String buildNavigationUriString(@Nullable Double lat, @Nullable Double lng) {
        if (!isValidCoordinates(lat, lng)) {
            return null;
        }
        return String.format(Locale.US, "google.navigation:q=%.6f,%.6f", lat, lng);
    }

    @Nullable
    public static String buildBrowserDirectionsUrl(@Nullable Double lat, @Nullable Double lng) {
        if (!isValidCoordinates(lat, lng)) {
            return null;
        }
        return String.format(
                Locale.US,
                "https://www.google.com/maps/dir/?api=1&destination=%.6f,%.6f",
                lat,
                lng);
    }

    @NonNull
    public static DirectionsResult openDirections(
            @NonNull Context context,
            @Nullable Double lat,
            @Nullable Double lng) {
        String navUri = buildNavigationUriString(lat, lng);
        String browserUrl = buildBrowserDirectionsUrl(lat, lng);
        if (navUri == null || browserUrl == null) {
            return DirectionsResult.INVALID_COORDINATES;
        }

        Intent mapsIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(navUri))
                .setPackage(GOOGLE_MAPS_PACKAGE);
        if (!(context instanceof Activity)) {
            mapsIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        }
        try {
            context.startActivity(mapsIntent);
            return DirectionsResult.OPENED_MAPS;
        } catch (ActivityNotFoundException | SecurityException e) {
            Log.d(TAG, "Cannot open Google Maps app, falling back to browser", e);
        }

        Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(browserUrl));
        if (!(context instanceof Activity)) {
            browserIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        }
        try {
            context.startActivity(browserIntent);
            return DirectionsResult.OPENED_BROWSER;
        } catch (ActivityNotFoundException | SecurityException e) {
            Log.w(TAG, "No app available to open directions", e);
            return DirectionsResult.NO_APP_AVAILABLE;
        }
    }
}

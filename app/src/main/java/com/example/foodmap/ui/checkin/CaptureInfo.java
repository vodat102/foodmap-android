package com.example.foodmap.ui.checkin;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.foodmap.util.LocationHelper;

/**
 * Thời gian và vị trí của một lần chụp, app tự ghi lúc bấm nút chụp.
 *
 * <p>Cố ý không có setter: người dùng không sửa được hai thông tin này (spec 6.1). Khi có kết quả
 * vị trí thì tạo đối tượng mới, giờ chụp giữ nguyên.
 */
public final class CaptureInfo {
    private final long capturedAt;
    private final boolean locating;
    @Nullable
    private final Double latitude;
    @Nullable
    private final Double longitude;
    @Nullable
    private final Float accuracyMeters;
    @Nullable
    private final LocationHelper.Error locationError;

    private CaptureInfo(long capturedAt, boolean locating, @Nullable Double latitude,
                        @Nullable Double longitude, @Nullable Float accuracyMeters,
                        @Nullable LocationHelper.Error locationError) {
        this.capturedAt = capturedAt;
        this.locating = locating;
        this.latitude = latitude;
        this.longitude = longitude;
        this.accuracyMeters = accuracyMeters;
        this.locationError = locationError;
    }

    /** Vừa bấm chụp: đã có giờ, đang chờ vị trí. */
    @NonNull
    public static CaptureInfo locating(long capturedAt) {
        return new CaptureInfo(capturedAt, true, null, null, null, null);
    }

    @NonNull
    public CaptureInfo withLocation(double latitude, double longitude, @Nullable Float accuracyMeters) {
        return new CaptureInfo(capturedAt, false, latitude, longitude, accuracyMeters, null);
    }

    /** Không lấy được vị trí: tọa độ là null, không dùng 0,0 vì đó là một nơi có thật. */
    @NonNull
    public CaptureInfo withoutLocation(@NonNull LocationHelper.Error error) {
        return new CaptureInfo(capturedAt, false, null, null, null, error);
    }

    /** Epoch millis, lúc bấm nút chụp. */
    public long getCapturedAt() {
        return capturedAt;
    }

    /** Đang chờ kết quả vị trí. */
    public boolean isLocating() {
        return locating;
    }

    public boolean hasLocation() {
        return latitude != null && longitude != null;
    }

    @Nullable
    public Double getLatitude() {
        return latitude;
    }

    @Nullable
    public Double getLongitude() {
        return longitude;
    }

    /** Sai số (mét); null nếu không có vị trí hoặc máy không báo sai số. Không lưu vào Room. */
    @Nullable
    public Float getAccuracyMeters() {
        return accuracyMeters;
    }

    /** Lý do không có vị trí; null khi đang chờ hoặc đã có vị trí. */
    @Nullable
    public LocationHelper.Error getLocationError() {
        return locationError;
    }
}

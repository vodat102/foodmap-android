package com.example.foodmap.ui.checkin;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.foodmap.data.repository.RestaurantWithDistance;

import java.util.List;

/** Luật gợi ý quán cho check-in (S3-02): quán gần nhất, nếu đủ gần và vị trí đủ chính xác. */
public final class RestaurantSuggester {
    static final double MAX_DISTANCE_KM = 0.2;
    static final float MAX_ACCURACY_METERS = 100f;

    private RestaurantSuggester() {
        // Lớp tiện ích: chỉ có hàm static, không tạo đối tượng.
    }

    /**
     * @param restaurants    quán kèm khoảng cách tới vị trí chụp, thứ tự bất kỳ
     * @param accuracyMeters sai số của vị trí chụp; null nếu không có vị trí hoặc máy không báo
     * @return null khi không nên gợi ý
     */
    @Nullable
    public static RestaurantWithDistance suggest(@NonNull List<RestaurantWithDistance> restaurants,
                                                 @Nullable Float accuracyMeters) {
        if (accuracyMeters == null || !isInRange(accuracyMeters, MAX_ACCURACY_METERS)) {
            // Sai số lớn thì "gần nhất" chỉ là ngẫu nhiên, gợi ý sẽ sai quán.
            return null;
        }
        RestaurantWithDistance nearest = null;
        for (RestaurantWithDistance candidate : restaurants) {
            Double distanceKm = candidate.getDistanceKm();
            if (distanceKm != null && isInRange(distanceKm, MAX_DISTANCE_KM)
                    && (nearest == null || distanceKm < nearest.getDistanceKm())) {
                nearest = candidate;
            }
        }
        return nearest;
    }

    /** NaN cũng bị loại, vì mọi phép so sánh với NaN đều ra false. */
    private static boolean isInRange(double value, double max) {
        return value >= 0 && value <= max;
    }
}

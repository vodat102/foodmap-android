package com.example.foodmap.util;

/**
 * Tính khoảng cách đường chim bay giữa hai tọa độ GPS bằng công thức Haversine.
 *
 * <p>Dùng ở Repository (không dùng trong câu SQL, vì SQLite trên Android không đảm bảo có
 * hàm lượng giác): lọc / sắp xếp quán theo khoảng cách (S2-02, S2-04) và gợi ý quán gần nhất
 * khi check-in (S3-02). Xem quyết định #11 trong {@code docs/database-design.md}.
 *
 * <p>Kết quả là khoảng cách trên mặt cầu, không phải quãng đường đi thực tế theo đường phố.
 */
public final class DistanceCalculator {

    /** Bán kính trung bình của Trái Đất (km). */
    static final double EARTH_RADIUS_KM = 6371.0;

    private DistanceCalculator() {
        // Lớp tiện ích: chỉ có hàm static, không tạo đối tượng.
    }

    /**
     * Khoảng cách giữa hai điểm, đơn vị km.
     *
     * @param lat1 vĩ độ điểm 1, từ -90 đến 90
     * @param lng1 kinh độ điểm 1, từ -180 đến 180
     * @param lat2 vĩ độ điểm 2, từ -90 đến 90
     * @param lng2 kinh độ điểm 2, từ -180 đến 180
     * @return khoảng cách (km), luôn ≥ 0
     * @throws IllegalArgumentException nếu tọa độ là NaN, vô cực hoặc nằm ngoài phạm vi
     */
    public static double distanceKm(double lat1, double lng1, double lat2, double lng2) {
        requireValid(lat1, lng1);
        requireValid(lat2, lng2);

        double phi1 = Math.toRadians(lat1);
        double phi2 = Math.toRadians(lat2);
        double deltaPhi = Math.toRadians(lat2 - lat1);
        double deltaLambda = Math.toRadians(lng2 - lng1);

        // a = sin²(Δφ/2) + cos φ1 · cos φ2 · sin²(Δλ/2)
        double sinHalfDeltaPhi = Math.sin(deltaPhi / 2);
        double sinHalfDeltaLambda = Math.sin(deltaLambda / 2);
        double a = sinHalfDeltaPhi * sinHalfDeltaPhi
                + Math.cos(phi1) * Math.cos(phi2) * sinHalfDeltaLambda * sinHalfDeltaLambda;

        // c = 2 · asin(√a) là góc ở tâm Trái Đất (radian). Giới hạn a ≤ 1 để tránh sai số
        // làm tròn với hai điểm đối xứng qua tâm.
        double c = 2 * Math.asin(Math.sqrt(Math.min(1.0, a)));
        return EARTH_RADIUS_KM * c;
    }

    private static void requireValid(double lat, double lng) {
        if (!Double.isFinite(lat) || lat < -90 || lat > 90) {
            throw new IllegalArgumentException("Vĩ độ không hợp lệ: " + lat);
        }
        if (!Double.isFinite(lng) || lng < -180 || lng > 180) {
            throw new IllegalArgumentException("Kinh độ không hợp lệ: " + lng);
        }
    }
}

package com.example.foodmap.ui.restaurant;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/**
 * Cách hiện giá, đánh giá, khoảng cách và giờ của quán, dùng chung cho mọi màn hình.
 * Thuần Java (không phụ thuộc Android SDK) nên kiểm tra được bằng unit test.
 */
public final class RestaurantFormatters {

    private static final Locale VI_LOCALE = Locale.forLanguageTag("vi-VN");
    private static final int MIN_MINUTES_OF_DAY = 0;
    private static final int MAX_MINUTES_OF_DAY = 1440;

    private RestaurantFormatters() {
    }

    /**
     * Định dạng số tiền VND với dấu '.' ngăn cách hàng nghìn cố định, ví dụ "40.000đ".
     */
    @NonNull
    public static String formatVnd(int amount) {
        return formatGroupedNumber(amount) + "đ";
    }

    /**
     * Định dạng khoảng giá. Khi min == max chỉ hiển thị một mức giá.
     */
    @NonNull
    public static String formatPriceRange(int minPrice, int maxPrice) {
        if (minPrice == maxPrice) {
            return formatVnd(minPrice);
        }
        return formatGroupedNumber(minPrice) + " – " + formatVnd(maxPrice);
    }

    /**
     * Đổi số phút tính từ 00:00 sang chuỗi "HH:mm". Trả null nếu nằm ngoài 0..1440.
     */
    @Nullable
    public static String formatMinutesOfDay(int minutes) {
        if (minutes < MIN_MINUTES_OF_DAY || minutes > MAX_MINUTES_OF_DAY) {
            return null;
        }
        int hours = minutes / 60;
        int mins = minutes % 60;
        return String.format(Locale.ROOT, "%02d:%02d", hours, mins);
    }

    /**
     * Trả true khi quán mở qua đêm (closeMinutes < openMinutes và cả hai trong 0..1440).
     */
    public static boolean isOvernight(int openMinutes, int closeMinutes) {
        return openMinutes >= MIN_MINUTES_OF_DAY
                && openMinutes <= MAX_MINUTES_OF_DAY
                && closeMinutes >= MIN_MINUTES_OF_DAY
                && closeMinutes <= MAX_MINUTES_OF_DAY
                && closeMinutes < openMinutes;
    }

    /**
     * Định dạng rating 1 chữ số thập phân, ví dụ "4.5".
     */
    @NonNull
    public static String formatRating(double rating) {
        return String.format(VI_LOCALE, "%.1f", rating);
    }

    /** Dưới 1 km hiện mét (ví dụ "47 m"), từ 1 km hiện km (ví dụ "1,2 km"). */
    @NonNull
    public static String formatDistance(double distanceKm) {
        long meters = Math.round(distanceKm * 1000);
        return meters < 1000
                ? meters + " m"
                : String.format(VI_LOCALE, "%.1f km", distanceKm);
    }

    @NonNull
    private static String formatGroupedNumber(int value) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.ROOT);
        symbols.setGroupingSeparator('.');
        DecimalFormat formatter = new DecimalFormat("#,###", symbols);
        formatter.setGroupingUsed(true);
        return formatter.format(value);
    }
}

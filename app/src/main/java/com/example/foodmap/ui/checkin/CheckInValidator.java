package com.example.foodmap.ui.checkin;

import androidx.annotation.Nullable;

/**
 * Luật nhập liệu của check-in, dùng chung cho màn tạo và màn sửa.
 *
 * <p>Room không có ràng buộc CHECK bằng annotation nên phải kiểm tra trước khi lưu
 * (docs/database-design.md).
 */
public final class CheckInValidator {
    public static final int MAX_CAPTION_LENGTH = 200;
    public static final int MIN_RATING = 1;
    public static final int MAX_RATING = 5;

    private CheckInValidator() {
        // Lớp tiện ích: chỉ có hàm static, không tạo đối tượng.
    }

    /** Caption không bắt buộc. Không tính khoảng trắng hai đầu vì khi lưu sẽ bị cắt. */
    public static boolean isCaptionValid(@Nullable String caption) {
        return caption == null || caption.trim().length() <= MAX_CAPTION_LENGTH;
    }

    /** Số sao bắt buộc; 0 nghĩa là chưa chọn. */
    public static boolean isRatingValid(int rating) {
        return rating >= MIN_RATING && rating <= MAX_RATING;
    }
}

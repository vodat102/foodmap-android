package com.example.foodmap.util;

import androidx.annotation.NonNull;

/** Trạng thái của một quyền, để màn hình chọn cách hiển thị. */
public enum PermissionStatus {
    /** Đã được cấp. */
    GRANTED,
    /** Chưa có quyền và lần mở màn hình này chưa hỏi. */
    NOT_REQUESTED,
    /** Đã từ chối nhưng Android còn cho hiện hộp thoại hỏi lại. */
    DENIED,
    /** Android không hiện hộp thoại nữa, chỉ bật lại được trong Cài đặt. */
    PERMANENTLY_DENIED;

    /**
     * {@code shouldShowRationale} là {@code false} trong nhiều trường hợp: chưa hỏi, bấm Back đóng
     * hộp thoại, hoặc bị chặn. Cần thêm {@code requested} và {@code blocked} để phân biệt.
     *
     * @param granted             quyền đã được cấp chưa
     * @param shouldShowRationale kết quả của {@code shouldShowRequestPermissionRationale()}
     * @param requested           lần mở màn hình này đã hỏi và đã có kết quả chưa
     * @param blocked             đã từng xác định bị từ chối vĩnh viễn, xem {@link #isBlockedByResult}
     */
    @NonNull
    public static PermissionStatus resolve(boolean granted, boolean shouldShowRationale,
                                           boolean requested, boolean blocked) {
        if (granted) {
            return GRANTED;
        }
        if (shouldShowRationale) {
            return DENIED;
        }
        if (!requested) {
            return NOT_REQUESTED;
        }
        return blocked ? PERMANENTLY_DENIED : DENIED;
    }

    /**
     * Lần hỏi vừa xong có làm quyền bị từ chối vĩnh viễn không. Dấu hiệu là rationale chuyển từ
     * {@code true} sang {@code false}: từ chối lần đầu thì rationale thành {@code true}, từ chối lần
     * nữa thì thành {@code false}. Bấm Back không làm rationale thay đổi.
     */
    public static boolean isBlockedByResult(boolean granted, boolean rationaleBefore,
                                            boolean rationaleAfter) {
        return !granted && rationaleBefore && !rationaleAfter;
    }
}

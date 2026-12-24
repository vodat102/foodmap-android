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
     * Android không có hàm báo "từ chối vĩnh viễn". {@code shouldShowRationale} là {@code false} cả
     * khi chưa hỏi lần nào lẫn khi bị từ chối vĩnh viễn, nên cần thêm {@code requested} để phân biệt.
     *
     * @param granted             quyền đã được cấp chưa
     * @param shouldShowRationale kết quả của {@code shouldShowRequestPermissionRationale()}
     * @param requested           lần mở màn hình này đã hỏi và đã có kết quả chưa
     */
    @NonNull
    public static PermissionStatus resolve(boolean granted, boolean shouldShowRationale,
                                           boolean requested) {
        if (granted) {
            return GRANTED;
        }
        if (shouldShowRationale) {
            return DENIED;
        }
        return requested ? PERMANENTLY_DENIED : NOT_REQUESTED;
    }
}

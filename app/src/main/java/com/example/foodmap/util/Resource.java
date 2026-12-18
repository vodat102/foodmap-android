package com.example.foodmap.util;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

/**
 * Kết quả của một thao tác, kèm trạng thái để màn hình biết phải hiện gì:
 * LOADING → vòng xoay, SUCCESS → dữ liệu (hoặc empty state), ERROR → thông báo lỗi.
 *
 * <p>Repository trả về {@code LiveData<Resource<T>>}. Đối tượng không đổi được sau khi tạo; muốn
 * chuyển trạng thái thì phát một {@code Resource} mới.
 *
 * @param <T> kiểu dữ liệu khi thành công, ví dụ {@code List<Restaurant>}
 */
public final class Resource<T> {

    public enum Status { LOADING, SUCCESS, ERROR }

    /** Giá trị của {@link #getMessageRes()} khi không có thông báo. */
    public static final int NO_MESSAGE = 0;

    @NonNull
    private final Status status;

    @Nullable
    private final T data;

    @StringRes
    private final int messageRes;

    private Resource(@NonNull Status status, @Nullable T data, @StringRes int messageRes) {
        this.status = status;
        this.data = data;
        this.messageRes = messageRes;
    }

    @NonNull
    public static <T> Resource<T> loading() {
        return new Resource<>(Status.LOADING, null, NO_MESSAGE);
    }

    @NonNull
    public static <T> Resource<T> success(@Nullable T data) {
        return new Resource<>(Status.SUCCESS, data, NO_MESSAGE);
    }

    /**
     * @param messageRes thông báo cho người dùng, ví dụ {@code R.string.xxx}. Dùng mã chuỗi thay
     *                   cho String để nội dung nằm trong strings.xml và Repository không cần Context
     */
    @NonNull
    public static <T> Resource<T> error(@StringRes int messageRes) {
        return new Resource<>(Status.ERROR, null, messageRes);
    }

    @NonNull
    public Status getStatus() {
        return status;
    }

    /** Dữ liệu khi SUCCESS; null khi LOADING hoặc ERROR. */
    @Nullable
    public T getData() {
        return data;
    }

    /** Mã chuỗi thông báo khi ERROR; {@link #NO_MESSAGE} ở các trạng thái khác. */
    @StringRes
    public int getMessageRes() {
        return messageRes;
    }
}

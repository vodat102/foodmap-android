package com.example.foodmap.data.local.entity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Một lần Food Check-in: ảnh chụp trong app + vị trí + thời gian chụp + đánh giá của người dùng.
 *
 * <p>Bảng {@code check_ins}, xem mục 3.4 trong {@code docs/database-design.md}.
 *
 * <p>Quy ước kiểu: kiểu nguyên thủy ({@code long}, {@code int}) là NOT NULL; kiểu đối tượng
 * ({@code Double}, {@code Long}, {@code String}) có thể null, trừ khi có {@code @NonNull}.
 *
 * <p>{@code photoPath}, {@code latitude}, {@code longitude}, {@code capturedAt} được gán một lần
 * lúc chụp và <b>không bao giờ được sửa</b> (spec 6.1). Vì vậy lớp này không có setter cho chúng,
 * và {@code CheckInDao} không có hàm cập nhật các cột đó.
 *
 * <p>Khóa ngoại {@code restaurantId → restaurants.id} dùng {@code SET_NULL}: nếu quán bị xóa,
 * check-in vẫn giữ lại (ảnh là kỷ niệm của người dùng), chỉ bỏ liên kết với quán.
 */
@Entity(
        tableName = "check_ins",
        foreignKeys = {
                @ForeignKey(
                        entity = Restaurant.class,
                        parentColumns = "id",
                        childColumns = "restaurantId",
                        onDelete = ForeignKey.SET_NULL
                )
        },
        indices = {@Index("restaurantId")}
)
public class CheckIn {

    @PrimaryKey(autoGenerate = true)
    private long id;

    /** Đường dẫn file ảnh trong getFilesDir(). Room chỉ lưu đường dẫn, không lưu ảnh. */
    @NonNull
    private final String photoPath;

    /** null khi không có quyền vị trí hoặc không lấy được GPS (không dùng 0,0). */
    @Nullable
    private final Double latitude;

    @Nullable
    private final Double longitude;

    /** Thời điểm chụp, epoch millis. */
    private final long capturedAt;

    /** Quán gắn với check-in; null = không gắn quán. */
    @Nullable
    private final Long restaurantId;

    /** Tối đa 200 ký tự, validate ở ViewModel/Repository (Room không có ràng buộc CHECK). */
    @Nullable
    private String caption;

    /** Bắt buộc 1–5, validate ở ViewModel/Repository. */
    private int rating;

    /** Lúc lưu lần đầu, epoch millis. */
    private final long createdAt;

    /** Lúc sửa gần nhất, epoch millis. */
    private long updatedAt;

    /**
     * Room dùng constructor này khi đọc dữ liệu (tên tham số trùng tên cột); {@code id} được gán
     * qua {@link #setId(long)}. Khi tạo check-in mới, truyền mọi giá trị trừ {@code id} (Room tự sinh).
     */
    public CheckIn(@NonNull String photoPath,
                   @Nullable Double latitude,
                   @Nullable Double longitude,
                   long capturedAt,
                   @Nullable Long restaurantId,
                   @Nullable String caption,
                   int rating,
                   long createdAt,
                   long updatedAt) {
        this.photoPath = photoPath;
        this.latitude = latitude;
        this.longitude = longitude;
        this.capturedAt = capturedAt;
        this.restaurantId = restaurantId;
        this.caption = caption;
        this.rating = rating;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    @NonNull
    public String getPhotoPath() {
        return photoPath;
    }

    @Nullable
    public Double getLatitude() {
        return latitude;
    }

    @Nullable
    public Double getLongitude() {
        return longitude;
    }

    public long getCapturedAt() {
        return capturedAt;
    }

    @Nullable
    public Long getRestaurantId() {
        return restaurantId;
    }

    @Nullable
    public String getCaption() {
        return caption;
    }

    public void setCaption(@Nullable String caption) {
        this.caption = caption;
    }

    public int getRating() {
        return rating;
    }

    public void setRating(int rating) {
        this.rating = rating;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public long getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(long updatedAt) {
        this.updatedAt = updatedAt;
    }
}

package com.example.foodmap.util;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.os.Build;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;

import com.google.android.gms.location.CurrentLocationRequest;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;

/**
 * Lấy vị trí hiện tại <b>một lần</b> bằng Fused Location Provider (Google Play services).
 *
 * <p>Lớp này không xin quyền và không hiện giao diện: xin quyền cần Activity (S2-08). Nó chỉ kiểm
 * tra điều kiện, lấy vị trí và báo lý do nếu không lấy được, để nơi gọi chọn cách xử lý:
 * <ul>
 *   <li>{@link Error#PERMISSION_DENIED}: chưa có quyền → thông báo + nút mở Cài đặt.</li>
 *   <li>{@link Error#LOCATION_DISABLED}: dịch vụ vị trí đang tắt → nhắc người dùng bật.</li>
 *   <li>{@link Error#UNAVAILABLE}: có quyền, đã bật nhưng không lấy được (trong nhà, hết giờ chờ)
 *       → check-in vẫn lưu với latitude/longitude = null.</li>
 * </ul>
 *
 * <p><b>Chỉ gọi khi app đang hiển thị (foreground).</b> App chạy nền không có quyền vị trí nền,
 * nên Android trả về null ngay lập tức → {@link Error#UNAVAILABLE}.
 *
 * <p>Dùng ở: ghi tọa độ lúc chụp (S2-10), gợi ý quán gần nhất (S3-02), Trang chủ (S3-09).
 * <pre>{@code
 * locationHelper = new LocationHelper(context);
 * locationHelper.getCurrentLocation(new LocationHelper.Callback() { ... });
 * // Màn hình đóng (onDestroy / ViewModel.onCleared):
 * locationHelper.cancel();
 * }</pre>
 */
public class LocationHelper {

    private static final String TAG = "LocationHelper";

    /** Lý do không lấy được vị trí. */
    public enum Error {
        PERMISSION_DENIED,
        LOCATION_DISABLED,
        UNAVAILABLE
    }

    /** Kết quả trả về trên main thread. Gọi đúng một trong hai hàm, trừ khi đã {@link #cancel()}. */
    public interface Callback {
        void onSuccess(@NonNull Location location);

        void onError(@NonNull Error error);
    }

    /** Chỉ nhận vị trí đã có sẵn nếu cũ không quá 30 giây: check-in cần vị trí lúc chụp. */
    static final long MAX_LOCATION_AGE_MILLIS = 30_000;

    /** Chờ tối đa 10 giây; quá thời gian thì báo {@link Error#UNAVAILABLE}. */
    static final long TIMEOUT_MILLIS = 10_000;

    private final Context appContext;
    private final FusedLocationProviderClient fusedClient;

    @Nullable
    private CancellationTokenSource cancellationSource;

    public LocationHelper(@NonNull Context context) {
        // Application context: helper có thể sống lâu hơn Activity mà không giữ Activity lại.
        this.appContext = context.getApplicationContext();
        this.fusedClient = LocationServices.getFusedLocationProviderClient(appContext);
    }

    /**
     * Xin một vị trí mới. Gọi lại khi yêu cầu trước chưa xong thì yêu cầu trước bị hủy.
     */
    @SuppressLint("MissingPermission") // Quyền đã được kiểm tra trong checkPreconditions.
    public void getCurrentLocation(@NonNull Callback callback) {
        cancel();

        Error preconditionError = checkPreconditions(hasLocationPermission(), isLocationEnabled());
        if (preconditionError != null) {
            callback.onError(preconditionError);
            return;
        }

        CurrentLocationRequest request = new CurrentLocationRequest.Builder()
                .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
                .setMaxUpdateAgeMillis(MAX_LOCATION_AGE_MILLIS)
                .setDurationMillis(TIMEOUT_MILLIS)
                .build();

        CancellationTokenSource source = new CancellationTokenSource();
        cancellationSource = source;

        // Task của Play services gọi listener trên main thread. Task bị hủy thì không listener
        // nào dưới đây chạy, nên màn hình đã đóng không nhận kết quả.
        fusedClient.getCurrentLocation(request, source.getToken())
                .addOnSuccessListener(location -> {
                    if (location != null) {
                        callback.onSuccess(location);
                    } else {
                        // null: hết thời gian chờ mà chưa xác định được vị trí.
                        Log.w(TAG, "Không xác định được vị trí trong thời gian chờ");
                        callback.onError(Error.UNAVAILABLE);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.w(TAG, "Lấy vị trí thất bại", e);
                    callback.onError(Error.UNAVAILABLE);
                });
    }

    /** Hủy yêu cầu đang chạy (nếu có). Gọi khi màn hình hoặc ViewModel bị hủy. */
    public void cancel() {
        if (cancellationSource != null) {
            cancellationSource.cancel();
            cancellationSource = null;
        }
    }

    /**
     * Thứ tự kiểm tra: quyền trước, rồi đến dịch vụ vị trí.
     *
     * @return lỗi đầu tiên gặp phải, hoặc {@code null} nếu đủ điều kiện xin vị trí
     */
    @VisibleForTesting
    @Nullable
    static Error checkPreconditions(boolean hasPermission, boolean locationEnabled) {
        if (!hasPermission) {
            return Error.PERMISSION_DENIED;
        }
        if (!locationEnabled) {
            return Error.LOCATION_DISABLED;
        }
        return null;
    }

    /**
     * Có quyền chính xác (FINE) hoặc gần đúng (COARSE) đều được. Với COARSE (Android 12+ cho người
     * dùng chọn "vị trí gần đúng"), sai số có thể tới vài km: nơi gọi xem {@link Location#getAccuracy()}.
     */
    private boolean hasLocationPermission() {
        return isGranted(Manifest.permission.ACCESS_FINE_LOCATION)
                || isGranted(Manifest.permission.ACCESS_COARSE_LOCATION);
    }

    private boolean isGranted(@NonNull String permission) {
        return appContext.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED;
    }

    /** Dịch vụ vị trí của máy có đang bật không (công tắc "Vị trí" trong Cài đặt nhanh). */
    private boolean isLocationEnabled() {
        LocationManager manager = (LocationManager) appContext.getSystemService(Context.LOCATION_SERVICE);
        if (manager == null) {
            return false;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            return manager.isLocationEnabled();
        }
        // Máy Android 7–8 (API 24–27) chưa có isLocationEnabled(): xem từng nguồn vị trí.
        return manager.isProviderEnabled(LocationManager.GPS_PROVIDER)
                || manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER);
    }
}

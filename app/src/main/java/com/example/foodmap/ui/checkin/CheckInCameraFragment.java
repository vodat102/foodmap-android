package com.example.foodmap.ui.checkin;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.foodmap.MainActivity;
import com.example.foodmap.R;
import com.example.foodmap.databinding.FragmentCheckInCameraBinding;
import com.example.foodmap.util.LocationHelper;
import com.example.foodmap.util.PermissionStatus;

/**
 * Màn hình Chụp Check-in. Xin quyền Camera trước, có Camera rồi mới xin Vị trí.
 *
 * <ul>
 *   <li>Thiếu Camera: không chụp được, hiện thông báo thay cho nội dung.</li>
 *   <li>Thiếu Vị trí: vẫn chụp được, chỉ hiện dải thông báo phía trên.</li>
 * </ul>
 */
public class CheckInCameraFragment extends Fragment {
    private static final String TAG = "CheckInCameraFragment";

    private static final String STATE_REQUEST_IN_FLIGHT = "request_in_flight";
    private static final String STATE_CAMERA_REQUESTED = "camera_requested";
    private static final String STATE_LOCATION_REQUESTED = "location_requested";

    private static final String[] LOCATION_PERMISSIONS = {
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
    };

    private FragmentCheckInCameraBinding binding;

    /**
     * Hộp thoại quyền đang mở. Phải giữ qua xoay màn hình: xin lần hai khi lần đầu chưa xong thì
     * Android trả kết quả rỗng, dễ bị hiểu nhầm là từ chối.
     */
    private boolean requestInFlight;
    private boolean cameraRequested;
    private boolean locationRequested;

    private final ActivityResultLauncher<String> cameraPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                requestInFlight = false;
                cameraRequested = true;
                refreshPermissionUi();
            });

    private final ActivityResultLauncher<String[]> locationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                requestInFlight = false;
                locationRequested = true;
                refreshPermissionUi();
            });

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            requestInFlight = savedInstanceState.getBoolean(STATE_REQUEST_IN_FLIGHT);
            cameraRequested = savedInstanceState.getBoolean(STATE_CAMERA_REQUESTED);
            locationRequested = savedInstanceState.getBoolean(STATE_LOCATION_REQUESTED);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentCheckInCameraBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding.toolbar.setNavigationOnClickListener(v ->
                requireActivity().getOnBackPressedDispatcher().onBackPressed());
        binding.btnFinishCheckin.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).navigateToRootTab(R.id.nav_diary);
            }
        });

        binding.cameraPermission.btnGrantCamera.setOnClickListener(v -> requestCameraPermission());
        binding.cameraPermission.btnCameraSettings.setOnClickListener(v -> openAppSettings());
        binding.locationNotice.btnGrantLocation.setOnClickListener(v -> requestLocationPermission());
        binding.locationNotice.btnLocationSettings.setOnClickListener(v -> openAppSettings());
    }

    @Override
    public void onResume() {
        super.onResume();
        // Người dùng có thể vừa đổi quyền trong Cài đặt rồi quay lại.
        refreshPermissionUi();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(STATE_REQUEST_IN_FLIGHT, requestInFlight);
        outState.putBoolean(STATE_CAMERA_REQUESTED, cameraRequested);
        outState.putBoolean(STATE_LOCATION_REQUESTED, locationRequested);
    }

    /** Hiện giao diện theo quyền hiện có; chỉ tự hỏi quyền nào chưa từng hỏi. */
    private void refreshPermissionUi() {
        if (binding == null) {
            return;
        }

        PermissionStatus camera = getCameraStatus();
        boolean cameraGranted = camera == PermissionStatus.GRANTED;
        boolean cameraDenied = camera == PermissionStatus.DENIED
                || camera == PermissionStatus.PERMANENTLY_DENIED;
        setVisible(binding.cameraContent, cameraGranted);
        setVisible(binding.cameraPermission.getRoot(), cameraDenied);
        setVisible(binding.cameraPermission.btnGrantCamera, camera == PermissionStatus.DENIED);
        binding.cameraPermission.tvCameraPermissionMessage.setText(
                camera == PermissionStatus.PERMANENTLY_DENIED
                        ? R.string.msg_camera_permission_blocked
                        : R.string.msg_camera_permission_denied);

        PermissionStatus location = getLocationStatus();
        boolean locationDenied = location == PermissionStatus.DENIED
                || location == PermissionStatus.PERMANENTLY_DENIED;
        setVisible(binding.locationNotice.getRoot(), cameraGranted && locationDenied);
        setVisible(binding.locationNotice.btnGrantLocation, location == PermissionStatus.DENIED);

        if (camera == PermissionStatus.NOT_REQUESTED) {
            requestCameraPermission();
        } else if (cameraGranted && location == PermissionStatus.NOT_REQUESTED) {
            requestLocationPermission();
        }
    }

    @NonNull
    private PermissionStatus getCameraStatus() {
        boolean granted = ContextCompat.checkSelfPermission(requireContext(),
                Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED;
        return PermissionStatus.resolve(granted,
                shouldShowRequestPermissionRationale(Manifest.permission.CAMERA), cameraRequested);
    }

    @NonNull
    private PermissionStatus getLocationStatus() {
        // Chỉ cho vị trí gần đúng (COARSE) cũng tính là đã cấp.
        boolean shouldShowRationale =
                shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION)
                        || shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_COARSE_LOCATION);
        return PermissionStatus.resolve(LocationHelper.hasLocationPermission(requireContext()),
                shouldShowRationale, locationRequested);
    }

    private void requestCameraPermission() {
        if (requestInFlight) {
            return;
        }
        requestInFlight = true;
        cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
    }

    private void requestLocationPermission() {
        if (requestInFlight) {
            return;
        }
        requestInFlight = true;
        locationPermissionLauncher.launch(LOCATION_PERMISSIONS);
    }

    /** Mở trang "Thông tin ứng dụng" của FoodMap; người dùng vào mục Quyền để bật lại. */
    private void openAppSettings() {
        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", requireContext().getPackageName(), null));
        try {
            startActivity(intent);
            // Trong Cài đặt có thể chọn "Luôn hỏi": cho phép hỏi lại khi quay về. Nếu vẫn bị chặn
            // thì Android trả lời từ chối ngay, không hiện hộp thoại.
            cameraRequested = false;
            locationRequested = false;
        } catch (ActivityNotFoundException e) {
            Log.w(TAG, "Không mở được trang Cài đặt của ứng dụng", e);
            Toast.makeText(requireContext(), R.string.msg_cannot_open_settings, Toast.LENGTH_LONG).show();
        }
    }

    private static void setVisible(@NonNull View view, boolean visible) {
        view.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}

package com.example.foodmap.ui.checkin;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.util.Size;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.core.resolutionselector.AspectRatioStrategy;
import androidx.camera.core.resolutionselector.ResolutionSelector;
import androidx.camera.core.resolutionselector.ResolutionStrategy;
import androidx.camera.view.CameraController;
import androidx.camera.view.LifecycleCameraController;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.foodmap.MainActivity;
import com.example.foodmap.R;
import com.example.foodmap.data.repository.RestaurantWithDistance;
import com.example.foodmap.databinding.FragmentCheckInCameraBinding;
import com.example.foodmap.ui.restaurant.RestaurantFormatters;
import com.example.foodmap.util.LocationHelper;
import com.example.foodmap.util.PermissionStatus;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutionException;

/**
 * Màn hình Chụp Check-in: xem trước, chụp, xem lại ảnh, nhập caption và số sao rồi lưu. Trạng thái
 * nằm trong {@link CheckInViewModel}; Fragment chỉ xin quyền, điều khiển CameraX và hiển thị.
 *
 * <p>Xin quyền Camera trước, có Camera rồi mới xin Vị trí.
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
    private static final String STATE_RATIONALE_BEFORE_REQUEST = "rationale_before_request";

    private static final String PREFS_PERMISSIONS = "permissions";
    private static final String KEY_CAMERA_BLOCKED = "camera_blocked";
    private static final String KEY_LOCATION_BLOCKED = "location_blocked";

    private static final String[] LOCATION_PERMISSIONS = {
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
    };

    /** Đủ nét trên điện thoại mà file vẫn nhẹ. */
    private static final Size PHOTO_SIZE = new Size(1920, 1440);
    private static final String CAPTURED_AT_PATTERN = "HH:mm dd/MM/yyyy";

    private FragmentCheckInCameraBinding binding;
    private CheckInViewModel viewModel;

    /** null khi camera chưa bật: chưa có quyền, đang xem lại ảnh hoặc giao diện đã hủy. */
    @Nullable
    private LifecycleCameraController cameraController;
    private boolean cameraReady;

    /**
     * Hộp thoại quyền đang mở. Phải giữ qua xoay màn hình: xin lần hai khi lần đầu chưa xong thì
     * Android trả kết quả rỗng, dễ bị hiểu nhầm là từ chối.
     */
    private boolean requestInFlight;
    private boolean cameraRequested;
    private boolean locationRequested;
    /** Rationale ngay trước lần hỏi đang chạy, để so với sau khi có kết quả. */
    private boolean rationaleBeforeRequest;

    private final ActivityResultLauncher<String> cameraPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                requestInFlight = false;
                cameraRequested = true;
                if (PermissionStatus.isBlockedByResult(granted, rationaleBeforeRequest,
                        shouldShowCameraRationale())) {
                    setBlocked(KEY_CAMERA_BLOCKED, true);
                }
                refreshPermissionUi();
            });

    private final ActivityResultLauncher<String[]> locationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                requestInFlight = false;
                locationRequested = true;
                if (PermissionStatus.isBlockedByResult(
                        LocationHelper.hasLocationPermission(requireContext()),
                        rationaleBeforeRequest, shouldShowLocationRationale())) {
                    setBlocked(KEY_LOCATION_BLOCKED, true);
                }
                refreshPermissionUi();
            });

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        viewModel = new ViewModelProvider(this).get(CheckInViewModel.class);
        if (savedInstanceState != null) {
            requestInFlight = savedInstanceState.getBoolean(STATE_REQUEST_IN_FLIGHT);
            cameraRequested = savedInstanceState.getBoolean(STATE_CAMERA_REQUESTED);
            locationRequested = savedInstanceState.getBoolean(STATE_LOCATION_REQUESTED);
            rationaleBeforeRequest = savedInstanceState.getBoolean(STATE_RATIONALE_BEFORE_REQUEST);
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

        binding.cameraPermission.btnGrantCamera.setOnClickListener(v -> requestCameraPermission());
        binding.cameraPermission.btnCameraSettings.setOnClickListener(v -> {
            if (openAppSettings()) {
                cameraRequested = false;
            }
        });
        binding.locationNotice.btnGrantLocation.setOnClickListener(v -> requestLocationPermission());
        binding.locationNotice.btnLocationSettings.setOnClickListener(v -> {
            if (openAppSettings()) {
                locationRequested = false;
            }
        });

        binding.btnTakePhoto.setOnClickListener(v -> takePhoto());
        binding.checkInForm.btnRetakePhoto.setOnClickListener(v -> viewModel.retake());
        setupForm();
        viewModel.getStatus().observe(getViewLifecycleOwner(), status -> {
            renderCapture();
            if (isResumed()) {
                openDiaryIfSaved();
            }
        });
        viewModel.getPhoto().observe(getViewLifecycleOwner(),
                binding.checkInForm.ivPhoto::setImageBitmap);
        viewModel.getCaptureInfo().observe(getViewLifecycleOwner(), this::renderCaptureInfo);
        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), messageRes -> {
            if (messageRes != null) {
                Toast.makeText(requireContext(), messageRes, Toast.LENGTH_LONG).show();
                viewModel.onErrorShown();
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        // Người dùng có thể vừa đổi quyền trong Cài đặt rồi quay lại.
        refreshPermissionUi();
        // Lưu xong trong lúc app ở nền hoặc đang xoay màn hình.
        openDiaryIfSaved();
    }

    private void setupForm() {
        binding.checkInForm.tilCaption.setCounterMaxLength(CheckInValidator.MAX_CAPTION_LENGTH);
        binding.checkInForm.etCaption.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence text, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence text, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable text) {
                viewModel.onCaptionChanged(text.toString());
            }
        });
        binding.checkInForm.ratingBar.setOnRatingBarChangeListener((ratingBar, rating, fromUser) ->
                viewModel.onRatingChanged(Math.round(rating)));
        binding.checkInForm.btnFinishCheckin.setOnClickListener(v -> {
            hideKeyboard();
            Editable caption = binding.checkInForm.etCaption.getText();
            viewModel.save(caption == null ? "" : caption.toString(),
                    Math.round(binding.checkInForm.ratingBar.getRating()));
        });

        binding.checkInForm.btnPickRestaurant.setOnClickListener(v -> openRestaurantPicker());

        viewModel.getRestaurantChoice().observe(getViewLifecycleOwner(), choice ->
                binding.checkInForm.tvRestaurant.setText(getRestaurantText(choice)));
        viewModel.getCanSave().observe(getViewLifecycleOwner(),
                binding.checkInForm.btnFinishCheckin::setEnabled);
        viewModel.getCaptionError().observe(getViewLifecycleOwner(), hasError ->
                binding.checkInForm.tilCaption.setError(hasError
                        ? getString(R.string.error_check_in_caption_too_long,
                                CheckInValidator.MAX_CAPTION_LENGTH)
                        : null));
        viewModel.getRatingError().observe(getViewLifecycleOwner(), hasError ->
                setVisible(binding.checkInForm.tvRatingError, hasError));
        keepFormAboveKeyboard();
    }

    private void openRestaurantPicker() {
        hideKeyboard();
        // Bấm nhanh hai lần chỉ mở một bảng.
        if (getChildFragmentManager().findFragmentByTag(RestaurantPickerFragment.TAG) == null) {
            new RestaurantPickerFragment()
                    .showNow(getChildFragmentManager(), RestaurantPickerFragment.TAG);
        }
    }

    @NonNull
    private String getRestaurantText(@NonNull RestaurantChoice choice) {
        RestaurantWithDistance restaurant = choice.getRestaurant();
        if (restaurant == null) {
            return getString(choice.isPickedByUser()
                    ? R.string.check_in_no_restaurant : R.string.msg_no_restaurant_selected);
        }
        String name = restaurant.getRestaurant().getName();
        Double distanceKm = restaurant.getDistanceKm();
        if (choice.isPickedByUser() || distanceKm == null) {
            return name;
        }
        return getString(R.string.msg_suggested_restaurant, name,
                RestaurantFormatters.formatDistance(distanceKm));
    }

    /**
     * App vẽ tràn viền nên hệ thống không tự thu nhỏ màn hình khi bàn phím mở. Thu nhỏ form (dùng
     * margin, không dùng padding) thì ScrollView tự cuộn tới ô đang nhập.
     */
    private void keepFormAboveKeyboard() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.checkInForm.getRoot(), (form, insets) -> {
            int keyboard = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom;
            // MainActivity đã chừa sẵn phần thanh điều hướng.
            int alreadyApplied = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout()).bottom;
            ViewGroup.MarginLayoutParams params =
                    (ViewGroup.MarginLayoutParams) form.getLayoutParams();
            params.bottomMargin = Math.max(0, keyboard - alreadyApplied);
            form.setLayoutParams(params);
            return insets;
        });
    }

    private void hideKeyboard() {
        Window window = requireActivity().getWindow();
        WindowCompat.getInsetsController(window, binding.getRoot())
                .hide(WindowInsetsCompat.Type.ime());
    }

    /** Chỉ gọi khi màn hình đã resume: chuyển màn lúc app đang ở nền sẽ ném lỗi. */
    private void openDiaryIfSaved() {
        if (viewModel.getStatus().getValue() == CheckInViewModel.CaptureStatus.SAVED
                && getActivity() instanceof MainActivity) {
            Toast.makeText(requireContext(), R.string.msg_check_in_saved, Toast.LENGTH_SHORT).show();
            ((MainActivity) getActivity()).navigateToRootTab(R.id.nav_diary);
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(STATE_REQUEST_IN_FLIGHT, requestInFlight);
        outState.putBoolean(STATE_CAMERA_REQUESTED, cameraRequested);
        outState.putBoolean(STATE_LOCATION_REQUESTED, locationRequested);
        outState.putBoolean(STATE_RATIONALE_BEFORE_REQUEST, rationaleBeforeRequest);
    }

    /** Hiện giao diện theo quyền hiện có; chỉ tự hỏi quyền nào chưa từng hỏi. */
    private void refreshPermissionUi() {
        if (binding == null) {
            return;
        }
        if (!hasBackCamera()) {
            setVisible(binding.tvNoCamera, true);
            return;
        }

        PermissionStatus camera = getCameraStatus();
        boolean cameraGranted = camera == PermissionStatus.GRANTED;
        boolean cameraDenied = camera == PermissionStatus.DENIED
                || camera == PermissionStatus.PERMANENTLY_DENIED;
        renderCapture();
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
        return getStatus(KEY_CAMERA_BLOCKED, hasCameraPermission(), shouldShowCameraRationale(),
                cameraRequested);
    }

    private boolean hasCameraPermission() {
        return ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED;
    }

    @SuppressLint("UnsupportedChromeOsCameraSystemFeature") // Check-in chỉ dùng camera sau.
    private boolean hasBackCamera() {
        return requireContext().getPackageManager().hasSystemFeature(PackageManager.FEATURE_CAMERA);
    }

    @NonNull
    private PermissionStatus getLocationStatus() {
        // Chỉ cho vị trí gần đúng (COARSE) cũng tính là đã cấp.
        return getStatus(KEY_LOCATION_BLOCKED, LocationHelper.hasLocationPermission(requireContext()),
                shouldShowLocationRationale(), locationRequested);
    }

    @NonNull
    private PermissionStatus getStatus(@NonNull String blockedKey, boolean granted,
                                       boolean shouldShowRationale, boolean requested) {
        boolean blocked = getPermissionPrefs().getBoolean(blockedKey, false);
        if (blocked && (granted || shouldShowRationale)) {
            // Người dùng đã mở lại quyền trong Cài đặt.
            blocked = false;
            setBlocked(blockedKey, false);
        }
        return PermissionStatus.resolve(granted, shouldShowRationale, requested, blocked);
    }

    private boolean shouldShowCameraRationale() {
        return shouldShowRequestPermissionRationale(Manifest.permission.CAMERA);
    }

    private boolean shouldShowLocationRationale() {
        return shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION)
                || shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_COARSE_LOCATION);
    }

    /** Lưu lâu dài: mở lại app thì Android không cho biết quyền bị chặn hay chỉ mới bấm Back. */
    private void setBlocked(@NonNull String key, boolean blocked) {
        getPermissionPrefs().edit().putBoolean(key, blocked).apply();
    }

    @NonNull
    private SharedPreferences getPermissionPrefs() {
        return requireContext().getSharedPreferences(PREFS_PERMISSIONS, Context.MODE_PRIVATE);
    }

    private void requestCameraPermission() {
        if (requestInFlight) {
            return;
        }
        requestInFlight = true;
        rationaleBeforeRequest = shouldShowCameraRationale();
        cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
    }

    private void requestLocationPermission() {
        if (requestInFlight) {
            return;
        }
        requestInFlight = true;
        rationaleBeforeRequest = shouldShowLocationRationale();
        locationPermissionLauncher.launch(LOCATION_PERMISSIONS);
    }

    /** Hiện khung chụp hoặc form; camera chỉ bật khi đang ở khung chụp. Đang lưu thì khóa form. */
    private void renderCapture() {
        CheckInViewModel.CaptureStatus status = viewModel.getStatus().getValue();
        boolean canCapture = hasBackCamera() && hasCameraPermission();
        boolean capturing = status == CheckInViewModel.CaptureStatus.PREVIEW
                || status == CheckInViewModel.CaptureStatus.CAPTURING;
        boolean editable = status == CheckInViewModel.CaptureStatus.REVIEW;

        setVisible(binding.cameraContent, canCapture && capturing);
        setVisible(binding.checkInForm.getRoot(), canCapture && !capturing);
        binding.checkInForm.btnRetakePhoto.setEnabled(editable);
        binding.checkInForm.btnPickRestaurant.setEnabled(editable);
        binding.checkInForm.tilCaption.setEnabled(editable);
        binding.checkInForm.ratingBar.setIsIndicator(!editable);
        if (canCapture && capturing) {
            startCamera();
        } else {
            stopCamera();
        }
        binding.btnTakePhoto.setEnabled(
                cameraReady && status == CheckInViewModel.CaptureStatus.PREVIEW);
    }

    private void renderCaptureInfo(@Nullable CaptureInfo info) {
        if (info == null) {
            return;
        }
        String time = new SimpleDateFormat(CAPTURED_AT_PATTERN, Locale.getDefault())
                .format(new Date(info.getCapturedAt()));
        binding.checkInForm.tvCapturedAt.setText(getString(R.string.msg_captured_at, time));
        binding.checkInForm.tvLocation.setText(getLocationText(info));
    }

    @NonNull
    private String getLocationText(@NonNull CaptureInfo info) {
        if (info.isLocating()) {
            return getString(R.string.msg_capture_location_loading);
        }
        LocationHelper.Error error = info.getLocationError();
        if (error == null) {
            Float accuracy = info.getAccuracyMeters();
            return accuracy == null
                    ? getString(R.string.msg_capture_location_attached)
                    : getString(R.string.msg_capture_location_accuracy, Math.round(accuracy));
        }
        switch (error) {
            case PERMISSION_DENIED:
                return getString(R.string.msg_capture_location_no_permission);
            case LOCATION_DISABLED:
                return getString(R.string.msg_capture_location_disabled);
            default:
                return getString(R.string.msg_capture_location_unavailable);
        }
    }

    private void startCamera() {
        if (cameraController != null) {
            return;
        }
        LifecycleCameraController controller = new LifecycleCameraController(requireContext());
        controller.setCameraSelector(CameraSelector.DEFAULT_BACK_CAMERA);
        controller.setEnabledUseCases(CameraController.IMAGE_CAPTURE);
        controller.setImageCaptureResolutionSelector(new ResolutionSelector.Builder()
                .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
                .setResolutionStrategy(new ResolutionStrategy(PHOTO_SIZE,
                        ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER))
                .build());
        cameraController = controller;
        binding.cameraPreview.setController(controller);
        // Theo vòng đời của giao diện: app xuống nền thì camera tự tắt cho app khác dùng.
        controller.bindToLifecycle(getViewLifecycleOwner());

        // CameraX khởi tạo bất đồng bộ; gọi takePicture() trước khi xong sẽ ném lỗi.
        controller.getInitializationFuture().addListener(() -> {
            if (cameraController == controller) {
                onCameraInitialized(controller);
            }
        }, ContextCompat.getMainExecutor(requireContext()));
    }

    private void onCameraInitialized(@NonNull LifecycleCameraController controller) {
        try {
            controller.getInitializationFuture().get();
            cameraReady = true;
            renderCapture();
        } catch (ExecutionException e) {
            Log.e(TAG, "Không khởi tạo được camera", e);
            // Bỏ controller lỗi để lần onResume() sau thử mở lại.
            stopCamera();
            viewModel.showError(R.string.msg_camera_start_failed);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void stopCamera() {
        if (cameraController != null) {
            cameraController.unbind();
            cameraController = null;
        }
        cameraReady = false;
    }

    private void takePhoto() {
        if (cameraController == null || !cameraReady) {
            return;
        }
        File file = viewModel.startCapture();
        if (file == null) {
            return;
        }
        // Callback chỉ gọi ViewModel: ảnh có thể ghi xong sau khi giao diện này đã bị hủy.
        CheckInViewModel target = viewModel;
        cameraController.takePicture(new ImageCapture.OutputFileOptions.Builder(file).build(),
                ContextCompat.getMainExecutor(requireContext()),
                new ImageCapture.OnImageSavedCallback() {
                    @Override
                    public void onImageSaved(@NonNull ImageCapture.OutputFileResults results) {
                        target.onPhotoSaved(file);
                    }

                    @Override
                    public void onError(@NonNull ImageCaptureException exception) {
                        Log.e(TAG, "Chụp ảnh thất bại", exception);
                        target.onCaptureFailed(file);
                    }
                });
    }

    /**
     * Mở trang "Thông tin ứng dụng" của FoodMap; người dùng vào mục Quyền để bật lại.
     *
     * @return {@code true} nếu mở được. Khi đó nơi gọi đặt lại cờ "đã hỏi" của đúng quyền liên quan,
     * vì trong Cài đặt có thể chọn "Luôn hỏi". Nếu vẫn bị chặn thì Android từ chối ngay, không hiện
     * hộp thoại.
     */
    private boolean openAppSettings() {
        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", requireContext().getPackageName(), null));
        try {
            startActivity(intent);
            return true;
        } catch (ActivityNotFoundException e) {
            Log.w(TAG, "Không mở được trang Cài đặt của ứng dụng", e);
            Toast.makeText(requireContext(), R.string.msg_cannot_open_settings, Toast.LENGTH_LONG).show();
            return false;
        }
    }

    private static void setVisible(@NonNull View view, boolean visible) {
        view.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        stopCamera();
        binding = null;
    }
}

package com.example.foodmap.ui.home;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.foodmap.MainActivity;
import com.example.foodmap.R;
import com.example.foodmap.data.repository.RestaurantWithDistance;
import com.example.foodmap.databinding.FragmentHomeBinding;
import com.example.foodmap.ui.checkin.CheckInCameraFragment;
import com.example.foodmap.ui.home.HomeViewModel.LocationState;
import com.example.foodmap.ui.restaurant.RestaurantDetailFragment;
import com.example.foodmap.ui.search.SearchFragment;
import com.example.foodmap.util.LocationHelper;
import com.example.foodmap.util.Resource;
import com.google.android.material.chip.Chip;

import java.util.List;
import com.example.foodmap.util.PermissionStatus;

public class HomeFragment extends Fragment {

    private FragmentHomeBinding binding;
    private HomeViewModel viewModel;
    private HomeRestaurantAdapter adapter;
    @Nullable
    private LocationHelper locationHelper;
    private boolean isBindingChips = false;

    private final ActivityResultLauncher<String[]> locationPermissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestMultiplePermissions(),
                    result -> {
                        if (!isAdded() || viewModel == null) {
                            return;
                        }
                        boolean fineGranted = Boolean.TRUE.equals(
                                result.get(Manifest.permission.ACCESS_FINE_LOCATION));
                        boolean coarseGranted = Boolean.TRUE.equals(
                                result.get(Manifest.permission.ACCESS_COARSE_LOCATION));

                        if (fineGranted || coarseGranted) {
                            viewModel.setLocationPermissionBlocked(false);
                            fetchCurrentLocation();
                        } else {
                            boolean rationaleAfter = shouldShowLocationRationale();
                            if (PermissionStatus.isBlockedByResult(
                                    false,
                                    viewModel.getRationaleBeforeLocationRequest(),
                                    rationaleAfter)) {
                                viewModel.setLocationPermissionBlocked(true);
                            }
                            LocationState state = resolveLocationStateFromPermission(
                                    false, rationaleAfter);
                            viewModel.updateLocation(null, null, state, false);
                        }
                    });

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(HomeViewModel.class);
        locationHelper = new LocationHelper(requireContext());

        setupRecyclerView();
        setupActions();
        observeViewModel();

        // Hiển thị danh sách quán theo rating ngay lập tức, không chặn UI tối đa 10s chờ GPS
        if (viewModel.getRestaurants().getValue() == null) {
            viewModel.reloadRestaurants();
        }

        boolean permissionGranted = hasLocationPermission();
        if (permissionGranted) {
            viewModel.setLocationPermissionBlocked(false);
        }

        LocationState currentState = viewModel.getLocationState().getValue();
        if (currentState == LocationState.LOADING) {
            if (permissionGranted) {
                fetchCurrentLocation();
            } else if (viewModel.isLocationPermissionBlocked()) {
                viewModel.markLocationRequested();
                viewModel.updateLocation(
                        null, null, LocationState.PERMISSION_PERMANENTLY_DENIED, false);
            } else if (!viewModel.hasRequestedLocationOnce()) {
                requestLocationPermission();
            }
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (viewModel == null || !viewModel.hasRequestedLocationOnce()) {
            return;
        }
        LocationState currentState = viewModel.getLocationState().getValue();
        if (hasLocationPermission()) {
            viewModel.setLocationPermissionBlocked(false);
            // Người dùng vừa cấp quyền hoặc bật GPS từ Cài đặt quay về
            if (currentState == LocationState.PERMISSION_DENIED
                    || currentState == LocationState.PERMISSION_PERMANENTLY_DENIED
                    || currentState == LocationState.GPS_OFF) {
                fetchCurrentLocation();
            }
        } else if (currentState == LocationState.AVAILABLE
                || currentState == LocationState.GPS_OFF
                || currentState == LocationState.ERROR) {
            // Người dùng vừa thu hồi quyền trong Cài đặt
            LocationState nextState = resolveLocationStateFromPermission(
                    false, shouldShowLocationRationale());
            viewModel.updateLocation(null, null, nextState, false);
        }
    }

    private void setupRecyclerView() {
        adapter = new HomeRestaurantAdapter(restaurant -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openSubScreen(
                        RestaurantDetailFragment.newInstance(restaurant.getId()));
            }
        });
        binding.rvRestaurants.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvRestaurants.setAdapter(adapter);
    }

    private void setupActions() {
        binding.cardSearchBar.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openSubScreen(new SearchFragment());
            }
        });

        binding.fabCheckIn.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openSubScreen(new CheckInCameraFragment());
            }
        });

        binding.btnRetry.setOnClickListener(v -> viewModel.reloadRestaurants());

        binding.chipGroupCategories.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (isBindingChips || checkedIds.isEmpty()) {
                return;
            }
            View checkedChip = group.findViewById(checkedIds.get(0));
            if (checkedChip != null) {
                Object tag = checkedChip.getTag();
                viewModel.selectCategory(tag instanceof String ? (String) tag : null);
            }
        });

        binding.btnLocationAction.setOnClickListener(v -> {
            LocationState state = viewModel.getLocationState().getValue();
            if (state == LocationState.PERMISSION_DENIED) {
                requestLocationPermission();
            } else if (state == LocationState.PERMISSION_PERMANENTLY_DENIED) {
                openAppSettings();
            } else if (state == LocationState.GPS_OFF) {
                openLocationSettings();
            } else {
                fetchCurrentLocation();
            }
        });
    }

    private void observeViewModel() {
        viewModel.getCategories().observe(getViewLifecycleOwner(), resource -> {
            if (resource != null && resource.getStatus() == Resource.Status.SUCCESS) {
                renderCategoryChips(resource.getData());
            }
        });

        viewModel.getLocationState().observe(getViewLifecycleOwner(), this::renderLocationBanner);

        viewModel.getRestaurants().observe(getViewLifecycleOwner(), this::renderRestaurants);
    }

    private void renderCategoryChips(@Nullable List<String> categories) {
        if (binding == null) return;
        String selectedCategory = viewModel.getSelectedCategory().getValue();

        isBindingChips = true;
        binding.chipGroupCategories.removeAllViews();

        Chip allChip = createCategoryChip(getString(R.string.home_category_all), null);
        binding.chipGroupCategories.addView(allChip);
        int chipIdToCheck = allChip.getId();

        if (categories != null) {
            for (String category : categories) {
                if (category == null || category.trim().isEmpty()) continue;
                Chip chip = createCategoryChip(category, category);
                binding.chipGroupCategories.addView(chip);
                if (category.equals(selectedCategory)) {
                    chipIdToCheck = chip.getId();
                }
            }
        }

        binding.chipGroupCategories.check(chipIdToCheck);
        isBindingChips = false;
    }

    private Chip createCategoryChip(@NonNull String label, @Nullable String categoryTag) {
        Chip chip = new Chip(requireContext());
        chip.setId(View.generateViewId());
        chip.setText(label);
        chip.setTag(categoryTag);
        chip.setCheckable(true);
        return chip;
    }

    private void renderLocationBanner(@Nullable LocationState state) {
        if (binding == null || state == null) return;

        if (state == LocationState.AVAILABLE) {
            binding.tvSectionTitle.setText(R.string.home_section_nearby);
            binding.cardLocationBanner.setVisibility(View.GONE);
            return;
        }

        binding.tvSectionTitle.setText(R.string.home_section_top_rated);

        if (state == LocationState.LOADING) {
            binding.cardLocationBanner.setVisibility(View.GONE);
            return;
        }

        binding.cardLocationBanner.setVisibility(View.VISIBLE);
        switch (state) {
            case PERMISSION_DENIED:
                binding.tvLocationMessage.setText(R.string.home_location_denied_msg);
                binding.btnLocationAction.setText(R.string.home_location_action_grant);
                break;
            case PERMISSION_PERMANENTLY_DENIED:
                binding.tvLocationMessage.setText(R.string.home_location_permanently_denied_msg);
                binding.btnLocationAction.setText(R.string.home_location_action_settings);
                break;
            case GPS_OFF:
                binding.tvLocationMessage.setText(R.string.home_location_gps_off_msg);
                binding.btnLocationAction.setText(R.string.home_location_action_enable_gps);
                break;
            default:
                binding.tvLocationMessage.setText(R.string.home_location_error_msg);
                binding.btnLocationAction.setText(R.string.home_location_action_retry);
                break;
        }
    }

    private void renderRestaurants(@Nullable Resource<List<RestaurantWithDistance>> resource) {
        if (binding == null || resource == null) return;

        if (resource.getStatus() == Resource.Status.LOADING) {
            binding.progressLoading.setVisibility(View.VISIBLE);
            binding.layoutEmpty.setVisibility(View.GONE);
            binding.layoutError.setVisibility(View.GONE);
        } else if (resource.getStatus() == Resource.Status.ERROR) {
            binding.progressLoading.setVisibility(View.GONE);
            binding.rvRestaurants.setVisibility(View.GONE);
            binding.layoutEmpty.setVisibility(View.GONE);
            binding.layoutError.setVisibility(View.VISIBLE);
            int msgRes = resource.getMessageRes();
            binding.tvErrorMessage.setText(
                    msgRes != Resource.NO_MESSAGE ? msgRes : R.string.home_error_generic);
        } else {
            binding.progressLoading.setVisibility(View.GONE);
            binding.layoutError.setVisibility(View.GONE);
            List<RestaurantWithDistance> data = resource.getData();
            if (data == null || data.isEmpty()) {
                viewModel.consumeShouldScrollToTop();
                binding.rvRestaurants.setVisibility(View.GONE);
                binding.layoutEmpty.setVisibility(View.VISIBLE);
                adapter.submitList(null);
            } else {
                binding.layoutEmpty.setVisibility(View.GONE);
                binding.rvRestaurants.setVisibility(View.VISIBLE);
                adapter.submitList(data, () -> {
                    if (binding != null && viewModel.consumeShouldScrollToTop()) {
                        binding.rvRestaurants.scrollToPosition(0);
                    }
                });
            }
        }
    }

    private boolean hasLocationPermission() {
        int fine = ContextCompat.checkSelfPermission(
                requireContext(), Manifest.permission.ACCESS_FINE_LOCATION);
        int coarse = ContextCompat.checkSelfPermission(
                requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION);
        return fine == PackageManager.PERMISSION_GRANTED
                || coarse == PackageManager.PERMISSION_GRANTED;
    }

    private boolean shouldShowLocationRationale() {
        return shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION)
                || shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_COARSE_LOCATION);
    }

    @NonNull
    private LocationState resolveLocationStateFromPermission(
            boolean granted, boolean shouldShowRationale) {
        PermissionStatus status = PermissionStatus.resolve(
                granted,
                shouldShowRationale,
                viewModel.hasRequestedLocationOnce(),
                viewModel.isLocationPermissionBlocked());
        return status == PermissionStatus.PERMANENTLY_DENIED
                ? LocationState.PERMISSION_PERMANENTLY_DENIED
                : LocationState.PERMISSION_DENIED;
    }

    private void requestLocationPermission() {
        viewModel.recordLocationPermissionRequest(shouldShowLocationRationale());
        locationPermissionLauncher.launch(new String[]{
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
        });
    }

    private void fetchCurrentLocation() {
        if (binding == null) {
            return;
        }
        if (locationHelper == null) {
            locationHelper = new LocationHelper(requireContext());
        }
        viewModel.markLocationRequested();
        viewModel.setLocationState(LocationState.LOADING);
        binding.btnLocationAction.setEnabled(false);

        // Chạy trên main thread (@MainThread); onError có thể gọi đồng bộ ngay lập tức
        locationHelper.getCurrentLocation(new LocationHelper.Callback() {
            @Override
            public void onSuccess(@NonNull Location location) {
                if (!isAdded() || binding == null) {
                    return;
                }
                binding.btnLocationAction.setEnabled(true);
                viewModel.setLocationPermissionBlocked(false);
                viewModel.updateLocation(
                        location.getLatitude(),
                        location.getLongitude(),
                        LocationState.AVAILABLE,
                        false);
            }

            @Override
            public void onError(@NonNull LocationHelper.Error error) {
                if (!isAdded() || binding == null) {
                    return;
                }
                binding.btnLocationAction.setEnabled(true);
                LocationState nextState;
                switch (error) {
                    case PERMISSION_DENIED:
                        nextState = resolveLocationStateFromPermission(
                                false, shouldShowLocationRationale());
                        break;
                    case LOCATION_DISABLED:
                        nextState = LocationState.GPS_OFF;
                        break;
                    case UNAVAILABLE:
                    default:
                        nextState = LocationState.ERROR;
                        break;
                }
                viewModel.updateLocation(null, null, nextState, false);
            }
        });
    }

    private void openAppSettings() {
        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
        intent.setData(Uri.fromParts("package", requireContext().getPackageName(), null));
        startActivity(intent);
    }

    private void openLocationSettings() {
        Intent intent = new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS);
        startActivity(intent);
    }

    @Override
    public void onDestroyView() {
        // Hủy request GPS khi view bị hủy để tránh callback trễ
        if (locationHelper != null) {
            locationHelper.cancel();
            locationHelper = null;
        }
        super.onDestroyView();
        if (binding != null) {
            binding.rvRestaurants.setAdapter(null);
            binding = null;
        }
    }
}
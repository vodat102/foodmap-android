package com.example.foodmap.ui.restaurant;

import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.drawable.DrawableCompat;
import androidx.core.view.MenuItemCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.foodmap.R;
import com.example.foodmap.data.local.entity.Restaurant;
import com.example.foodmap.data.repository.RestaurantDetail;
import com.example.foodmap.databinding.FragmentRestaurantDetailBinding;
import com.example.foodmap.util.DirectionsHelper;
import com.example.foodmap.util.Resource;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.util.List;

/**
 * Màn hình Chi tiết quán (S2-05: US-007, US-009) và nút Yêu thích (S2-06).
 */
public class RestaurantDetailFragment extends Fragment {

    private static final String ARG_RESTAURANT_ID = "arg_restaurant_id";
    private static final long INVALID_RESTAURANT_ID = -1L;

    private FragmentRestaurantDetailBinding binding;
    private RestaurantDetailViewModel viewModel;
    private MenuAdapter menuAdapter;
    @Nullable
    private MenuItem favoriteMenuItem;
    private long restaurantId = INVALID_RESTAURANT_ID;
    private boolean isCurrentlyFavorite = false;
    @Nullable
    private Double currentLatitude;
    @Nullable
    private Double currentLongitude;

    public static RestaurantDetailFragment newInstance(long restaurantId) {
        RestaurantDetailFragment fragment = new RestaurantDetailFragment();
        Bundle args = new Bundle();
        args.putLong(ARG_RESTAURANT_ID, restaurantId);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentRestaurantDetailBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        Bundle args = getArguments();
        restaurantId = args != null
                ? args.getLong(ARG_RESTAURANT_ID, INVALID_RESTAURANT_ID)
                : INVALID_RESTAURANT_ID;

        viewModel = new ViewModelProvider(this).get(RestaurantDetailViewModel.class);

        binding.toolbar.setNavigationOnClickListener(v ->
                requireActivity().getOnBackPressedDispatcher().onBackPressed());

        setupFavoriteMenu();

        menuAdapter = new MenuAdapter();
        binding.rvMenu.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvMenu.setAdapter(menuAdapter);

        binding.btnRetry.setOnClickListener(v -> viewModel.retry());
        binding.btnDirections.setOnClickListener(v -> handleDirectionsClick());

        observeViewModel();
        viewModel.loadRestaurant(restaurantId);

        if (restaurantId > 0L) {
            viewModel.isFavorite(restaurantId).observe(getViewLifecycleOwner(), isFav -> {
                isCurrentlyFavorite = Boolean.TRUE.equals(isFav);
                updateFavoriteIcon(isCurrentlyFavorite);
            });
        }
    }

    private void observeViewModel() {
        viewModel.getDetailState().observe(getViewLifecycleOwner(), resource -> {
            if (binding == null || resource == null) {
                return;
            }
            switch (resource.getStatus()) {
                case LOADING:
                    showLoading();
                    break;
                case ERROR:
                    showError(resource.getMessageRes());
                    break;
                case SUCCESS:
                    RestaurantDetail detail = resource.getData();
                    if (detail == null) {
                        showError(R.string.error_restaurant_not_found);
                    } else {
                        showDetail(detail);
                    }
                    break;
            }
        });
    }

    private void showLoading() {
        currentLatitude = null;
        currentLongitude = null;
        binding.layoutLoading.setVisibility(View.VISIBLE);
        binding.layoutError.setVisibility(View.GONE);
        binding.scrollContent.setVisibility(View.GONE);
        binding.btnDirections.setVisibility(View.GONE);
        if (favoriteMenuItem != null) {
            favoriteMenuItem.setVisible(false);
        }
    }

    private void showError(int messageRes) {
        currentLatitude = null;
        currentLongitude = null;
        binding.layoutLoading.setVisibility(View.GONE);
        binding.scrollContent.setVisibility(View.GONE);
        binding.layoutError.setVisibility(View.VISIBLE);
        binding.btnDirections.setVisibility(View.GONE);
        if (favoriteMenuItem != null) {
            favoriteMenuItem.setVisible(false);
        }
        binding.tvErrorMessage.setText(
                messageRes != Resource.NO_MESSAGE
                        ? messageRes
                        : R.string.error_load_restaurant_detail);
    }

    private void showDetail(@NonNull RestaurantDetail detail) {
        binding.layoutLoading.setVisibility(View.GONE);
        binding.layoutError.setVisibility(View.GONE);
        binding.scrollContent.setVisibility(View.VISIBLE);

        Restaurant r = detail.getRestaurant();
        binding.toolbar.setTitle(r.getName());
        if (restaurantId > 0L) {
            currentLatitude = r.getLatitude();
            currentLongitude = r.getLongitude();
            binding.btnDirections.setVisibility(View.VISIBLE);
        } else {
            currentLatitude = null;
            currentLongitude = null;
            binding.btnDirections.setVisibility(View.GONE);
        }
        if (favoriteMenuItem != null && restaurantId > 0L) {
            favoriteMenuItem.setVisible(true);
            updateFavoriteIcon(isCurrentlyFavorite);
        }

        binding.tvRestaurantName.setText(r.getName());
        binding.tvRating.setText(getString(
                R.string.detail_rating_format,
                RestaurantFormatters.formatRating(r.getRating())));
        binding.tvPriceRange.setText(
                RestaurantFormatters.formatPriceRange(r.getPriceMin(), r.getPriceMax()));
        binding.tvAddress.setText(r.getAddress());
        binding.tvOpeningHours.setText(formatOpeningHours(r.getOpenMinutes(), r.getCloseMinutes()));

        AssetImageLoader.load(
                binding.imgRestaurant,
                r.getImageName(),
                R.drawable.bg_restaurant_placeholder);

        List<RestaurantDetail.MenuItem> menu = detail.getMenu();
        if (menu.isEmpty()) {
            binding.tvEmptyMenu.setVisibility(View.VISIBLE);
            binding.rvMenu.setVisibility(View.GONE);
            menuAdapter.submitList(null);
        } else {
            binding.tvEmptyMenu.setVisibility(View.GONE);
            binding.rvMenu.setVisibility(View.VISIBLE);
            menuAdapter.submitList(menu);
        }
    }

    @NonNull
    private String formatOpeningHours(int openMinutes, int closeMinutes) {
        String openText = RestaurantFormatters.formatMinutesOfDay(openMinutes);
        String closeText = RestaurantFormatters.formatMinutesOfDay(closeMinutes);
        if (openText == null || closeText == null) {
            return getString(R.string.detail_hours_unavailable);
        }
        if (RestaurantFormatters.isOvernight(openMinutes, closeMinutes)) {
            return getString(R.string.detail_hours_overnight, openText, closeText);
        }
        return getString(R.string.detail_hours_range, openText, closeText);
    }

    private void setupFavoriteMenu() {
        binding.toolbar.getMenu().clear();
        binding.toolbar.inflateMenu(R.menu.menu_restaurant_detail);
        favoriteMenuItem = binding.toolbar.getMenu().findItem(R.id.action_toggle_favorite);

        binding.toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_toggle_favorite) {
                handleFavoriteClick();
                return true;
            }
            return false;
        });

        if (favoriteMenuItem != null) {
            favoriteMenuItem.setVisible(false);
        }
        updateFavoriteIcon(false);
    }

    private void handleFavoriteClick() {
        if (viewModel == null || restaurantId <= 0L) {
            return;
        }
        if (isCurrentlyFavorite) {
            new MaterialAlertDialogBuilder(requireContext())
                    .setTitle(R.string.favorite_remove_dialog_title)
                    .setMessage(R.string.favorite_remove_dialog_message)
                    .setNegativeButton(R.string.favorite_cancel, null)
                    .setPositiveButton(R.string.favorite_remove_confirm, (dialog, which) -> {
                        viewModel.removeFavorite(restaurantId);
                        showSnackbar(R.string.favorite_removed_msg);
                    })
                    .show();
        } else {
            viewModel.addFavorite(restaurantId);
            showSnackbar(R.string.favorite_added_msg);
        }
    }

    private void updateFavoriteIcon(boolean isFavorite) {
        if (binding == null || favoriteMenuItem == null) {
            return;
        }
        int iconRes = isFavorite ? R.drawable.ic_favorite_saved : R.drawable.ic_favorite_border;
        int titleRes = isFavorite ? R.string.favorite_remove : R.string.favorite_add;
        int tintColor = isFavorite
                ? MaterialColors.getColor(binding.toolbar, androidx.appcompat.R.attr.colorError, Color.RED)
                : MaterialColors.getColor(binding.toolbar, com.google.android.material.R.attr.colorOnSurfaceVariant, Color.DKGRAY);

        Drawable rawIcon = ContextCompat.getDrawable(requireContext(), iconRes);
        if (rawIcon != null) {
            Drawable tintedIcon = DrawableCompat.wrap(rawIcon).mutate();
            DrawableCompat.setTint(tintedIcon, tintColor);
            favoriteMenuItem.setIcon(tintedIcon);
        }

        favoriteMenuItem.setTitle(titleRes);
        MenuItemCompat.setContentDescription(favoriteMenuItem, getString(titleRes));
    }

    private void handleDirectionsClick() {
        if (!isAdded() || binding == null) {
            return;
        }
        DirectionsHelper.DirectionsResult result =
                DirectionsHelper.openDirections(requireContext(), currentLatitude, currentLongitude);
        if (result == DirectionsHelper.DirectionsResult.INVALID_COORDINATES) {
            showSnackbar(R.string.directions_missing_coords);
        } else if (result == DirectionsHelper.DirectionsResult.NO_APP_AVAILABLE) {
            showSnackbar(R.string.directions_open_failed);
        }
    }

    private void showSnackbar(int messageResId) {
        if (binding != null) {
            Snackbar.make(binding.getRoot(), messageResId, Snackbar.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onDestroyView() {
        currentLatitude = null;
        currentLongitude = null;
        if (binding != null) {
            binding.rvMenu.setAdapter(null);
            binding = null;
        }
        favoriteMenuItem = null;
        super.onDestroyView();
    }
}
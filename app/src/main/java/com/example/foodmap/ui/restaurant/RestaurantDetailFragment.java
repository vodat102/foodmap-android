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

import com.example.foodmap.R;
import com.example.foodmap.databinding.FragmentRestaurantDetailBinding;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

public class RestaurantDetailFragment extends Fragment {
    private static final String ARG_RESTAURANT_ID = "arg_restaurant_id";

    private FragmentRestaurantDetailBinding binding;
    private RestaurantDetailViewModel viewModel;
    @Nullable
    private MenuItem favoriteMenuItem;
    private long restaurantId = -1L;
    private boolean isCurrentlyFavorite = false;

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
        restaurantId = args != null ? args.getLong(ARG_RESTAURANT_ID, -1L) : -1L;

        binding.toolbar.setNavigationOnClickListener(v ->
                requireActivity().getOnBackPressedDispatcher().onBackPressed());

        setupFavoriteMenu();

        if (restaurantId <= 0L) {
            if (favoriteMenuItem != null) {
                favoriteMenuItem.setVisible(false);
            }
            return;
        }

        viewModel = new ViewModelProvider(this).get(RestaurantDetailViewModel.class);
        viewModel.isFavorite(restaurantId).observe(getViewLifecycleOwner(), isFav -> {
            isCurrentlyFavorite = Boolean.TRUE.equals(isFav);
            updateFavoriteIcon(isCurrentlyFavorite);
        });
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

    private void showSnackbar(int messageResId) {
        if (binding != null) {
            Snackbar.make(binding.getRoot(), messageResId, Snackbar.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        favoriteMenuItem = null;
        binding = null;
    }
}
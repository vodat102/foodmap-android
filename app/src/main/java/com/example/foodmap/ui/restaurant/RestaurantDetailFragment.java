package com.example.foodmap.ui.restaurant;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.foodmap.R;
import com.example.foodmap.data.local.entity.Restaurant;
import com.example.foodmap.data.repository.RestaurantDetail;
import com.example.foodmap.databinding.FragmentRestaurantDetailBinding;
import com.example.foodmap.util.Resource;

import java.util.List;

/**
 * Màn hình Chi tiết quán (S2-05: US-007, US-009).
 */
public class RestaurantDetailFragment extends Fragment {

    private static final String ARG_RESTAURANT_ID = "arg_restaurant_id";
    private static final long INVALID_RESTAURANT_ID = -1L;

    private FragmentRestaurantDetailBinding binding;
    private RestaurantDetailViewModel viewModel;
    private MenuAdapter menuAdapter;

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

        viewModel = new ViewModelProvider(this).get(RestaurantDetailViewModel.class);

        binding.toolbar.setNavigationOnClickListener(v ->
                requireActivity().getOnBackPressedDispatcher().onBackPressed());

        menuAdapter = new MenuAdapter();
        binding.rvMenu.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvMenu.setAdapter(menuAdapter);

        binding.btnRetry.setOnClickListener(v -> viewModel.retry());

        observeViewModel();

        long restaurantId = getArguments() != null
                ? getArguments().getLong(ARG_RESTAURANT_ID, INVALID_RESTAURANT_ID)
                : INVALID_RESTAURANT_ID;
        viewModel.loadRestaurant(restaurantId);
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
        binding.layoutLoading.setVisibility(View.VISIBLE);
        binding.layoutError.setVisibility(View.GONE);
        binding.scrollContent.setVisibility(View.GONE);
    }

    private void showError(int messageRes) {
        binding.layoutLoading.setVisibility(View.GONE);
        binding.scrollContent.setVisibility(View.GONE);
        binding.layoutError.setVisibility(View.VISIBLE);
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

    @Override
    public void onDestroyView() {
        if (binding != null) {
            binding.rvMenu.setAdapter(null);
            binding = null;
        }
        super.onDestroyView();
    }
}

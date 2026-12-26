package com.example.foodmap.ui.search;

import android.location.Location;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.foodmap.MainActivity;
import com.example.foodmap.R;
import com.example.foodmap.databinding.FragmentSearchBinding;
import com.example.foodmap.ui.restaurant.RestaurantDetailFragment;
import com.example.foodmap.util.LocationHelper;

public class SearchFragment extends Fragment {

    private static final long SEARCH_DEBOUNCE_MS = 300L;

    private FragmentSearchBinding binding;
    private SearchViewModel viewModel;
    private SearchResultAdapter adapter;
    @Nullable
    private LocationHelper locationHelper;
    private final Handler searchHandler = new Handler(Looper.getMainLooper());
    @Nullable
    private Runnable pendingSearch;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentSearchBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this).get(SearchViewModel.class);
        locationHelper = new LocationHelper(requireContext());

        binding.toolbar.setNavigationOnClickListener(
                v -> getParentFragmentManager().popBackStack());

        adapter = new SearchResultAdapter(restaurantId -> {
            RestaurantDetailFragment detail = RestaurantDetailFragment.newInstance(restaurantId);
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openSubScreen(detail);
            }
        });

        binding.rvResults.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvResults.setAdapter(adapter);

        binding.btnRetry.setOnClickListener(v -> viewModel.retry());
        binding.btnOpenFilter.setOnClickListener(v -> openFilterSheet());
        binding.btnClearFilters.setOnClickListener(v -> viewModel.clearFilters());

        setupSearchInput();
        observeViewModel();
        refreshLocation();
    }

    private void openFilterSheet() {
        if (getChildFragmentManager().findFragmentByTag(FilterBottomSheetFragment.TAG) != null) {
            return;
        }
        new FilterBottomSheetFragment().show(getChildFragmentManager(), FilterBottomSheetFragment.TAG);
    }

    private void refreshLocation() {
        if (binding == null) {
            return;
        }
        if (!LocationHelper.hasLocationPermission(requireContext())) {
            viewModel.setLocation(null, null);
            return;
        }
        if (locationHelper == null) {
            locationHelper = new LocationHelper(requireContext());
        }
        locationHelper.getCurrentLocation(new LocationHelper.Callback() {
            @Override
            public void onSuccess(@NonNull Location location) {
                if (!isAdded() || binding == null) {
                    return;
                }
                viewModel.setLocation(location.getLatitude(), location.getLongitude());
            }

            @Override
            public void onError(@NonNull LocationHelper.Error error) {
                if (!isAdded() || binding == null) {
                    return;
                }
                viewModel.setLocation(null, null);
            }
        });
    }

    private void setupSearchInput() {
        binding.etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                scheduleSearch(s == null ? "" : s.toString());
            }
        });

        binding.etSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                cancelPendingSearch();
                String query = v.getText() == null ? "" : v.getText().toString();
                viewModel.search(query);
                return true;
            }
            return false;
        });
    }

    private void scheduleSearch(@NonNull String query) {
        cancelPendingSearch();
        pendingSearch = () -> {
            if (binding != null) {
                viewModel.search(query);
            }
        };
        searchHandler.postDelayed(pendingSearch, SEARCH_DEBOUNCE_MS);
    }

    private void cancelPendingSearch() {
        if (pendingSearch != null) {
            searchHandler.removeCallbacks(pendingSearch);
            pendingSearch = null;
        }
    }

    private void observeViewModel() {
        viewModel.getFilterCriteria().observe(getViewLifecycleOwner(), criteria -> {
            if (binding == null || criteria == null) {
                return;
            }
            int activeCount = criteria.getActiveCount();
            if (activeCount > 0) {
                binding.btnOpenFilter.setText(
                        getString(R.string.filter_btn_label_count, activeCount));
                binding.btnClearFilters.setVisibility(View.VISIBLE);
                binding.tvActiveFilterSummary.setVisibility(View.VISIBLE);
                binding.tvActiveFilterSummary.setText(
                        getString(R.string.filter_summary_count, activeCount));
            } else {
                binding.btnOpenFilter.setText(R.string.filter_btn_label);
                binding.btnClearFilters.setVisibility(View.GONE);
                binding.tvActiveFilterSummary.setVisibility(View.GONE);
            }
        });

        viewModel.getUiState().observe(getViewLifecycleOwner(), state -> {
            if (binding == null || state == null) return;

            binding.progressBar.setVisibility(View.GONE);
            binding.tvHint.setVisibility(View.GONE);
            binding.rvResults.setVisibility(View.GONE);
            binding.layoutEmpty.setVisibility(View.GONE);
            binding.layoutError.setVisibility(View.GONE);

            switch (state.status) {
                case IDLE:
                    binding.tvHint.setVisibility(View.VISIBLE);
                    break;
                case LOADING:
                    binding.progressBar.setVisibility(View.VISIBLE);
                    break;
                case SUCCESS:
                    binding.rvResults.setVisibility(View.VISIBLE);
                    adapter.submitList(state.items);
                    break;
                case EMPTY:
                    adapter.submitList(state.items);
                    binding.tvEmptySubtitle.setText(
                            viewModel.getCurrentFilter().isActive()
                                    ? R.string.filter_empty_subtitle
                                    : R.string.search_empty_subtitle);
                    binding.layoutEmpty.setVisibility(View.VISIBLE);
                    break;
                case ERROR:
                    binding.tvErrorMessage.setText(
                            state.errorResId != 0 ? state.errorResId : R.string.search_error_generic);
                    binding.layoutError.setVisibility(View.VISIBLE);
                    break;
            }
        });
    }

    @Override
    public void onDestroyView() {
        cancelPendingSearch();
        if (locationHelper != null) {
            locationHelper.cancel();
            locationHelper = null;
        }
        if (binding != null) {
            binding.rvResults.setAdapter(null);
            binding = null;
        }
        super.onDestroyView();
    }
}

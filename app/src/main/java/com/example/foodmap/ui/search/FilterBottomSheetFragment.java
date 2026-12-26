package com.example.foodmap.ui.search;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.example.foodmap.R;
import com.example.foodmap.databinding.BottomSheetFilterBinding;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

/**
 * BottomSheet chọn bộ lọc 3 tiêu chí (S2-04: US-010, US-011, US-012).
 * Chia sẻ {@link SearchViewModel} với {@link SearchFragment} cha.
 */
public class FilterBottomSheetFragment extends BottomSheetDialogFragment {

    public static final String TAG = "FilterBottomSheetFragment";

    public enum PriceError {
        NONE,
        INVALID_NUMBER,
        NEGATIVE,
        MIN_GREATER_THAN_MAX
    }

    public static final class PriceParseResult {
        @Nullable
        public final Integer minPrice;
        @Nullable
        public final Integer maxPrice;
        @NonNull
        public final PriceError error;
        @NonNull
        public final PriceError minError;
        @NonNull
        public final PriceError maxError;

        public PriceParseResult(
                @Nullable Integer minPrice,
                @Nullable Integer maxPrice,
                @NonNull PriceError error,
                @NonNull PriceError minError,
                @NonNull PriceError maxError) {
            this.minPrice = minPrice;
            this.maxPrice = maxPrice;
            this.error = error;
            this.minError = minError;
            this.maxError = maxError;
        }

        public boolean isValid() {
            return error == PriceError.NONE;
        }
    }

    private BottomSheetFilterBinding binding;
    private SearchViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = BottomSheetFilterBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(requireParentFragment()).get(SearchViewModel.class);

        bindCurrentCriteria(viewModel.getCurrentFilter(), viewModel.hasLocation());

        binding.btnResetFilter.setOnClickListener(v -> {
            viewModel.clearFilters();
            dismiss();
        });

        binding.btnApplyFilter.setOnClickListener(v -> onApplyClicked());
    }

    private void bindCurrentCriteria(@NonNull FilterCriteria current, boolean hasLocation) {
        if (current.getMinPrice() != null) {
            binding.etMinPrice.setText(String.valueOf(current.getMinPrice()));
        } else {
            binding.etMinPrice.setText("");
        }
        if (current.getMaxPrice() != null) {
            binding.etMaxPrice.setText(String.valueOf(current.getMaxPrice()));
        } else {
            binding.etMaxPrice.setText("");
        }

        Double rating = current.getMinRating();
        if (rating == null) {
            binding.chipRatingAll.setChecked(true);
        } else if (Double.compare(rating, 4.5) == 0) {
            binding.chipRating45.setChecked(true);
        } else if (Double.compare(rating, 4.0) == 0) {
            binding.chipRating40.setChecked(true);
        } else if (Double.compare(rating, 3.5) == 0) {
            binding.chipRating35.setChecked(true);
        } else {
            binding.chipRatingAll.setChecked(true);
        }

        binding.tvDistanceNoGps.setVisibility(hasLocation ? View.GONE : View.VISIBLE);
        binding.chipDistance1km.setEnabled(hasLocation);
        binding.chipDistance3km.setEnabled(hasLocation);
        binding.chipDistance5km.setEnabled(hasLocation);

        if (!hasLocation || current.getMaxDistanceKm() == null) {
            binding.chipDistanceUnlimited.setChecked(true);
        } else if (Double.compare(current.getMaxDistanceKm(), 1.0) == 0) {
            binding.chipDistance1km.setChecked(true);
        } else if (Double.compare(current.getMaxDistanceKm(), 3.0) == 0) {
            binding.chipDistance3km.setChecked(true);
        } else if (Double.compare(current.getMaxDistanceKm(), 5.0) == 0) {
            binding.chipDistance5km.setChecked(true);
        } else {
            binding.chipDistanceUnlimited.setChecked(true);
        }
    }

    private void onApplyClicked() {
        String minRaw = binding.etMinPrice.getText() == null
                ? null : binding.etMinPrice.getText().toString();
        String maxRaw = binding.etMaxPrice.getText() == null
                ? null : binding.etMaxPrice.getText().toString();

        PriceParseResult parsed = validatePriceInputs(minRaw, maxRaw);
        binding.tilMinPrice.setError(errorMessageFor(parsed.minError));
        binding.tilMaxPrice.setError(errorMessageFor(parsed.maxError));

        if (!parsed.isValid()) {
            return;
        }

        Double minRating = getSelectedMinRating();
        Double maxDistanceKm = viewModel.hasLocation() ? getSelectedMaxDistanceKm() : null;

        FilterCriteria criteria = new FilterCriteria(
                parsed.minPrice, parsed.maxPrice, minRating, maxDistanceKm);
        viewModel.applyFilters(criteria);
        dismiss();
    }

    @Nullable
    private String errorMessageFor(@NonNull PriceError error) {
        switch (error) {
            case INVALID_NUMBER:
                return getString(R.string.filter_error_invalid_number);
            case NEGATIVE:
                return getString(R.string.filter_error_negative_price);
            case MIN_GREATER_THAN_MAX:
                return getString(R.string.filter_error_min_greater_than_max);
            case NONE:
            default:
                return null;
        }
    }

    @Nullable
    private Double getSelectedMinRating() {
        int checkedId = binding.chipGroupRating.getCheckedChipId();
        if (checkedId == R.id.chip_rating_3_5) {
            return 3.5;
        }
        if (checkedId == R.id.chip_rating_4_0) {
            return 4.0;
        }
        if (checkedId == R.id.chip_rating_4_5) {
            return 4.5;
        }
        return null;
    }

    @Nullable
    private Double getSelectedMaxDistanceKm() {
        int checkedId = binding.chipGroupDistance.getCheckedChipId();
        if (checkedId == R.id.chip_distance_1km) {
            return 1.0;
        }
        if (checkedId == R.id.chip_distance_3km) {
            return 3.0;
        }
        if (checkedId == R.id.chip_distance_5km) {
            return 5.0;
        }
        return null;
    }

    /**
     * Hàm thuần Java kiểm tra và phân tích 2 ô giá (min, max) để viết unit test JUnit.
     */
    @NonNull
    public static PriceParseResult validatePriceInputs(
            @Nullable String minRaw,
            @Nullable String maxRaw) {
        SingleParseResult minParsed = parseSingleBound(minRaw);
        SingleParseResult maxParsed = parseSingleBound(maxRaw);

        if (minParsed.error != PriceError.NONE || maxParsed.error != PriceError.NONE) {
            PriceError firstError = minParsed.error != PriceError.NONE
                    ? minParsed.error : maxParsed.error;
            return new PriceParseResult(null, null, firstError, minParsed.error, maxParsed.error);
        }

        if (minParsed.value != null && maxParsed.value != null
                && minParsed.value > maxParsed.value) {
            return new PriceParseResult(
                    null,
                    null,
                    PriceError.MIN_GREATER_THAN_MAX,
                    PriceError.MIN_GREATER_THAN_MAX,
                    PriceError.NONE);
        }

        return new PriceParseResult(
                minParsed.value, maxParsed.value, PriceError.NONE, PriceError.NONE, PriceError.NONE);
    }

    @NonNull
    private static SingleParseResult parseSingleBound(@Nullable String raw) {
        if (raw == null) {
            return new SingleParseResult(null, PriceError.NONE);
        }
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) {
            return new SingleParseResult(null, PriceError.NONE);
        }
        try {
            int value = Integer.parseInt(trimmed);
            if (value < 0) {
                return new SingleParseResult(null, PriceError.NEGATIVE);
            }
            return new SingleParseResult(value, PriceError.NONE);
        } catch (NumberFormatException e) {
            return new SingleParseResult(null, PriceError.INVALID_NUMBER);
        }
    }

    private static final class SingleParseResult {
        @Nullable
        final Integer value;
        @NonNull
        final PriceError error;

        SingleParseResult(@Nullable Integer value, @NonNull PriceError error) {
            this.value = value;
            this.error = error;
        }
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }
}

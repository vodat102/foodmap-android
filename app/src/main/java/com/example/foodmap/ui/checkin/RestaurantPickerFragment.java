package com.example.foodmap.ui.checkin;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;
import androidx.lifecycle.ViewModelProvider;

import com.example.foodmap.data.repository.RestaurantWithDistance;
import com.example.foodmap.databinding.BottomSheetPickRestaurantBinding;
import com.example.foodmap.util.TextNormalizer;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Bảng chọn quán cho check-in. Dùng chung {@link CheckInViewModel} với màn Chụp Check-in. */
public class RestaurantPickerFragment extends BottomSheetDialogFragment {
    static final String TAG = "RestaurantPickerFragment";

    private BottomSheetPickRestaurantBinding binding;
    private RestaurantPickerAdapter adapter;
    @NonNull
    private List<RestaurantWithDistance> restaurants = Collections.emptyList();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = BottomSheetPickRestaurantBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        CheckInViewModel viewModel =
                new ViewModelProvider(requireParentFragment()).get(CheckInViewModel.class);

        adapter = new RestaurantPickerAdapter(restaurant -> {
            viewModel.pickRestaurant(restaurant);
            dismiss();
        });
        binding.rvRestaurants.setAdapter(adapter);
        binding.btnNoRestaurant.setOnClickListener(v -> {
            viewModel.pickRestaurant(null);
            dismiss();
        });
        binding.etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence text, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence text, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable text) {
                // Đổi từ khóa thì xem từ kết quả đầu tiên.
                renderRestaurants(true);
            }
        });

        viewModel.getRestaurants().observe(getViewLifecycleOwner(), result -> {
            if (result.getData() != null) {
                restaurants = result.getData();
                // Đang ở đầu danh sách mà vị trí về thì vẫn ở đầu, để thấy quán gần nhất.
                renderRestaurants(adapter.getItemCount() > 0
                        && !binding.rvRestaurants.canScrollVertically(-1));
            }
        });
        viewModel.getStatus().observe(getViewLifecycleOwner(), status -> {
            if (status != CheckInViewModel.CaptureStatus.REVIEW) {
                // Android tắt app ở nền rồi mở lại: bảng được khôi phục nhưng ảnh không còn.
                dismiss();
            }
        });
    }

    @Override
    public void onStart() {
        super.onStart();
        if (getDialog() instanceof BottomSheetDialog) {
            BottomSheetBehavior<?> behavior = ((BottomSheetDialog) getDialog()).getBehavior();
            behavior.setSkipCollapsed(true);
            behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
        }
    }

    private void renderRestaurants(boolean scrollToTop) {
        Editable keyword = binding.etSearch.getText();
        List<RestaurantWithDistance> matches =
                filterByName(restaurants, keyword == null ? "" : keyword.toString());
        binding.tvNoResult.setVisibility(matches.isEmpty() ? View.VISIBLE : View.GONE);
        adapter.submitList(matches, () -> {
            if (scrollToTop && binding != null) {
                binding.rvRestaurants.scrollToPosition(0);
            }
        });
    }

    /** Tìm theo tên quán, không phân biệt dấu và hoa thường; giữ nguyên thứ tự. */
    @VisibleForTesting
    @NonNull
    static List<RestaurantWithDistance> filterByName(
            @NonNull List<RestaurantWithDistance> restaurants, @NonNull String keyword) {
        String normalized = TextNormalizer.normalize(keyword);
        if (normalized.isEmpty()) {
            return restaurants;
        }
        List<RestaurantWithDistance> matches = new ArrayList<>();
        for (RestaurantWithDistance item : restaurants) {
            if (item.getRestaurant().getNameNormalized().contains(normalized)) {
                matches.add(item);
            }
        }
        return matches;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
        adapter = null;
    }
}

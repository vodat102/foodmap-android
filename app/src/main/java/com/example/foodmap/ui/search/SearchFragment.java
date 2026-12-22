package com.example.foodmap.ui.search;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.foodmap.MainActivity;
import com.example.foodmap.databinding.FragmentSearchBinding;
import com.example.foodmap.ui.restaurant.RestaurantDetailFragment;

public class SearchFragment extends Fragment {
    private FragmentSearchBinding binding;//để truy cập trực tiếp các view như binding.toolbar, binding.btnOpenDetail mà không sợ gõ sai ID hay lỗi ép kiểu.

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, //hàm onCreateView là để nạp giao diện, inflater: Công cụ đọc file XML và dựng cây View,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentSearchBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {//hàm onViewCrated: sau khi create hoàn tất thì gắn sự kiện cho các nút
        super.onViewCreated(view, savedInstanceState);
        binding.toolbar.setNavigationOnClickListener(v ->
                requireActivity().getOnBackPressedDispatcher().onBackPressed());
        binding.btnOpenDetail.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openSubScreen(RestaurantDetailFragment.newInstance(1L));
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}

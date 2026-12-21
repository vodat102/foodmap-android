package com.example.foodmap.ui.home;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.foodmap.MainActivity;
import com.example.foodmap.databinding.FragmentHomeBinding;
import com.example.foodmap.ui.checkin.CheckInCameraFragment;
import com.example.foodmap.ui.restaurant.RestaurantDetailFragment;
import com.example.foodmap.ui.search.SearchFragment;

public class HomeFragment extends Fragment {
    private FragmentHomeBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding.btnOpenSearch.setOnClickListener(v -> navigateTo(new SearchFragment()));
        binding.btnOpenDetail.setOnClickListener(v -> navigateTo(RestaurantDetailFragment.newInstance(1L)));
        binding.btnOpenCheckin.setOnClickListener(v -> navigateTo(new CheckInCameraFragment()));
    }

    private void navigateTo(@NonNull Fragment fragment) {
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).openSubScreen(fragment);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}

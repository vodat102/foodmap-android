package com.example.foodmap.ui.favorite;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.foodmap.MainActivity;
import com.example.foodmap.R;
import com.example.foodmap.data.local.entity.Restaurant;
import com.example.foodmap.databinding.FragmentFavoriteBinding;
import com.example.foodmap.ui.restaurant.RestaurantDetailFragment;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

public class FavoriteFragment extends Fragment {
    private FragmentFavoriteBinding binding;
    private FavoriteViewModel viewModel;
    private FavoriteAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentFavoriteBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this).get(FavoriteViewModel.class);
        adapter = new FavoriteAdapter(new FavoriteAdapter.OnFavoriteClickListener() {
            @Override
            public void onItemClick(@NonNull Restaurant restaurant) {
                if (getActivity() instanceof MainActivity mainActivity) {
                    mainActivity.openSubScreen(RestaurantDetailFragment.newInstance(restaurant.getId()));
                }
            }

            @Override
            public void onRemoveClick(@NonNull Restaurant restaurant) {
                new MaterialAlertDialogBuilder(requireContext())
                        .setTitle(R.string.favorite_remove_dialog_title)
                        .setMessage(R.string.favorite_remove_dialog_message)
                        .setNegativeButton(R.string.favorite_cancel, null)
                        .setPositiveButton(R.string.favorite_remove_confirm, (dialog, which) -> {
                            viewModel.removeFavorite(restaurant.getId());
                            if (binding != null) {
                                Snackbar.make(binding.getRoot(), R.string.favorite_removed_msg, Snackbar.LENGTH_SHORT).show();
                            }
                        })
                        .show();
            }
        });
        binding.rvFavorites.setAdapter(adapter);

        viewModel.getFavoriteRestaurants().observe(getViewLifecycleOwner(), restaurants -> {
            if (binding == null) return;
            boolean isEmpty = restaurants == null || restaurants.isEmpty();
            binding.layoutEmpty.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
            binding.rvFavorites.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
            adapter.submitList(restaurants);
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
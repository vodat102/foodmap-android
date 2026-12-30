package com.example.foodmap.ui.checkin;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.foodmap.data.local.entity.Restaurant;
import com.example.foodmap.data.repository.RestaurantWithDistance;
import com.example.foodmap.databinding.ItemPickRestaurantBinding;
import com.example.foodmap.ui.restaurant.RestaurantFormatters;

import java.util.Objects;

/** Danh sách quán trong bảng chọn quán của check-in. */
class RestaurantPickerAdapter
        extends ListAdapter<RestaurantWithDistance, RestaurantPickerAdapter.ViewHolder> {
    interface OnRestaurantClickListener {
        void onRestaurantClick(@NonNull RestaurantWithDistance restaurant);
    }

    private static final DiffUtil.ItemCallback<RestaurantWithDistance> DIFF_CALLBACK =
            new DiffUtil.ItemCallback<>() {
                @Override
                public boolean areItemsTheSame(@NonNull RestaurantWithDistance oldItem,
                                               @NonNull RestaurantWithDistance newItem) {
                    return oldItem.getRestaurant().getId() == newItem.getRestaurant().getId();
                }

                @Override
                public boolean areContentsTheSame(@NonNull RestaurantWithDistance oldItem,
                                                  @NonNull RestaurantWithDistance newItem) {
                    return oldItem.getRestaurant().getName().equals(newItem.getRestaurant().getName())
                            && oldItem.getRestaurant().getAddress()
                                    .equals(newItem.getRestaurant().getAddress())
                            && Objects.equals(oldItem.getDistanceKm(), newItem.getDistanceKm());
                }
            };

    private final OnRestaurantClickListener listener;

    RestaurantPickerAdapter(@NonNull OnRestaurantClickListener listener) {
        super(DIFF_CALLBACK);
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(ItemPickRestaurantBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(getItem(position), listener);
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemPickRestaurantBinding binding;

        ViewHolder(@NonNull ItemPickRestaurantBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(@NonNull RestaurantWithDistance item, @NonNull OnRestaurantClickListener listener) {
            Restaurant restaurant = item.getRestaurant();
            Double distanceKm = item.getDistanceKm();
            binding.tvName.setText(restaurant.getName());
            binding.tvAddress.setText(restaurant.getAddress());
            binding.tvDistance.setVisibility(distanceKm != null ? View.VISIBLE : View.GONE);
            if (distanceKm != null) {
                binding.tvDistance.setText(RestaurantFormatters.formatDistance(distanceKm));
            }
            itemView.setOnClickListener(v -> listener.onRestaurantClick(item));
        }
    }
}

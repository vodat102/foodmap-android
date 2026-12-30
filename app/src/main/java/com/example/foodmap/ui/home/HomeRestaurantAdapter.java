package com.example.foodmap.ui.home;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.foodmap.data.local.entity.Restaurant;
import com.example.foodmap.data.repository.RestaurantWithDistance;
import com.example.foodmap.databinding.ItemHomeRestaurantBinding;
import com.example.foodmap.ui.restaurant.AssetImageLoader;
import com.example.foodmap.ui.restaurant.RestaurantFormatters;

import java.util.Objects;

public class HomeRestaurantAdapter
        extends ListAdapter<RestaurantWithDistance, HomeRestaurantAdapter.RestaurantViewHolder> {

    public interface OnRestaurantClickListener {
        void onRestaurantClick(@NonNull Restaurant restaurant);
    }

    private final OnRestaurantClickListener listener;

    private static final DiffUtil.ItemCallback<RestaurantWithDistance> DIFF_CALLBACK =
            new DiffUtil.ItemCallback<>() {
                @Override
                public boolean areItemsTheSame(
                        @NonNull RestaurantWithDistance oldItem,
                        @NonNull RestaurantWithDistance newItem) {
                    return oldItem.getRestaurant().getId() == newItem.getRestaurant().getId();
                }

                @Override
                public boolean areContentsTheSame(
                        @NonNull RestaurantWithDistance oldItem,
                        @NonNull RestaurantWithDistance newItem) {
                    Restaurant o = oldItem.getRestaurant();
                    Restaurant n = newItem.getRestaurant();
                    return o.getPriceMin() == n.getPriceMin()
                            && o.getPriceMax() == n.getPriceMax()
                            && Double.compare(o.getRating(), n.getRating()) == 0
                            && Objects.equals(o.getName(), n.getName())
                            && Objects.equals(o.getAddress(), n.getAddress())
                            && Objects.equals(o.getImageName(), n.getImageName())
                            && Objects.equals(oldItem.getDistanceKm(), newItem.getDistanceKm());
                }
            };

    public HomeRestaurantAdapter(@NonNull OnRestaurantClickListener listener) {
        super(DIFF_CALLBACK);
        this.listener = listener;
    }

    @NonNull
    @Override
    public RestaurantViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemHomeRestaurantBinding binding = ItemHomeRestaurantBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new RestaurantViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull RestaurantViewHolder holder, int position) {
        holder.bind(getItem(position));
    }

    class RestaurantViewHolder extends RecyclerView.ViewHolder {
        private final ItemHomeRestaurantBinding binding;

        RestaurantViewHolder(@NonNull ItemHomeRestaurantBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
            binding.getRoot().setOnClickListener(v -> {
                int pos = getBindingAdapterPosition();
                if (pos != RecyclerView.NO_POSITION) {
                    listener.onRestaurantClick(getItem(pos).getRestaurant());
                }
            });
        }

        void bind(@NonNull RestaurantWithDistance item) {
            Restaurant r = item.getRestaurant();

            binding.tvRestaurantName.setText(r.getName());
            binding.tvAddress.setText(r.getAddress());
            AssetImageLoader.loadThumbnail(binding.ivRestaurant, r.getImageName());

            binding.tvPrice.setText(
                    RestaurantFormatters.formatPriceRange(r.getPriceMin(), r.getPriceMax()));
            binding.tvRating.setText(RestaurantFormatters.formatRating(r.getRating()));

            // S3-09: chỉ hiện khoảng cách khi có tọa độ thật; null -> ẩn
            Double distanceKm = item.getDistanceKm();
            if (distanceKm != null) {
                binding.tvDistance.setVisibility(View.VISIBLE);
                binding.tvDistance.setText(RestaurantFormatters.formatDistance(distanceKm));
            } else {
                binding.tvDistance.setVisibility(View.GONE);
            }
        }
    }
}
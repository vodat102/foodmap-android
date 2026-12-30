package com.example.foodmap.ui.favorite;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.foodmap.R;
import com.example.foodmap.data.local.entity.Restaurant;
import com.example.foodmap.databinding.ItemFavoriteRestaurantBinding;
import com.example.foodmap.ui.restaurant.AssetImageLoader;
import com.example.foodmap.ui.restaurant.RestaurantFormatters;

import java.util.Objects;

public class FavoriteAdapter extends ListAdapter<Restaurant, FavoriteAdapter.ViewHolder> {

    public interface OnFavoriteClickListener {
        void onItemClick(@NonNull Restaurant restaurant);
        void onRemoveClick(@NonNull Restaurant restaurant);
    }

    private final OnFavoriteClickListener listener;

    public FavoriteAdapter(@NonNull OnFavoriteClickListener listener) {
        super(DIFF_CALLBACK);
        this.listener = listener;
    }

    private static final DiffUtil.ItemCallback<Restaurant> DIFF_CALLBACK =
            new DiffUtil.ItemCallback<>() {
                @Override
                public boolean areItemsTheSame(@NonNull Restaurant oldItem, @NonNull Restaurant newItem) {
                    return oldItem.getId() == newItem.getId();
                }

                @Override
                public boolean areContentsTheSame(@NonNull Restaurant oldItem, @NonNull Restaurant newItem) {
                    return Objects.equals(oldItem.getName(), newItem.getName())
                            && Objects.equals(oldItem.getAddress(), newItem.getAddress())
                            && Objects.equals(oldItem.getImageName(), newItem.getImageName())
                            && Double.compare(oldItem.getRating(), newItem.getRating()) == 0;
                }
            };

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemFavoriteRestaurantBinding binding = ItemFavoriteRestaurantBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(getItem(position), listener);
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemFavoriteRestaurantBinding binding;

        ViewHolder(@NonNull ItemFavoriteRestaurantBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(@NonNull Restaurant item, @NonNull OnFavoriteClickListener listener) {
            binding.tvName.setText(item.getName());
            binding.tvAddress.setText(item.getAddress());
            AssetImageLoader.loadThumbnail(binding.ivRestaurant, item.getImageName());
            binding.tvRating.setText(itemView.getContext().getString(
                    R.string.detail_rating_format,
                    RestaurantFormatters.formatRating(item.getRating())));

            binding.getRoot().setOnClickListener(v -> listener.onItemClick(item));
            binding.btnRemoveFavorite.setOnClickListener(v -> listener.onRemoveClick(item));
        }
    }
}
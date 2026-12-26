package com.example.foodmap.ui.search;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.foodmap.R;
import com.example.foodmap.databinding.ItemSearchResultBinding;
import com.example.foodmap.ui.restaurant.AssetImageLoader;

import java.text.NumberFormat;
import java.util.Locale;

public class SearchResultAdapter extends ListAdapter<SearchResultItem, SearchResultAdapter.ViewHolder> {

    public interface OnItemClickListener {
        void onItemClick(long restaurantId);
    }

    private static final int THUMBNAIL_MAX_PX = 240;

    private static final DiffUtil.ItemCallback<SearchResultItem> DIFF_CALLBACK =
            new DiffUtil.ItemCallback<>() {
                @Override
                public boolean areItemsTheSame(@NonNull SearchResultItem oldItem,
                                               @NonNull SearchResultItem newItem) {
                    return oldItem.getRestaurantId() == newItem.getRestaurantId();
                }

                @Override
                public boolean areContentsTheSame(@NonNull SearchResultItem oldItem,
                                                  @NonNull SearchResultItem newItem) {
                    return oldItem.equals(newItem);
                }
            };

    private final OnItemClickListener listener;
    private final NumberFormat numberFormat =
            NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN"));

    public SearchResultAdapter(@NonNull OnItemClickListener listener) {
        super(DIFF_CALLBACK);
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemSearchResultBinding binding = ItemSearchResultBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(getItem(position));
    }

    class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemSearchResultBinding binding;

        ViewHolder(@NonNull ItemSearchResultBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
            binding.getRoot().setOnClickListener(v -> {
                int pos = getBindingAdapterPosition();
                if (pos != RecyclerView.NO_POSITION) {
                    listener.onItemClick(getItem(pos).getRestaurantId());
                }
            });
        }

        void bind(@NonNull SearchResultItem item) {
            Context context = binding.getRoot().getContext();
            binding.tvRestaurantName.setText(item.getRestaurantName());
            binding.tvAddress.setText(item.getAddress());
            binding.tvRating.setText(
                    context.getString(R.string.search_rating_format, item.getRating()));

            if (item.getMatchedFoods().isEmpty()) {
                binding.tvMatchedFoods.setVisibility(View.GONE);
            } else {
                binding.tvMatchedFoods.setVisibility(View.VISIBLE);
                binding.tvMatchedFoods.setText(context.getString(
                        R.string.search_matched_foods, item.getMatchedFoods()));
            }

            binding.tvPriceRange.setText(context.getString(
                    R.string.search_price_range,
                    numberFormat.format(item.getPriceMin()),
                    numberFormat.format(item.getPriceMax())));

            if (item.getDistanceKm() != null) {
                binding.tvDistance.setVisibility(View.VISIBLE);
                binding.tvDistance.setText(
                        context.getString(R.string.search_distance_km, item.getDistanceKm()));
            } else {
                binding.tvDistance.setVisibility(View.GONE);
            }

            AssetImageLoader.load(
                    binding.ivThumbnail,
                    item.getImageName(),
                    R.drawable.bg_restaurant_placeholder,
                    THUMBNAIL_MAX_PX,
                    THUMBNAIL_MAX_PX);
        }
    }
}

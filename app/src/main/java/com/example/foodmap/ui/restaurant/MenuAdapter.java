package com.example.foodmap.ui.restaurant;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.foodmap.data.repository.RestaurantDetail;
import com.example.foodmap.databinding.ItemMenuFoodBinding;

import java.util.Objects;

/**
 * Adapter hiển thị danh sách món ăn và giá tại quán trong màn Chi tiết quán (S2-05).
 */
public class MenuAdapter extends ListAdapter<RestaurantDetail.MenuItem, MenuAdapter.ViewHolder> {

    private static final DiffUtil.ItemCallback<RestaurantDetail.MenuItem> DIFF_CALLBACK =
            new DiffUtil.ItemCallback<>() {
                @Override
                public boolean areItemsTheSame(
                        @NonNull RestaurantDetail.MenuItem oldItem,
                        @NonNull RestaurantDetail.MenuItem newItem) {
                    return oldItem.getFoodId() == newItem.getFoodId();
                }

                @Override
                public boolean areContentsTheSame(
                        @NonNull RestaurantDetail.MenuItem oldItem,
                        @NonNull RestaurantDetail.MenuItem newItem) {
                    return oldItem.getFoodId() == newItem.getFoodId()
                            && oldItem.getPrice() == newItem.getPrice()
                            && Objects.equals(oldItem.getFoodName(), newItem.getFoodName())
                            && Objects.equals(oldItem.getCategory(), newItem.getCategory());
                }
            };

    public MenuAdapter() {
        super(DIFF_CALLBACK);
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemMenuFoodBinding binding = ItemMenuFoodBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(getItem(position));
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemMenuFoodBinding binding;

        ViewHolder(@NonNull ItemMenuFoodBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(@NonNull RestaurantDetail.MenuItem item) {
            binding.tvFoodName.setText(item.getFoodName());
            binding.tvFoodCategory.setText(item.getCategory());
            binding.tvFoodPrice.setText(RestaurantFormatters.formatVnd(item.getPrice()));
        }
    }
}

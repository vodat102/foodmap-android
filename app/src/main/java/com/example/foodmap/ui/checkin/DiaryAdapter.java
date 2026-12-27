package com.example.foodmap.ui.checkin;

import android.graphics.Bitmap;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.foodmap.R;
import com.example.foodmap.data.local.entity.CheckIn;
import com.example.foodmap.data.repository.CheckInWithRestaurant;
import com.example.foodmap.databinding.ItemCheckInBinding;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Objects;

/** Danh sách check-in trong Nhật ký. */
class DiaryAdapter extends ListAdapter<CheckInWithRestaurant, DiaryAdapter.ViewHolder> {
    private static final String CAPTURED_AT_PATTERN = "dd/MM/yyyy • HH:mm";

    private static final DiffUtil.ItemCallback<CheckInWithRestaurant> DIFF_CALLBACK =
            new DiffUtil.ItemCallback<>() {
                @Override
                public boolean areItemsTheSame(@NonNull CheckInWithRestaurant oldItem,
                                               @NonNull CheckInWithRestaurant newItem) {
                    return oldItem.getCheckIn().getId() == newItem.getCheckIn().getId();
                }

                @Override
                public boolean areContentsTheSame(@NonNull CheckInWithRestaurant oldItem,
                                                  @NonNull CheckInWithRestaurant newItem) {
                    // Ảnh và giờ chụp không sửa được nên không cần so.
                    return oldItem.getCheckIn().getRating() == newItem.getCheckIn().getRating()
                            && Objects.equals(oldItem.getCheckIn().getCaption(),
                                    newItem.getCheckIn().getCaption())
                            && Objects.equals(oldItem.getRestaurantName(), newItem.getRestaurantName());
                }
            };

    interface OnMoreClickListener {
        /** @param anchor nút ⋮ vừa bấm, để menu mở ngay cạnh nút */
        void onMoreClick(@NonNull View anchor, @NonNull CheckIn checkIn);
    }

    private final DiaryPhotoLoader photoLoader;
    private final OnMoreClickListener onMoreClickListener;
    private final SimpleDateFormat dateFormat =
            new SimpleDateFormat(CAPTURED_AT_PATTERN, Locale.getDefault());

    DiaryAdapter(@NonNull DiaryPhotoLoader photoLoader,
                 @NonNull OnMoreClickListener onMoreClickListener) {
        super(DIFF_CALLBACK);
        this.photoLoader = photoLoader;
        this.onMoreClickListener = onMoreClickListener;
        // Dữ liệu đến sau khi xoay màn hình: chờ có dữ liệu rồi mới cuộn về chỗ cũ.
        setStateRestorationPolicy(StateRestorationPolicy.PREVENT_WHEN_EMPTY);
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(ItemCheckInBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(getItem(position));
    }

    @Override
    public void onViewRecycled(@NonNull ViewHolder holder) {
        holder.clearPhoto();
    }

    class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemCheckInBinding binding;
        @Nullable
        private DiaryPhotoLoader.Request photoRequest;

        ViewHolder(@NonNull ItemCheckInBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(@NonNull CheckInWithRestaurant item) {
            CheckIn checkIn = item.getCheckIn();
            if (item.getRestaurantName() != null) {
                binding.tvRestaurantName.setText(item.getRestaurantName());
            } else {
                binding.tvRestaurantName.setText(R.string.diary_no_restaurant);
            }
            binding.ratingBar.setRating(checkIn.getRating());
            binding.tvCaption.setText(checkIn.getCaption());
            binding.tvCaption.setVisibility(checkIn.getCaption() != null ? View.VISIBLE : View.GONE);
            binding.tvCapturedAt.setText(dateFormat.format(new Date(checkIn.getCapturedAt())));
            binding.btnMore.setOnClickListener(v -> onMoreClickListener.onMoreClick(v, checkIn));
            bindPhoto(checkIn.getPhotoPath());
        }

        private void bindPhoto(@NonNull String path) {
            // RecyclerView dùng lại thẻ: bỏ ảnh và lần tải của check-in trước.
            clearPhoto();
            Bitmap cached = photoLoader.getCached(path);
            if (cached != null) {
                showPhoto(cached);
                return;
            }
            // Ảnh tỉ lệ 4:3 bị cắt thành ô vuông, nên cạnh dài phải gấp 4/3 ô thì cạnh ngắn mới đủ nét.
            int maxSide = binding.ivPhoto.getLayoutParams().width * 4 / 3;
            photoRequest = photoLoader.load(path, maxSide, this::showPhoto);
        }

        private void showPhoto(@Nullable Bitmap photo) {
            photoRequest = null;
            if (photo != null) {
                binding.ivPhoto.setScaleType(ImageView.ScaleType.CENTER_CROP);
                binding.ivPhoto.setImageBitmap(photo);
            } else {
                binding.ivPhoto.setScaleType(ImageView.ScaleType.CENTER);
                binding.ivPhoto.setImageResource(R.drawable.ic_diary);
            }
        }

        void clearPhoto() {
            if (photoRequest != null) {
                photoRequest.cancel();
                photoRequest = null;
            }
            binding.ivPhoto.setImageDrawable(null);
        }
    }
}

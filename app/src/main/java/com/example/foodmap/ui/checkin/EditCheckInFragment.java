package com.example.foodmap.ui.checkin;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.example.foodmap.R;
import com.example.foodmap.data.local.entity.CheckIn;
import com.example.foodmap.databinding.BottomSheetEditCheckInBinding;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

/** Sửa caption và số sao của một check-in. Ảnh, vị trí và giờ chụp không sửa được (spec 6.1). */
public class EditCheckInFragment extends BottomSheetDialogFragment {
    static final String TAG = "EditCheckInFragment";

    private static final String ARG_CHECK_IN_ID = "check_in_id";
    private static final String ARG_CAPTION = "caption";
    private static final String ARG_RATING = "rating";

    private BottomSheetEditCheckInBinding binding;
    private EditCheckInViewModel viewModel;

    @NonNull
    static EditCheckInFragment newInstance(@NonNull CheckIn checkIn) {
        Bundle args = new Bundle();
        args.putLong(ARG_CHECK_IN_ID, checkIn.getId());
        args.putString(ARG_CAPTION, checkIn.getCaption());
        args.putInt(ARG_RATING, checkIn.getRating());
        EditCheckInFragment fragment = new EditCheckInFragment();
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = BottomSheetEditCheckInBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(EditCheckInViewModel.class);
        openFully();
        if (savedInstanceState == null) {
            // Chỉ điền lần đầu. Khi xoay màn hình, Android tự trả lại nội dung đang sửa dở.
            binding.etCaption.setText(requireArguments().getString(ARG_CAPTION));
            binding.ratingBar.setRating(requireArguments().getInt(ARG_RATING));
        }
        setupForm();
        observeViewModel();
    }

    /** Mở hết cỡ ngay, để nút Lưu không bị khuất khi màn hình nằm ngang. */
    private void openFully() {
        BottomSheetBehavior<?> behavior = ((BottomSheetDialog) requireDialog()).getBehavior();
        behavior.setSkipCollapsed(true);
        behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
    }

    private void setupForm() {
        binding.tilCaption.setCounterMaxLength(CheckInValidator.MAX_CAPTION_LENGTH);
        binding.etCaption.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence text, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence text, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable text) {
                viewModel.onCaptionChanged(text.toString());
            }
        });
        binding.ratingBar.setOnRatingBarChangeListener((ratingBar, rating, fromUser) ->
                viewModel.onRatingChanged(Math.round(rating)));
        binding.btnSave.setOnClickListener(v -> {
            Editable caption = binding.etCaption.getText();
            viewModel.save(requireArguments().getLong(ARG_CHECK_IN_ID),
                    caption == null ? "" : caption.toString(),
                    Math.round(binding.ratingBar.getRating()));
        });
    }

    private void observeViewModel() {
        viewModel.getStatus().observe(getViewLifecycleOwner(), this::renderStatus);
        viewModel.getCaptionError().observe(getViewLifecycleOwner(), hasError ->
                binding.tilCaption.setError(hasError
                        ? getString(R.string.error_check_in_caption_too_long,
                                CheckInValidator.MAX_CAPTION_LENGTH)
                        : null));
        viewModel.getRatingError().observe(getViewLifecycleOwner(), hasError ->
                binding.tvRatingError.setVisibility(hasError ? View.VISIBLE : View.GONE));
        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), messageRes -> {
            if (messageRes != null) {
                Toast.makeText(requireContext(), messageRes, Toast.LENGTH_LONG).show();
                viewModel.onErrorShown();
            }
        });
    }

    private void renderStatus(@NonNull EditCheckInViewModel.Status status) {
        if (status == EditCheckInViewModel.Status.SAVED) {
            Toast.makeText(requireContext(), R.string.diary_check_in_updated, Toast.LENGTH_SHORT).show();
            dismiss();
            return;
        }
        boolean editable = status == EditCheckInViewModel.Status.EDITING;
        binding.tilCaption.setEnabled(editable);
        binding.ratingBar.setIsIndicator(!editable);
        binding.btnSave.setEnabled(editable);
        // Đang lưu mà đóng bảng thì không còn chỗ báo nếu lưu lỗi.
        setCancelable(editable);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}

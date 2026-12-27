package com.example.foodmap.ui.checkin;

import android.app.Dialog;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.foodmap.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * Hỏi lại trước khi xóa check-in. Là {@link DialogFragment} nên xoay màn hình không làm mất hộp thoại.
 *
 * <p>Phải mở bằng {@code getChildFragmentManager()} của {@link DiaryFragment}: hộp thoại đóng ngay
 * khi bấm Xóa, nên việc xóa do {@link DiaryViewModel} thực hiện và báo kết quả.
 */
public class DeleteCheckInDialogFragment extends DialogFragment {
    static final String TAG = "DeleteCheckInDialogFragment";

    private static final String ARG_CHECK_IN_ID = "check_in_id";

    @NonNull
    static DeleteCheckInDialogFragment newInstance(long checkInId) {
        Bundle args = new Bundle();
        args.putLong(ARG_CHECK_IN_ID, checkInId);
        DeleteCheckInDialogFragment fragment = new DeleteCheckInDialogFragment();
        fragment.setArguments(args);
        return fragment;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        return new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.diary_delete_title)
                .setMessage(R.string.diary_delete_message)
                .setNegativeButton(R.string.diary_delete_cancel, null)
                .setPositiveButton(R.string.diary_action_delete, (dialog, which) ->
                        new ViewModelProvider(requireParentFragment()).get(DiaryViewModel.class)
                                .deleteCheckIn(requireArguments().getLong(ARG_CHECK_IN_ID)))
                .create();
    }
}

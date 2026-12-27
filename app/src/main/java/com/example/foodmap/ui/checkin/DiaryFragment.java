package com.example.foodmap.ui.checkin;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.PopupMenu;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.foodmap.R;
import com.example.foodmap.data.local.entity.CheckIn;
import com.example.foodmap.data.repository.CheckInWithRestaurant;
import com.example.foodmap.databinding.FragmentDiaryBinding;
import com.example.foodmap.util.Resource;

import java.util.List;

/** Nhật ký ăn uống: các check-in đã lưu, mới nhất lên đầu. */
public class DiaryFragment extends Fragment {
    private FragmentDiaryBinding binding;
    private DiaryAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentDiaryBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        DiaryViewModel viewModel = new ViewModelProvider(this).get(DiaryViewModel.class);
        adapter = new DiaryAdapter(viewModel.getPhotoLoader(), this::showCheckInMenu);
        binding.rvDiary.setAdapter(adapter);
        viewModel.getDiary().observe(getViewLifecycleOwner(), this::renderDiary);
        viewModel.getMessage().observe(getViewLifecycleOwner(), messageRes -> {
            if (messageRes != null) {
                Toast.makeText(requireContext(), messageRes, Toast.LENGTH_SHORT).show();
                viewModel.onMessageShown();
            }
        });
    }

    private void showCheckInMenu(@NonNull View anchor, @NonNull CheckIn checkIn) {
        PopupMenu menu = new PopupMenu(requireContext(), anchor);
        menu.inflate(R.menu.menu_check_in);
        menu.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_edit_check_in) {
                EditCheckInFragment.newInstance(checkIn)
                        .show(getChildFragmentManager(), EditCheckInFragment.TAG);
                return true;
            }
            if (item.getItemId() == R.id.action_delete_check_in) {
                DeleteCheckInDialogFragment.newInstance(checkIn.getId())
                        .show(getChildFragmentManager(), DeleteCheckInDialogFragment.TAG);
                return true;
            }
            return false;
        });
        menu.show();
    }

    private void renderDiary(@NonNull Resource<List<CheckInWithRestaurant>> diary) {
        List<CheckInWithRestaurant> checkIns = diary.getData();
        if (checkIns == null) {
            // Đang đọc: chưa biết có check-in hay không nên chưa hiện trạng thái rỗng.
            return;
        }
        binding.layoutEmpty.setVisibility(checkIns.isEmpty() ? View.VISIBLE : View.GONE);
        binding.rvDiary.setVisibility(checkIns.isEmpty() ? View.GONE : View.VISIBLE);
        adapter.submitList(checkIns);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        // Gỡ adapter để hủy các ảnh đang tải cho giao diện này.
        binding.rvDiary.setAdapter(null);
        adapter = null;
        binding = null;
    }
}

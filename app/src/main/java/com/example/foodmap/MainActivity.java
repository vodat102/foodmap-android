package com.example.foodmap;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.example.foodmap.databinding.ActivityMainBinding;
import com.example.foodmap.ui.diary.DiaryFragment;
import com.example.foodmap.ui.favorite.FavoriteFragment;
import com.example.foodmap.ui.home.HomeFragment;

public class MainActivity extends AppCompatActivity {
    private ActivityMainBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Nếu trên main đã có SeedLoader.seedIfNeeded(this); thì giữ nguyên ở đây

        setupBottomNavigation();
        getSupportFragmentManager().addOnBackStackChangedListener(this::updateBottomNavVisibility);

        if (savedInstanceState == null) {
            replaceRootFragment(new HomeFragment());
        }
        updateBottomNavVisibility();
    }

    private void setupBottomNavigation() {
        binding.bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_home) {
                replaceRootFragment(new HomeFragment());
                return true;
            } else if (itemId == R.id.nav_diary) {
                replaceRootFragment(new DiaryFragment());
                return true;
            } else if (itemId == R.id.nav_favorite) {
                replaceRootFragment(new FavoriteFragment());
                return true;
            }
            return false;
        });

        binding.bottomNavigation.setOnItemReselectedListener(item -> { });
    }

    private void replaceRootFragment(@NonNull Fragment fragment) {
        FragmentManager fm = getSupportFragmentManager();
        if (fm.getBackStackEntryCount() > 0) {
            fm.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
        }
        fm.beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .commit();
    }

    public void openSubScreen(@NonNull Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .addToBackStack(fragment.getClass().getSimpleName())
                .commit();
    }

    public void navigateToRootTab(@IdRes int menuItemId) {
        binding.bottomNavigation.setSelectedItemId(menuItemId);
    }

    private void updateBottomNavVisibility() {
        boolean isSubScreen = getSupportFragmentManager().getBackStackEntryCount() > 0;
        binding.bottomNavigation.setVisibility(isSubScreen ? View.GONE : View.VISIBLE);
    }
}

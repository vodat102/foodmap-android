package com.example.foodmap;

import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.example.foodmap.data.local.SeedLoader;
import com.example.foodmap.databinding.ActivityMainBinding;
import com.example.foodmap.ui.checkin.DiaryFragment;
import com.example.foodmap.ui.favorite.FavoriteFragment;
import com.example.foodmap.ui.home.HomeFragment;

public class MainActivity extends AppCompatActivity {
    private ActivityMainBinding binding;
    private OnBackPressedCallback backToHomeCallback;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        applyWindowInsets();

        SeedLoader.seedIfNeeded(this);

        backToHomeCallback = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                binding.bottomNavigation.setSelectedItemId(R.id.nav_home);
            }
        };
        getOnBackPressedDispatcher().addCallback(this, backToHomeCallback);

        setupBottomNavigation();
        getSupportFragmentManager().addOnBackStackChangedListener(this::updateBottomNavAndBack);

        if (savedInstanceState == null) {
            replaceRootFragment(new HomeFragment());
        }
        updateBottomNavAndBack();
    }

    @Override
    protected void onPostCreate(@Nullable Bundle savedInstanceState) {
        super.onPostCreate(savedInstanceState);
        updateBottomNavAndBack();
    }

    private void applyWindowInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.fragmentContainer, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            boolean isSubScreen = getSupportFragmentManager().getBackStackEntryCount() > 0;
            v.setPadding(systemBars.left, systemBars.top, systemBars.right,
                    isSubScreen ? systemBars.bottom : 0);
            return insets;
        });
    }

    private void setupBottomNavigation() {
        binding.bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_home) {
                replaceRootFragment(new HomeFragment());
                updateBackCallback(itemId);
                return true;
            } else if (itemId == R.id.nav_diary) {
                replaceRootFragment(new DiaryFragment());
                updateBackCallback(itemId);
                return true;
            } else if (itemId == R.id.nav_favorite) {
                replaceRootFragment(new FavoriteFragment());
                updateBackCallback(itemId);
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

    private void updateBottomNavAndBack() {
        boolean isSubScreen = getSupportFragmentManager().getBackStackEntryCount() > 0;
        binding.bottomNavigation.setVisibility(isSubScreen ? View.GONE : View.VISIBLE);
        ViewCompat.requestApplyInsets(binding.fragmentContainer);
        updateBackCallback(binding.bottomNavigation.getSelectedItemId());
    }

    private void updateBackCallback(@IdRes int selectedTabId) {
        boolean isSubScreen = getSupportFragmentManager().getBackStackEntryCount() > 0;
        backToHomeCallback.setEnabled(!isSubScreen && selectedTabId != R.id.nav_home);
    }
}

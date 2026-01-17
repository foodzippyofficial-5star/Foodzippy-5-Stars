package com.cscodetech.eatggy.activity;

import android.content.Intent;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.MenuItem;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.fragment.app.Fragment;

import com.cscodetech.eatggy.R;
import com.cscodetech.eatggy.databinding.ActivityGuestHomeBinding;
import com.cscodetech.eatggy.fragment.GuestHomeFragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class GuestHomeActivity extends AppCompatActivity {

    private ActivityGuestHomeBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // ✅ Edge-to-edge (banner notch ke peeche jayega)
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);

        // ✅ Transparent status bar
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        
        // ✅ Disable status bar contrast enforcement (removes brown/grey overlay on Android 10+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            getWindow().setStatusBarContrastEnforced(false);
        }

        // ✅ Status bar icons WHITE
        new WindowInsetsControllerCompat(getWindow(), getWindow().getDecorView())
                .setAppearanceLightStatusBars(false);

        binding = ActivityGuestHomeBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // ✅ Load default fragment
        loadFragment(new GuestHomeFragment());

        // ✅ Setup bottom navigation
        binding.bottomNavigation.setOnItemSelectedListener(new BottomNavigationView.OnItemSelectedListener() {
            @Override
            public boolean onNavigationItemSelected(@NonNull MenuItem item) {
                Fragment fragment = null;
                int itemId = item.getItemId();

                if (itemId == R.id.nav_home) {
                    startActivity(new Intent(GuestHomeActivity.this, HomeActivity.class));
                    return true;
                } else if (itemId == R.id.nav_dine_in) {
                    startActivity(new Intent(GuestHomeActivity.this, DineInActivity.class));
                    return true;
                } else if (itemId == R.id.nav_zippy) {
                    fragment = new GuestHomeFragment();
                } else if (itemId == R.id.nav_takeaway) {
                    startActivity(new Intent(GuestHomeActivity.this, TakeawayActivity.class));
                    return true;
                }

                return loadFragment(fragment);
            }
        });
    }

    private boolean loadFragment(Fragment fragment) {
        if (fragment != null) {
            getSupportFragmentManager()
                    .beginTransaction().replace(R.id.fragment_container, fragment).commit();
            return true;
        }
        return false;
    }

    @Override
    protected void onResume() {
        super.onResume();
        binding.bottomNavigation.setSelectedItemId(R.id.nav_zippy);
    }
}

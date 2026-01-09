package com.cscodetech.eatggy.activity;

import android.content.Intent;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.Window;
import android.view.WindowManager;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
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
        
        // Set status bar color to #FC6D00
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            Window window = getWindow();
            window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
            window.setStatusBarColor(Color.parseColor("#FC6D00"));
        }
        
        binding = ActivityGuestHomeBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Load default fragment
        loadFragment(new GuestHomeFragment());

        // Setup bottom navigation
        binding.bottomNavigation.setOnItemSelectedListener(new BottomNavigationView.OnItemSelectedListener() {
            @Override
            public boolean onNavigationItemSelected(@NonNull MenuItem item) {
                Fragment fragment = null;
                int itemId = item.getItemId();

                if (itemId == R.id.nav_home) {
                    // Open the main HomeActivity when Food tab is tapped
                    startActivity(new Intent(GuestHomeActivity.this, HomeActivity.class));
                    return true;
                } else if (itemId == R.id.nav_dine_in) {
                    // Open the DineInActivity when the Dine-in tab is tapped
                    startActivity(new Intent(GuestHomeActivity.this, DineInActivity.class));
                    return true;
                } else if (itemId == R.id.nav_zippy) {
                    fragment = new GuestHomeFragment(); // Can be replaced withZippyFragment
                } else if (itemId == R.id.nav_takeaway) {
                    // Open the TakeawayActivity when the Takeaway tab is tapped
                    startActivity(new Intent(GuestHomeActivity.this, TakeawayActivity.class));
                    return true;
                }

                return loadFragment(fragment);
            }
        });
    }

    private boolean loadFragment(Fragment fragment) {
        if (fragment != null) {
            getSupportFragmentManager().beginTransaction().replace(R.id.fragment_container, fragment).commit();
            return true;
        }
        return false;
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Reset bottom navigation to Zippy tab when returning to this activity
        binding.bottomNavigation.setSelectedItemId(R.id.nav_zippy);
    }
}

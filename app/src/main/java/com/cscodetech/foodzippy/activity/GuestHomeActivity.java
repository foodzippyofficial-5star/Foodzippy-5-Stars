package com.cscodetech.foodzippy.activity;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.MenuItem;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.fragment.app.Fragment;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.databinding.ActivityGuestHomeBinding;
import com.cscodetech.foodzippy.fcm.FcmTokenHelper;
import com.cscodetech.foodzippy.fcm.FcmTokenSyncManager;
import com.cscodetech.foodzippy.fragment.GuestHomeFragment;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class GuestHomeActivity extends AppCompatActivity {

    private static final String TAG = "GuestHomeActivity";

    private ActivityGuestHomeBinding binding;
    private SessionManager sessionManager;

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
        sessionManager = new SessionManager(this);

        // Set default selected tab first; listener is attached after initial state setup.
        binding.bottomNavigation.setSelectedItemId(R.id.nav_zippy);

        if (savedInstanceState == null) {
            loadFragment(new GuestHomeFragment());
        }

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
                    Fragment current = getSupportFragmentManager().findFragmentById(R.id.fragment_container);
                    if (current instanceof GuestHomeFragment) {
                        return true;
                    }
                    fragment = new GuestHomeFragment();
                } else if (itemId == R.id.nav_takeaway) {
                    startActivity(new Intent(GuestHomeActivity.this, TakeawayActivity.class));
                    return true;
                }

                return loadFragment(fragment);
            }
        });

        requestNotificationPermissionIfNeeded();
        syncFcmTokenFromGuestHome();
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return;
        }

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED) {
            return;
        }

        ActivityCompat.requestPermissions(this,
                new String[]{Manifest.permission.POST_NOTIFICATIONS},
                202);
    }

    private void syncFcmTokenFromGuestHome() {
        if (!sessionManager.getBooleanData(SessionManager.login)) {
            return;
        }

        FcmTokenHelper.getToken(this, new FcmTokenHelper.TokenCallback() {
            @Override
            public void onTokenSuccess(@NonNull String token) {
                FcmTokenSyncManager.syncTokenIfLoggedIn(getApplicationContext(), token);
            }

            @Override
            public void onTokenFailure(Exception exception) {
                Log.w(TAG, "FCM token fetch failed on guest home", exception);
            }
        });
    }

    private boolean loadFragment(Fragment fragment) {
        if (fragment == null || isFinishing() || isDestroyed()) {
            return false;
        }

        try {
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragment_container, fragment)
                    .commitAllowingStateLoss();
            return true;
        } catch (Exception e) {
            Log.e(TAG, "Fragment load error: " + e.getMessage(), e);
            return false;
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // No-op: keep lifecycle stable and avoid redundant fragment transactions on resume.
    }
}

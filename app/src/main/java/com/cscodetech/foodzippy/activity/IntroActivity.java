package com.cscodetech.foodzippy.activity;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AppCompatActivity;

import com.cscodetech.foodzippy.Intro2Activity;
import com.cscodetech.foodzippy.databinding.ActivityIntroBinding;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.cscodetech.foodzippy.utiles.Utility;

public class IntroActivity extends AppCompatActivity {

    private ActivityIntroBinding binding;
    private SessionManager sessionManager;

    @RequiresApi(api = Build.VERSION_CODES.M)
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityIntroBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        sessionManager = new SessionManager(IntroActivity.this);

        // Check if user is logged in
        if (sessionManager.getBooleanData(SessionManager.login)) {
            startActivity(new Intent(IntroActivity.this, HomeActivity.class));
            finish();
        } else if (sessionManager.getBooleanData(SessionManager.isGuest)) {
            // User was in guest mode, take them back to guest home
            startActivity(new Intent(IntroActivity.this, GuestHomeActivity.class));
            finish();
        } else if (sessionManager.getBooleanData(SessionManager.intro)) {
            // Intro already seen, go to guest home
            startActivity(new Intent(IntroActivity.this, GuestHomeActivity.class));
            finish();
        } else {
            requestPermissions(new String[]{Manifest.permission.CALL_PHONE, Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION}, 101);
            final LocationManager manager = (LocationManager) this.getSystemService(Context.LOCATION_SERVICE);
            if (!manager.isProviderEnabled(LocationManager.GPS_PROVIDER) && Utility.hasGPSDevice(IntroActivity.this)) {
                Toast.makeText(IntroActivity.this, "Gps not enabled", Toast.LENGTH_SHORT).show();
                Utility.enableLoc(IntroActivity.this);
            }
        }

        // Next button click - navigate to location/login
        binding.btnLocation.setOnClickListener(v -> handleLocationClick());
    }

    @RequiresApi(api = Build.VERSION_CODES.M)
    private void handleLocationClick() {
        // Navigate to second intro screen
        startActivity(new Intent(IntroActivity.this, Intro2Activity.class));
        finish();
    }
}

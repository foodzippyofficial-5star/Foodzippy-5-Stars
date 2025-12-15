package com.cscodetech.eatggy;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;

import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AppCompatActivity;

import com.cscodetech.eatggy.activity.MapActivity;
import com.cscodetech.eatggy.databinding.ActivityIntro3Binding;
import com.cscodetech.eatggy.model.User;
import com.cscodetech.eatggy.utiles.SessionManager;
import com.cscodetech.eatggy.utiles.Utility;

public class Intro3Activity extends AppCompatActivity {

    private ActivityIntro3Binding binding;
    private SessionManager sessionManager;

    @RequiresApi(api = Build.VERSION_CODES.M)
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityIntro3Binding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        sessionManager = new SessionManager(Intro3Activity.this);

        // Back button click listener
        binding.backArrow.setOnClickListener(v -> {
            finish(); // Go back to previous screen
        });

        binding.btnLogin.setOnClickListener(v -> handleLoginClick());
        
        binding.btnGuest.setOnClickListener(v -> handleGuestClick());
    }

    @RequiresApi(api = Build.VERSION_CODES.M)
    private void handleGuestClick() {
        // Navigate to Guest Home Activity and set guest flag
        sessionManager.setBooleanData(SessionManager.intro, true);
        sessionManager.setBooleanData(SessionManager.isGuest, true);
        startActivity(new Intent(Intro3Activity.this, com.cscodetech.eatggy.activity.GuestHomeActivity.class));
        finish();
    }

    @RequiresApi(api = Build.VERSION_CODES.M)
    private void handleLoginClick() {
        requestPermissions(new String[]{Manifest.permission.CALL_PHONE, Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION}, 101);
        final LocationManager manager = (LocationManager) this.getSystemService(Context.LOCATION_SERVICE);
        if (!manager.isProviderEnabled(LocationManager.GPS_PROVIDER) && Utility.hasGPSDevice(this)) {
            Utility.enableLoc(Intro3Activity.this);
        } else {
            User user = new User();
            user.setId("0");
            sessionManager.setUserDetails("", user);
            startActivity(new Intent(Intro3Activity.this, MapActivity.class));
            finish();
        }
    }
}


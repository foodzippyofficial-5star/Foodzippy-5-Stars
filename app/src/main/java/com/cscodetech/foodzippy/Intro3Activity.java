package com.cscodetech.foodzippy;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;

import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AppCompatActivity;

import com.cscodetech.foodzippy.activity.MapActivity;
import com.cscodetech.foodzippy.databinding.ActivityIntro3Binding;
import com.cscodetech.foodzippy.model.User;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.cscodetech.foodzippy.utiles.Utility;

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
        
        binding.btnCreateAccount.setOnClickListener(v -> handleCreateAccountClick());
    }

    private void handleCreateAccountClick() {
        // Navigate to Create Account Activity
        startActivity(new Intent(Intro3Activity.this, com.cscodetech.foodzippy.activity.CreateAcountActivity.class));
    }

    private void handleLoginClick() {
        // Navigate to Login Activity
        startActivity(new Intent(Intro3Activity.this, com.cscodetech.foodzippy.activity.LoginActivity.class));
    }
}


package com.cscodetech.foodzippy;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;

import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AppCompatActivity;

import com.cscodetech.foodzippy.databinding.ActivityIntro2Binding;

public class Intro2Activity extends AppCompatActivity {

    private ActivityIntro2Binding binding;

    @RequiresApi(api = Build.VERSION_CODES.M)
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityIntro2Binding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.btnLocation.setOnClickListener(v -> handleLocationClick());
    }

    @RequiresApi(api = Build.VERSION_CODES.M)
    private void handleLocationClick() {
        // Navigate to third intro screen
        startActivity(new Intent(Intro2Activity.this, Intro3Activity.class));
        finish();
    }
}


package com.cscodetech.eatggy.activity;

import android.graphics.Color;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.cscodetech.eatggy.R;
import com.cscodetech.eatggy.databinding.ActivityDriveThruBinding;

public class DriveThruActivity extends AppCompatActivity {

    private ActivityDriveThruBinding binding;
    private boolean isNearbySelected = true;
    private boolean isOpenNowSelected = false;
    private boolean isFastPickupSelected = false;
    private boolean isRating40Selected = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityDriveThruBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setupUI();
        setupFilterChips();
    }

    private void setupUI() {
        // Setup back button
        binding.imgBack.setOnClickListener(v -> finish());
    }

    private void setupFilterChips() {
        binding.chipNearby.setOnClickListener(v -> {
            isNearbySelected = !isNearbySelected;
            updateChipStyle(binding.chipNearby, isNearbySelected);
        });

        binding.chipOpenNow.setOnClickListener(v -> {
            isOpenNowSelected = !isOpenNowSelected;
            updateChipStyle(binding.chipOpenNow, isOpenNowSelected);
        });

        binding.chipFastPickup.setOnClickListener(v -> {
            isFastPickupSelected = !isFastPickupSelected;
            updateChipStyle(binding.chipFastPickup, isFastPickupSelected);
        });

        binding.chipRating40.setOnClickListener(v -> {
            isRating40Selected = !isRating40Selected;
            updateChipStyle(binding.chipRating40, isRating40Selected);
        });
    }

    private void updateChipStyle(TextView chip, boolean isSelected) {
        if (isSelected) {
            chip.setBackgroundResource(R.drawable.rounded_red_bg);
            chip.setTextColor(Color.WHITE);
        } else {
            chip.setBackgroundResource(R.drawable.rounded_white_bg);
            chip.setTextColor(Color.BLACK);
        }
    }
}

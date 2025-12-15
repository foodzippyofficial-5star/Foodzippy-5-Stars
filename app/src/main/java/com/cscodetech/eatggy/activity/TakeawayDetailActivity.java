package com.cscodetech.eatggy.activity;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.cscodetech.eatggy.R;
import com.cscodetech.eatggy.databinding.ActivityTakeawayDetailBinding;

public class TakeawayDetailActivity extends AppCompatActivity {

    private ActivityTakeawayDetailBinding binding;
    private boolean isPureVegSelected = false;
    private boolean isRatingsSelected = false;
    private boolean isOffersSelected = false;
    private boolean isBestSellerSelected = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityTakeawayDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setupUI();
        setupFilterChips();
        setupBottomActions();
    }

    private void setupUI() {
        // Setup back button
        binding.imgBack.setOnClickListener(v -> finish());

        // Setup menu items grid
        binding.recyclerMenuItems.setLayoutManager(new GridLayoutManager(this, 2));
        // Add your menu items adapter here if needed
    }

    private void setupFilterChips() {
        binding.chipPureVeg.setOnClickListener(v -> {
            isPureVegSelected = !isPureVegSelected;
            updateChipStyle(binding.chipPureVeg, isPureVegSelected);
        });

        binding.chipRatings.setOnClickListener(v -> {
            isRatingsSelected = !isRatingsSelected;
            updateChipStyle(binding.chipRatings, isRatingsSelected);
        });

        binding.chipOffers.setOnClickListener(v -> {
            isOffersSelected = !isOffersSelected;
            updateChipStyle(binding.chipOffers, isOffersSelected);
        });

        binding.chipBestSeller.setOnClickListener(v -> {
            isBestSellerSelected = !isBestSellerSelected;
            updateChipStyle(binding.chipBestSeller, isBestSellerSelected);
        });
    }

    private void setupBottomActions() {
        binding.btnViewCart.setOnClickListener(v -> {
            // Navigate to cart activity
            Intent intent = new Intent(this, CartActivity.class);
            startActivity(intent);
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

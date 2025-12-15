package com.cscodetech.eatggy.activity;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.cscodetech.eatggy.R;
import com.cscodetech.eatggy.databinding.ActivityTakeawayBinding;

public class TakeawayActivity extends AppCompatActivity {

    private ActivityTakeawayBinding binding;
    private boolean isNearbySelected = true;
    private boolean isOpenNowSelected = false;
    private boolean isFastPickupSelected = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityTakeawayBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.imgBack.setOnClickListener(v -> finish());
        
        setupFilterChips();
        setupRestaurantCards();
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
    }

    private void setupRestaurantCards() {
        // Navigate to detail screen when restaurant card is clicked
        binding.cardRestaurant1.setOnClickListener(v -> {
            Intent intent = new Intent(TakeawayActivity.this, TakeawayDetailActivity.class);
            startActivity(intent);
        });
        
        binding.cardRestaurant2.setOnClickListener(v -> {
            Intent intent = new Intent(TakeawayActivity.this, TakeawayDetailActivity.class);
            startActivity(intent);
        });
    }

    private void updateChipStyle(TextView chip, boolean isSelected) {
        if (isSelected) {
            chip.setBackgroundResource(R.drawable.rounded_red_bg);
            chip.setTextColor(Color.WHITE);
        } else {
            chip.setBackgroundResource(R.drawable.search_bg);
            chip.setTextColor(Color.BLACK);
        }
    }
}

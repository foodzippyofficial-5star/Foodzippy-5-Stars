package com.cscodetech.eatggy.activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.cscodetech.eatggy.databinding.ActivitySubscriptionBinding;

public class SubscriptionActivity extends AppCompatActivity {

    private ActivitySubscriptionBinding binding;
    private TextView selectedMealTab;
    private TextView selectedFoodTab;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySubscriptionBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Back button
        binding.imgBack.setOnClickListener(v -> finish());

        // Subscription card click - opens detail screen
        binding.cardSubscription.setOnClickListener(v -> {
            Intent intent = new Intent(SubscriptionActivity.this, SubscriptionDetailActivity.class);
            startActivity(intent);
        });

        // Horizontal meal cards click -> open detail screen
        try {
            binding.cardMeal1.setOnClickListener(v -> {
                startActivity(new Intent(SubscriptionActivity.this, SubscriptionDetailActivity.class));
            });
        } catch (Exception ignored) {}

        try {
            binding.cardMeal2.setOnClickListener(v -> {
                startActivity(new Intent(SubscriptionActivity.this, SubscriptionDetailActivity.class));
            });
        } catch (Exception ignored) {}

        // Setup meal tabs (Breakfast, Lunch, Dinner in subscription card)
        setupMealTabs();

        // Setup food filter tabs (All, Breakfast, Lunch, Dinner)
        setupFoodTabs();
    }

    private void setupMealTabs() {
        View.OnClickListener mealTabListener = v -> {
            if (selectedMealTab != null) {
                selectedMealTab.setBackgroundColor(getResources().getColor(android.R.color.transparent));
                selectedMealTab.setTextColor(getResources().getColor(android.R.color.black));
            }
            selectedMealTab = (TextView) v;
            selectedMealTab.setBackgroundColor(getResources().getColor(android.R.color.white));
            selectedMealTab.setTextColor(getResources().getColor(android.R.color.black));
        };

        binding.tabBreakfast.setOnClickListener(mealTabListener);
        binding.tabLunch.setOnClickListener(mealTabListener);
        binding.tabDinner.setOnClickListener(mealTabListener);

        // Set Breakfast as default
        binding.tabBreakfast.performClick();
    }

    private void setupFoodTabs() {
        View.OnClickListener foodTabListener = v -> {
            if (selectedFoodTab != null) {
                selectedFoodTab.setBackgroundResource(android.R.color.transparent);
                selectedFoodTab.setTextColor(getResources().getColor(android.R.color.black));
            }
            selectedFoodTab = (TextView) v;
            selectedFoodTab.setBackgroundColor(getResources().getColor(android.R.color.holo_red_light));
            selectedFoodTab.setTextColor(getResources().getColor(android.R.color.white));
        };

        binding.chipAll.setOnClickListener(foodTabListener);
        binding.chipBreakfast.setOnClickListener(foodTabListener);
        binding.chipLunch.setOnClickListener(foodTabListener);
        binding.chipDinner.setOnClickListener(foodTabListener);

        // Set All as default
        binding.chipAll.performClick();
    }
}

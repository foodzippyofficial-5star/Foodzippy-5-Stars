package com.cscodetech.eatggy.activity;

import android.os.Bundle;
import android.view.View;

import com.cscodetech.eatggy.R;

public class RestaurantDetailActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_restaurant_detail);

        // Get data from intent
        String restaurantName = getIntent().getStringExtra("restaurant_name");
        String deliveryInfo = getIntent().getStringExtra("delivery_info");

        // Back button click listener
        findViewById(R.id.img_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
    }
}

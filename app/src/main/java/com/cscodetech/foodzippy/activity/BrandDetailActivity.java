package com.cscodetech.foodzippy.activity;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.cardview.widget.CardView;

import com.cscodetech.foodzippy.R;

public class BrandDetailActivity extends BaseActivity {

    ImageView imgBack;
    TextView txtBrandName;
    CardView cardBrandRestaurant1, cardBrandRestaurant2;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_brand_detail);

        imgBack = findViewById(R.id.img_back);
        txtBrandName = findViewById(R.id.txt_brand_name);

        // Get brand name from intent
        String brandName = getIntent().getStringExtra("brand_name");
        if (brandName != null) {
            txtBrandName.setText(brandName);
        }

        // Back button click listener
        imgBack.setOnClickListener(v -> finish());

        // Bind restaurant cards and set click listeners to open same detail screen as spotlight
        cardBrandRestaurant1 = findViewById(R.id.card_brand_restaurant_1);
        cardBrandRestaurant2 = findViewById(R.id.card_brand_restaurant_2);

        cardBrandRestaurant1.setOnClickListener(v -> openRestaurantDetail("Nothing Before Coffee"));
        cardBrandRestaurant2.setOnClickListener(v -> openRestaurantDetail("Another Restaurant"));
    }

    private void openRestaurantDetail(String restaurantName) {
        Intent intent = new Intent(BrandDetailActivity.this, DineInRestaurantDetailActivity.class);
        intent.putExtra("restaurant_name", restaurantName);
        startActivity(intent);
    }
}

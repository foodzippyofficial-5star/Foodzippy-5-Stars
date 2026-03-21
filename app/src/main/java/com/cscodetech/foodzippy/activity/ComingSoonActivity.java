package com.cscodetech.foodzippy.activity;

import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.cscodetech.foodzippy.R;

public class ComingSoonActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_coming_soon);

        // Get feature name from intent
        String featureName = getIntent().getStringExtra("feature_name");
        if (featureName == null) {
            featureName = "Feature";
        }

        // Set up views
        TextView titleTextView = findViewById(R.id.txt_feature_title);
        ImageView backButton = findViewById(R.id.img_back);

        titleTextView.setText(featureName);

        // Back button click
        backButton.setOnClickListener(v -> finish());
    }
}

package com.cscodetech.eatggy.activity;

import android.net.Uri;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.VideoView;

import com.cscodetech.eatggy.R;

public class DineInActivity extends BaseActivity {

    VideoView videoBanner;
    ImageView imgBack;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dine_in);

        videoBanner = findViewById(R.id.video_banner);
        imgBack = findViewById(R.id.img_back);

        // Setup video
        Uri videoUri = Uri.parse("android.resource://" + getPackageName() + "/" + R.raw.dinein_animation);
        videoBanner.setVideoURI(videoUri);

        // Set looping
        videoBanner.setOnPreparedListener(mp -> {
            mp.setLooping(true);
            videoBanner.start();
        });

        // Back button
        imgBack.setOnClickListener(v -> finish());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (videoBanner != null && !videoBanner.isPlaying()) {
            videoBanner.start();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (videoBanner != null && videoBanner.isPlaying()) {
            videoBanner.pause();
        }
    }
}

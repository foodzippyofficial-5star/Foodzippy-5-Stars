package com.cscodetech.foodzippy.activity;

import android.os.Bundle;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;

import androidx.appcompat.app.AppCompatActivity;

import com.cscodetech.foodzippy.R;

public class FlashActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_flash);

        ImageView imgBack = findViewById(R.id.img_back);
        imgBack.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        View popupOverlay = findViewById(R.id.flash_popup_overlay);
        ImageView popupImage = findViewById(R.id.img_flash_popup);
        if (popupOverlay != null && popupImage != null) {
            popupOverlay.setVisibility(View.VISIBLE);
            Animation popupAnim = AnimationUtils.loadAnimation(this, R.anim.popup_zoom_in);
            popupImage.startAnimation(popupAnim);
            popupOverlay.setOnClickListener(v -> popupOverlay.setVisibility(View.GONE));
            popupImage.setOnClickListener(v -> popupOverlay.setVisibility(View.GONE));
        }
    }
}

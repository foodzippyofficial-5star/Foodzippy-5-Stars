package com.cscodetech.foodzippy;

import android.content.Intent;
import android.util.Log;
import android.os.Bundle;
import android.os.Handler;
import android.view.WindowManager;

import androidx.appcompat.app.AppCompatActivity;

import com.cscodetech.foodzippy.activity.IntroActivity;
import com.cscodetech.foodzippy.fcm.FcmTokenHelper;
import com.google.firebase.FirebaseApp;

public class SplashActivity extends AppCompatActivity {

    private static final int SPLASH_DISPLAY_LENGTH = 3000; // 3 seconds

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        FirebaseApp app = FirebaseApp.initializeApp(this);

        if (app == null) {
            Log.e("FIREBASE", "NOT INITIALIZED");
        } else {
            Log.d("FIREBASE", "INITIALIZED");
            FcmTokenHelper.getToken(this, new FcmTokenHelper.TokenCallback() {
                @Override
                public void onTokenSuccess(@androidx.annotation.NonNull String token) {
                    Log.d("FCM_TOKEN", token);
                }

                @Override
                public void onTokenFailure(Exception exception) {
                    Log.e("FCM_ERROR", "Fetching token failed", exception);
                }
            });
        }

        // Make the activity full screen
        getWindow().setFlags(
                WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN
        );

        setContentView(R.layout.activity_splash);

        // Navigate to IntroActivity after splash delay
        new Handler().postDelayed(new Runnable() {
            @Override
            public void run() {
                Intent intent = new Intent(SplashActivity.this, IntroActivity.class);
                startActivity(intent);
                finish();
            }
        }, SPLASH_DISPLAY_LENGTH);
    }
}


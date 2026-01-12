package com.cscodetech.eatggy.activity;


import static com.cscodetech.eatggy.utiles.SessionManager.languages;

import android.content.res.Configuration;
import android.content.res.Resources;
import android.os.Build;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.util.Log;

import androidx.appcompat.app.AppCompatActivity;

import com.cscodetech.eatggy.R;
import com.cscodetech.eatggy.utiles.GlobalLoader;
import com.cscodetech.eatggy.utiles.SessionManager;

import java.util.Locale;


public abstract class BaseActivity extends AppCompatActivity {
    SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_base);
        sessionManager = new SessionManager(this);

        setApplicationlanguage(sessionManager.getStringDatal(languages));


    }

    public void setApplicationlanguage(String language) {
        try {
            Resources res = getResources();
            DisplayMetrics dm = res.getDisplayMetrics();
            Configuration conf = res.getConfiguration();
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1) {
                conf.setLocale(new Locale(language)); // API 17+ only.
            } else {
                conf.locale = new Locale(language);
            }
            res.updateConfiguration(conf, dm);
        } catch (Exception e) {
            Log.e("Error for RTL ", "-->" + e.getMessage());
        }
    }

    /**
     * Show global GIF loader
     */
    protected void showLoader() {
        GlobalLoader.showLoader(this);
    }

    /**
     * Show global GIF loader with custom message
     * @param message Loading message to display
     */
    protected void showLoader(String message) {
        GlobalLoader.showLoader(this, message);
    }

    /**
     * Hide global GIF loader
     */
    protected void hideLoader() {
        GlobalLoader.hideLoader();
    }

    /**
     * Check if loader is currently showing
     * @return true if loader is visible
     */
    protected boolean isLoaderShowing() {
        return GlobalLoader.isLoading();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Clean up loader when activity is destroyed
        GlobalLoader.cleanup();
    }
}
package com.cscodetech.foodzippy;

import android.app.Application;
import android.content.Context;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatDelegate;

import com.cscodetech.foodzippy.fcm.FcmTokenHelper;
import com.cscodetech.foodzippy.fcm.FcmTokenSyncManager;
import com.google.firebase.FirebaseApp;
import com.onesignal.OneSignal;

import android.util.Log;

public class MyApplication extends Application {
    private static final String TAG = "MyApplication";
    public static Context mContext;

    @Override
    public void onCreate() {
        super.onCreate();
        mContext = this;
        FirebaseApp.initializeApp(this);
        initializeFcmToken();
        OneSignal.initWithContext(this);
        OneSignal.initWithContext(this,"**************************");
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);

    }

    /**
     * Fetches the current FCM registration token.
     * This token identifies this app instance and should be synced with backend.
     */
    private void initializeFcmToken() {
        FcmTokenHelper.getToken(this, new FcmTokenHelper.TokenCallback() {
            @Override
            public void onTokenSuccess(@NonNull String token) {
                Log.d(TAG, "FCM token: " + token);
                sendTokenToBackend(token);
            }

            @Override
            public void onTokenFailure(Exception exception) {
                Log.w(TAG, "Fetching FCM registration token failed", exception);
            }
        });
    }

    private void sendTokenToBackend(String token) {
        FcmTokenSyncManager.syncTokenIfLoggedIn(this, token);
    }



    public static boolean isActivityVisible() {
        return activityVisible;
    }

    public static void activityResumed() {
        activityVisible = true;
    }

    public static void activityPaused() {
        activityVisible = false;
    }

    private static boolean activityVisible;
}
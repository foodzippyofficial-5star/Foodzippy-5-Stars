package com.cscodetech.foodzippy;

import android.app.Application;
import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.os.Build;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatDelegate;

import com.cscodetech.foodzippy.fcm.FcmTokenHelper;
import com.cscodetech.foodzippy.fcm.FcmTokenSyncManager;
import com.cscodetech.foodzippy.call.RealtimeCallManager;
import com.google.firebase.FirebaseApp;
import com.onesignal.OneSignal;

import android.util.Log;

public class MyApplication extends Application {
    private static final String TAG = "MyApplication";
    public static Context mContext;
    private int startedActivityCount = 0;

    @Override
    public void onCreate() {
        super.onCreate();
        mContext = this;
        FirebaseApp.initializeApp(this);
        initializeFcmToken();
        OneSignal.initWithContext(this);
        OneSignal.initWithContext(this,"**************************");
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        registerAppLifecycleCallbacks();
        // Enable RTDB disk persistence BEFORE any listener is attached
        RealtimeCallManager.enablePersistence();
        // Create notification channel for incoming calls
        createCallNotificationChannel();
        // Start listening for incoming calls immediately on app launch
        RealtimeCallManager.getInstance().start(this);
    }

    private void registerAppLifecycleCallbacks() {
        registerActivityLifecycleCallbacks(new ActivityLifecycleCallbacks() {
            @Override
            public void onActivityCreated(@NonNull Activity activity, Bundle savedInstanceState) {
            }

            @Override
            public void onActivityStarted(@NonNull Activity activity) {
                startedActivityCount++;
                RealtimeCallManager.getInstance().start(MyApplication.this);
                if (startedActivityCount == 1) {
                    activityResumed();
                }
            }

            @Override
            public void onActivityResumed(@NonNull Activity activity) {
            }

            @Override
            public void onActivityPaused(@NonNull Activity activity) {
            }

            @Override
            public void onActivityStopped(@NonNull Activity activity) {
                startedActivityCount = Math.max(0, startedActivityCount - 1);
                if (startedActivityCount == 0) {
                    activityPaused();
                    // Keep RealtimeCallManager listener alive in background
                    // so incoming calls are received even when app is not in foreground
                }
            }

            @Override
            public void onActivitySaveInstanceState(@NonNull Activity activity, @NonNull Bundle outState) {
            }

            @Override
            public void onActivityDestroyed(@NonNull Activity activity) {
            }
        });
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

    private void createCallNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm == null || nm.getNotificationChannel("call_channel") != null) return;
        NotificationChannel channel = new NotificationChannel(
                "call_channel",
                "Incoming Calls",
                NotificationManager.IMPORTANCE_HIGH
        );
        channel.setDescription("Incoming voice calls from your delivery partner");
        channel.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        channel.enableVibration(true);
        channel.setVibrationPattern(new long[]{0, 1000, 500, 1000});
        nm.createNotificationChannel(channel);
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
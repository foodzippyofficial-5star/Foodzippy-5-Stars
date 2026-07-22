package com.cscodetech.foodzippy;

import android.app.Application;
import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.ContentResolver;
import android.content.Context;
import android.media.AudioAttributes;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatDelegate; 

import com.cscodetech.foodzippy.fcm.FcmTokenHelper;
import com.cscodetech.foodzippy.fcm.FcmTokenSyncManager;
import com.cscodetech.foodzippy.call.RealtimeCallManager;
import com.google.firebase.FirebaseApp;
import com.onesignal.OneSignal;
import com.razorpay.Checkout;

import android.util.Log;

public class MyApplication extends Application {
    private static final String TAG = "MyApplication";
    public static Context mContext;
    private int startedActivityCount = 0;

    @Override
    public void onCreate() {
        super.onCreate();
        mContext = this;
        // Create channels BEFORE FirebaseApp.initializeApp() — Firebase SDK auto-creates the+++
        // default channel during init using the manifest channel ID, but with the system default
        // sound. Creating ours first (or delete-recreating if wrong) ensures custom sound wins.
        createGeneralNotificationChannel();
        createCallNotificationChannel();
        FirebaseApp.initializeApp(this);
        initializeFcmToken();
        OneSignal.initWithContext(this);
        OneSignal.initWithContext(this,"**************************");
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        Checkout.preload(this);
        registerAppLifecycleCallbacks();
        // Enable RTDB disk persistence BEFORE any listener is attached
        RealtimeCallManager.enablePersistence();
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

    private Uri getCustomSoundUri() {
        // Path-based URI is more reliable than integer resource ID on all Android/OEM versions
        return Uri.parse(ContentResolver.SCHEME_ANDROID_RESOURCE
                + "://" + getPackageName() + "/raw/abe_phone_uthale");
    }

    private void createGeneralNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm == null) return;

        String channelId = "eatggy_notifications_v2";
        Uri soundUri = getCustomSoundUri();

        // Delete-recreate if the channel exists but has the wrong sound.
        // Firebase SDK auto-creates the default channel during init with the system sound,
        // so we must check and fix it rather than skipping if the channel already exists.
        NotificationChannel existing = nm.getNotificationChannel(channelId);
        if (existing != null) {
            Uri existingSound = existing.getSound();
            if (existingSound != null && existingSound.toString().contains("abe_phone_uthale")) {
                return; // already correct
            }
            nm.deleteNotificationChannel(channelId);
        }

        AudioAttributes audioAttributes = new AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .build();

        NotificationChannel channel = new NotificationChannel(
                channelId, "General Notifications", NotificationManager.IMPORTANCE_HIGH);
        channel.setDescription("App notifications");
        channel.setSound(soundUri, audioAttributes);
        channel.enableVibration(true);
        channel.setVibrationPattern(new long[]{0, 250, 250, 250});
        nm.createNotificationChannel(channel);
    }

    private void createCallNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm == null) return;

        Uri soundUri = getCustomSoundUri();
        String channelId = "call_channel";

        NotificationChannel existing = nm.getNotificationChannel(channelId);
        if (existing != null) {
            Uri existingSound = existing.getSound();
            if (existingSound != null && existingSound.toString().contains("abe_phone_uthale")) {
                return;
            }
            nm.deleteNotificationChannel(channelId);
        }

        AudioAttributes audioAttributes = new AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                .build();

        NotificationChannel channel = new NotificationChannel(
                channelId, "Incoming Calls", NotificationManager.IMPORTANCE_HIGH);
        channel.setDescription("Incoming voice calls from your delivery partner");
        channel.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        channel.setSound(soundUri, audioAttributes);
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
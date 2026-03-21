package com.cscodetech.foodzippy.fcm;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.text.TextUtils;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.SplashActivity;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Handles FCM callbacks for data and notification payloads.
 */
public class MyFirebaseMessagingService extends FirebaseMessagingService {

    private static final String TAG = "MyFcmService";
    private static final String CHANNEL_ID = "eatggy_general_notifications";
    private static final String CHANNEL_NAME = "General Notifications";
    private static final String CHANNEL_DESCRIPTION = "App notifications";
    private static final AtomicInteger NOTIFICATION_ID_GENERATOR = new AtomicInteger(1000);

    @Override
    public void onNewToken(@NonNull String token) {
        super.onNewToken(token);
        if (TextUtils.isEmpty(token)) {
            Log.w(TAG, "Received empty FCM token in onNewToken");
            return;
        }

        Log.d(TAG, "Refreshed FCM token: " + token);
        sendTokenToBackend(token);
    }

    @Override
    public void onMessageReceived(@NonNull RemoteMessage remoteMessage) {
        super.onMessageReceived(remoteMessage);

        String title = null;
        String body = null;

        // Notification payload (if present)
        RemoteMessage.Notification notification = remoteMessage.getNotification();
        if (notification != null) {
            title = notification.getTitle();
            body = notification.getBody();
        }

        // Data payload (fallback or override)
        Map<String, String> data = remoteMessage.getData();
        if (data != null && !data.isEmpty()) {
            if (TextUtils.isEmpty(title)) {
                title = data.get("title");
            }
            if (TextUtils.isEmpty(body)) {
                body = data.get("body");
            }

            // Optional: handle custom keys, examples below
            String clickAction = data.get("click_action");
            String deepLink = data.get("deep_link");
            if (!TextUtils.isEmpty(clickAction) || !TextUtils.isEmpty(deepLink)) {
                Log.d(TAG, "Custom data payload: click_action=" + clickAction + ", deep_link=" + deepLink);
            }
        }

        if (TextUtils.isEmpty(title)) {
            title = getString(R.string.app_name);
        }
        if (TextUtils.isEmpty(body)) {
            body = "You have a new notification.";
        }

        showNotification(title, body, data);
    }

    private void showNotification(@NonNull String title,
                                  @NonNull String body,
                                  Map<String, String> data) {
        createNotificationChannel();

        Intent intent = new Intent(this, SplashActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);

        if (data != null && !data.isEmpty()) {
            for (Map.Entry<String, String> entry : data.entrySet()) {
                intent.putExtra(entry.getKey(), entry.getValue());
            }
        }

        int pendingIntentFlags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            pendingIntentFlags |= PendingIntent.FLAG_IMMUTABLE;
        }

        PendingIntent contentIntent = PendingIntent.getActivity(
                this,
                NOTIFICATION_ID_GENERATOR.get(),
                intent,
                pendingIntentFlags
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(contentIntent);

        NotificationManagerCompat.from(this)
                .notify(NOTIFICATION_ID_GENERATOR.incrementAndGet(), builder.build());
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }

        NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) {
            Log.w(TAG, "NotificationManager is null, channel cannot be created");
            return;
        }

        NotificationChannel existingChannel = manager.getNotificationChannel(CHANNEL_ID);
        if (existingChannel != null) {
            return;
        }

        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
        );
        channel.setDescription(CHANNEL_DESCRIPTION);
        manager.createNotificationChannel(channel);
    }

    private void sendTokenToBackend(@NonNull String token) {
        FcmTokenSyncManager.syncTokenIfLoggedIn(this, token);
    }
}

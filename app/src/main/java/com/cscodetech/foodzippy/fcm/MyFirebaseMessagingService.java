package com.cscodetech.foodzippy.fcm;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.PowerManager;
import android.text.TextUtils;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.SplashActivity;
import com.cscodetech.foodzippy.activity.AgoraCallActivity;
import com.cscodetech.foodzippy.call.VoiceCallPayload;
import com.cscodetech.foodzippy.model.User;
import com.cscodetech.foodzippy.utiles.SessionManager;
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
    private static final String CALL_CHANNEL_ID = "call_channel";
    private static final int INCOMING_CALL_NOTIFICATION_ID = 9001;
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

        Map<String, String> data = remoteMessage.getData();

        Log.d(TAG, "onMessageReceived: data=" + (data != null ? data.toString() : "null"));

        // Handle incoming call FCM — fires full-screen notification even when app is killed.
        // If handleIncomingCallFcm fails (e.g. missing channel_name), fall through to regular
        // notification so at least SOMETHING shows up (restores old behavior).
        if (data != null && "incoming_call".equals(data.get("type"))) {
            boolean handled = handleIncomingCallFcm(data);
            if (handled) return;
            Log.w(TAG, "incoming_call FCM: full-screen call notification failed, falling through to regular notification");
        }

        String title = null;
        String body = null;

        // Notification payload (if present)
        RemoteMessage.Notification notification = remoteMessage.getNotification();
        if (notification != null) {
            title = notification.getTitle();
            body = notification.getBody();
        }

        // Data payload (fallback or override)
        if (data != null && !data.isEmpty()) {
            if (TextUtils.isEmpty(title)) {
                title = data.get("title");
            }
            if (TextUtils.isEmpty(body)) {
                body = data.get("body");
            }

            String clickAction = data.get("click_action");
            String deepLink = data.get("deep_link");
            if (!TextUtils.isEmpty(clickAction) || !TextUtils.isEmpty(deepLink)) {
                Log.d(TAG, "Custom data payload: click_action=" + clickAction + ", deep_link=" + deepLink);
            }
        }

        // For incoming_call FCM that failed to show full-screen, provide a meaningful fallback
        if (data != null && "incoming_call".equals(data.get("type"))) {
            if (TextUtils.isEmpty(title)) title = "Incoming Call";
            String callerName = firstNonEmpty(data.get("caller_name"), data.get("callerName"), data.get("name"));
            if (TextUtils.isEmpty(body)) {
                body = (!TextUtils.isEmpty(callerName) ? callerName : "Delivery Partner") + " is calling you";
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

    /**
     * Handles incoming_call FCM. Returns true if a call notification was successfully posted,
     * false if it failed (caller should fall through to regular notification).
     *
     * MUST be 100% synchronous — no async RTDB fetch. When the app is killed Android gives
     * the FCM service ~10 s; async callbacks may never fire.
     */
    private boolean handleIncomingCallFcm(@NonNull Map<String, String> data) {
        // Try multiple field name variations (server might use camelCase or snake_case)
        String channelName = firstNonEmpty(data.get("channel_name"), data.get("channelName"), data.get("channel"));
        String orderId     = firstNonEmpty(data.get("order_id"), data.get("orderId"), data.get("orderid"));
        String callerName  = firstNonEmpty(data.get("caller_name"), data.get("callerName"), data.get("name"));
        String callId      = firstNonEmpty(data.get("call_id"), data.get("callId"));

        // If channel_name is missing, try to generate from order_id
        if (TextUtils.isEmpty(channelName) && !TextUtils.isEmpty(orderId)) {
            channelName = "order_" + orderId;
            Log.d(TAG, "incoming_call FCM: channel_name was empty, generated from order_id: " + channelName);
        }

        // If we still don't have channel_name, we can't build a call screen
        if (TextUtils.isEmpty(channelName)) {
            Log.w(TAG, "incoming_call FCM: no channel_name or order_id found in data=" + data);
            return false; // falls through to regular notification
        }

        // callKey == sanitized channelName == RTDB node key
        String callKey     = channelName.replaceAll("[.$#\\[\\]/]", "_");
        String displayName = !TextUtils.isEmpty(callerName) ? callerName : "Delivery Partner";

        // Build payload from FCM fields immediately — no network call needed.
        VoiceCallPayload payload = new VoiceCallPayload();
        payload.setCallId(!TextUtils.isEmpty(callId) ? callId : callKey);
        payload.setChannelName(channelName);
        payload.setOrderId(orderId != null ? orderId : "");
        payload.setCallerName(displayName);
        payload.setStatus("ringing");
        payload.setAppId("972d1793aade4ebe821f915d109e8c8c");

        // Resolve userId from session (silent — never abort if missing)
        String userId = "";
        try {
            SessionManager sm = new SessionManager(getApplicationContext());
            if (sm.getBooleanData(SessionManager.login)) {
                User user = sm.getUserDetails("");
                if (user != null && user.getId() != null) {
                    userId = user.getId().trim();
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "Session read failed (non-fatal): " + e.getMessage());
        }

        // signalPath lets AgoraCallActivity update Firebase status (accepted/rejected/ended)
        String signalPath = !TextUtils.isEmpty(userId)
                ? "voice_call_signaling/customer_" + userId + "/incoming/" + callKey
                : "";

        Log.d(TAG, "incoming_call FCM: showing notification immediately"
                + " | caller=" + displayName
                + " | channel=" + channelName
                + " | signalPath=" + (TextUtils.isEmpty(signalPath) ? "(none)" : signalPath));

        showFullScreenCallNotification(payload, signalPath, displayName);
        return true;
    }

    private static String firstNonEmpty(String... values) {
        if (values == null) return "";
        for (String v : values) {
            if (v != null && !v.trim().isEmpty()) return v.trim();
        }
        return "";
    }

    private void showFullScreenCallNotification(@NonNull VoiceCallPayload payload,
                                                 @NonNull String signalPath,
                                                 @NonNull String displayName) {
        Intent callIntent = AgoraCallActivity.createIncomingIntent(this, payload, signalPath);
        callIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_SINGLE_TOP
                | Intent.FLAG_ACTIVITY_CLEAR_TOP
                | Intent.FLAG_ACTIVITY_NO_USER_ACTION);   // required for over-lockscreen launch

        int flags = PendingIntent.FLAG_UPDATE_CURRENT
                | (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M ? PendingIntent.FLAG_IMMUTABLE : 0);

        PendingIntent fullScreenPi = PendingIntent.getActivity(
                this, INCOMING_CALL_NOTIFICATION_ID, callIntent, flags);

        createCallNotificationChannel();

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CALL_CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("Incoming Call")
                .setContentText(displayName + " is calling")
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_CALL)
                .setAutoCancel(false)
                .setOngoing(true)
                .setContentIntent(fullScreenPi);

        // Always set fullScreenIntent — it works on Android 10/11/12/13.
        // On Android 14+ canUseFullScreenIntent() may be false (user hasn't granted it yet);
        // we still set it because some OEMs allow it anyway, and the direct startActivity
        // below covers the rest.
        boolean canFullScreen = true;
        if (Build.VERSION.SDK_INT >= 34) { // UPSIDE_DOWN_CAKE
            NotificationManager nmCheck =
                    (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            canFullScreen = (nmCheck != null && nmCheck.canUseFullScreenIntent());
        }
        builder.setFullScreenIntent(fullScreenPi, true);

        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            nm.notify(INCOMING_CALL_NOTIFICATION_ID, builder.build());
        }
        Log.d(TAG, "Call notification posted: " + displayName
                + " | canFullScreen=" + canFullScreen
                + " | path=" + (TextUtils.isEmpty(signalPath) ? "(none)" : signalPath));

        // ── CRITICAL: Direct activity launch ──────────────────────────────────────────
        // High-priority FCM data messages grant a temporary background-activity-launch
        // exemption on Android 10/11 (API 29-30). On many OEM devices (Xiaomi, OPPO,
        // Vivo, OnePlus) this is the ONLY reliable way to show the call screen.
        // On Android 12+ this exemption is tighter but combining it with the notification
        // above covers all Android versions reliably.
        acquireWakeLockBriefly();
        try {
            startActivity(callIntent);
            Log.d(TAG, "startActivity(AgoraCallActivity) succeeded from FCM");
        } catch (Exception e) {
            // Blocked on strict Android 12+ — notification fullScreenIntent handles it
            Log.w(TAG, "startActivity blocked (Android 12+ restriction) — notification handles: " + e.getMessage());
        }
    }

    /**
     * Acquires a 3-second partial wakelock so the CPU stays awake long enough to
     * start the activity and post the notification even if the screen is off.
     */
    private void acquireWakeLockBriefly() {
        try {
            PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
            if (pm == null) return;
            @SuppressWarnings("deprecation")
            PowerManager.WakeLock wl = pm.newWakeLock(
                    PowerManager.PARTIAL_WAKE_LOCK | PowerManager.ACQUIRE_CAUSES_WAKEUP,
                    "Foodzippy:IncomingCall");
            wl.acquire(3_000L);   // auto-releases after 3 s
        } catch (Exception e) {
            Log.w(TAG, "WakeLock acquire failed (non-fatal): " + e.getMessage());
        }
    }

    /** Call this to dismiss the incoming call notification (e.g., after answer/reject) */
    public static void dismissCallNotification(@NonNull Context context) {
        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) nm.cancel(INCOMING_CALL_NOTIFICATION_ID);
    }

    private void createCallNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;

        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null || nm.getNotificationChannel(CALL_CHANNEL_ID) != null) return;

        NotificationChannel channel = new NotificationChannel(
                CALL_CHANNEL_ID,
                "Incoming Calls",
                NotificationManager.IMPORTANCE_HIGH
        );
        channel.setDescription("Incoming voice calls from your delivery partner");
        channel.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        channel.enableVibration(true);
        channel.setVibrationPattern(new long[]{0, 1000, 500, 1000});
        nm.createNotificationChannel(channel);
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

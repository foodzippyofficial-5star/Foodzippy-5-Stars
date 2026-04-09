package com.cscodetech.foodzippy.call;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.PowerManager;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.activity.AgoraCallActivity;
import com.cscodetech.foodzippy.model.User;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.google.firebase.database.ChildEventListener;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class RealtimeCallManager {

    public static final String RTDB_URL = "https://foodzippy-java-2025-default-rtdb.asia-southeast1.firebasedatabase.app/";

    private static final String TAG = "RealtimeCallManager";
    private static final long STALE_CALL_MAX_AGE_MS = 2 * 60 * 1000L;

    private static RealtimeCallManager instance;

    private final Set<String> ringingCallDedupSet = Collections.synchronizedSet(new HashSet<>());

    private Context appContext;
    private DatabaseReference incomingRef;
    private DatabaseReference incomingRefByMobile;
    private ChildEventListener childEventListener;
    private ChildEventListener childEventListenerByMobile;
    private ValueEventListener valueEventListener;
    private ValueEventListener valueEventListenerByMobile;
    private ValueEventListener connectedListener;
    private DatabaseReference connectedRef;
    private String activeCustomerId = "";
    private String activeCustomerMobile = "";
    private String launchedCallId = "";
    private long launchedCallAtMs = 0L;
    private static boolean persistenceEnabled = false;

    public static synchronized RealtimeCallManager getInstance() {
        if (instance == null) {
            instance = new RealtimeCallManager();
        }
        return instance;
    }

    /** Call once from Application.onCreate() before start() */
    public static void enablePersistence() {
        if (!persistenceEnabled) {
            try {
                FirebaseDatabase.getInstance(RTDB_URL).setPersistenceEnabled(true);
                persistenceEnabled = true;
                Log.d(TAG, "RTDB persistence enabled");
            } catch (Exception e) {
                Log.w(TAG, "setPersistenceEnabled failed (already set?)", e);
            }
        }
    }

    public synchronized void start(@Nullable Context context) {
        if (context == null) {
            return;
        }

        appContext = context.getApplicationContext();

        // Always force the RTDB connection to be active
        try {
            FirebaseDatabase.getInstance(RTDB_URL).goOnline();
        } catch (Exception ignored) {}

        SessionManager sessionManager = new SessionManager(appContext);
        if (!sessionManager.getBooleanData(SessionManager.login)) {
            stop();
            return;
        }

        User user = sessionManager.getUserDetails("");
        String customerId = user != null ? safe(user.getId()) : "";
        if (isEmpty(customerId)) {
            stop();
            return;
        }

        String mobile = user != null ? safe(user.getMobile()) : "";

        if (customerId.equals(activeCustomerId) && childEventListener != null && incomingRef != null) {
            Log.d(TAG, "Listeners already active, forcing goOnline()");
            return;
        }

        stopInternal(false);
        activeCustomerId = customerId;
        activeCustomerMobile = mobile;

        FirebaseDatabase db = FirebaseDatabase.getInstance(RTDB_URL);

        // Monitor connection state
        setupConnectionMonitor(db);

        // Primary listener: customer_{userId}
        incomingRef = db
                .getReference("voice_call_signaling")
                .child("customer_" + customerId)
                .child("incoming");
        incomingRef.keepSynced(true);

        childEventListener = createCallChildEventListener("customer_" + customerId);
        incomingRef.addChildEventListener(childEventListener);

        valueEventListener = createValueEventListener("customer_" + customerId);
        incomingRef.addValueEventListener(valueEventListener);

        Log.d(TAG, "Listening for incoming calls at: customer_" + customerId);

        // Secondary listener: customer_{mobile} (delivery boy apps often use phone number)
        if (!isEmpty(mobile) && !mobile.equals(customerId)) {
            incomingRefByMobile = db
                    .getReference("voice_call_signaling")
                    .child("customer_" + mobile)
                    .child("incoming");
            incomingRefByMobile.keepSynced(true);

            childEventListenerByMobile = createCallChildEventListener("customer_" + mobile);
            incomingRefByMobile.addChildEventListener(childEventListenerByMobile);

            valueEventListenerByMobile = createValueEventListener("customer_" + mobile);
            incomingRefByMobile.addValueEventListener(valueEventListenerByMobile);

            Log.d(TAG, "Listening for incoming calls at: customer_" + mobile);
        }
    }

    private void setupConnectionMonitor(FirebaseDatabase db) {
        if (connectedRef != null && connectedListener != null) {
            connectedRef.removeEventListener(connectedListener);
        }
        connectedRef = db.getReference(".info/connected");
        connectedListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                boolean connected = Boolean.TRUE.equals(snapshot.getValue(Boolean.class));
                Log.d(TAG, "Firebase RTDB connected: " + connected);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, ".info/connected cancelled: " + error.getMessage());
            }
        };
        connectedRef.addValueEventListener(connectedListener);
    }

    public synchronized void stop() {
        stopInternal(true);
    }

    private void stopInternal(boolean clearCustomer) {
        if (incomingRef != null) {
            if (childEventListener != null) incomingRef.removeEventListener(childEventListener);
            if (valueEventListener != null) incomingRef.removeEventListener(valueEventListener);
            incomingRef.keepSynced(false);
        }
        incomingRef = null;
        childEventListener = null;
        valueEventListener = null;

        if (incomingRefByMobile != null) {
            if (childEventListenerByMobile != null) incomingRefByMobile.removeEventListener(childEventListenerByMobile);
            if (valueEventListenerByMobile != null) incomingRefByMobile.removeEventListener(valueEventListenerByMobile);
            incomingRefByMobile.keepSynced(false);
        }
        incomingRefByMobile = null;
        childEventListenerByMobile = null;
        valueEventListenerByMobile = null;

        if (connectedRef != null && connectedListener != null) {
            connectedRef.removeEventListener(connectedListener);
        }
        connectedRef = null;
        connectedListener = null;

        if (clearCustomer) {
            activeCustomerId = "";
            activeCustomerMobile = "";
            launchedCallId = "";
            launchedCallAtMs = 0L;
            ringingCallDedupSet.clear();
        }
    }

    private ChildEventListener createCallChildEventListener(final String pathLabel) {
        return new ChildEventListener() {
            @Override
            public void onChildAdded(@NonNull DataSnapshot snapshot, @Nullable String previousChildName) {
                Log.d(TAG, "[" + pathLabel + "] onChildAdded: key=" + snapshot.getKey() + ", value=" + snapshot.getValue());
                handleCallSnapshot(snapshot);
            }

            @Override
            public void onChildChanged(@NonNull DataSnapshot snapshot, @Nullable String previousChildName) {
                Log.d(TAG, "[" + pathLabel + "] onChildChanged: key=" + snapshot.getKey());
                handleCallSnapshot(snapshot);
            }

            @Override
            public void onChildRemoved(@NonNull DataSnapshot snapshot) {
                Log.d(TAG, "[" + pathLabel + "] onChildRemoved: key=" + snapshot.getKey());
                // Fix: clear dedup so the same callId can ring again if re-created
                String removedKey = snapshot.getKey();
                if (removedKey != null) {
                    ringingCallDedupSet.remove(removedKey);
                    if (removedKey.equals(launchedCallId)) {
                        launchedCallId = "";
                        launchedCallAtMs = 0L;
                    }
                }
            }

            @Override
            public void onChildMoved(@NonNull DataSnapshot snapshot, @Nullable String previousChildName) {
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "[" + pathLabel + "] RTDB listener cancelled: " + error.getMessage() + ", code=" + error.getCode());
            }
        };
    }

    /** Backup ValueEventListener — processes ALL children whenever anything changes */
    private ValueEventListener createValueEventListener(final String pathLabel) {
        return new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Log.d(TAG, "[" + pathLabel + "] ValueEventListener onDataChange: childrenCount=" + snapshot.getChildrenCount());
                for (DataSnapshot child : snapshot.getChildren()) {
                    handleCallSnapshot(child);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "[" + pathLabel + "] ValueEventListener cancelled: " + error.getMessage());
            }
        };
    }

    @SuppressWarnings("unchecked")
    private void handleCallSnapshot(@NonNull DataSnapshot snapshot) {
        Object rawValue = snapshot.getValue();
        if (!(rawValue instanceof Map)) {
            return;
        }

        Map<String, Object> map = (Map<String, Object>) rawValue;
        VoiceCallPayload payload = VoiceCallPayload.fromMap(snapshot.getKey(), map);
        if (payload == null || !payload.isValidForIncomingUi()) {
            return;
        }

        String status = safe(payload.getStatus()).toLowerCase();
        String callId = safe(payload.getCallId());
        if ("ended".equals(status)) {
            // Fix: clear dedup so the same callId can ring again after it ends
            ringingCallDedupSet.remove(callId);
            if (callId.equals(launchedCallId)) {
                launchedCallId = "";
                launchedCallAtMs = 0L;
            }
            return;
        }

        if (!"ringing".equals(status)) {
            return;
        }

        if (isStaleCall(map)) {
            return;
        }

        long now = System.currentTimeMillis();
        // Fix: allow re-ring if the same callId is ringing again after 30 seconds
        // (delivery boy retried or RTDB node was updated with a new ringing request)
        boolean isInDedup = ringingCallDedupSet.contains(callId);
        if (isInDedup) {
            long timeSinceLastLaunch = callId.equals(launchedCallId) ? (now - launchedCallAtMs) : Long.MAX_VALUE;
            if (timeSinceLastLaunch < 30_000L) {
                return; // genuine rapid duplicate, skip
            }
            // Enough time passed — treat as a fresh ring attempt
            ringingCallDedupSet.remove(callId);
        }

        if (callId.equals(launchedCallId) && (now - launchedCallAtMs) < 2500L) {
            return;
        }

        ringingCallDedupSet.add(callId);
        launchedCallId = callId;
        launchedCallAtMs = now;

        // Derive signal path from the snapshot's actual database reference
        String signalPath = buildSignalPathFromSnapshot(snapshot);
        launchIncomingCallUi(payload, signalPath);
    }

    private String buildSignalPathFromSnapshot(@NonNull DataSnapshot snapshot) {
        DatabaseReference ref = snapshot.getRef();
        // Build the path: voice_call_signaling / customer_{x} / incoming / {callId}
        StringBuilder path = new StringBuilder();
        DatabaseReference cursor = ref;
        java.util.LinkedList<String> parts = new java.util.LinkedList<>();
        while (cursor != null && cursor.getKey() != null) {
            parts.addFirst(cursor.getKey());
            cursor = cursor.getParent();
        }
        for (int i = 0; i < parts.size(); i++) {
            if (i > 0) path.append("/");
            path.append(parts.get(i));
        }
        return path.toString();
    }

    private static final String CALL_CHANNEL_ID = "call_channel";
    private static final int INCOMING_CALL_NOTIFICATION_ID = 9001;

    private void launchIncomingCallUi(@NonNull VoiceCallPayload payload, @NonNull String signalPath) {
        if (appContext == null || isEmpty(activeCustomerId)) {
            return;
        }

        if (isEmpty(signalPath)) {
            signalPath = "voice_call_signaling/customer_" + activeCustomerId + "/incoming/" + payload.getCallId();
        }
        Intent intent = AgoraCallActivity.createIncomingIntent(appContext, payload, signalPath);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_SINGLE_TOP
                | Intent.FLAG_ACTIVITY_CLEAR_TOP
                | Intent.FLAG_ACTIVITY_NO_USER_ACTION);  // required for over-lockscreen launch

        // Post full-screen notification first (works on all Android versions for background/killed).
        postCallNotification(intent, payload);

        // Acquire wakelock so screen/CPU stays on long enough to start the activity
        acquireWakeLockBriefly();

        // Also try startActivity directly — works when app is in foreground or on some OEMs
        try {
            appContext.startActivity(intent);
        } catch (Exception e) {
            Log.w(TAG, "startActivity failed (background restriction) — notification handles it", e);
        }
    }

    private void acquireWakeLockBriefly() {
        try {
            PowerManager pm = (PowerManager) appContext.getSystemService(Context.POWER_SERVICE);
            if (pm == null) return;
            @SuppressWarnings("deprecation")
            PowerManager.WakeLock wl = pm.newWakeLock(
                    PowerManager.PARTIAL_WAKE_LOCK | PowerManager.ACQUIRE_CAUSES_WAKEUP,
                    "Foodzippy:IncomingCallRTDB");
            wl.acquire(3_000L); // auto-releases after 3 s
        } catch (Exception e) {
            Log.w(TAG, "WakeLock acquire failed (non-fatal): " + e.getMessage());
        }
    }

    private void postCallNotification(@NonNull Intent callIntent, @NonNull VoiceCallPayload payload) {
        try {
            ensureCallNotificationChannel();

            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                flags |= PendingIntent.FLAG_IMMUTABLE;
            }

            PendingIntent fullScreenPi = PendingIntent.getActivity(
                    appContext, INCOMING_CALL_NOTIFICATION_ID, callIntent, flags);

            String displayName = isEmpty(payload.getCallerName()) ? "Delivery Partner" : payload.getCallerName();

            NotificationCompat.Builder builder = new NotificationCompat.Builder(appContext, CALL_CHANNEL_ID)
                    .setSmallIcon(R.mipmap.ic_launcher)
                    .setContentTitle("Incoming Call")
                    .setContentText(displayName + " is calling")
                    .setPriority(NotificationCompat.PRIORITY_MAX)
                    .setCategory(NotificationCompat.CATEGORY_CALL)
                    .setAutoCancel(false)
                    .setOngoing(true)
                    .setContentIntent(fullScreenPi);

            // Full-screen intent — shows call UI over lock screen
            boolean canFullScreen = true;
            if (Build.VERSION.SDK_INT >= 34) { // UPSIDE_DOWN_CAKE
                NotificationManager nmCheck = (NotificationManager) appContext.getSystemService(Context.NOTIFICATION_SERVICE);
                canFullScreen = (nmCheck != null && nmCheck.canUseFullScreenIntent());
            }
            if (canFullScreen) {
                builder.setFullScreenIntent(fullScreenPi, true);
            }

            NotificationManager nm = (NotificationManager) appContext.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) {
                nm.notify(INCOMING_CALL_NOTIFICATION_ID, builder.build());
                Log.d(TAG, "Call notification posted from RTDB listener: " + displayName);
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to post call notification", e);
        }
    }

    private void ensureCallNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || appContext == null) return;
        NotificationManager nm = (NotificationManager) appContext.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null || nm.getNotificationChannel(CALL_CHANNEL_ID) != null) return;
        NotificationChannel channel = new NotificationChannel(
                CALL_CHANNEL_ID, "Incoming Calls", NotificationManager.IMPORTANCE_HIGH);
        channel.setDescription("Incoming voice calls from your delivery partner");
        channel.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        channel.enableVibration(true);
        channel.setVibrationPattern(new long[]{0, 1000, 500, 1000});
        nm.createNotificationChannel(channel);
    }

    private boolean isStaleCall(@NonNull Map<String, Object> callMap) {
        long createdAt = readLong(callMap.get("created_at"));
        if (createdAt <= 0L) {
            return false;
        }

        long age = System.currentTimeMillis() - createdAt;
        return age > STALE_CALL_MAX_AGE_MS;
    }

    private long readLong(Object value) {
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }

        if (value instanceof String) {
            try {
                return Long.parseLong(((String) value).trim());
            } catch (Exception ignored) {
                return -1L;
            }
        }

        return -1L;
    }

    private String safe(String value) {
        return value == null ? "" : value.trim();
    }

    private boolean isEmpty(String value) {
        return value == null || value.trim().isEmpty();
    }
}

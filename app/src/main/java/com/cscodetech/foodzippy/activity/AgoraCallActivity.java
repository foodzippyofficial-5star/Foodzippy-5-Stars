package com.cscodetech.foodzippy.activity;

import android.Manifest;
import android.app.KeyguardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.util.Log;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.call.RealtimeCallManager;
import com.cscodetech.foodzippy.call.VoiceCallPayload;
import com.cscodetech.foodzippy.model.User;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ServerValue;
import com.google.firebase.database.ValueEventListener;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import io.agora.rtc2.ChannelMediaOptions;
import io.agora.rtc2.Constants;
import io.agora.rtc2.IRtcEngineEventHandler;
import io.agora.rtc2.RtcEngine;
import io.agora.rtc2.RtcEngineConfig;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

import org.json.JSONObject;

public class AgoraCallActivity extends AppCompatActivity {

    public static final String EXTRA_IS_INCOMING = "extra_is_incoming";
    public static final String EXTRA_SIGNAL_PATH = "extra_signal_path";

    private static final String TAG = "AgoraCallActivity";
    private static final int REQ_RECORD_AUDIO = 901;
    private static final String DEFAULT_AGORA_APP_ID = "972d1793aade4ebe821f915d109e8c8c";
    private static final String AGORA_TOKEN_API_URL =
            com.cscodetech.foodzippy.retrofit.APIClient.baseUrl
            + com.cscodetech.foodzippy.retrofit.APIClient.APPEND_URL
            + "generate_agora_token.php";
    private static final int AGORA_ERR_TOKEN_EXPIRED = 110;
    private boolean tokenRefreshInProgress = false;

    private TextView txtCallTitle;
    private TextView txtCallerName;
    private TextView txtCallStatus;
    private TextView txtCallOrder;
    private View actionLayout;
    private MaterialButton btnAccept;
    private MaterialButton btnReject;
    private MaterialButton btnEndCall;

    private VoiceCallPayload payload;
    private boolean isIncoming;
    private String signalPath = "";

    private DatabaseReference callRef;
    private ValueEventListener callStatusListener;

    private RtcEngine rtcEngine;
    private boolean joiningChannel = false;
    private boolean joinedChannel = false;
    private boolean endingCall = false;

    private MediaPlayer ringtonePlayer;
    private Vibrator vibrator;
    private final Handler ringtoneTimeoutHandler = new Handler(Looper.getMainLooper());
    private static final long RINGING_TIMEOUT_MS = 60_000L;
    // Minimum time the call screen must stay visible before RTDB status can dismiss it.
    // Prevents the 1-second flash caused by the delivery-boy side marking "ended" in a
    // race with the activity opening.
    private static final long MIN_CALL_DISPLAY_MS = 5000L;
    private long activityStartTimeMs = 0L;

    private final IRtcEngineEventHandler rtcEventHandler = new IRtcEngineEventHandler() {
        @Override
        public void onJoinChannelSuccess(String channel, int uid, int elapsed) {
            runOnUiThread(() -> {
                joiningChannel = false;
                joinedChannel = true;
                showConnectedUi("Connected");
            });
        }

        @Override
        public void onUserJoined(int uid, int elapsed) {
            runOnUiThread(() -> showConnectedUi("Call connected"));
        }

        @Override
        public void onUserOffline(int uid, int reason) {
            runOnUiThread(() -> {
                txtCallStatus.setText("Call ended");
                if (!endingCall) {
                    endCallAndFinish("remote_ended");
                }
            });
        }

        @Override
        public void onError(int err) {
            runOnUiThread(() -> {
                joiningChannel = false;
                if (err == AGORA_ERR_TOKEN_EXPIRED && !tokenRefreshInProgress && !endingCall) {
                    tokenRefreshInProgress = true;
                    txtCallStatus.setText("Refreshing token...");
                    try { if (rtcEngine != null) rtcEngine.leaveChannel(); } catch (Exception ignored) {}
                    joinedChannel = false;
                    joiningChannel = false;
                    int uid = resolveCustomerUid();
                    fetchCustomerTokenAndJoin(payload.getChannelName(), uid);
                    return;
                }
                txtCallStatus.setText("Call failed to connect");
                Toast.makeText(AgoraCallActivity.this, "Call error: " + err, Toast.LENGTH_SHORT).show();
            });
        }
    };

    public static Intent createIncomingIntent(Context context, VoiceCallPayload payload, String signalPath) {
        Intent intent = new Intent(context, AgoraCallActivity.class);
        intent.putExtra(EXTRA_IS_INCOMING, true);
        intent.putExtra(EXTRA_SIGNAL_PATH, safe(signalPath));
        if (payload != null) {
            payload.writeToIntent(intent);
        }
        return intent;
    }

    public static Intent createOutgoingIntent(Context context, VoiceCallPayload payload, String signalPath) {
        Intent intent = new Intent(context, AgoraCallActivity.class);
        intent.putExtra(EXTRA_IS_INCOMING, false);
        intent.putExtra(EXTRA_SIGNAL_PATH, safe(signalPath));
        if (payload != null) {
            payload.writeToIntent(intent);
        }
        return intent;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Dismiss any pending incoming-call notification (shown when app was killed/background)
        android.app.NotificationManager nm =
                (android.app.NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) nm.cancel(9001);

        // Ensure the call screen shows over lock screen and wakes the device.
        // Set window flags BEFORE setContentView so they take effect immediately.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) { // API 27+
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        }
        // FLAG_KEEP_SCREEN_ON + FLAG_TURN_SCREEN_ON must be set on the window on all versions.
        getWindow().addFlags(
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                        | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                        | WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                        | WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
        );
        // Dismiss the keyguard (lock screen) so the call UI appears on top
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            KeyguardManager km = (KeyguardManager) getSystemService(Context.KEYGUARD_SERVICE);
            if (km != null) {
                km.requestDismissKeyguard(this, null);
            }
        }

        setContentView(R.layout.activity_agora_call);

        bindViews();
        readIntent();

        if (payload == null || !payload.isValidForIncomingUi()) {
            Toast.makeText(this, "Invalid call payload", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        activityStartTimeMs = System.currentTimeMillis();

        bindCallReference();
        bindCallStatusListener();
        bindActions();
        renderInitialUi();

        if (!isIncoming) {
            ensureAudioPermissionThenJoin();
        }
    }

    @Override
    protected void onDestroy() {
        stopRingtoneAndVibration();
        ringtoneTimeoutHandler.removeCallbacksAndMessages(null);
        removeCallStatusListener();
        leaveAndDestroyRtc();
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        endCallAndFinish("customer_ended");
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != REQ_RECORD_AUDIO) {
            return;
        }

        if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            joinAgoraChannel();
            return;
        }

        Toast.makeText(this, "Microphone permission is required for voice call", Toast.LENGTH_LONG).show();
        if (isIncoming) {
            rejectIncomingCall();
        } else {
            endCallAndFinish("mic_permission_denied");
        }
    }

    private void bindViews() {
        txtCallTitle = findViewById(R.id.txt_call_title);
        txtCallerName = findViewById(R.id.txt_caller_name);
        txtCallStatus = findViewById(R.id.txt_call_status);
        txtCallOrder = findViewById(R.id.txt_call_order);
        actionLayout = findViewById(R.id.layout_call_actions);
        btnAccept = findViewById(R.id.btn_accept);
        btnReject = findViewById(R.id.btn_reject);
        btnEndCall = findViewById(R.id.btn_end_call);
    }

    private void readIntent() {
        payload = VoiceCallPayload.fromIntent(getIntent());
        isIncoming = getIntent().getBooleanExtra(EXTRA_IS_INCOMING, true);
        signalPath = safe(getIntent().getStringExtra(EXTRA_SIGNAL_PATH));
        if (payload != null && isEmpty(payload.getAppId())) {
            payload.setAppId(DEFAULT_AGORA_APP_ID);
        }
    }

    private void bindCallReference() {
        if (isEmpty(signalPath)) {
            return;
        }

        DatabaseReference root = FirebaseDatabase.getInstance(RealtimeCallManager.RTDB_URL).getReference();
        String[] segments = signalPath.split("/");
        DatabaseReference cursor = root;
        for (String segment : segments) {
            if (!isEmpty(segment)) {
                cursor = cursor.child(segment);
            }
        }
        callRef = cursor;
    }

    private void bindCallStatusListener() {
        if (callRef == null) {
            return;
        }

        callStatusListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                // How long has this activity been visible?
                long displayedMs = System.currentTimeMillis() - activityStartTimeMs;
                // Guard: if the user hasn't had MIN_CALL_DISPLAY_MS to see the screen yet
                // AND the call is still ringing (not connected, not being ended by user),
                // ignore premature "ended"/missing-node signals. This fixes the 1-second
                // flash caused by a race where the delivery-boy side marks "ended" before
                // the customer's AgoraCallActivity finishes opening.
                boolean withinGuardWindow = displayedMs < MIN_CALL_DISPLAY_MS
                        && !joinedChannel && !endingCall;

                if (!snapshot.exists()) {
                    if (withinGuardWindow) return;
                    if (!endingCall) finish();
                    return;
                }

                String remoteStatus = safe(String.valueOf(snapshot.child("status").getValue()));
                if ("ended".equalsIgnoreCase(remoteStatus)) {
                    if (withinGuardWindow) return;
                    if (!endingCall) {
                        txtCallStatus.setText("Call ended");
                        finish();
                    }
                    return;
                }

                if ("connected".equalsIgnoreCase(remoteStatus)) {
                    showConnectedUi("Call connected");
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "Call status listener cancelled: " + error.getMessage());
            }
        };

        callRef.addValueEventListener(callStatusListener);
    }

    private void removeCallStatusListener() {
        if (callRef != null && callStatusListener != null) {
            callRef.removeEventListener(callStatusListener);
        }
        callStatusListener = null;
    }

    private void bindActions() {
        btnAccept.setOnClickListener(v -> acceptIncomingCall());
        btnReject.setOnClickListener(v -> rejectIncomingCall());
        btnEndCall.setOnClickListener(v -> endCallAndFinish("customer_ended"));
    }

    private void renderInitialUi() {
        String displayName = payload.getCallerName();
        if (!isIncoming) {
            displayName = "Delivery Partner";
        }
        txtCallerName.setText(isEmpty(displayName) ? "Delivery Partner" : displayName);

        if (!isEmpty(payload.getOrderId())) {
            txtCallOrder.setText("Order #" + payload.getOrderId());
        } else {
            txtCallOrder.setText("");
        }

        if (isIncoming) {
            txtCallTitle.setText("Incoming call");
            txtCallStatus.setText("Ringing...");
            actionLayout.setVisibility(View.VISIBLE);
            btnEndCall.setVisibility(View.GONE);
            startRingtoneAndVibration();
            startRingingTimeout();
        } else {
            txtCallTitle.setText("Calling delivery partner");
            txtCallStatus.setText("Connecting to channel...");
            actionLayout.setVisibility(View.GONE);
            btnEndCall.setVisibility(View.VISIBLE);
        }
    }

    private void acceptIncomingCall() {
        stopRingtoneAndVibration();
        // For incoming calls, we only need callId, channelName and appId.
        // Token will be fetched for customer's own UID in joinAgoraChannel().
        if (isEmpty(payload.getCallId()) || isEmpty(payload.getChannelName())) {
            Toast.makeText(this, "Call details are incomplete", Toast.LENGTH_SHORT).show();
            rejectIncomingCall();
            return;
        }
        if (isEmpty(payload.getAppId())) {
            payload.setAppId(DEFAULT_AGORA_APP_ID);
        }

        updateCallStatus("connected", null, true, false);
        ensureAudioPermissionThenJoin();
    }

    private void rejectIncomingCall() {
        stopRingtoneAndVibration();
        updateCallStatus("ended", "customer_rejected", false, true);
        endLocalCall(false);
        finish();
    }

    private void endCallAndFinish(String reason) {
        if (endingCall) {
            return;
        }
        endingCall = true;

        updateCallStatus("ended", reason, false, true);
        endLocalCall(true);
        finish();
    }

    private void ensureAudioPermissionThenJoin() {
        if (joinedChannel || joiningChannel) {
            return;
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.RECORD_AUDIO}, REQ_RECORD_AUDIO);
            return;
        }

        joinAgoraChannel();
    }

    private void joinAgoraChannel() {
        if (joinedChannel || joiningChannel) {
            return;
        }

        // For outgoing calls, we need the full payload (including pre-fetched token).
        // For incoming calls, we only need channelName and appId (token will be fetched).
        if (!isIncoming && !payload.isValidForAgoraJoin()) {
            Toast.makeText(this, "Invalid Agora call details", Toast.LENGTH_SHORT).show();
            return;
        }
        if (isIncoming && (isEmpty(payload.getChannelName()) || isEmpty(payload.getAppId()))) {
            Toast.makeText(this, "Incomplete call channel info", Toast.LENGTH_SHORT).show();
            return;
        }

        // Resolve customer's own UID
        int customerUid = resolveCustomerUid();

        if (isIncoming) {
            // For incoming calls, the delivery boy has already generated a customer token
            // and written it to RTDB (as user_token / token). Try to read it directly first;
            // only fall back to a separate HTTP API call if RTDB token is empty.
            txtCallStatus.setText("Connecting call...");
            joiningChannel = true;
            fetchTokenFromRtdbThenJoin(payload.getChannelName(), customerUid);
        } else {
            // For outgoing calls, the token was already generated for the customer's UID.
            joinAgoraChannelWithToken(payload.getToken(), payload.getChannelName(), customerUid);
        }
    }

    private int resolveCustomerUid() {
        int customerUid = payload.getReceiverUid();
        if (customerUid <= 0) {
            try {
                SessionManager sm = new SessionManager(this);
                User user = sm.getUserDetails("");
                if (user != null && user.getId() != null) {
                    customerUid = Integer.parseInt(user.getId().trim());
                }
            } catch (Exception e) {
                Log.e(TAG, "Failed to parse customer uid", e);
            }
        }
        if (customerUid <= 0) {
            customerUid = (int) (System.currentTimeMillis() % 100000) + 10000;
        }
        return customerUid;
    }

    /**
     * STEP 1: Try to read the customer's token directly from Firebase RTDB (the delivery boy
     * already generated it via generate_agora_token.php and wrote it as user_token / token).
     * If RTDB has a valid token, join immediately — no extra HTTP call needed.
     * If RTDB token is empty (e.g. FCM path, or delivery boy API hasn't responded yet), fall
     * back to fetchCustomerTokenAndJoin which calls the token API directly.
     */
    private void fetchTokenFromRtdbThenJoin(String channelName, int customerUid) {
        if (callRef == null) {
            Log.w(TAG, "callRef is null, falling back to HTTP token API");
            fetchCustomerTokenAndJoin(channelName, customerUid);
            return;
        }

        callRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (endingCall || joinedChannel) {
                    joiningChannel = false;
                    return;
                }

                // Try all possible token field names the delivery boy might write
                String rtdbToken = "";
                if (snapshot.exists()) {
                    Object userTokenObj = snapshot.child("user_token").getValue();
                    Object tokenObj = snapshot.child("token").getValue();
                    if (userTokenObj != null && !String.valueOf(userTokenObj).trim().isEmpty()) {
                        rtdbToken = String.valueOf(userTokenObj).trim();
                    } else if (tokenObj != null && !String.valueOf(tokenObj).trim().isEmpty()) {
                        rtdbToken = String.valueOf(tokenObj).trim();
                    }

                    // Also read user_uid if available — might be more accurate than our resolved UID
                    Object userUidObj = snapshot.child("user_uid").getValue();
                    if (userUidObj != null) {
                        try {
                            int rtdbUserUid = Integer.parseInt(String.valueOf(userUidObj).trim());
                            if (rtdbUserUid > 0) {
                                Log.d(TAG, "Using user_uid from RTDB: " + rtdbUserUid + " (was " + customerUid + ")");
                                joinWithResolvedToken(rtdbToken, channelName, rtdbUserUid);
                                return;
                            }
                        } catch (NumberFormatException ignored) {}
                    }
                }

                joinWithResolvedToken(rtdbToken, channelName, customerUid);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "RTDB token read failed: " + error.getMessage() + ", falling back to API");
                runOnUiThread(() -> fetchCustomerTokenAndJoin(channelName, customerUid));
            }
        });
    }

    private void joinWithResolvedToken(String rtdbToken, String channelName, int customerUid) {
        if (!isEmpty(rtdbToken)) {
            Log.d(TAG, "Got customer token from RTDB, tokenLen=" + rtdbToken.length() + ", joining directly");
            final String token = rtdbToken;
            final int uid = customerUid;
            runOnUiThread(() -> joinAgoraChannelWithToken(token, channelName, uid));
        } else {
            Log.d(TAG, "RTDB token is empty, falling back to HTTP token API");
            runOnUiThread(() -> fetchCustomerTokenAndJoin(channelName, customerUid));
        }
    }

    /**
     * STEP 2 (fallback): If RTDB doesn't have a token, call generate_agora_token.php directly.
     * Sends the same fields the delivery boy sends so the server can generate a proper token.
     */
    private void fetchCustomerTokenAndJoin(String channelName, int customerUid) {
        txtCallStatus.setText("Fetching call token...");
        try {
            JSONObject tokenBody = new JSONObject();
            tokenBody.put("channel_name", channelName);
            tokenBody.put("uid", customerUid);
            // Send the same fields the delivery boy sends so the server recognizes the request
            tokenBody.put("user_uid", customerUid);
            tokenBody.put("user_id", customerUid);
            if (!isEmpty(payload.getOrderId())) {
                tokenBody.put("order_id", payload.getOrderId());
            }

            RequestBody requestBody = RequestBody.create(
                    MediaType.parse("application/json"),
                    tokenBody.toString()
            );

            Request request = new Request.Builder()
                    .url(AGORA_TOKEN_API_URL)
                    .addHeader("Content-Type", "application/json")
                    .post(requestBody)
                    .build();

            OkHttpClient client = new OkHttpClient.Builder().retryOnConnectionFailure(true).build();

            client.newCall(request).enqueue(new okhttp3.Callback() {
                @Override
                public void onFailure(@NonNull okhttp3.Call call, @NonNull IOException e) {
                    Log.e(TAG, "Token API failed for incoming call", e);
                    runOnUiThread(() -> {
                        // Last resort: try joining without token (works when Agora App Certificate is NOT enabled)
                        Log.w(TAG, "Trying null-token join as last resort");
                        joinAgoraChannelWithToken(null, channelName, customerUid);
                    });
                }

                @Override
                public void onResponse(@NonNull okhttp3.Call call, @NonNull Response response) throws IOException {
                    String responseBody = response.body() != null ? response.body().string() : "";
                    Log.d(TAG, "Token API response: HTTP " + response.code() + " body=" + responseBody);
                    if (!response.isSuccessful()) {
                        Log.e(TAG, "Token API HTTP " + response.code() + ": " + responseBody);
                        runOnUiThread(() -> {
                            Log.w(TAG, "Token API failed, trying null-token join");
                            joinAgoraChannelWithToken(null, channelName, customerUid);
                        });
                        return;
                    }

                    try {
                        JSONObject tokenResponse = new JSONObject(responseBody);
                        boolean ok = "true".equalsIgnoreCase(tokenResponse.optString("Result"))
                                || "200".equalsIgnoreCase(tokenResponse.optString("ResponseCode"));

                        if (!ok) {
                            Log.w(TAG, "Token API returned non-success result, trying null-token join");
                            runOnUiThread(() -> joinAgoraChannelWithToken(null, channelName, customerUid));
                            return;
                        }

                        // Read token from multiple possible fields (server may return different field names)
                        String newToken = tokenResponse.optString("token", "");
                        if (newToken.isEmpty()) {
                            newToken = tokenResponse.optString("user_token", "");
                        }
                        if (newToken.isEmpty()) {
                            newToken = tokenResponse.optString("rider_token", "");
                        }
                        if (newToken.isEmpty()) {
                            newToken = tokenResponse.optString("rtc_token", "");
                        }
                        if (newToken.isEmpty()) {
                            newToken = tokenResponse.optString("agora_token", "");
                        }

                        // Also check if server returned a specific user_uid to use
                        int serverUid = tokenResponse.optInt("user_uid", 0);
                        if (serverUid <= 0) {
                            serverUid = tokenResponse.optInt("uid", 0);
                        }
                        final int finalUid = serverUid > 0 ? serverUid : customerUid;

                        if (newToken.isEmpty()) {
                            Log.w(TAG, "All token fields empty, trying null-token join");
                            runOnUiThread(() -> joinAgoraChannelWithToken(null, channelName, finalUid));
                            return;
                        }

                        Log.d(TAG, "Got customer token from API, tokenLen=" + newToken.length() + " uid=" + finalUid);
                        final String finalToken = newToken;
                        runOnUiThread(() -> joinAgoraChannelWithToken(finalToken, channelName, finalUid));
                    } catch (Exception e) {
                        Log.e(TAG, "Token response parse failed", e);
                        runOnUiThread(() -> {
                            Log.w(TAG, "Parse failed, trying null-token join");
                            joinAgoraChannelWithToken(null, channelName, customerUid);
                        });
                    }
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "Failed to request customer token", e);
            joinAgoraChannelWithToken(null, channelName, customerUid);
        }
    }

    private void joinAgoraChannelWithToken(String token, String channelName, int customerUid) {
        if (joinedChannel || endingCall) {
            joiningChannel = false;
            return;
        }

        txtCallStatus.setText("Joining call...");
        joiningChannel = true;

        try {
            if (rtcEngine == null) {
                RtcEngineConfig config = new RtcEngineConfig();
                config.mContext = getApplicationContext();
                config.mAppId = payload.getAppId();
                config.mEventHandler = rtcEventHandler;
                rtcEngine = RtcEngine.create(config);
                rtcEngine.setChannelProfile(Constants.CHANNEL_PROFILE_COMMUNICATION);
                rtcEngine.setClientRole(Constants.CLIENT_ROLE_BROADCASTER);
                rtcEngine.enableAudio();
                rtcEngine.setEnableSpeakerphone(true);
            }

            ChannelMediaOptions mediaOptions = new ChannelMediaOptions();
            mediaOptions.channelProfile = Constants.CHANNEL_PROFILE_COMMUNICATION;
            mediaOptions.clientRoleType = Constants.CLIENT_ROLE_BROADCASTER;
            mediaOptions.autoSubscribeAudio = true;
            mediaOptions.publishMicrophoneTrack = true;

            Log.d(TAG, "Joining Agora channel=" + channelName
                    + " with customerUid=" + customerUid
                    + " appId=" + payload.getAppId()
                    + " tokenLen=" + (token != null ? token.length() : 0));

            int result = rtcEngine.joinChannel(
                    token,
                    channelName,
                    customerUid,
                    mediaOptions
            );

            if (result != 0) {
                joiningChannel = false;
                Log.e(TAG, "joinChannel failed with code=" + result);
                txtCallStatus.setText("Unable to join call (" + result + ")");
                updateCallStatus("ended", "join_failed_" + result, false, true);
            }
        } catch (Exception e) {
            joiningChannel = false;
            Log.e(TAG, "joinAgoraChannel failed", e);
            txtCallStatus.setText("Unable to start call");
        }
    }

    private void leaveAndDestroyRtc() {
        try {
            if (rtcEngine != null) {
                rtcEngine.leaveChannel();
                RtcEngine.destroy();
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to destroy rtc engine", e);
        }
        rtcEngine = null;
        joinedChannel = false;
        joiningChannel = false;
    }

    private void endLocalCall(boolean leaveChannel) {
        if (leaveChannel) {
            leaveAndDestroyRtc();
        }
    }

    private void showConnectedUi(String status) {
        stopRingtoneAndVibration();
        txtCallTitle.setText("In call");
        txtCallStatus.setText(status);
        actionLayout.setVisibility(View.GONE);
        btnEndCall.setVisibility(View.VISIBLE);
    }

    private void updateCallStatus(String status, @Nullable String endReason, boolean setConnectedAt, boolean setEndedAt) {
        if (callRef == null) {
            return;
        }

        Map<String, Object> update = new HashMap<>();
        update.put("status", status);
        update.put("updated_at", ServerValue.TIMESTAMP);

        if (setConnectedAt) {
            update.put("connected_at", ServerValue.TIMESTAMP);
        }

        if (setEndedAt) {
            update.put("ended_at", ServerValue.TIMESTAMP);
        }

        if (!isEmpty(endReason)) {
            update.put("end_reason", endReason);
        }

        callRef.updateChildren(update);
    }

    private static String safe(String value) {
        return value == null ? "" : value.trim();
    }

    private static boolean isEmpty(String value) {
        return value == null || value.trim().isEmpty();
    }

    private void startRingtoneAndVibration() {
        try {
            Uri ringtoneUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE);
            ringtonePlayer = new MediaPlayer();
            ringtonePlayer.setDataSource(this, ringtoneUri);
            ringtonePlayer.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build());
            ringtonePlayer.setLooping(true);
            ringtonePlayer.prepare();
            ringtonePlayer.start();
        } catch (Exception e) {
            Log.e(TAG, "Failed to start ringtone", e);
        }

        try {
            vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            if (vibrator != null && vibrator.hasVibrator()) {
                long[] pattern = {0, 1000, 1000};
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0));
                } else {
                    vibrator.vibrate(pattern, 0);
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to start vibration", e);
        }
    }

    private void stopRingtoneAndVibration() {
        try {
            if (ringtonePlayer != null) {
                if (ringtonePlayer.isPlaying()) {
                    ringtonePlayer.stop();
                }
                ringtonePlayer.release();
                ringtonePlayer = null;
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to stop ringtone", e);
        }

        try {
            if (vibrator != null) {
                vibrator.cancel();
                vibrator = null;
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to stop vibration", e);
        }
    }

    private void startRingingTimeout() {
        ringtoneTimeoutHandler.postDelayed(() -> {
            if (!joinedChannel && !endingCall) {
                stopRingtoneAndVibration();
                updateCallStatus("ended", "ringing_timeout", false, true);
                txtCallStatus.setText("Missed call");
                new Handler(Looper.getMainLooper()).postDelayed(this::finish, 1500L);
            }
        }, RINGING_TIMEOUT_MS);
    }
}

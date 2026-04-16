package com.cscodetech.foodzippy.activity;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.chat.UserSupportChatSocketManager;
import com.cscodetech.foodzippy.fcm.FcmTokenHelper;
import com.cscodetech.foodzippy.fcm.FcmTokenSyncManager;
import com.cscodetech.foodzippy.model.ChatAuthResponse;
import com.cscodetech.foodzippy.model.SupportChatMessage;
import com.cscodetech.foodzippy.model.SupportChatSession;
import com.cscodetech.foodzippy.model.User;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.retrofit.UserService;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.google.gson.JsonObject;

import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class HelpSupportChatActivity extends BaseActivity {

    private static final String TAG = "HelpSupportChat";
    private static final int HISTORY_LIMIT = 150;
    private static final long[] RECONNECT_DELAYS_MS = new long[]{2000L, 4000L, 8000L, 16000L, 20000L};
    private static final long CONNECT_WATCHDOG_MS = 15000L;

    private RecyclerView recyclerChat;
    private EditText editMessage;
    private TextView btnSend;
    private TextView txtConnectionStatus;

    private ChatMessageAdapter chatAdapter;
    private final List<SupportChatMessage> chatMessages = new ArrayList<>();

    private SessionManager sessionManager;
    private User currentUser;
    private String currentUserId = "";
    private String fcmToken = "";
    private String chatId = "";

    private boolean historyLoaded = false;
    private boolean isScreenDestroyed = false;
    private int reconnectAttempt = 0;

    private Runnable pendingReconnectRunnable;
    private Runnable pendingConnectWatchdogRunnable;
    private final Handler uiHandler = new Handler(Looper.getMainLooper());
    private final UserSupportChatSocketManager socketManager = new UserSupportChatSocketManager();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_help_support_chat);

        initViews();
        initUserSession();

        if (TextUtils.isEmpty(currentUserId)) {
            Toast.makeText(this, "Please login to use support chat", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        setupChatList();
        applyKeyboardInsets();

        updateConnectionState("Preparing support chat...", false);
        bootstrapSupportChat();
    }

    @Override
    protected void onDestroy() {
        isScreenDestroyed = true;
        clearScheduledReconnect();
        clearConnectWatchdog();
        socketManager.disconnect();
        super.onDestroy();
    }

    private void initViews() {
        ImageView imgBack = findViewById(R.id.img_back);
        recyclerChat = findViewById(R.id.recycler_chat);
        editMessage = findViewById(R.id.edit_message);
        btnSend = findViewById(R.id.btn_send);
        txtConnectionStatus = findViewById(R.id.txt_connection_status);

        imgBack.setOnClickListener(v -> finish());
        btnSend.setOnClickListener(v -> sendMessage());
    }

    private void initUserSession() {
        sessionManager = new SessionManager(this);
        currentUser = sessionManager.getUserDetails(SessionManager.user);
        currentUserId = currentUser != null ? safeTrim(currentUser.getId()) : "";
        chatId = "user_" + currentUserId;
    }

    private void setupChatList() {
        recyclerChat.setLayoutManager(new LinearLayoutManager(this));
        recyclerChat.setItemAnimator(null);
        chatAdapter = new ChatMessageAdapter(chatMessages, currentUserId);
        recyclerChat.setAdapter(chatAdapter);
    }

    private void bootstrapSupportChat() {
        requestFcmToken(false, () -> {
            syncFcmTokenBestEffort();
            loadHistoryThenConnect();
        }, () -> {
            updateConnectionState("Unable to initialize FCM token", false);
            Toast.makeText(this, "Unable to start support chat. Please try again.", Toast.LENGTH_SHORT).show();
            scheduleReconnect();
        });
    }

    private void loadHistoryThenConnect() {
        if (historyLoaded) {
            fetchSocketSessionAndConnect();
            return;
        }

        updateConnectionState("Loading chat history...", false);
        fetchChatHistory(() -> {
            historyLoaded = true;
            fetchSocketSessionAndConnect();
        });
    }

    private void fetchChatHistory(Runnable onComplete) {
        if (TextUtils.isEmpty(currentUserId) || TextUtils.isEmpty(fcmToken)) {
            if (onComplete != null) {
                onComplete.run();
            }
            return;
        }

        try {
            JSONObject requestJson = new JSONObject();
            requestJson.put("user_id", currentUserId);
            requestJson.put("token", fcmToken);
            requestJson.put("chat_id", chatId);
            requestJson.put("limit", HISTORY_LIMIT);

            RequestBody body = RequestBody.create(
                    MediaType.parse("application/json; charset=utf-8"),
                    requestJson.toString()
            );

            UserService service = APIClient.getInterface();
            service.getSupportChatHistory(body).enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    if (response.isSuccessful() && response.body() != null) {
                        List<SupportChatMessage> history = SupportChatMessage.parseHistory(
                                response.body(),
                                chatId,
                                currentUserId
                        );
                        chatMessages.clear();
                        chatMessages.addAll(history);
                        chatAdapter.notifyDataSetChanged();
                        scrollToBottom();
                    } else {
                        Log.w(TAG, "Chat history API failed: HTTP " + response.code());
                    }

                    if (onComplete != null) {
                        onComplete.run();
                    }
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    Log.e(TAG, "Chat history API failure: " + t.getMessage(), t);
                    if (onComplete != null) {
                        onComplete.run();
                    }
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "Unable to build history request: " + e.getMessage(), e);
            if (onComplete != null) {
                onComplete.run();
            }
        }
    }

    private void fetchSocketSessionAndConnect() {
        if (TextUtils.isEmpty(currentUserId) || TextUtils.isEmpty(fcmToken)) {
            handleConnectionFailure("Missing user session or FCM token");
            return;
        }

        updateConnectionState("Connecting to support...", false);

        try {
            JSONObject requestJson = new JSONObject();
            requestJson.put("user_id", currentUserId);
            requestJson.put("token", fcmToken);

            RequestBody body = RequestBody.create(
                    MediaType.parse("application/json; charset=utf-8"),
                    requestJson.toString()
            );

            APIClient.getInterface().getSupportChatWsToken(body).enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    if (!response.isSuccessful() || response.body() == null) {
                        handleConnectionFailure("Unable to connect (HTTP " + response.code() + ")");
                        return;
                    }

                    ChatAuthResponse authResponse = ChatAuthResponse.fromJson(response.body());
                    if (!authResponse.isSuccess() || authResponse.getSession() == null) {
                        String message = !TextUtils.isEmpty(authResponse.getResponseMsg())
                                ? authResponse.getResponseMsg()
                                : "Chat auth failed";
                        handleConnectionFailure(message);
                        return;
                    }

                    SupportChatSession session = authResponse.getSession();
                    if (!TextUtils.isEmpty(session.getChatId())) {
                        chatId = session.getChatId();
                    }

                    connectSocket(session);
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    handleConnectionFailure(t.getMessage() != null ? t.getMessage() : "Network error");
                }
            });
        } catch (Exception e) {
            handleConnectionFailure(e.getMessage() != null ? e.getMessage() : "Unable to connect");
        }
    }

    private void connectSocket(SupportChatSession session) {
        startConnectWatchdog();
        socketManager.connect(session, new UserSupportChatSocketManager.Listener() {
            @Override
            public void onConnected() {
                runOnUiThread(() -> {
                    clearConnectWatchdog();
                    reconnectAttempt = 0;
                    clearScheduledReconnect();
                    updateConnectionState("Connected", true);
                });
            }

            @Override
            public void onAuthOk() {
                runOnUiThread(() -> {
                    updateConnectionState("Authenticated", true);
                });
            }

            @Override
            public void onChatJoined() {
                runOnUiThread(() -> {
                    clearConnectWatchdog();
                    reconnectAttempt = 0;
                    clearScheduledReconnect();
                    updateConnectionState("Connected", true);
                });
            }

            @Override
            public void onChatMessage(SupportChatMessage message) {
                runOnUiThread(() -> handleIncomingSocketMessage(message));
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> handleSocketError(error));
            }

            @Override
            public void onDisconnected(int code, String reason) {
                runOnUiThread(() -> {
                    Log.w(TAG, "Socket disconnected: code=" + code + " reason=" + reason);
                    clearConnectWatchdog();
                    updateConnectionState("Disconnected", false);
                    markPendingMessagesFailed();
                    scheduleReconnect();
                });
            }
        });
    }

    private void handleSocketError(String error) {
        String safeError = TextUtils.isEmpty(error) ? "Socket error" : safeTrim(error);
        Log.e(TAG, "Socket error: " + safeError);
        clearConnectWatchdog();

        updateConnectionState(toUserFriendlyConnectionError(safeError), false);

        String normalized = safeError.toLowerCase(Locale.US);
        boolean shouldReconnect = normalized.contains("database connection failed")
                || normalized.contains("invalid or expired socket token")
                || normalized.contains("expired socket token")
                || normalized.contains("auth");

        if (shouldReconnect) {
            socketManager.disconnect();
            scheduleReconnect();
        }
    }

    private void handleIncomingSocketMessage(SupportChatMessage incomingMessage) {
        if (incomingMessage == null || TextUtils.isEmpty(incomingMessage.getMessage())) {
            return;
        }

        if (TextUtils.isEmpty(incomingMessage.getChatId())) {
            incomingMessage.setChatId(chatId);
        }

        if (incomingMessage.isFromUser(currentUserId) && matchPendingUserMessage(incomingMessage)) {
            return;
        }

        incomingMessage.setDeliveryStatus(SupportChatMessage.STATUS_SENT);
        appendMessage(incomingMessage);
    }

    private boolean matchPendingUserMessage(SupportChatMessage echoMessage) {
        for (int i = chatMessages.size() - 1; i >= 0; i--) {
            SupportChatMessage pending = chatMessages.get(i);
            boolean isSameUser = pending.isFromUser(currentUserId);
            boolean isSending = SupportChatMessage.STATUS_SENDING.equalsIgnoreCase(pending.getDeliveryStatus());
            boolean sameMessage = safeTrim(pending.getMessage()).equals(safeTrim(echoMessage.getMessage()));

            if (isSameUser && isSending && sameMessage) {
                pending.setDeliveryStatus(SupportChatMessage.STATUS_SENT);
                if (!TextUtils.isEmpty(echoMessage.getTimestamp())) {
                    pending.setTimestamp(echoMessage.getTimestamp());
                }
                if (echoMessage.getId() > 0) {
                    pending.setId(echoMessage.getId());
                }
                pending.setLocalId(echoMessage.getLocalId());
                chatAdapter.notifyItemChanged(i);
                scrollToBottom();
                return true;
            }
        }
        return false;
    }

    private void sendMessage() {
        String message = safeTrim(editMessage.getText().toString());
        if (TextUtils.isEmpty(message)) {
            return;
        }

        if (!socketManager.isReadyToChat()) {
            Toast.makeText(this, "Connecting to support. Please wait...", Toast.LENGTH_SHORT).show();
            return;
        }

        String timestamp = getBackendTimestamp();
        SupportChatMessage localMessage = SupportChatMessage.createLocalOutgoing(chatId, currentUserId, message, timestamp);
        appendMessage(localMessage);
        editMessage.setText("");

        boolean sent = socketManager.sendChat(message, timestamp);
        if (!sent) {
            localMessage.setDeliveryStatus(SupportChatMessage.STATUS_FAILED);
            chatAdapter.notifyItemChanged(chatMessages.size() - 1);
            updateConnectionState("Message send failed", false);
            scheduleReconnect();
        }
    }

    private void appendMessage(SupportChatMessage message) {
        chatMessages.add(message);
        chatAdapter.notifyItemInserted(chatMessages.size() - 1);
        scrollToBottom();
    }

    private void markPendingMessagesFailed() {
        boolean changed = false;
        for (SupportChatMessage message : chatMessages) {
            if (SupportChatMessage.STATUS_SENDING.equalsIgnoreCase(message.getDeliveryStatus())) {
                message.setDeliveryStatus(SupportChatMessage.STATUS_FAILED);
                changed = true;
            }
        }
        if (changed) {
            chatAdapter.notifyDataSetChanged();
        }
    }

    private void scheduleReconnect() {
        if (isScreenDestroyed || TextUtils.isEmpty(currentUserId)) {
            return;
        }

        clearScheduledReconnect();
        clearConnectWatchdog();

        long delay = RECONNECT_DELAYS_MS[Math.min(reconnectAttempt, RECONNECT_DELAYS_MS.length - 1)];
        reconnectAttempt++;

        updateConnectionState("Reconnecting in " + (delay / 1000) + "s...", false);

        pendingReconnectRunnable = () -> requestFcmToken(true,
                this::fetchSocketSessionAndConnect,
                this::scheduleReconnect);

        uiHandler.postDelayed(pendingReconnectRunnable, delay);
    }

    private void clearScheduledReconnect() {
        if (pendingReconnectRunnable != null) {
            uiHandler.removeCallbacks(pendingReconnectRunnable);
            pendingReconnectRunnable = null;
        }
    }

    private void startConnectWatchdog() {
        clearConnectWatchdog();
        pendingConnectWatchdogRunnable = () -> {
            if (isScreenDestroyed || socketManager.isConnected()) {
                return;
            }
            updateConnectionState("Connection timeout. Retrying...", false);
            socketManager.disconnect();
            scheduleReconnect();
        };
        uiHandler.postDelayed(pendingConnectWatchdogRunnable, CONNECT_WATCHDOG_MS);
    }

    private void clearConnectWatchdog() {
        if (pendingConnectWatchdogRunnable != null) {
            uiHandler.removeCallbacks(pendingConnectWatchdogRunnable);
            pendingConnectWatchdogRunnable = null;
        }
    }

    private void requestFcmToken(boolean allowCachedToken,
                                 Runnable onReady,
                                 Runnable onFailure) {
        final String cachedToken = fcmToken;
        FcmTokenHelper.getToken(this, new FcmTokenHelper.TokenCallback() {
            @Override
            public void onTokenSuccess(String token) {
                String latestToken = safeTrim(token);
                if (TextUtils.isEmpty(latestToken)) {
                    if (allowCachedToken && !TextUtils.isEmpty(cachedToken)) {
                        fcmToken = cachedToken;
                        if (onReady != null) {
                            onReady.run();
                        }
                        return;
                    }
                    if (onFailure != null) {
                        onFailure.run();
                    }
                    return;
                }

                fcmToken = latestToken;

                syncFcmTokenBestEffort();
                if (onReady != null) {
                    onReady.run();
                }
            }

            @Override
            public void onTokenFailure(Exception exception) {
                Log.e(TAG, "FCM token fetch failed", exception);
                if (allowCachedToken && !TextUtils.isEmpty(fcmToken)) {
                    if (onReady != null) {
                        onReady.run();
                    }
                    return;
                }

                if (onFailure != null) {
                    onFailure.run();
                }
            }
        });
    }

    private void syncFcmTokenBestEffort() {
        if (TextUtils.isEmpty(currentUserId) || TextUtils.isEmpty(fcmToken)) {
            return;
        }
        FcmTokenSyncManager.syncTokenForUserId(this, currentUserId, fcmToken, null);
    }

    private void handleConnectionFailure(String message) {
        String safeMessage = TextUtils.isEmpty(message) ? "Connection failed" : message;
        Log.e(TAG, "Support chat connection failed: " + safeMessage);
        clearConnectWatchdog();
        updateConnectionState(toUserFriendlyConnectionError(safeMessage), false);
        scheduleReconnect();
    }

    private String toUserFriendlyConnectionError(String rawError) {
        String value = safeTrim(rawError).toLowerCase(Locale.US);
        if (TextUtils.isEmpty(value)) {
            return "Connection failed";
        }

        if (value.contains("failed to connect")
                || value.contains("connect timed out")
                || value.contains("timeout")
                || value.contains("no route to host")
                || value.contains("network is unreachable")
                || value.contains("connection refused")) {
            return "Support server unreachable. Retrying...";
        }

        if (value.contains("unable to resolve host") || value.contains("unknown host")) {
            return "Network unavailable. Check internet and retry.";
        }

        return rawError;
    }

    private void applyKeyboardInsets() {
        View rootView = findViewById(android.R.id.content).getRootView();
        final int initialLeft = rootView.getPaddingLeft();
        final int initialTop = rootView.getPaddingTop();
        final int initialRight = rootView.getPaddingRight();

        ViewCompat.setOnApplyWindowInsetsListener(rootView, (view, windowInsets) -> {
            int imeBottom = windowInsets.getInsets(WindowInsetsCompat.Type.ime()).bottom;
            int systemBottom = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom;
            int bottomInset = Math.max(imeBottom, systemBottom);

            view.setPadding(initialLeft, initialTop, initialRight, bottomInset);
            return windowInsets;
        });

        ViewCompat.requestApplyInsets(rootView);
    }

    private void updateConnectionState(String text, boolean connected) {
        txtConnectionStatus.setText(text);
        txtConnectionStatus.setTextColor(ContextCompat.getColor(
                this,
                connected ? R.color.colorgreen : R.color.black1
        ));
        btnSend.setEnabled(connected);
        btnSend.setAlpha(connected ? 1f : 0.45f);
    }

    private void scrollToBottom() {
        if (chatMessages.isEmpty()) {
            return;
        }
        recyclerChat.scrollToPosition(chatMessages.size() - 1);
    }

    private String getBackendTimestamp() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date());
    }

    private static String formatDisplayTime(String rawTimestamp) {
        String raw = safeTrim(rawTimestamp);
        if (TextUtils.isEmpty(raw)) {
            return "";
        }

        Long epochMillis = parseEpochMillis(raw);
        if (epochMillis != null) {
            return new SimpleDateFormat("hh:mm a", Locale.getDefault()).format(new Date(epochMillis));
        }

        String[] patterns = new String[]{
                "yyyy-MM-dd HH:mm:ss",
                "yyyy-MM-dd'T'HH:mm:ss",
                "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
                "yyyy-MM-dd'T'HH:mm:ssXXX"
        };

        for (String pattern : patterns) {
            try {
                SimpleDateFormat input = new SimpleDateFormat(pattern, Locale.getDefault());
                Date parsed = input.parse(raw);
                if (parsed != null) {
                    return new SimpleDateFormat("hh:mm a", Locale.getDefault()).format(parsed);
                }
            } catch (Exception ignored) {
                // Try next pattern
            }
        }

        return raw;
    }

    private static Long parseEpochMillis(String raw) {
        try {
            long value = Long.parseLong(raw);
            if (String.valueOf(value).length() <= 10) {
                value = value * 1000L;
            }
            return value;
        } catch (Exception ignored) {
            return null;
        }
    }

    private static String safeTrim(String value) {
        return value == null ? "" : value.trim();
    }

    private static class ChatMessageAdapter extends RecyclerView.Adapter<ChatMessageAdapter.ChatViewHolder> {
        private final List<SupportChatMessage> items;
        private final String currentUserId;

        ChatMessageAdapter(List<SupportChatMessage> items, String currentUserId) {
            this.items = items;
            this.currentUserId = safeTrim(currentUserId);
        }

        @Override
        public ChatViewHolder onCreateViewHolder(android.view.ViewGroup parent, int viewType) {
            android.view.View view = android.view.LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_chat_message, parent, false);
            return new ChatViewHolder(view);
        }

        @Override
        public void onBindViewHolder(ChatViewHolder holder, int position) {
            SupportChatMessage chatMessage = items.get(position);
            holder.txtMessage.setText(chatMessage.getMessage());

            boolean isUserMessage = chatMessage.isFromUser(currentUserId);
            String displayTime = formatDisplayTime(chatMessage.getTimestamp());
            String metaText = buildMetaText(displayTime, chatMessage.getDeliveryStatus(), isUserMessage);

            if (TextUtils.isEmpty(metaText)) {
                holder.txtTime.setVisibility(View.GONE);
            } else {
                holder.txtTime.setVisibility(View.VISIBLE);
                holder.txtTime.setText(metaText);
            }

            RecyclerView.LayoutParams layoutParams = (RecyclerView.LayoutParams) holder.container.getLayoutParams();
            if (isUserMessage) {
                holder.container.setGravity(Gravity.END);
                holder.txtMessage.setBackgroundResource(R.drawable.bg_chat_user);
                holder.txtMessage.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.white));
                layoutParams.setMargins(72, 8, 8, 8);
            } else {
                holder.container.setGravity(Gravity.START);
                holder.txtMessage.setBackgroundResource(R.drawable.bg_chat_admin);
                holder.txtMessage.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.black));
                layoutParams.setMargins(8, 8, 72, 8);
            }
            holder.container.setLayoutParams(layoutParams);
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        private String buildMetaText(String timeText, String deliveryStatus, boolean isUserMessage) {
            if (!isUserMessage) {
                return timeText;
            }

            String statusText = "";
            if (SupportChatMessage.STATUS_SENDING.equalsIgnoreCase(deliveryStatus)) {
                statusText = "Sending...";
            } else if (SupportChatMessage.STATUS_FAILED.equalsIgnoreCase(deliveryStatus)) {
                statusText = "Failed";
            }

            if (!TextUtils.isEmpty(timeText) && !TextUtils.isEmpty(statusText)) {
                return timeText + " • " + statusText;
            }
            if (!TextUtils.isEmpty(statusText)) {
                return statusText;
            }
            return timeText;
        }

        static class ChatViewHolder extends RecyclerView.ViewHolder {
            private final android.widget.LinearLayout container;
            private final TextView txtMessage;
            private final TextView txtTime;

            ChatViewHolder(android.view.View itemView) {
                super(itemView);
                container = itemView.findViewById(R.id.chat_container);
                txtMessage = itemView.findViewById(R.id.txt_message);
                txtTime = itemView.findViewById(R.id.txt_time);
            }
        }
    }
}
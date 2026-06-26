package com.cscodetech.foodzippy.activity;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.Log;
import android.util.TypedValue;
import android.view.View;
import android.view.LayoutInflater;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.chat.UserSupportChatSocketManager;
import com.cscodetech.foodzippy.model.ChatAuthResponse;
import com.cscodetech.foodzippy.model.ChatbotFaqResponse;
import com.cscodetech.foodzippy.model.FaqDataItem;
import com.cscodetech.foodzippy.model.SupportChatMessage;
import com.cscodetech.foodzippy.model.SupportChatSession;
import com.cscodetech.foodzippy.model.User;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.retrofit.GetResult;
import com.cscodetech.foodzippy.utiles.CustPrograssbar;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.google.gson.Gson;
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

public class ChatActivity extends BaseActivity implements GetResult.MyListener {

    private static final String TAG = "ChatActivity";
    private static final int HISTORY_LIMIT = 100;
    private static final long RECONNECT_DELAY_MS = 4000L;
    private static final long CONNECT_WATCHDOG_MS = 70000L; // 30s wss + 30s ws + 10s buffer
    private static final String CALL_CHATBOT_FAQ = "chatbot_faq";
    private static final int QUESTIONS_BEFORE_SOMETHING_ELSE = 3;

    // Views
    private LinearLayout chatContainer;
    private ScrollView chatScroll;
    private EditText inputMessage;
    private ImageView btnSend;
    private ImageView imgBack;
    private LinearLayout inputSection;
    private TextView txtConnectionStatus;
    private LinearLayout quickQuestions;
    private View welcomeCard;
    private View todayDivider;

    // FAQ state
    private boolean firstBubbleShown = false;
    private int questionCount = 0;
    private final List<FaqDataItem> chatbotFaqs = new ArrayList<>();
    private boolean hasShownEmptyFaqState = false;
    private CustPrograssbar custPrograssbar;

    // User session
    private User user;
    private String currentUserId = "";
    private String chatId = "";

    // Live chat state
    private boolean liveMode = false;
    private boolean historyLoaded = false;
    private boolean isScreenDestroyed = false;
    private String fcmToken = "";

    private Runnable pendingReconnectRunnable;
    private Runnable pendingConnectWatchdogRunnable;
    private final Handler uiHandler = new Handler(Looper.getMainLooper());
    private Call<JsonObject> pendingWsTokenCall;
    private int reconnectAttempt = 0;
    private final UserSupportChatSocketManager socketManager = new UserSupportChatSocketManager();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);

        initViews();
        setupClickListeners();
        applyKeyboardInsets();

        SessionManager sm = new SessionManager(this);
        user = sm.getUserDetails("");
        currentUserId = (user != null && user.getId() != null) ? user.getId().trim() : "";
        chatId = "user_" + currentUserId;

        custPrograssbar = new CustPrograssbar();
        fetchChatbotFaqs();
    }

    @Override
    protected void onDestroy() {
        isScreenDestroyed = true;
        clearScheduledReconnect();
        clearConnectWatchdog();
        if (pendingWsTokenCall != null) {
            pendingWsTokenCall.cancel();
            pendingWsTokenCall = null;
        }
        socketManager.disconnect();
        super.onDestroy();
    }

    private void initViews() {
        chatContainer = findViewById(R.id.chat_container);
        chatScroll = findViewById(R.id.chat_scroll);
        inputMessage = findViewById(R.id.input_message);
        btnSend = findViewById(R.id.btn_send);
        imgBack = findViewById(R.id.img_back);
        inputSection = findViewById(R.id.input_section);
        txtConnectionStatus = findViewById(R.id.txt_connection_status);
        quickQuestions = findViewById(R.id.quick_questions);
        welcomeCard = findViewById(R.id.welcome_card);
        todayDivider = findViewById(R.id.today_divider);
        inputSection.setVisibility(View.GONE);
    }

    private void setupClickListeners() {
        imgBack.setOnClickListener(v -> finish());
        btnSend.setOnClickListener(v -> sendMessage());
    }

    // ── FAQ Flow ───────────────────────────────────────────────────────────

    private void fetchChatbotFaqs() {
        if (custPrograssbar != null) custPrograssbar.prograssCreate(this);

        JSONObject jsonObject = new JSONObject();
        try {
            if (user != null && user.getId() != null) jsonObject.put("uid", user.getId());
        } catch (Exception ignored) {}

        RequestBody body = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
        Call<JsonObject> call = APIClient.getInterface().getChatbotFaq(body);
        GetResult getResult = new GetResult();
        getResult.setMyListener(this);
        getResult.callForLogin(call, CALL_CHATBOT_FAQ);
    }

    @Override
    public void callback(JsonObject result, String callNo) {
        if (!CALL_CHATBOT_FAQ.equalsIgnoreCase(callNo)) return;
        if (custPrograssbar != null) custPrograssbar.closePrograssBar();
        if (result == null) { showEmptyFaqState(); return; }
        try {
            ChatbotFaqResponse response = new Gson().fromJson(result.toString(), ChatbotFaqResponse.class);
            List<FaqDataItem> faqs = response != null ? response.getFaqs() : null;
            if (response != null && "true".equalsIgnoreCase(response.getResult())
                    && faqs != null && !faqs.isEmpty()) {
                chatbotFaqs.clear();
                for (FaqDataItem item : faqs) {
                    if (item != null && !safeText(item.getQuestion()).isEmpty()) chatbotFaqs.add(item);
                }
                if (chatbotFaqs.isEmpty()) showEmptyFaqState();
                else chatContainer.post(this::displayQuestionButtons);
            } else {
                showEmptyFaqState();
            }
        } catch (Exception e) {
            showEmptyFaqState();
        }
    }

    private void displayQuestionButtons() {
        if (quickQuestions == null) return;
        quickQuestions.removeAllViews();
        quickQuestions.setVisibility(View.VISIBLE);
        for (FaqDataItem item : chatbotFaqs) {
            if (item == null) continue;
            String q = safeText(item.getQuestion());
            if (q.isEmpty()) continue;
            quickQuestions.addView(createQuestionCard(item));
        }
        scrollToBottom();
    }

    private View createQuestionCard(FaqDataItem item) {
        String question = safeText(item.getQuestion());
        String answer = safeText(item.getAnswer());
        return createQuestionCard(question, resolveQuestionIcon(question),
                v -> onQuestionSelected(question, answer));
    }

    private View createQuestionCard(String question, int iconRes, View.OnClickListener listener) {
        if (quickQuestions == null) return null;
        View card = LayoutInflater.from(this)
                .inflate(R.layout.item_zippybot_question, quickQuestions, false);
        TextView title = card.findViewById(R.id.question_text);
        ImageView icon = card.findViewById(R.id.question_icon);
        title.setText(question);
        icon.setImageResource(iconRes);
        card.setOnClickListener(listener);
        return card;
    }

    private void onQuestionSelected(String question, String answer) {
        addUserBubble(question);
        questionCount++;
        addBotBubbleAnimated(answer.isEmpty() ? "Answer not available yet." : answer);
        if (questionCount >= QUESTIONS_BEFORE_SOMETHING_ELSE) displaySomethingElseOption();
        else displayQuestionButtons();
    }

    private void displaySomethingElseOption() {
        if (quickQuestions == null) return;
        quickQuestions.removeAllViews();
        View card = createQuestionCard("Something else? 💬", R.drawable.ic_chat, v -> {
            v.setEnabled(false);
            addUserBubble("Something else?");
            addBotBubbleAnimated("Connecting you to our support team...");
            switchToLiveMode();
        });
        if (card != null) quickQuestions.addView(card);
        scrollToBottom();
    }

    private void showEmptyFaqState() {
        if (hasShownEmptyFaqState) return;
        hasShownEmptyFaqState = true;
        addBotBubbleAnimated("Connecting you to our support team!");
        switchToLiveMode();
    }

    // ── Live Chat ──────────────────────────────────────────────────────────

    private void switchToLiveMode() {
        liveMode = true;
        hideFaqUi();
        inputSection.setVisibility(View.VISIBLE);
        setSendEnabled(false); // disabled until chat_joined
        bootstrapLiveChat();
    }

    private void setSendEnabled(boolean enabled) {
        if (btnSend != null) btnSend.setEnabled(enabled);
        if (inputMessage != null) inputMessage.setEnabled(enabled);
    }

    /**
     * Per integration doc: only user_id is required.
     * FCM token is optional — if cached locally it's sent for backwards-compat,
     * otherwise the request goes through with just user_id.
     *
     * Step 1: POST e_chat_ws_token.php with {user_id} → fresh socket token.
     * Step 2: Connect WebSocket. Always called fresh — nothing is cached.
     */
    private void bootstrapLiveChat() {
        if (TextUtils.isEmpty(currentUserId)) {
            addBotBubble("Please login to use live support.");
            return;
        }
        updateConnectionState("Connecting...", false);

        if (!historyLoaded) {
            loadHistoryThenConnect();
        } else {
            fetchSocketSessionAndConnect();
        }
    }

    private void loadHistoryThenConnect() {
        updateConnectionState("Loading history...", false);
        if (TextUtils.isEmpty(currentUserId)) {
            fetchSocketSessionAndConnect();
            return;
        }
        try {
            JSONObject req = new JSONObject();
            req.put("user_id", parseUserIdAsInt());
            if (!TextUtils.isEmpty(fcmToken)) req.put("token", fcmToken);
            req.put("chat_id", chatId);
            req.put("limit", HISTORY_LIMIT);

            RequestBody body = RequestBody.create(
                    MediaType.parse("application/json; charset=utf-8"), req.toString());

            APIClient.getInterface().getSupportChatHistory(body).enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    if (response.isSuccessful() && response.body() != null) {
                        List<SupportChatMessage> history = SupportChatMessage.parseHistory(
                                response.body(), chatId, currentUserId);
                        runOnUiThread(() -> {
                            for (SupportChatMessage msg : history) {
                                if (msg.isFromUser(currentUserId)) addUserBubble(msg.getMessage());
                                else addBotBubble(msg.getMessage());
                            }
                        });
                    }
                    historyLoaded = true;
                    runOnUiThread(() -> fetchSocketSessionAndConnect());
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    Log.e(TAG, "History load failed: " + t.getMessage());
                    historyLoaded = true;
                    runOnUiThread(() -> fetchSocketSessionAndConnect());
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "History request error: " + e.getMessage());
            historyLoaded = true;
            fetchSocketSessionAndConnect();
        }
    }

    private void fetchSocketSessionAndConnect() {
        if (isScreenDestroyed) return;
        if (TextUtils.isEmpty(currentUserId)) {
            showPermanentError("Missing user session. Please login again.");
            return;
        }
        updateConnectionState("Getting token...", false);
        Log.d(TAG, "Requesting fresh WS token for user_id=" + currentUserId);

        if (pendingWsTokenCall != null) {
            pendingWsTokenCall.cancel();
            pendingWsTokenCall = null;
        }

        try {
            JSONObject req = new JSONObject();
            req.put("user_id", parseUserIdAsInt());
            // FCM token optional — server does not require it per integration doc
            if (!TextUtils.isEmpty(fcmToken)) req.put("token", fcmToken);

            RequestBody body = RequestBody.create(
                    MediaType.parse("application/json; charset=utf-8"), req.toString());

            Call<JsonObject> call = APIClient.getInterface().getSupportChatWsToken(body);
            pendingWsTokenCall = call;

            call.enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    if (isScreenDestroyed || call.isCanceled()) return;
                    pendingWsTokenCall = null;

                    Log.d(TAG, "WS token response: HTTP " + response.code()
                            + " | body=" + (response.body() != null ? response.body().toString() : "null"));

                    if (!response.isSuccessful() || response.body() == null) {
                        String reason = "HTTP " + response.code();
                        Log.e(TAG, "WS token API: " + reason);
                        scheduleReconnect(reason);
                        return;
                    }

                    ChatAuthResponse authResponse = ChatAuthResponse.fromJson(response.body());
                    Log.d(TAG, "Auth response: success=" + authResponse.isSuccess()
                            + " msg=" + authResponse.getResponseMsg());

                    if (!authResponse.isSuccess() || authResponse.getSession() == null) {
                        String msg = !TextUtils.isEmpty(authResponse.getResponseMsg())
                                ? authResponse.getResponseMsg() : "auth failed";
                        Log.e(TAG, "Auth failed: " + msg);
                        scheduleReconnect(msg);
                        return;
                    }

                    SupportChatSession session = authResponse.getSession();
                    if (!TextUtils.isEmpty(session.getChatId())) chatId = session.getChatId();

                    Log.d(TAG, "Session valid — chat_id=" + session.getChatId()
                            + " sender_id=" + session.getSenderId()
                            + " sender_type=" + session.getSenderType()
                            + " ws_url=" + session.getWsUrl());
                    connectSocket(session);
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    if (isScreenDestroyed || call.isCanceled()) return;
                    pendingWsTokenCall = null;
                    String reason = t.getMessage() != null ? t.getMessage() : "network error";
                    Log.e(TAG, "WS token API failed: " + reason);
                    scheduleReconnect("API: " + reason);
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "fetchSocketSessionAndConnect error: " + e.getMessage());
            scheduleReconnect("err: " + e.getMessage());
        }
    }

    private void connectSocket(SupportChatSession session) {
        if (isScreenDestroyed) return;
        startConnectWatchdog();
        updateConnectionState("Connecting WebSocket...", false);

        socketManager.connect(session, new UserSupportChatSocketManager.Listener() {
            @Override
            public void onConnected() {
                runOnUiThread(() -> {
                    clearConnectWatchdog();
                    updateConnectionState("Connected ✓", true);
                    Log.d(TAG, "WebSocket connected — awaiting auth_ok then chat_joined");
                });
            }

            @Override
            public void onAuthOk() {
                runOnUiThread(() -> updateConnectionState("Authenticated ✓", true));
            }

            @Override
            public void onChatJoined() {
                runOnUiThread(() -> {
                    clearConnectWatchdog();
                    reconnectAttempt = 0;
                    updateConnectionState("Support online ✓", true);
                    setSendEnabled(true); // enable input now that room is joined
                    Log.d(TAG, "Chat room joined — send enabled");
                });
            }

            @Override
            public void onChatMessage(SupportChatMessage message) {
                runOnUiThread(() -> {
                    if (message == null || TextUtils.isEmpty(message.getMessage())) return;
                    if (message.isFromUser(currentUserId)) {
                        // Suppress echo of our own message (already shown in sendMessage())
                        Log.d(TAG, "Suppressed own echo: " + message.getMessage());
                        return;
                    }
                    addBotBubble(message.getMessage());
                    Log.d(TAG, "Displayed incoming message from senderType="
                            + message.getSenderType() + ": " + message.getMessage());
                });
            }

            @Override
            public void onServerError(String error) {
                // Per integration doc rule: "Never close socket on error message — informational only"
                // Log it and keep the connection running. The WS itself closing (onClosed/onFailure)
                // is what should trigger reconnect, not a server-side error event.
                Log.w(TAG, "Server error (informational, ignored): " + error);
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    Log.e(TAG, "Socket error: " + error);
                    clearConnectWatchdog();
                    setSendEnabled(false);
                    scheduleReconnect("WS: " + error);
                });
            }

            @Override
            public void onDisconnected(int code, String reason) {
                runOnUiThread(() -> {
                    Log.w(TAG, "WS disconnected: " + code + " " + reason);
                    clearConnectWatchdog();
                    setSendEnabled(false); // disable until reconnected and chat_joined again
                    if (!isScreenDestroyed) scheduleReconnect("WS closed " + code);
                });
            }
        });
    }

    private void sendMessage() {
        String message = inputMessage.getText().toString().trim();
        if (TextUtils.isEmpty(message)) return;

        if (!socketManager.isReadyToChat()) {
            // Button should already be disabled before chat_joined — this is a safety fallback
            Log.w(TAG, "sendMessage called but not ready (isConnected=" + socketManager.isConnected() + ")");
            return;
        }

        addUserBubble(message);
        inputMessage.setText("");

        String timestamp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date());
        boolean sent = socketManager.sendChat(message, timestamp);
        Log.d(TAG, "sendChat result=" + sent + " for message: " + message);
        if (!sent) {
            addBotBubble("⚠ Message not sent — reconnecting...");
            // Do NOT call scheduleReconnect here — onClosed/onFailure will fire and reconnect automatically
        }
    }

    // ── Reconnect / Watchdog ───────────────────────────────────────────────

    private void scheduleReconnect(String reason) {
        if (isScreenDestroyed || !liveMode || TextUtils.isEmpty(currentUserId)) return;
        clearScheduledReconnect();
        clearConnectWatchdog();
        reconnectAttempt++;
        String display = TextUtils.isEmpty(reason) ? "" : " [" + reason + "]";
        updateConnectionState("Retry " + reconnectAttempt + display, false);

        // Show Toast for first 3 failures so error is clearly visible
        if (reconnectAttempt <= 3 && !TextUtils.isEmpty(reason)) {
            Toast.makeText(this, "Err: " + reason, Toast.LENGTH_LONG).show();
        }

        pendingReconnectRunnable = () -> {
            if (!isScreenDestroyed) bootstrapLiveChat();
        };
        uiHandler.postDelayed(pendingReconnectRunnable, RECONNECT_DELAY_MS);
    }

    private void scheduleReconnect() {
        scheduleReconnect("");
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
            if (isScreenDestroyed || socketManager.isConnected()) return;
            Log.w(TAG, "Connect watchdog fired — forcing reconnect");
            socketManager.disconnect();
            scheduleReconnect("timeout");
        };
        uiHandler.postDelayed(pendingConnectWatchdogRunnable, CONNECT_WATCHDOG_MS);
    }

    private void clearConnectWatchdog() {
        if (pendingConnectWatchdogRunnable != null) {
            uiHandler.removeCallbacks(pendingConnectWatchdogRunnable);
            pendingConnectWatchdogRunnable = null;
        }
    }

    // ── Status helpers ─────────────────────────────────────────────────────

    private void showError(String msg) {
        Log.e(TAG, msg);
        updateConnectionState(msg, false);
    }

    private void showPermanentError(String msg) {
        Log.e(TAG, msg);
        updateConnectionState(msg, false);
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
    }

    private void updateConnectionState(String text, boolean connected) {
        if (txtConnectionStatus == null) return;
        txtConnectionStatus.setVisibility(liveMode ? View.VISIBLE : View.GONE);
        txtConnectionStatus.setText(text);
        txtConnectionStatus.setTextColor(ContextCompat.getColor(
                this, connected ? R.color.colorgreen : R.color.black1));
    }

    // ── UI Bubbles ─────────────────────────────────────────────────────────

    private void showTodayDivider() {
        if (!firstBubbleShown && todayDivider != null) {
            firstBubbleShown = true;
            todayDivider.setVisibility(View.VISIBLE);
        }
    }

    private int dp(int value) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value,
                getResources().getDisplayMetrics());
    }

    private void addUserBubble(String message) {
        showTodayDivider();
        LinearLayout row = new LinearLayout(this);
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rp.topMargin = dp(4); rp.bottomMargin = dp(4);
        row.setLayoutParams(rp);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(android.view.Gravity.END);
        row.setPaddingRelative(dp(60), 0, dp(4), 0);

        TextView tv = new TextView(this);
        tv.setText(message);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tp.gravity = android.view.Gravity.CENTER_VERTICAL;
        tv.setLayoutParams(tp);
        tv.setBackgroundResource(R.drawable.zippybot_user_bubble_bg);
        tv.setTextColor(getResources().getColor(R.color.white));
        tv.setTextSize(14);
        tv.setPadding(dp(16), dp(12), dp(16), dp(12));
        tv.setMaxWidth((int) (getResources().getDisplayMetrics().widthPixels * 0.72f));
        row.addView(tv);
        chatContainer.addView(row);
        scrollToBottom();
    }

    private FrameLayout buildBotAvatar() {
        FrameLayout avatar = new FrameLayout(this);
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(dp(38), dp(38));
        ap.gravity = android.view.Gravity.BOTTOM;
        ap.setMarginEnd(dp(8));
        avatar.setLayoutParams(ap);
        avatar.setBackgroundResource(R.drawable.bg_circle_orange_fill);

        ImageView icon = new ImageView(this);
        FrameLayout.LayoutParams ip = new FrameLayout.LayoutParams(dp(22), dp(22));
        ip.gravity = android.view.Gravity.CENTER;
        icon.setLayoutParams(ip);
        icon.setImageResource(R.drawable.chatbot_icon);
        icon.setColorFilter(getResources().getColor(R.color.white));
        avatar.addView(icon);
        return avatar;
    }

    private void addBotBubble(String message) {
        showTodayDivider();
        LinearLayout row = new LinearLayout(this);
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rp.topMargin = dp(4); rp.bottomMargin = dp(4);
        row.setLayoutParams(rp);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(android.view.Gravity.BOTTOM);
        row.setPaddingRelative(dp(4), 0, dp(60), 0);

        row.addView(buildBotAvatar());

        TextView tv = new TextView(this);
        tv.setText(message);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tp.gravity = android.view.Gravity.CENTER_VERTICAL;
        tv.setLayoutParams(tp);
        tv.setBackgroundResource(R.drawable.zippybot_bot_bubble_bg);
        tv.setTextColor(getResources().getColor(R.color.black));
        tv.setTextSize(14);
        tv.setPadding(dp(14), dp(12), dp(14), dp(12));
        tv.setMaxWidth((int) (getResources().getDisplayMetrics().widthPixels * 0.65f));
        row.addView(tv);
        chatContainer.addView(row);
        scrollToBottom();
    }

    private void addBotBubbleAnimated(String message) {
        showTodayDivider();
        LinearLayout row = new LinearLayout(this);
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rp.topMargin = dp(4); rp.bottomMargin = dp(4);
        row.setLayoutParams(rp);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(android.view.Gravity.BOTTOM);
        row.setPaddingRelative(dp(4), 0, dp(60), 0);

        row.addView(buildBotAvatar());

        TextView tv = new TextView(this);
        tv.setText(message);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tp.gravity = android.view.Gravity.CENTER_VERTICAL;
        tv.setLayoutParams(tp);
        tv.setBackgroundResource(R.drawable.zippybot_bot_bubble_bg);
        tv.setTextColor(getResources().getColor(R.color.black));
        tv.setTextSize(14);
        tv.setPadding(dp(14), dp(12), dp(14), dp(12));
        tv.setMaxWidth((int) (getResources().getDisplayMetrics().widthPixels * 0.65f));
        tv.setAlpha(0f);
        row.addView(tv);
        chatContainer.addView(row);
        tv.animate().alpha(1f).setDuration(500).start();
        scrollToBottom();
    }

    // ── Helpers ────────────────────────────────────────────────────────────

    private void applyKeyboardInsets() {
        View rootView = findViewById(android.R.id.content).getRootView();
        final int initialScrollPaddingBottom = chatScroll.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(rootView, (view, windowInsets) -> {
            int imeBottom = windowInsets.getInsets(WindowInsetsCompat.Type.ime()).bottom;
            int systemBottom = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom;
            int bottomInset = Math.max(imeBottom, systemBottom);
            chatScroll.setPadding(chatScroll.getPaddingLeft(), chatScroll.getPaddingTop(),
                    chatScroll.getPaddingRight(), initialScrollPaddingBottom + bottomInset);
            inputSection.setTranslationY(-imeBottom);
            return windowInsets;
        });
        ViewCompat.requestApplyInsets(rootView);
    }

    private String safeText(String value) {
        return value == null ? "" : value.trim();
    }

    private void hideFaqUi() {
        if (welcomeCard != null) welcomeCard.setVisibility(View.GONE);
        if (quickQuestions != null) quickQuestions.setVisibility(View.GONE);
    }

    private int resolveQuestionIcon(String question) {
        if (question == null) return R.drawable.ic_offer;
        String q = question.toLowerCase(Locale.getDefault());
        if (q.contains("delivery") && (q.contains("charge") || q.contains("fee"))) {
            return R.drawable.ic_pin;
        }
        if (q.contains("track") || q.contains("where")) {
            return R.drawable.ic_tab_delivery;
        }
        if (q.contains("vegetarian") || q.contains("veg")) {
            return R.drawable.ic_veg;
        }
        if (q.contains("minimum") || q.contains("min") || q.contains("order value")) {
            return R.drawable.ic_credit_card;
        }
        if (q.contains("time") || q.contains("how long")) {
            return R.drawable.ic_time;
        }
        if (q.contains("cancel")) {
            return R.drawable.ic_close_circle;
        }
        if (q.contains("offer") || q.contains("discount") || q.contains("deal")) {
            return R.drawable.ic_offer;
        }
        return R.drawable.ic_info;
    }

    /** Server expects user_id as a number, not a string. */
    private Object parseUserIdAsInt() {
        if (TextUtils.isEmpty(currentUserId)) return currentUserId != null ? currentUserId : "";
        try {
            return Integer.parseInt(currentUserId.trim());
        } catch (NumberFormatException e) {
            return currentUserId;
        }
    }

    private void scrollToBottom() {
        chatScroll.post(() -> chatScroll.fullScroll(ScrollView.FOCUS_DOWN));
    }
}

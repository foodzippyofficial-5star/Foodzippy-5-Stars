package com.cscodetech.foodzippy.call;

import android.content.Intent;

import androidx.annotation.Nullable;

import java.util.Map;

public class VoiceCallPayload {

    public static final String EXTRA_CALL_ID = "extra_call_id";
    public static final String EXTRA_ORDER_ID = "extra_order_id";
    public static final String EXTRA_CHANNEL_NAME = "extra_channel_name";
    public static final String EXTRA_TOKEN = "extra_token";
    public static final String EXTRA_APP_ID = "extra_app_id";
    public static final String EXTRA_UID = "extra_uid";
    public static final String EXTRA_CALL_TYPE = "extra_call_type";
    public static final String EXTRA_STATUS = "extra_status";
    public static final String EXTRA_CALLER_ROLE = "extra_caller_role";
    public static final String EXTRA_CALLER_ID = "extra_caller_id";
    public static final String EXTRA_CALLER_NAME = "extra_caller_name";
    public static final String EXTRA_RECEIVER_ROLE = "extra_receiver_role";
    public static final String EXTRA_RECEIVER_ID = "extra_receiver_id";
    public static final String EXTRA_SOURCE = "extra_source";
    public static final String EXTRA_RECEIVER_UID = "extra_receiver_uid";
    public static final String EXTRA_CALLER_UID = "extra_caller_uid";

    private String callId = "";
    private String orderId = "";
    private String channelName = "";
    private String token = "";
    private String appId = "";
    private int uid = 0;
    private int receiverUid = 0;
    private int callerUid = 0;
    private String callType = "audio";
    private String status = "ringing";
    private String callerRole = "";
    private String callerId = "";
    private String callerName = "";
    private String receiverRole = "";
    private String receiverId = "";
    private String source = "";

    public static VoiceCallPayload fromMap(@Nullable String fallbackCallId, @Nullable Map<String, Object> map) {
        if (map == null) {
            return null;
        }

        VoiceCallPayload payload = new VoiceCallPayload();
        payload.callId = firstNonEmpty(readString(map.get("call_id")), fallbackCallId);
        payload.orderId = readString(map.get("order_id"));
        payload.channelName = readString(map.get("channel_name"));
        payload.token = readString(map.get("token"));
        payload.appId = readString(map.get("app_id"));
        payload.uid = readInt(map.get("uid"), 0);
        payload.receiverUid = readInt(map.get("receiver_uid"), 0);
        payload.callerUid = readInt(map.get("caller_uid"), 0);
        payload.callType = firstNonEmpty(readString(map.get("call_type")), "audio");
        payload.status = firstNonEmpty(readString(map.get("status")), "ringing");
        payload.callerRole = readString(map.get("caller_role"));
        payload.callerId = readString(map.get("caller_id"));
        payload.callerName = readString(map.get("caller_name"));
        payload.receiverRole = readString(map.get("receiver_role"));
        payload.receiverId = readString(map.get("receiver_id"));
        payload.source = readString(map.get("source"));
        return payload;
    }

    public static VoiceCallPayload fromIntent(@Nullable Intent intent) {
        if (intent == null) {
            return null;
        }

        VoiceCallPayload payload = new VoiceCallPayload();
        payload.callId = readIntentString(intent, EXTRA_CALL_ID);
        payload.orderId = readIntentString(intent, EXTRA_ORDER_ID);
        payload.channelName = readIntentString(intent, EXTRA_CHANNEL_NAME);
        payload.token = readIntentString(intent, EXTRA_TOKEN);
        payload.appId = readIntentString(intent, EXTRA_APP_ID);
        payload.uid = intent.getIntExtra(EXTRA_UID, 0);
        payload.receiverUid = intent.getIntExtra(EXTRA_RECEIVER_UID, 0);
        payload.callerUid = intent.getIntExtra(EXTRA_CALLER_UID, 0);
        payload.callType = firstNonEmpty(readIntentString(intent, EXTRA_CALL_TYPE), "audio");
        payload.status = firstNonEmpty(readIntentString(intent, EXTRA_STATUS), "ringing");
        payload.callerRole = readIntentString(intent, EXTRA_CALLER_ROLE);
        payload.callerId = readIntentString(intent, EXTRA_CALLER_ID);
        payload.callerName = readIntentString(intent, EXTRA_CALLER_NAME);
        payload.receiverRole = readIntentString(intent, EXTRA_RECEIVER_ROLE);
        payload.receiverId = readIntentString(intent, EXTRA_RECEIVER_ID);
        payload.source = readIntentString(intent, EXTRA_SOURCE);
        return payload;
    }

    public void writeToIntent(Intent intent) {
        if (intent == null) {
            return;
        }

        intent.putExtra(EXTRA_CALL_ID, callId);
        intent.putExtra(EXTRA_ORDER_ID, orderId);
        intent.putExtra(EXTRA_CHANNEL_NAME, channelName);
        intent.putExtra(EXTRA_TOKEN, token);
        intent.putExtra(EXTRA_APP_ID, appId);
        intent.putExtra(EXTRA_UID, uid);
        intent.putExtra(EXTRA_RECEIVER_UID, receiverUid);
        intent.putExtra(EXTRA_CALLER_UID, callerUid);
        intent.putExtra(EXTRA_CALL_TYPE, callType);
        intent.putExtra(EXTRA_STATUS, status);
        intent.putExtra(EXTRA_CALLER_ROLE, callerRole);
        intent.putExtra(EXTRA_CALLER_ID, callerId);
        intent.putExtra(EXTRA_CALLER_NAME, callerName);
        intent.putExtra(EXTRA_RECEIVER_ROLE, receiverRole);
        intent.putExtra(EXTRA_RECEIVER_ID, receiverId);
        intent.putExtra(EXTRA_SOURCE, source);
    }

    public boolean isValidForIncomingUi() {
        return !isEmpty(callId) && !isEmpty(status);
    }

    public boolean isValidForAgoraJoin() {
        return !isEmpty(callId) && !isEmpty(channelName) && !isEmpty(token) && !isEmpty(appId);
    }

    public String getCallId() {
        return callId;
    }

    public void setCallId(String callId) {
        this.callId = firstNonEmpty(callId, "");
    }

    public String getOrderId() {
        return orderId;
    }

    public void setOrderId(String orderId) {
        this.orderId = firstNonEmpty(orderId, "");
    }

    public String getChannelName() {
        return channelName;
    }

    public void setChannelName(String channelName) {
        this.channelName = firstNonEmpty(channelName, "");
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = firstNonEmpty(token, "");
    }

    public String getAppId() {
        return appId;
    }

    public void setAppId(String appId) {
        this.appId = firstNonEmpty(appId, "");
    }

    public int getUid() {
        return uid;
    }

    public void setUid(int uid) {
        this.uid = uid;
    }

    public int getReceiverUid() {
        return receiverUid;
    }

    public void setReceiverUid(int receiverUid) {
        this.receiverUid = receiverUid;
    }

    public int getCallerUid() {
        return callerUid;
    }

    public void setCallerUid(int callerUid) {
        this.callerUid = callerUid;
    }

    public String getCallType() {
        return callType;
    }

    public void setCallType(String callType) {
        this.callType = firstNonEmpty(callType, "audio");
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = firstNonEmpty(status, "ringing");
    }

    public String getCallerRole() {
        return callerRole;
    }

    public void setCallerRole(String callerRole) {
        this.callerRole = firstNonEmpty(callerRole, "");
    }

    public String getCallerId() {
        return callerId;
    }

    public void setCallerId(String callerId) {
        this.callerId = firstNonEmpty(callerId, "");
    }

    public String getCallerName() {
        return callerName;
    }

    public void setCallerName(String callerName) {
        this.callerName = firstNonEmpty(callerName, "");
    }

    public String getReceiverRole() {
        return receiverRole;
    }

    public void setReceiverRole(String receiverRole) {
        this.receiverRole = firstNonEmpty(receiverRole, "");
    }

    public String getReceiverId() {
        return receiverId;
    }

    public void setReceiverId(String receiverId) {
        this.receiverId = firstNonEmpty(receiverId, "");
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = firstNonEmpty(source, "");
    }

    private static String readIntentString(Intent intent, String key) {
        String value = intent.getStringExtra(key);
        return value == null ? "" : value;
    }

    private static int readInt(Object value, int fallback) {
        if (value == null) {
            return fallback;
        }

        if (value instanceof Number) {
            return ((Number) value).intValue();
        }

        if (value instanceof String) {
            try {
                return Integer.parseInt(((String) value).trim());
            } catch (Exception ignored) {
                return fallback;
            }
        }

        return fallback;
    }

    private static String readString(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }

    private static String firstNonEmpty(String value, String fallback) {
        if (!isEmpty(value)) {
            return value.trim();
        }
        return fallback == null ? "" : fallback.trim();
    }

    private static boolean isEmpty(String value) {
        return value == null || value.trim().isEmpty();
    }
}

package com.cscodetech.foodzippy.model;

import org.json.JSONObject;

public class SupportChatSession {

    private String chatId;
    private String senderType;
    private String senderId;
    private String socketToken;
    private String expiresAt;
    private String wsUrl;

    public String getChatId() {
        return chatId;
    }

    public String getSenderType() {
        return senderType;
    }

    public String getSenderId() {
        return senderId;
    }

    public String getSocketToken() {
        return socketToken;
    }

    public String getExpiresAt() {
        return expiresAt;
    }

    public String getWsUrl() {
        return wsUrl;
    }

    public boolean isValid() {
        return !isEmpty(chatId) && !isEmpty(senderId) && !isEmpty(senderType)
                && !isEmpty(socketToken);
    }

    public static SupportChatSession fromJson(JSONObject data) {
        if (data == null) {
            return null;
        }

        SupportChatSession session = new SupportChatSession();
        session.chatId = pick(data, "chat_id", "chatId");
        session.senderType = pick(data, "sender_type", "senderType");
        session.senderId = pick(data, "sender_id", "senderId", "user_id", "userId");
        session.socketToken = pick(data, "socket_token", "socketToken", "token");
        session.expiresAt = pick(data, "expires_at", "expiresAt");
        session.wsUrl = pick(data, "ws_url", "wsUrl", "socket_url", "socketUrl");
        return session;
    }

    private static String pick(JSONObject source, String... keys) {
        if (source == null || keys == null) {
            return "";
        }
        for (String key : keys) {
            if (source.has(key) && !source.isNull(key)) {
                String value = source.optString(key, "").trim();
                if (!value.isEmpty()) {
                    return value;
                }
            }
        }
        return "";
    }

    private static boolean isEmpty(String value) {
        return value == null || value.trim().isEmpty();
    }
}
package com.cscodetech.foodzippy.model;

import com.google.gson.JsonObject;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class SupportChatMessage {

    public static final String SENDER_USER = "user";
    public static final String SENDER_ADMIN = "admin";

    public static final String STATUS_SENDING = "sending";
    public static final String STATUS_SENT = "sent";
    public static final String STATUS_FAILED = "failed";

    private long id;
    private String localId;
    private String chatId;
    private String senderId;
    private String senderType;
    private String message;
    private String timestamp;
    private String deliveryStatus;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getLocalId() {
        return localId;
    }

    public void setLocalId(String localId) {
        this.localId = localId;
    }

    public String getChatId() {
        return chatId;
    }

    public void setChatId(String chatId) {
        this.chatId = chatId;
    }

    public String getSenderId() {
        return senderId;
    }

    public void setSenderId(String senderId) {
        this.senderId = senderId;
    }

    public String getSenderType() {
        return senderType;
    }

    public void setSenderType(String senderType) {
        this.senderType = senderType;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(String timestamp) {
        this.timestamp = timestamp;
    }

    public String getDeliveryStatus() {
        return deliveryStatus;
    }

    public void setDeliveryStatus(String deliveryStatus) {
        this.deliveryStatus = deliveryStatus;
    }

    public boolean isFromUser(String currentUserId) {
        return SENDER_USER.equalsIgnoreCase(senderType)
                && safeEquals(trim(senderId), trim(currentUserId));
    }

    public static SupportChatMessage createLocalOutgoing(String chatId,
                                                         String userId,
                                                         String message,
                                                         String timestamp) {
        SupportChatMessage chatMessage = new SupportChatMessage();
        chatMessage.chatId = trim(chatId);
        chatMessage.senderId = trim(userId);
        chatMessage.senderType = SENDER_USER;
        chatMessage.message = message;
        chatMessage.timestamp = trim(timestamp);
        chatMessage.deliveryStatus = STATUS_SENDING;
        chatMessage.localId = UUID.randomUUID().toString();
        return chatMessage;
    }

    public static SupportChatMessage fromSocketJson(JSONObject object, String fallbackChatId) {
        if (object == null) {
            return null;
        }

        SupportChatMessage chatMessage = new SupportChatMessage();
        chatMessage.id = parseLong(pick(object, "id"));
        chatMessage.localId = pick(object, "local_id", "localId", "client_id", "clientId");
        chatMessage.chatId = firstNonEmpty(pick(object, "chat_id", "chatId"), fallbackChatId);
        chatMessage.senderId = pick(object, "sender_id", "senderId", "user_id", "userId");
        chatMessage.senderType = firstNonEmpty(pick(object, "sender_type", "senderType"), SENDER_ADMIN);
        chatMessage.message = pick(object, "message", "msg", "text");
        chatMessage.timestamp = pick(object, "timestamp", "created_at", "createdAt", "time");
        chatMessage.deliveryStatus = STATUS_SENT;

        if (isEmpty(chatMessage.message)) {
            return null;
        }

        return chatMessage;
    }

    public static List<SupportChatMessage> parseHistory(JsonObject body,
                                                        String fallbackChatId,
                                                        String currentUserId) {
        List<SupportChatMessage> messages = new ArrayList<>();
        if (body == null) {
            return messages;
        }

        try {
            JSONObject root = new JSONObject(body.toString());
            JSONArray array = findHistoryArray(root);
            if (array == null) {
                return messages;
            }

            for (int i = 0; i < array.length(); i++) {
                JSONObject item = array.optJSONObject(i);
                if (item == null) {
                    continue;
                }
                SupportChatMessage message = fromSocketJson(item, fallbackChatId);
                if (message == null) {
                    continue;
                }
                if (isEmpty(message.senderType)) {
                    message.senderType = message.isFromUser(currentUserId) ? SENDER_USER : SENDER_ADMIN;
                }
                message.deliveryStatus = STATUS_SENT;
                messages.add(message);
            }
        } catch (Exception ignored) {
            // Return parsed subset if any.
        }

        return messages;
    }

    private static JSONArray findHistoryArray(JSONObject root) {
        if (root == null) {
            return null;
        }

        JSONArray direct = firstArray(root,
                "chat_history", "history", "messages", "data", "chatData", "rows");
        if (direct != null) {
            return direct;
        }

        JSONObject chatObj = root.optJSONObject("chat");
        if (chatObj != null) {
            JSONArray nested = firstArray(chatObj,
                    "chat_history", "history", "messages", "data", "chatData", "rows");
            if (nested != null) {
                return nested;
            }
        }

        return null;
    }

    private static JSONArray firstArray(JSONObject source, String... keys) {
        if (source == null || keys == null) {
            return null;
        }
        for (String key : keys) {
            if (source.has(key) && !source.isNull(key)) {
                Object value = source.opt(key);
                if (value instanceof JSONArray) {
                    return (JSONArray) value;
                }
            }
        }
        return null;
    }

    private static String pick(JSONObject source, String... keys) {
        if (source == null || keys == null) {
            return "";
        }
        for (String key : keys) {
            if (source.has(key) && !source.isNull(key)) {
                String value = String.valueOf(source.opt(key)).trim();
                if (!value.isEmpty() && !"null".equalsIgnoreCase(value)) {
                    return value;
                }
            }
        }
        return "";
    }

    private static long parseLong(String value) {
        if (isEmpty(value)) {
            return 0L;
        }
        try {
            return Long.parseLong(value.trim());
        } catch (Exception ignored) {
            return 0L;
        }
    }

    private static String firstNonEmpty(String a, String b) {
        return !isEmpty(a) ? a.trim() : trim(b);
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }

    private static boolean isEmpty(String value) {
        return value == null || value.trim().isEmpty();
    }

    private static boolean safeEquals(String a, String b) {
        return trim(a).equals(trim(b));
    }
}
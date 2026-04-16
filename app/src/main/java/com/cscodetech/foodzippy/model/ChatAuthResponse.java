package com.cscodetech.foodzippy.model;

import com.google.gson.JsonObject;

import org.json.JSONObject;

public class ChatAuthResponse {

    private String responseCode;
    private String responseMsg;
    private boolean success;
    private SupportChatSession session;

    public String getResponseCode() {
        return responseCode;
    }

    public String getResponseMsg() {
        return responseMsg;
    }

    public boolean isSuccess() {
        return success;
    }

    public SupportChatSession getSession() {
        return session;
    }

    public static ChatAuthResponse fromJson(JsonObject jsonObject) {
        ChatAuthResponse response = new ChatAuthResponse();
        if (jsonObject == null) {
            response.responseMsg = "Empty response";
            return response;
        }

        try {
            JSONObject root = new JSONObject(jsonObject.toString());
            response.responseCode = pick(root, "ResponseCode", "response_code", "code");
            response.responseMsg = pick(root, "ResponseMsg", "message", "msg");

            String resultRaw = pick(root, "Result", "result", "success");
            response.success = parseBoolean(resultRaw) || "200".equalsIgnoreCase(response.responseCode);

            JSONObject chatObject = root.optJSONObject("chat");
            if (chatObject == null) {
                chatObject = root.optJSONObject("data");
            }
            if (chatObject == null) {
                chatObject = root;
            }

            response.session = SupportChatSession.fromJson(chatObject);

            if (response.success && (response.session == null || !response.session.isValid())) {
                response.success = false;
                if (isEmpty(response.responseMsg)) {
                    response.responseMsg = "Invalid chat session data";
                }
            }
        } catch (Exception e) {
            response.success = false;
            response.responseMsg = e.getMessage();
        }

        return response;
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

    private static boolean parseBoolean(String value) {
        if (isEmpty(value)) {
            return false;
        }
        String normalized = value.trim().toLowerCase();
        return "true".equals(normalized) || "1".equals(normalized) || "yes".equals(normalized);
    }

    private static boolean isEmpty(String value) {
        return value == null || value.trim().isEmpty();
    }
}
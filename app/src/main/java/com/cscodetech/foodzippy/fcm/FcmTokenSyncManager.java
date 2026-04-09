package com.cscodetech.foodzippy.fcm;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.NonNull;

import com.cscodetech.foodzippy.model.User;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.google.gson.JsonObject;

import org.json.JSONObject;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Syncs FCM token to backend when a valid logged-in user is available.
 */
public final class FcmTokenSyncManager {

    private static final String TAG = "FcmTokenSync";

    private FcmTokenSyncManager() {
        // Utility class
    }

    public interface SyncCallback {
        void onSuccess();
        void onFailure(String message);
    }

    public static void syncTokenIfLoggedIn(@NonNull Context context, @NonNull String token) {
        syncTokenIfLoggedIn(context, token, null);
    }

    public static void syncTokenIfLoggedIn(@NonNull Context context,
                                           @NonNull String token,
                                           SyncCallback callback) {
        if (TextUtils.isEmpty(token)) {
            Log.w(TAG, "Skipping token sync: token is empty");
            // showToast(context, "FCM token empty hai");
            if (callback != null) {
                callback.onFailure("FCM token empty hai");
            }
            return;
        }

        SessionManager sessionManager = new SessionManager(context.getApplicationContext());
        if (!sessionManager.getBooleanData(SessionManager.login)) {
            Log.d(TAG, "Skipping token sync: user not logged in");
            // showToast(context, "User login nahi hai");
            if (callback != null) {
                callback.onFailure("User login nahi hai");
            }
            return;
        }

        User user = sessionManager.getUserDetails(SessionManager.user);
        if (user == null || TextUtils.isEmpty(user.getId())) {
            Log.w(TAG, "Skipping token sync: user id missing");
            // showToast(context, "User ID missing hai");
            if (callback != null) {
                callback.onFailure("User ID missing hai");
            }
            return;
        }

        syncTokenForUserId(context, user.getId(), token, callback);
    }

    public static void syncTokenForUserId(@NonNull String userId,
                                          @NonNull String token,
                                          SyncCallback callback) {
        syncTokenForUserId(null, userId, token, callback);
    }

    public static void syncTokenForUserId(Context context,
                                          @NonNull String userId,
                                          @NonNull String token,
                                          SyncCallback callback) {
        if (TextUtils.isEmpty(userId) || "0".equals(userId.trim())) {
            Log.w(TAG, "Skipping token sync: invalid user id");
            // showToast(context, "Valid user ID nahi mila");
            if (callback != null) {
                callback.onFailure("Valid user ID nahi mila");
            }
            return;
        }

        if (TextUtils.isEmpty(token)) {
            Log.w(TAG, "Skipping token sync: token is empty");
            // showToast(context, "FCM token empty hai");
            if (callback != null) {
                callback.onFailure("FCM token empty hai");
            }
            return;
        }

        Log.d(TAG, "========================================");
        Log.d(TAG, "📤 TOKEN SYNC REQUEST STARTED");
        Log.d(TAG, "========================================");
        Log.d(TAG, "Saving FCM token for user_id=" + userId);
        Log.d(TAG, "Endpoint: eapi/save_token.php");
        Log.d(TAG, "User ID: " + userId);
        Log.d(TAG, "Token Length: " + token.length());
        Log.d(TAG, "Full Token: " + token);
        Log.d(TAG, "Request Method: POST (JSON)");
        Log.d(TAG, "Timestamp: " + System.currentTimeMillis());
        Log.d(TAG, "========================================");

        try {
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("user_id", userId);
            jsonObject.put("token", token);

            RequestBody requestBody = RequestBody.create(
                    MediaType.parse("application/json; charset=utf-8"),
                    jsonObject.toString()
            );

            Call<JsonObject> call = APIClient.getInterface().saveFcmToken(requestBody);
            call.enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(@NonNull Call<JsonObject> call, @NonNull Response<JsonObject> response) {
                    Log.d(TAG, "========================================");
                    Log.d(TAG, "📥 API RESPONSE RECEIVED");
                    Log.d(TAG, "========================================");
                    Log.d(TAG, "HTTP Status Code: " + response.code());
                    Log.d(TAG, "Is Successful: " + response.isSuccessful());
                    Log.d(TAG, "Timestamp: " + System.currentTimeMillis());

                    if (!response.isSuccessful()) {
                        String errorBody = "";
                        try {
                            if (response.errorBody() != null) {
                                errorBody = response.errorBody().string();
                            }
                        } catch (Exception e) {
                            errorBody = "Could not read error body: " + e.getMessage();
                        }
                        Log.e(TAG, "❌ API Error Response Body: " + errorBody);
                        Log.w(TAG, "❌ FCM token sync failed, HTTP code: " + response.code());
                        String errorMsg = "Token save failed (HTTP " + response.code() + ")";
                        showToast(context, errorMsg);
                        if (callback != null) {
                            callback.onFailure(errorMsg + " - " + errorBody);
                        }
                        Log.d(TAG, "========================================");
                        return;
                    }

                    JsonObject responseBody = response.body();
                    Log.d(TAG, "✅ Successful Response Body: " + responseBody);

                    if (responseBody != null) {
                        boolean result = true;
                        String message = "FCM Token saved successfully!";

                        if (responseBody.has("result")) {
                            String resultStr = responseBody.get("result").getAsString();
                            result = "true".equalsIgnoreCase(resultStr) || "1".equals(resultStr);
                            Log.d(TAG, "Result field: " + resultStr);
                        }

                        if (responseBody.has("ResponseMsg")) {
                            message = responseBody.get("ResponseMsg").getAsString();
                            Log.d(TAG, "ResponseMsg: " + message);
                        } else if (responseBody.has("message")) {
                            message = responseBody.get("message").getAsString();
                            Log.d(TAG, "Message field: " + message);
                        }

                        if (result) {
                            Log.d(TAG, "✅ FCM TOKEN SAVED SUCCESSFULLY!");
                            Log.d(TAG, "User ID: " + userId);
                            Log.d(TAG, "Success Message: " + message);
                            // showToast(context, message);
                            if (callback != null) {
                                callback.onSuccess();
                            }
                        } else {
                            Log.e(TAG, "❌ API returned false result");
                            Log.e(TAG, "Message: " + message);
                            // showToast(context, message);
                            if (callback != null) {
                                callback.onFailure(message);
                            }
                        }
                    } else {
                        Log.d(TAG, "✅ Response body null but HTTP 200 - Token saved!");
                        // showToast(context, "FCM Token saved!");
                        if (callback != null) {
                            callback.onSuccess();
                        }
                    }
                    Log.d(TAG, "========================================");
                }

                @Override
                public void onFailure(@NonNull Call<JsonObject> call, @NonNull Throwable t) {
                    Log.e(TAG, "========================================");
                    Log.e(TAG, "❌ API CALL FAILURE");
                    Log.e(TAG, "========================================");
                    Log.e(TAG, "Error Type: " + t.getClass().getSimpleName());
                    Log.e(TAG, "Error Message: " + t.getMessage());
                    Log.e(TAG, "Request Status: For user_id=" + userId + ", token=" + token);
                    Log.e(TAG, "Timestamp: " + System.currentTimeMillis());

                    if (t.getCause() != null) {
                        Log.e(TAG, "Error Cause: " + t.getCause().toString());
                    }

                    Log.e(TAG, "FCM token sync API error", t);
                    String errorMsg = t.getMessage() != null ? t.getMessage() : "Network/API error";
                    // showToast(context, "FCM Token save failed: " + errorMsg);
                    if (callback != null) {
                        callback.onFailure(errorMsg);
                    }
                    Log.e(TAG, "========================================");
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "========================================");
            Log.e(TAG, "❌ ERROR CREATING JSON REQUEST");
            Log.e(TAG, "========================================");
            Log.e(TAG, "Exception Type: " + e.getClass().getSimpleName());
            Log.e(TAG, "Exception Message: " + e.getMessage());
            Log.e(TAG, "User ID: " + userId);
            Log.e(TAG, "Timestamp: " + System.currentTimeMillis());
            Log.e(TAG, "Error creating JSON request", e);
            Log.e(TAG, "========================================");

            showToast(context, "Error: " + e.getMessage());
            if (callback != null) {
                callback.onFailure(e.getMessage());
            }
        }
    }

    private static void showToast(Context context, String message) {
        if (context == null || TextUtils.isEmpty(message)) {
            return;
        }
        new Handler(Looper.getMainLooper()).post(() ->
            Toast.makeText(context.getApplicationContext(), message, Toast.LENGTH_SHORT).show()
        );
    }
}

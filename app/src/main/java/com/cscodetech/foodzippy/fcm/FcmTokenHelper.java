package com.cscodetech.foodzippy.fcm;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;

import com.google.android.gms.common.ConnectionResult;
import com.google.android.gms.common.GoogleApiAvailability;
import com.google.firebase.messaging.FirebaseMessaging;

/**
 * Utility class to retrieve and manage FCM tokens.
 * Use this class to get the current device's FCM token for display, debugging, or API calls.
 */
public class FcmTokenHelper {

    private static final String TAG = "FcmTokenHelper";
    private static final long RETRY_DELAY_MS = 3000L;

    /**
     * Get the current FCM token asynchronously.
     *
     * @param callback Listener to receive the token when ready.
     */
    public static void getToken(@NonNull TokenCallback callback) {
        getTokenInternal(null, callback, false);
    }

    public static void getToken(@NonNull Context context, @NonNull TokenCallback callback) {
        int status = GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context);
        if (status != ConnectionResult.SUCCESS) {
            String message = "Google Play services unavailable (code=" + status + ")";
            Log.w(TAG, message);
            callback.onTokenFailure(new IllegalStateException(message));
            return;
        }

        getTokenInternal(context.getApplicationContext(), callback, false);
    }

    private static void getTokenInternal(Context context,
                                         @NonNull TokenCallback callback,
                                         boolean isRetry) {
        FirebaseMessaging.getInstance().getToken()
                .addOnCompleteListener(task -> {
                    if (!task.isSuccessful()) {
                        Exception exception = task.getException();
                        String errorMessage = exception != null && exception.getMessage() != null
                                ? exception.getMessage() : "Unknown token error";

                        if (errorMessage.contains("BAD_AUTHENTICATION")) {
                            Log.w(TAG, "FCM token auth failed. Verify Play Services account/login on device.", exception);
                        } else {
                            Log.w(TAG, "Failed to get FCM token", exception);
                        }

                        if (!isRetry && context != null) {
                            new Handler(Looper.getMainLooper()).postDelayed(
                                    () -> getTokenInternal(context, callback, true),
                                    RETRY_DELAY_MS
                            );
                            return;
                        }

                        callback.onTokenFailure(exception != null ? exception : new Exception(errorMessage));
                        return;
                    }

                    String token = task.getResult();
                    if (token == null || token.trim().isEmpty()) {
                        Log.w(TAG, "FCM token is null or empty");
                        callback.onTokenFailure(new Exception("FCM token is empty"));
                        return;
                    }

                    Log.d(TAG, "FCM token retrieved: " + token);
                    callback.onTokenSuccess(token);
                });
    }

    /**
     * Callback interface for FCM token retrieval.
     */
    public interface TokenCallback {
        /**
         * Called when token is successfully retrieved.
         *
         * @param token The FCM device token.
         */
        void onTokenSuccess(@NonNull String token);

        /**
         * Called when token retrieval fails.
         *
         * @param exception The exception that occurred.
         */
        void onTokenFailure(Exception exception);
    }
}

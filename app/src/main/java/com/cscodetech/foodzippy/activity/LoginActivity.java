package com.cscodetech.foodzippy.activity;

import static com.cscodetech.foodzippy.utiles.SessionManager.login;
import static com.cscodetech.foodzippy.utiles.SessionManager.wallet;
import static com.cscodetech.foodzippy.utiles.Utility.isvarification;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.databinding.ActivityLoginBinding;
import com.cscodetech.foodzippy.fcm.FcmTokenSyncManager;
import com.cscodetech.foodzippy.model.Contry;
import com.cscodetech.foodzippy.model.CountryCodeItem;
import com.cscodetech.foodzippy.model.Login;
import com.cscodetech.foodzippy.model.User;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.retrofit.GetResult;
import com.cscodetech.foodzippy.utiles.CustPrograssbar;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.cscodetech.foodzippy.utiles.Utility;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.onesignal.OneSignal;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;

public class LoginActivity extends BaseActivity implements GetResult.MyListener {

    private static final int MAX_FCM_RETRIES = 5;
    private static final long FCM_REQUEST_TIMEOUT_MS = 15000L;
    private static final long FCM_BASE_RETRY_DELAY_MS = 3000L;

    private ActivityLoginBinding binding;
    private CustPrograssbar custPrograssbar;
    private SessionManager sessionManager;
    private List<CountryCodeItem> cCodes = new ArrayList<>();
    private String codeSelect = "+91";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        custPrograssbar = new CustPrograssbar();
        sessionManager = new SessionManager(LoginActivity.this);
        
        // Back button handler
        binding.imgBack.setOnClickListener(v -> finish());
        
        // Get country codes
        getCode();
        
        binding.spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                codeSelect = cCodes.get(position).getCcode();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        binding.btnLogin.setOnClickListener(v -> {
            if (validationCreate()) {
                // First check if user exists in backend
                checkUserExists();
            }
        });
    }

    private void checkUserExists() {
        custPrograssbar.prograssCreate(LoginActivity.this);
        try {
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("mobile", binding.edMobilenumber.getText().toString());
            RequestBody bodyRequest = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
            Call<JsonObject> call = APIClient.getInterface().loginUser(bodyRequest);
            GetResult getResult = new GetResult();
            getResult.setMyListener(this);
            getResult.callForLogin(call, "2");
        } catch (Exception e) {
            e.printStackTrace();
            custPrograssbar.closePrograssBar();
        }
    }

    private void getCode() {
        JSONObject jsonObject = new JSONObject();
        RequestBody bodyRequest = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
        Call<JsonObject> call = APIClient.getInterface().getCodelist(bodyRequest);
        GetResult getResult = new GetResult();
        getResult.setMyListener(this);
        getResult.callForLogin(call, "1");
    }

    public boolean validationCreate() {
        if (TextUtils.isEmpty(binding.edMobilenumber.getText().toString())) {
            binding.edMobilenumber.setError("Enter Mobile Number");
            return false;
        }

        if (binding.edMobilenumber.getText().toString().length() < 10) {
            binding.edMobilenumber.setError("Enter Valid Mobile Number");
            return false;
        }

        return true;
    }

    @Override
    public void callback(JsonObject result, String callNo) {
        try {
            if (callNo.equalsIgnoreCase("1")) {
                Gson gson = new Gson();
                Contry contry = gson.fromJson(result.toString(), Contry.class);
                cCodes = contry.getCountryCode();
                List<String> arealist = new ArrayList<>();
                for (int i = 0; i < cCodes.size(); i++) {
                    if (cCodes.get(i).getStatus().equalsIgnoreCase("1")) {
                        arealist.add(cCodes.get(i).getCcode());
                    }
                }
                ArrayAdapter<String> dataAdapter = new ArrayAdapter<>(this, R.layout.spinnercode_layout, arealist);
                dataAdapter.setDropDownViewResource(R.layout.spinnercode_layout);
                binding.spinner.setAdapter(dataAdapter);
            } else if (callNo.equalsIgnoreCase("2")) {
                // Check if user exists
                custPrograssbar.closePrograssBar();
                Gson gson = new Gson();
                Login login = gson.fromJson(result.toString(), Login.class);
                
                if (login.getResult().equalsIgnoreCase("true")) {
                    // Restore Firebase OTP flow for login.
                    User apiUser = login.getUserLogin();
                    if (apiUser == null) {
                        apiUser = new User();
                        apiUser.setCcode(codeSelect);
                        apiUser.setMobile(binding.edMobilenumber.getText().toString());
                    }

                    // Ensure OTP screen always gets current mobile + code entered in login form.
                    apiUser.setCcode(codeSelect);
                    apiUser.setMobile(binding.edMobilenumber.getText().toString());
                    sessionManager.setUserDetails("", apiUser);

                    isvarification = 2;
                    Toast.makeText(LoginActivity.this, "OTP sent. Please verify.", Toast.LENGTH_SHORT).show();
                    startActivity(new Intent(LoginActivity.this, VerifyPhoneActivity.class));
                } else {
                    // User not registered
                    Toast.makeText(LoginActivity.this, "User not registered. Please create an account first.", Toast.LENGTH_LONG).show();
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            custPrograssbar.closePrograssBar();
        }
    }

    private void triggerFcmTokenSyncAfterLogin(String userId) {
        android.util.Log.d("FCM_DEBUG", "triggerFcmTokenSyncAfterLogin called with userId: " + userId);

        if (userId == null || userId.trim().isEmpty() || "0".equals(userId.trim())) {
            android.util.Log.e("FCM_DEBUG", "Invalid user ID: " + userId);
            Toast.makeText(getApplicationContext(), "User ID missing hai", Toast.LENGTH_LONG).show();
            return;
        }

        Toast.makeText(getApplicationContext(), "Fetching Firebase token...", Toast.LENGTH_SHORT).show();
        getFirebaseToken(userId, 0); // Start retry from attempt 0
    }

    private void getFirebaseToken(String userId, int retryCount) {
        android.util.Log.d("FCM_DEBUG", "========================================");
        android.util.Log.d("FCM_DEBUG", "🔄 FIREBASE TOKEN REQUEST STARTED");
        android.util.Log.d("FCM_DEBUG", "User ID: " + userId);
        android.util.Log.d("FCM_DEBUG", "Retry Attempt: " + retryCount);
        android.util.Log.d("FCM_DEBUG", "Timestamp: " + System.currentTimeMillis());
        android.util.Log.d("FCM_DEBUG", "========================================");

        final boolean[] callbackReceived = {false};
        Handler mainHandler = new Handler(Looper.getMainLooper());

        // Timeout handler - if no callback in defined timeout, retry with backoff.
        Runnable timeoutRunnable = () -> {
            if (!callbackReceived[0]) {
                callbackReceived[0] = true;
                android.util.Log.e("FCM_DEBUG", "========================================");
                android.util.Log.e("FCM_DEBUG", "TIMEOUT: Firebase callback not received in " + FCM_REQUEST_TIMEOUT_MS + " ms");
                android.util.Log.e("FCM_DEBUG", "This usually means:");
                android.util.Log.e("FCM_DEBUG", "1. Firebase Installations Service unavailable");
                android.util.Log.e("FCM_DEBUG", "2. SHA-1 not registered in Firebase Console");
                android.util.Log.e("FCM_DEBUG", "3. Network connectivity issue");
                android.util.Log.e("FCM_DEBUG", "========================================");

                if (retryCount < MAX_FCM_RETRIES - 1) {
                    long nextDelay = FCM_BASE_RETRY_DELAY_MS * (retryCount + 1L);
                    Toast.makeText(getApplicationContext(),
                        "Firebase timeout, retry " + (retryCount + 1) + " of " + MAX_FCM_RETRIES,
                        Toast.LENGTH_SHORT).show();
                    android.util.Log.d("FCM_DEBUG", "Auto-retry in " + nextDelay + " ms");
                    mainHandler.postDelayed(() -> getFirebaseToken(userId, retryCount + 1), nextDelay);
                } else {
                    Toast.makeText(getApplicationContext(),
                        "Firebase not responding after " + MAX_FCM_RETRIES + " attempts. Check internet, SHA-1 in Firebase Console, and Google Play Services.",
                        Toast.LENGTH_LONG).show();
                }
            }
        };
        mainHandler.postDelayed(timeoutRunnable, FCM_REQUEST_TIMEOUT_MS);

        FirebaseMessaging.getInstance().getToken()
            .addOnSuccessListener(token -> {
                callbackReceived[0] = true;
                mainHandler.removeCallbacks(timeoutRunnable);

                // FULL TOKEN PRINT - Firebase FCM Token
                android.util.Log.d("FCM_DEBUG", "========================================");
                android.util.Log.d("FCM_DEBUG", "✅ FIREBASE FCM TOKEN RECEIVED ✅");
                android.util.Log.d("FCM_DEBUG", "========================================");
                android.util.Log.d("FCM_DEBUG", "Token Value: " + (token != null ? token : "NULL"));
                android.util.Log.d("FCM_DEBUG", "Token Length: " + (token != null ? token.length() : 0));
                android.util.Log.d("FCM_DEBUG", "Retry Attempt: " + retryCount);
                android.util.Log.d("FCM_DEBUG", "Received at: " + new java.text.SimpleDateFormat("HH:mm:ss.SSS").format(new java.util.Date()));
                android.util.Log.d("FCM_DEBUG", "========================================");

                if (token == null || token.trim().isEmpty()) {
                    android.util.Log.e("FCM_DEBUG", "❌ ERROR: Token is null or empty!");
                    Toast.makeText(getApplicationContext(), "FCM token empty, retrying...", Toast.LENGTH_SHORT).show();
                    // Retry if token is empty
                    if (retryCount < MAX_FCM_RETRIES - 1) {
                        long nextDelay = FCM_BASE_RETRY_DELAY_MS * (retryCount + 1L);
                        android.util.Log.d("FCM_DEBUG", "Scheduling retry in " + nextDelay + " ms");
                        mainHandler.postDelayed(() -> getFirebaseToken(userId, retryCount + 1), nextDelay);
                    } else {
                        android.util.Log.e("FCM_DEBUG", "FAILED: FCM token empty after retries");
                        Toast.makeText(getApplicationContext(), "FCM token is empty after retries", Toast.LENGTH_LONG).show();
                    }
                    return;
                }

                // Token received successfully
                android.util.Log.d("FCM_DEBUG", "✅ Token is valid, length: " + token.length() + " characters");

                // Show full token in Toast for easy copying
                Toast.makeText(getApplicationContext(), "✅ Firebase Token:\n" + token, Toast.LENGTH_LONG).show();

                saveFcmToken(userId, token);
            })
            .addOnFailureListener(e -> {
                callbackReceived[0] = true;
                mainHandler.removeCallbacks(timeoutRunnable);

                // FULL ERROR LOGGING
                android.util.Log.e("FCM_DEBUG", "========================================");
                android.util.Log.e("FCM_DEBUG", "❌ FIREBASE TOKEN FETCH FAILED ❌");
                android.util.Log.e("FCM_DEBUG", "========================================");
                android.util.Log.e("FCM_DEBUG", "User ID: " + userId);
                android.util.Log.e("FCM_DEBUG", "Attempt: " + retryCount);
                android.util.Log.e("FCM_DEBUG", "Error Type: " + (e != null ? e.getClass().getSimpleName() : "Unknown"));
                android.util.Log.e("FCM_DEBUG", "Error Message: " + (e != null && e.getMessage() != null ? e.getMessage() : "No message"));
                android.util.Log.e("FCM_DEBUG", "Error Cause: " + (e != null && e.getCause() != null ? e.getCause().toString() : "No cause"));
                android.util.Log.e("FCM_DEBUG", "Timestamp: " + new java.text.SimpleDateFormat("HH:mm:ss.SSS").format(new java.util.Date()));

                if (e != null) {
                    android.util.Log.e("FCM_DEBUG", "Stack Trace:");
                    e.printStackTrace();
                }
                android.util.Log.e("FCM_DEBUG", "========================================");

                String errorMsg = e != null && e.getMessage() != null ? e.getMessage() : "Unknown error";
                String errorType = e != null ? e.getClass().getSimpleName() : "Unknown";
                String fullError = errorType + ": " + errorMsg;

                // Retry if it's a transient error
                if (fullError.contains("FirebaseInstallations") || fullError.contains("FIS_AUTH_ERROR") || fullError.contains("FIS")) {
                    android.util.Log.e("FCM_DEBUG", "🔴 FirebaseInstallationsException - SHA-1 issue detected!");

                    // Get current SHA-1 to show in message
                    Toast.makeText(getApplicationContext(),
                        "❌ Firebase Installation Error!\n\n" +
                        "Fix Steps:\n" +
                        "1. Open Firebase Console: foodzippy-70d36\n" +
                        "2. Select app: com.cscodetech.foodzippy\n" +
                        "3. Add SHA-1:\n18:CC:41:BA:99:B0:B3:69:A7:88:6D:99:F8:D0:0A:DA:E0:F9:F2:92\n" +
                        "4. Wait 5-10 mins\n" +
                        "5. Uninstall & reinstall app",
                        Toast.LENGTH_LONG).show();

                    // Retry after delay
                    if (retryCount < MAX_FCM_RETRIES - 1) {
                        long nextDelay = FCM_BASE_RETRY_DELAY_MS * (retryCount + 1L);
                        android.util.Log.d("FCM_DEBUG", "Retrying in " + nextDelay + " ms. Attempt " + (retryCount + 1));
                        mainHandler.postDelayed(() -> getFirebaseToken(userId, retryCount + 1), nextDelay);
                    } else {
                        android.util.Log.e("FCM_DEBUG", "❌ FINAL FAILURE: Exhausted all retries");
                    }
                } else if (fullError.contains("Network") || fullError.contains("TIMEOUT") || fullError.contains("SERVICE_NOT_AVAILABLE")) {
                    android.util.Log.e("FCM_DEBUG", "🔴 Network error detected");
                    if (retryCount < MAX_FCM_RETRIES - 1) {
                        long nextDelay = FCM_BASE_RETRY_DELAY_MS * (retryCount + 1L);
                        Toast.makeText(getApplicationContext(), "Network issue while fetching token. Retrying...", Toast.LENGTH_SHORT).show();
                        mainHandler.postDelayed(() -> getFirebaseToken(userId, retryCount + 1), nextDelay);
                    } else {
                        Toast.makeText(getApplicationContext(), "Network error: " + errorMsg, Toast.LENGTH_LONG).show();
                    }
                } else {
                    android.util.Log.e("FCM_DEBUG", "🔴 Other error: " + errorMsg);
                    if (retryCount < MAX_FCM_RETRIES - 1) {
                        long nextDelay = FCM_BASE_RETRY_DELAY_MS * (retryCount + 1L);
                        mainHandler.postDelayed(() -> getFirebaseToken(userId, retryCount + 1), nextDelay);
                    } else {
                        Toast.makeText(getApplicationContext(), "Firebase error: " + errorMsg, Toast.LENGTH_LONG).show();
                    }
                }
            });
    }

    private void saveFcmToken(String userId, String token) {
        Toast.makeText(getApplicationContext(), "API call ho rhi hai...", Toast.LENGTH_SHORT).show();

        FcmTokenSyncManager.syncTokenForUserId(getApplicationContext(), userId, token, new FcmTokenSyncManager.SyncCallback() {
            @Override
            public void onSuccess() {
                android.util.Log.d("FCM_DEBUG", "Token saved successfully!");
                Toast.makeText(getApplicationContext(), "✓ Token saved successfully!", Toast.LENGTH_LONG).show();
            }

            @Override
            public void onFailure(String message) {
                android.util.Log.e("FCM_DEBUG", "Token save failed: " + message);
                Toast.makeText(getApplicationContext(), "Token save failed: " + message, Toast.LENGTH_LONG).show();
            }
        });
    }
}

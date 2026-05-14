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
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.IntentSenderRequest;
import androidx.activity.result.contract.ActivityResultContracts;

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
import com.google.android.gms.auth.api.identity.GetPhoneNumberHintIntentRequest;
import com.google.android.gms.auth.api.identity.Identity;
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

    private static final String TAG = "LoginActivity";

    private static final int MAX_FCM_RETRIES = 5;
    private static final long FCM_REQUEST_TIMEOUT_MS = 15000L;
    private static final long FCM_BASE_RETRY_DELAY_MS = 3000L;

    private ActivityLoginBinding binding;
    private CustPrograssbar custPrograssbar;
    private SessionManager sessionManager;
    private List<CountryCodeItem> cCodes = new ArrayList<>();
    private String codeSelect = "+91";
    private ActivityResultLauncher<IntentSenderRequest> phoneHintLauncher;
    private String pendingAutoPhoneNumber;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        custPrograssbar = new CustPrograssbar();
        sessionManager = new SessionManager(LoginActivity.this);

        setupPhoneHintLauncher();
        
        // Back button handler
        binding.imgBack.setOnClickListener(v -> finish());
        
        // Get country codes
        getCode();

        // Try to auto-detect phone number (user consent required by Google Play Services)
        requestPhoneNumberHint();
        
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

    private void setupPhoneHintLauncher() {
        phoneHintLauncher = registerForActivityResult(
            new ActivityResultContracts.StartIntentSenderForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    try {
                        String phoneNumber = Identity.getSignInClient(this)
                            .getPhoneNumberFromIntent(result.getData());
                        applyPhoneNumberHint(phoneNumber);
                    } catch (Exception e) {
                        Log.d(TAG, "Phone hint parse failed: " + e.getMessage());
                    }
                }
            }
        );
    }

    private void requestPhoneNumberHint() {
        if (!TextUtils.isEmpty(binding.edMobilenumber.getText().toString())) {
            return;
        }
        GetPhoneNumberHintIntentRequest request =
            GetPhoneNumberHintIntentRequest.builder().build();
        Identity.getSignInClient(this)
            .getPhoneNumberHintIntent(request)
            .addOnSuccessListener(pendingIntent -> {
                IntentSenderRequest intentSenderRequest =
                    new IntentSenderRequest.Builder(pendingIntent).build();
                phoneHintLauncher.launch(intentSenderRequest);
            })
            .addOnFailureListener(e -> Log.d(TAG, "Phone number hint unavailable", e));
    }

    private void applyPhoneNumberHint(String rawPhoneNumber) {
        if (TextUtils.isEmpty(rawPhoneNumber)) {
            return;
        }
        if (!TextUtils.isEmpty(binding.edMobilenumber.getText().toString())) {
            return;
        }

        String normalized = normalizePhoneNumber(rawPhoneNumber);
        if (TextUtils.isEmpty(normalized)) {
            return;
        }

        if (cCodes == null || cCodes.isEmpty()) {
            pendingAutoPhoneNumber = normalized;
            return;
        }

        String matchedCode = null;
        for (CountryCodeItem item : cCodes) {
            if (item == null || TextUtils.isEmpty(item.getCcode())) {
                continue;
            }
            String code = item.getCcode().trim();
            if (!code.startsWith("+")) {
                code = "+" + code;
            }
            if (normalized.startsWith(code)
                && (matchedCode == null || code.length() > matchedCode.length())) {
                matchedCode = code;
            }
        }

        String mobilePart = normalized;
        if (matchedCode != null) {
            mobilePart = normalized.substring(matchedCode.length());
            setSpinnerByCode(matchedCode);
            codeSelect = matchedCode;
        } else if (normalized.startsWith("+")) {
            mobilePart = normalized.substring(1);
        }

        binding.edMobilenumber.setText(mobilePart);
        if (!TextUtils.isEmpty(mobilePart)) {
            binding.edMobilenumber.setSelection(mobilePart.length());
        }
    }

    private String normalizePhoneNumber(String rawPhoneNumber) {
        return rawPhoneNumber.trim().replaceAll("[^\\d+]", "");
    }

    private void setSpinnerByCode(String code) {
        if (binding.spinner.getAdapter() instanceof ArrayAdapter) {
            ArrayAdapter<String> adapter = (ArrayAdapter<String>) binding.spinner.getAdapter();
            int index = adapter.getPosition(code);
            if (index >= 0) {
                binding.spinner.setSelection(index);
            }
        }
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

                if (!TextUtils.isEmpty(pendingAutoPhoneNumber)) {
                    applyPhoneNumberHint(pendingAutoPhoneNumber);
                    pendingAutoPhoneNumber = null;
                }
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
                    Toast.makeText(LoginActivity.this, "OTP sent to your number. Please verify.", Toast.LENGTH_SHORT).show();
                    startActivity(new Intent(LoginActivity.this, VerifyPhoneActivity.class));
                } else {
                    // User not registered
                    runOnUiThread(() -> {
                        Toast.makeText(LoginActivity.this, "Account not found. Please register first.", Toast.LENGTH_LONG).show();
                        Intent intent = new Intent(LoginActivity.this, CreateAcountActivity.class);
                        intent.putExtra("mobile", binding.edMobilenumber.getText().toString());
                        intent.putExtra("ccode", codeSelect);
                        startActivity(intent);
                        finish();
                    });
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
            return;
        }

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
                    android.util.Log.d("FCM_DEBUG", "Auto-retry in " + nextDelay + " ms");
                    mainHandler.postDelayed(() -> getFirebaseToken(userId, retryCount + 1), nextDelay);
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
                    // Retry if token is empty
                    if (retryCount < MAX_FCM_RETRIES - 1) {
                        long nextDelay = FCM_BASE_RETRY_DELAY_MS * (retryCount + 1L);
                        android.util.Log.d("FCM_DEBUG", "Scheduling retry in " + nextDelay + " ms");
                        mainHandler.postDelayed(() -> getFirebaseToken(userId, retryCount + 1), nextDelay);
                    } else {
                        android.util.Log.e("FCM_DEBUG", "FAILED: FCM token empty after retries");
                    }
                    return;
                }

                // Token received successfully
                android.util.Log.d("FCM_DEBUG", "✅ Token is valid, length: " + token.length() + " characters");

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
                        mainHandler.postDelayed(() -> getFirebaseToken(userId, retryCount + 1), nextDelay);
                    }
                } else {
                    android.util.Log.e("FCM_DEBUG", "🔴 Other error: " + errorMsg);
                    if (retryCount < MAX_FCM_RETRIES - 1) {
                        long nextDelay = FCM_BASE_RETRY_DELAY_MS * (retryCount + 1L);
                        mainHandler.postDelayed(() -> getFirebaseToken(userId, retryCount + 1), nextDelay);
                    }
                }
            });
    }

    private void saveFcmToken(String userId, String token) {
        FcmTokenSyncManager.syncTokenForUserId(getApplicationContext(), userId, token, new FcmTokenSyncManager.SyncCallback() {
            @Override
            public void onSuccess() {
                android.util.Log.d("FCM_DEBUG", "Token saved successfully!");
            }

            @Override
            public void onFailure(String message) {
                android.util.Log.e("FCM_DEBUG", "Token save failed: " + message);
            }
        });
    }
}

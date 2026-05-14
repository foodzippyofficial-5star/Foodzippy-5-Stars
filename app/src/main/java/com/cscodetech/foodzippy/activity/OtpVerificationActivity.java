package com.cscodetech.foodzippy.activity;

import android.app.ProgressDialog;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.Log;
import android.view.KeyEvent;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.google.android.gms.auth.api.phone.SmsRetriever;
import com.google.android.gms.auth.api.phone.SmsRetrieverClient;
import com.google.android.gms.common.api.CommonStatusCodes;
import com.google.android.gms.common.api.Status;
import com.google.gson.JsonObject;

import org.json.JSONObject;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class OtpVerificationActivity extends AppCompatActivity {

    private static final int OTP_LENGTH = 6;

    private ImageView imgBack;
    private ImageView imgBanner;
    private TextView txtEmailInfo;
    private EditText etOtp1, etOtp2, etOtp3, etOtp4, etOtp5, etOtp6;
    private Button btnVerify;
    private TextView txtResendOtp;
    
    private String email;
    private String emailMasked;
    private String verificationType;
    private EditText[] otpFields;
    private SessionManager sessionManager;
    private ProgressDialog progressDialog;
    private boolean autoVerifyInProgress = false;
    private boolean isAutoFilling = false;
    private ActivityResultLauncher<Intent> smsConsentLauncher;
    private BroadcastReceiver smsConsentReceiver;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_otp_verification);

        // Get data from intent
        email = getIntent().getStringExtra("email");
        emailMasked = getIntent().getStringExtra("email_masked");
        verificationType = getIntent().getStringExtra("type"); // "student_cashback" or "corporate_cashback"

        // Initialize SessionManager
        sessionManager = new SessionManager(this);

        // Initialize ProgressDialog
        progressDialog = new ProgressDialog(this);
        progressDialog.setMessage("Verifying OTP...");
        progressDialog.setCancelable(false);

        setupSmsConsentLauncher();

        initViews();
        setupOtpFields();
        setupListeners();
    }

    @Override
    protected void onResume() {
        super.onResume();
        tryAutoFillFromClipboard();
    }

    @Override
    protected void onStart() {
        super.onStart();
        registerSmsConsentReceiver();
        startSmsWatcher();
    }

    @Override
    protected void onStop() {
        super.onStop();
        unregisterSmsConsentReceiver();
    }

    private void initViews() {
        imgBack = findViewById(R.id.img_back);
        imgBanner = findViewById(R.id.img_banner);
        txtEmailInfo = findViewById(R.id.txt_email_info);
        etOtp1 = findViewById(R.id.et_otp_1);
        etOtp2 = findViewById(R.id.et_otp_2);
        etOtp3 = findViewById(R.id.et_otp_3);
        etOtp4 = findViewById(R.id.et_otp_4);
        etOtp5 = findViewById(R.id.et_otp_5);
        etOtp6 = findViewById(R.id.et_otp_6);
        btnVerify = findViewById(R.id.btn_verify);
        txtResendOtp = findViewById(R.id.txt_resend_otp);

        // Set email in info text
        String displayTarget = getOtpTargetLabel();
        if (!TextUtils.isEmpty(displayTarget)) {
            txtEmailInfo.setText("We've sent a 6-digit OTP to\n" + displayTarget);
        }

        // Set banner based on verification type
        if ("student_cashback".equals(verificationType)) {
            imgBanner.setImageResource(R.drawable.student_cashback);
        } else {
            imgBanner.setImageResource(R.drawable.coporate_reward);
        }

        // Store OTP fields in array for easier management
        otpFields = new EditText[]{etOtp1, etOtp2, etOtp3, etOtp4, etOtp5, etOtp6};
    }

    private void setupOtpFields() {
        for (int i = 0; i < otpFields.length; i++) {
            final int index = i;
            
            // Add text change listener for auto-focus
            otpFields[i].addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    if (isAutoFilling) {
                        return;
                    }

                    String value = s.toString();
                    if (value.length() > 1) {
                        handleOtpPaste(value);
                        return;
                    }

                    if (value.length() == 1 && index < otpFields.length - 1) {
                        // Move to next field
                        otpFields[index + 1].requestFocus();
                    }
                }

                @Override
                public void afterTextChanged(Editable s) {
                    if (!isAutoFilling) {
                        checkAndAutoVerifyOtp();
                    }
                }
            });

            // Handle backspace to move to previous field
            otpFields[i].setOnKeyListener((v, keyCode, event) -> {
                if (keyCode == KeyEvent.KEYCODE_DEL && event.getAction() == KeyEvent.ACTION_DOWN) {
                    if (otpFields[index].getText().toString().isEmpty() && index > 0) {
                        otpFields[index - 1].requestFocus();
                        otpFields[index - 1].setText("");
                    }
                }
                return false;
            });
        }

        // Auto-focus on first field
        etOtp1.requestFocus();
    }

    private void setupSmsConsentLauncher() {
        smsConsentLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    String message = result.getData().getStringExtra(SmsRetriever.EXTRA_SMS_MESSAGE);
                    handleSmsMessage(message);
                }
            }
        );
    }

    private void startSmsWatcher() {
        SmsRetrieverClient client = SmsRetriever.getClient(this);
        client.startSmsRetriever();
        client.startSmsUserConsent(null);
    }

    private void registerSmsConsentReceiver() {
        if (smsConsentReceiver != null) {
            return;
        }

        smsConsentReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                if (!SmsRetriever.SMS_RETRIEVED_ACTION.equals(intent.getAction())) {
                    return;
                }

                Bundle extras = intent.getExtras();
                if (extras == null) {
                    return;
                }

                Status status = (Status) extras.get(SmsRetriever.EXTRA_STATUS);
                if (status == null) {
                    return;
                }

                if (status.getStatusCode() == CommonStatusCodes.SUCCESS) {
                    String message = extras.getString(SmsRetriever.EXTRA_SMS_MESSAGE);
                    if (!TextUtils.isEmpty(message)) {
                        handleSmsMessage(message);
                        return;
                    }

                    Intent consentIntent = extras.getParcelable(SmsRetriever.EXTRA_CONSENT_INTENT);
                    if (consentIntent != null) {
                        smsConsentLauncher.launch(consentIntent);
                    }
                }
            }
        };

        IntentFilter filter = new IntentFilter(SmsRetriever.SMS_RETRIEVED_ACTION);
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(smsConsentReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(smsConsentReceiver, filter);
        }
    }

    private void unregisterSmsConsentReceiver() {
        if (smsConsentReceiver == null) {
            return;
        }

        try {
            unregisterReceiver(smsConsentReceiver);
        } catch (IllegalArgumentException e) {
            Log.d("OtpVerification", "SMS receiver not registered", e);
        }
        smsConsentReceiver = null;
    }

    private void handleSmsMessage(String message) {
        if (TextUtils.isEmpty(message)) {
            return;
        }

        Matcher matcher = Pattern.compile("\\b(\\d{" + OTP_LENGTH + "})\\b").matcher(message);
        if (matcher.find()) {
            fillOtpFields(matcher.group(1));
        }
    }

    private String getOtpTargetLabel() {
        try {
            if (sessionManager != null && sessionManager.getUserDetails("") != null) {
                String ccode = sessionManager.getUserDetails("").getCcode();
                String mobile = sessionManager.getUserDetails("").getMobile();
                if (!TextUtils.isEmpty(mobile)) {
                    String displayCode = TextUtils.isEmpty(ccode) ? "+" : ccode;
                    return displayCode + "-" + mobile;
                }
            }
        } catch (Exception e) {
            Log.d("OtpVerification", "Unable to read user phone", e);
        }

        String displayEmail = (emailMasked != null && !emailMasked.isEmpty()) ? emailMasked : email;
        return displayEmail == null ? "" : displayEmail;
    }

    private void setupListeners() {
        imgBack.setOnClickListener(v -> onBackPressed());

        btnVerify.setOnClickListener(v -> {
            String otp = getEnteredOtp();
            if (otp.length() != 6) {
                Toast.makeText(this, "Please enter complete 6-digit OTP", Toast.LENGTH_SHORT).show();
            } else {
                verifyOtp(otp);
            }
        });

        txtResendOtp.setOnClickListener(v -> {
            resendOtp();
        });
    }

    private String getEnteredOtp() {
        StringBuilder otp = new StringBuilder();
        for (EditText field : otpFields) {
            otp.append(field.getText().toString());
        }
        return otp.toString();
    }

    private boolean isOtpComplete() {
        for (EditText field : otpFields) {
            if (field.getText().length() != 1) {
                return false;
            }
        }
        return true;
    }

    private void checkAndAutoVerifyOtp() {
        if (autoVerifyInProgress || !isOtpComplete()) {
            return;
        }

        String otp = getEnteredOtp();
        if (otp.length() != OTP_LENGTH) {
            return;
        }

        verifyOtp(otp);
    }

    private void handleOtpPaste(String rawValue) {
        String digits = rawValue.replaceAll("\\D", "");
        if (digits.length() >= OTP_LENGTH) {
            fillOtpFields(digits.substring(0, OTP_LENGTH));
        }
    }

    private void fillOtpFields(String otp) {
        if (TextUtils.isEmpty(otp) || otp.length() < OTP_LENGTH) {
            return;
        }

        isAutoFilling = true;
        for (int i = 0; i < otpFields.length; i++) {
            otpFields[i].setText(String.valueOf(otp.charAt(i)));
        }
        otpFields[otpFields.length - 1].requestFocus();
        isAutoFilling = false;

        checkAndAutoVerifyOtp();
    }

    private void tryAutoFillFromClipboard() {
        if (isOtpComplete() || autoVerifyInProgress) {
            return;
        }

        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard == null || !clipboard.hasPrimaryClip()) {
            return;
        }

        ClipData clip = clipboard.getPrimaryClip();
        if (clip == null || clip.getItemCount() == 0) {
            return;
        }

        CharSequence text = clip.getItemAt(0).coerceToText(this);
        if (text == null) {
            return;
        }

        String digits = text.toString().replaceAll("\\D", "");
        if (digits.length() == OTP_LENGTH) {
            fillOtpFields(digits);
        }
    }

    private void verifyOtp(String otp) {
        if (autoVerifyInProgress) {
            return;
        }

        autoVerifyInProgress = true;

        // Get user ID from session
        String userId = "";
        try {
            if (sessionManager.getUserDetails("") != null) {
                userId = sessionManager.getUserDetails("").getId();
            }
        } catch (Exception e) {
            Log.e("OtpVerification", "Error getting user ID: " + e.getMessage());
        }

        // If user ID is empty, show error
        if (userId == null || userId.isEmpty()) {
            autoVerifyInProgress = false;
            Toast.makeText(this, "User ID not found. Please login again.", Toast.LENGTH_SHORT).show();
            return;
        }

        // Show progress dialog
        progressDialog.show();

        // Create request body
        JSONObject jsonObject = new JSONObject();
        try {
            jsonObject.put("email", email);
            jsonObject.put("otp", otp);
            jsonObject.put("uid", userId);
        } catch (Exception e) {
            Log.e("OtpVerification", "Error creating JSON: " + e.getMessage());
            progressDialog.dismiss();
            autoVerifyInProgress = false;
            Toast.makeText(this, "Error creating request", Toast.LENGTH_SHORT).show();
            return;
        }

        RequestBody requestBody = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());

        // Make API call based on verification type
        Call<JsonObject> call;
        if ("student_cashback".equals(verificationType)) {
            Log.d("OtpVerification", "Calling student cashback verify OTP API");
            call = APIClient.getInterface().verifyStudentOtp(requestBody);
        } else {
            Log.d("OtpVerification", "Calling corporate cashback verify OTP API");
            call = APIClient.getInterface().verifyCorporateOtp(requestBody);
        }
        call.enqueue(new Callback<JsonObject>() {
            @Override
            public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                progressDialog.dismiss();
                autoVerifyInProgress = false;
                
                if (response.isSuccessful() && response.body() != null) {
                    try {
                        JsonObject jsonObject = response.body();
                        String responseCode = jsonObject.get("ResponseCode").getAsString();
                        
                        if (responseCode.equals("200")) {
                            // Get cashback amount and message
                            String message = jsonObject.get("ResponseMsg").getAsString();
                            int cashbackAmount = jsonObject.get("cashback_amount").getAsInt();
                            
                            // Update wallet balance in session if needed
                            if (jsonObject.has("wallet_balance")) {
                                int walletBalance = jsonObject.get("wallet_balance").getAsInt();
                                sessionManager.setIntData(SessionManager.wallet, walletBalance);
                            }
                            
                            // Show success dialog with cashback amount
                            showCashbackSuccessDialog(cashbackAmount, message);
                        } else {
                            String errorMsg = jsonObject.has("ResponseMsg") ? 
                                jsonObject.get("ResponseMsg").getAsString() : "OTP verification failed";
                            Toast.makeText(OtpVerificationActivity.this, errorMsg, Toast.LENGTH_SHORT).show();
                        }
                    } catch (Exception e) {
                        Log.e("OtpVerification", "Error parsing response: " + e.getMessage());
                        Toast.makeText(OtpVerificationActivity.this, 
                            "Error processing response", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(OtpVerificationActivity.this, 
                        "Server error. Please try again.", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<JsonObject> call, Throwable t) {
                progressDialog.dismiss();
                autoVerifyInProgress = false;
                Log.e("OtpVerification", "API call failed: " + t.getMessage());
                Toast.makeText(OtpVerificationActivity.this, 
                    "Network error. Please check your connection.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void resendOtp() {
        // TODO: Implement API call to resend OTP
        Toast.makeText(this, "OTP sent again to " + email, Toast.LENGTH_SHORT).show();
        
        // Clear all OTP fields
        for (EditText field : otpFields) {
            field.setText("");
        }
        etOtp1.requestFocus();
    }

    private void showCashbackSuccessDialog(int cashbackAmount, String message) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("🎉 Congratulations!");
        builder.setMessage("You got cashback of Rs. " + cashbackAmount + "!\n\n" + message);
        builder.setCancelable(false);
        builder.setPositiveButton("OK", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                dialog.dismiss();
                // Close activity and return to previous screen
                finish();
            }
        });
        
        AlertDialog dialog = builder.create();
        dialog.show();
    }
}

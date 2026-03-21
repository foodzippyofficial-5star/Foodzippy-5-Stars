package com.cscodetech.foodzippy.activity;

import android.app.ProgressDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.KeyEvent;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.google.gson.JsonObject;

import org.json.JSONObject;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class OtpVerificationActivity extends AppCompatActivity {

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

        initViews();
        setupOtpFields();
        setupListeners();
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
        String displayEmail = (emailMasked != null && !emailMasked.isEmpty()) ? emailMasked : email;
        if (displayEmail != null && !displayEmail.isEmpty()) {
            txtEmailInfo.setText("We've sent a 6-digit OTP to\n" + displayEmail);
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
                    if (s.length() == 1 && index < otpFields.length - 1) {
                        // Move to next field
                        otpFields[index + 1].requestFocus();
                    }
                }

                @Override
                public void afterTextChanged(Editable s) {}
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

    private void verifyOtp(String otp) {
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

package com.cscodetech.foodzippy.activity;

import android.app.ProgressDialog;
import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.retrofit.UserService;
import com.google.gson.JsonObject;

import org.json.JSONObject;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class CorporateRewardsActivity extends AppCompatActivity {

    private static final String TAG = "CorporateRewards";
    private ImageView imgBack;
    private EditText etEmail;
    private Button btnGetOtp;
    private UserService userService;
    private ProgressDialog progressDialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_corporate_rewards);

        userService = APIClient.getInterface();
        
        initViews();
        setupListeners();
    }

    private void initViews() {
        imgBack = findViewById(R.id.img_back);
        etEmail = findViewById(R.id.et_email);
        btnGetOtp = findViewById(R.id.btn_get_otp);
        
        // Initially disable the button
        updateButtonState(false);
    }

    private void setupListeners() {
        imgBack.setOnClickListener(v -> onBackPressed());

        // Text watcher for email validation and button state
        etEmail.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                String email = s.toString().trim();
                boolean isValid = !email.isEmpty() && isValidEmail(email);
                updateButtonState(isValid);
            }
        });

        btnGetOtp.setOnClickListener(v -> {
            String email = etEmail.getText().toString().trim();
            if (email.isEmpty()) {
                Toast.makeText(this, "Please enter your work email", Toast.LENGTH_SHORT).show();
            } else if (!isValidEmail(email)) {
                Toast.makeText(this, "Please enter a valid email address", Toast.LENGTH_SHORT).show();
            } else {
                sendOtpToEmail(email);
            }
        });
    }

    private boolean isValidEmail(String email) {
        return android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches();
    }

    private void updateButtonState(boolean isEnabled) {
        btnGetOtp.setEnabled(isEnabled);
        if (isEnabled) {
            btnGetOtp.setTextColor(ContextCompat.getColor(this, R.color.white));
            btnGetOtp.setBackgroundResource(R.drawable.bg_button_enabled);
        } else {
            btnGetOtp.setTextColor(ContextCompat.getColor(this, android.R.color.darker_gray));
            btnGetOtp.setBackgroundResource(R.drawable.bg_button_disabled);
        }
    }

    private void sendOtpToEmail(String email) {
        showProgressDialog("Sending OTP...");

        try {
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("email", email);

            RequestBody requestBody = RequestBody.create(
                MediaType.parse("application/json"),
                jsonObject.toString()
            );

            Call<JsonObject> call = userService.sendCorporateOtp(requestBody);
            call.enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    dismissProgressDialog();
                    
                    if (response.isSuccessful() && response.body() != null) {
                        try {
                            JsonObject jsonObject = response.body();
                            Log.d(TAG, "Response: " + jsonObject.toString());
                            
                            String result = jsonObject.get("Result").getAsString();
                            String responseMsg = jsonObject.get("ResponseMsg").getAsString();
                            
                            if (result.equalsIgnoreCase("true")) {
                                Toast.makeText(CorporateRewardsActivity.this, 
                                    responseMsg, Toast.LENGTH_SHORT).show();
                                
                                // Navigate to OTP verification screen
                                Intent intent = new Intent(CorporateRewardsActivity.this, 
                                    OtpVerificationActivity.class);
                                intent.putExtra("email", email);
                                startActivity(intent);
                            } else {
                                Toast.makeText(CorporateRewardsActivity.this, 
                                    responseMsg, Toast.LENGTH_LONG).show();
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Error parsing response: " + e.getMessage());
                            Toast.makeText(CorporateRewardsActivity.this, 
                                "Error processing response", Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        Toast.makeText(CorporateRewardsActivity.this, 
                            "Failed to send OTP. Please try again.", Toast.LENGTH_SHORT).show();
                    }
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    dismissProgressDialog();
                    Log.e(TAG, "API Error: " + t.getMessage());
                    Toast.makeText(CorporateRewardsActivity.this, 
                        "Network error: " + t.getMessage(), Toast.LENGTH_LONG).show();
                }
            });
        } catch (Exception e) {
            dismissProgressDialog();
            Log.e(TAG, "Error: " + e.getMessage());
            Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void showProgressDialog(String message) {
        if (progressDialog == null) {
            progressDialog = new ProgressDialog(this);
            progressDialog.setMessage(message);
            progressDialog.setCancelable(false);
        }
        progressDialog.show();
    }

    private void dismissProgressDialog() {
        if (progressDialog != null && progressDialog.isShowing()) {
            progressDialog.dismiss();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        dismissProgressDialog();
    }
}

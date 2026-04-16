package com.cscodetech.foodzippy.activity;

import android.app.ProgressDialog;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.google.gson.JsonObject;

import org.json.JSONObject;

import java.net.SocketTimeoutException;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class StudentRewardsActivity extends AppCompatActivity {

    private static final String TAG = "StudentRewardsActivity";
    private static final int MAX_OTP_RETRY = 1;
    private ImageView imgBack;
    private EditText etEmail;
    private Button btnGetOtp;
    private ProgressDialog progressDialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_student_rewards);

        // Initialize ProgressDialog
        progressDialog = new ProgressDialog(this);
        progressDialog.setMessage("Sending OTP...");
        progressDialog.setCancelable(false);

        initViews();
        setupListeners();
    }

    private void initViews() {
        imgBack = findViewById(R.id.img_back);
        etEmail = findViewById(R.id.et_email);
        btnGetOtp = findViewById(R.id.btn_get_otp);
    }

    private void setupListeners() {
        imgBack.setOnClickListener(v -> onBackPressed());

        btnGetOtp.setOnClickListener(v -> {
            String email = etEmail.getText().toString().trim();
            if (email.isEmpty()) {
                Toast.makeText(this, "Please enter your work email", Toast.LENGTH_SHORT).show();
            } else if (!isValidEmail(email)) {
                Toast.makeText(this, "Please enter a valid email address", Toast.LENGTH_SHORT).show();
            } else {
                sendOtpToEmail(email, 0);
            }
        });
    }

    private boolean isValidEmail(String email) {
        return android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches();
    }

    private void sendOtpToEmail(String email, int attempt) {
        progressDialog.show();
        btnGetOtp.setEnabled(false);
        
        try {
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("email", email);
            
            RequestBody requestBody = RequestBody.create(
                MediaType.parse("application/json"),
                jsonObject.toString()
            );
            
            Log.d(TAG, "Sending OTP to email: " + email);
            
            Call<JsonObject> call = APIClient.getInterface().sendStudentOtp(requestBody);
            call.enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    progressDialog.dismiss();
                    btnGetOtp.setEnabled(true);
                    
                    if (response.isSuccessful() && response.body() != null) {
                        JsonObject jsonResponse = response.body();
                        Log.d(TAG, "Response: " + jsonResponse.toString());
                        
                        String responseCode = jsonResponse.get("ResponseCode").getAsString();
                        String result = jsonResponse.get("Result").getAsString();
                        String responseMsg = jsonResponse.get("ResponseMsg").getAsString();
                        
                        if (responseCode.equals("200") && result.equals("true")) {
                            // Success - navigate to OTP verification screen
                            String emailMasked = "";
                            if (jsonResponse.has("email_masked")) {
                                emailMasked = jsonResponse.get("email_masked").getAsString();
                            }
                            
                            Toast.makeText(StudentRewardsActivity.this, responseMsg, Toast.LENGTH_SHORT).show();
                            
                            // Navigate to OTP verification screen
                            Intent intent = new Intent(StudentRewardsActivity.this, OtpVerificationActivity.class);
                            intent.putExtra("email", email);
                            intent.putExtra("email_masked", emailMasked);
                            intent.putExtra("type", "student_cashback");
                            startActivity(intent);
                        } else {
                            // Error in response
                            Toast.makeText(StudentRewardsActivity.this, responseMsg, Toast.LENGTH_LONG).show();
                        }
                    } else {
                        Log.e(TAG, "Response unsuccessful: " + response.message());
                        Toast.makeText(StudentRewardsActivity.this, "Failed to send OTP. Please try again.", Toast.LENGTH_LONG).show();
                    }
                }
                
                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    Log.e(TAG, "API Error: " + t.getMessage(), t);

                    if (t instanceof SocketTimeoutException && attempt < MAX_OTP_RETRY) {
                        Log.w(TAG, "Timeout occurred. Retrying OTP request once...");
                        sendOtpToEmail(email, attempt + 1);
                        return;
                    }

                    progressDialog.dismiss();
                    btnGetOtp.setEnabled(true);

                    String message = (t instanceof SocketTimeoutException)
                            ? "Connection timed out. Please try again in a moment."
                            : "Network error. Please check your connection.";
                    Toast.makeText(StudentRewardsActivity.this, message, Toast.LENGTH_LONG).show();
                }
            });
        } catch (Exception e) {
            progressDialog.dismiss();
            btnGetOtp.setEnabled(true);
            Log.e(TAG, "Exception: " + e.getMessage(), e);
            Toast.makeText(this, "Error sending OTP. Please try again.", Toast.LENGTH_SHORT).show();
        }
    }
}

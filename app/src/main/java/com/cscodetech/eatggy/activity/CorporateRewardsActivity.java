package com.cscodetech.eatggy.activity;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.cscodetech.eatggy.R;

public class CorporateRewardsActivity extends AppCompatActivity {

    private ImageView imgBack;
    private EditText etEmail;
    private Button btnGetOtp;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_corporate_rewards);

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
                // TODO: Implement OTP sending logic
                Toast.makeText(this, "OTP sent to " + email, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private boolean isValidEmail(String email) {
        return android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches();
    }
}

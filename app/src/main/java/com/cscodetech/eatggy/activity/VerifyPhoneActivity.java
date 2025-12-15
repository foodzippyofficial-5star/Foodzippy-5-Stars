package com.cscodetech.eatggy.activity;

import static com.cscodetech.eatggy.utiles.SessionManager.login;
import static com.cscodetech.eatggy.utiles.Utility.isvarification;
import static com.cscodetech.eatggy.utiles.Utility.walletActivat;

import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.cscodetech.eatggy.databinding.ActivityOtpBinding;
import com.cscodetech.eatggy.model.Login;
import com.cscodetech.eatggy.model.RestResponse;
import com.cscodetech.eatggy.model.User;
import com.cscodetech.eatggy.retrofit.APIClient;
import com.cscodetech.eatggy.retrofit.GetResult;
import com.cscodetech.eatggy.utiles.CustPrograssbar;
import com.cscodetech.eatggy.utiles.SessionManager;
import com.cscodetech.eatggy.utiles.Utility;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.onesignal.OneSignal;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.concurrent.TimeUnit;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;

public class VerifyPhoneActivity extends BaseActivity implements GetResult.MyListener {

    private ActivityOtpBinding binding;

    private String verificationId;
    private String phonenumber;
    private String phonecode;
    private CustPrograssbar custPrograssbar;
    private SessionManager sessionManager;
    private User user;
    private int verificationOTP;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityOtpBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        sessionManager = new SessionManager(this);
        custPrograssbar = new CustPrograssbar();

        if (isvarification == 2) {
            user = (User) getIntent().getSerializableExtra("user");
        } else {
            user = sessionManager.getUserDetails("");
        }

        sendVerificationCode(user.getCcode() + user.getMobile());

        binding.txtMob.setText("We have sent you an SMS on " + user.getCcode() + " " + user.getMobile() + "\n with 6 digit verification code");

        startTimer();

        addOtpTextWatcher(binding.edOtp1, binding.edOtp2);
        addOtpTextWatcher(binding.edOtp2, binding.edOtp3);
        addOtpTextWatcher(binding.edOtp3, binding.edOtp4);
        addOtpTextWatcher(binding.edOtp4, binding.edOtp5);
        addOtpTextWatcher(binding.edOtp5, binding.edOtp6);
        addOtpTextWatcher(binding.edOtp6, binding.edOtp6);

        binding.btnSend.setOnClickListener(view -> {
            if (validation()) {
                String code = binding.edOtp1.getText().toString()
                        + binding.edOtp2.getText().toString()
                        + binding.edOtp3.getText().toString()
                        + binding.edOtp4.getText().toString()
                        + binding.edOtp5.getText().toString()
                        + binding.edOtp6.getText().toString();
                verifyCode(code);
            }
        });

        binding.btnReenter.setOnClickListener(view -> {
            binding.btnReenter.setVisibility(View.GONE);
            binding.btnTimer.setVisibility(View.VISIBLE);
            startTimer();
            sendVerificationCode(user.getCcode() + user.getMobile());
        });
    }

    private void addOtpTextWatcher(EditText current, EditText next) {
        current.addTextChangedListener(new TextWatcher() {
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (count == 1) {
                    next.requestFocus();
                } else if (count == 0 && next != current) {
                    current.requestFocus();
                }
            }

            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void verifyCode(String code) {
        try {
            if (verificationOTP == Integer.parseInt(code)) {
                switch (Utility.isvarification) {
                    case 0:
                        Intent intent = new Intent(this, ChanegPasswordActivity.class);
                        intent.putExtra("phone", user.getMobile());
                        startActivity(intent);
                        finish();
                        break;
                    case 1:
                        createUser();
                        break;
                    case 2:
                        break;
                    case 3:
                        walletActivat = true;
                        finish();
                        break;
                    default:
                        break;
                }
            } else {
                User guest = new User();
                guest.setId("0");
                guest.setName("User");
                guest.setCcode("user@gmail.com");
                guest.setMobile("+91 8888888888");
                guest.setRefercode("+91 8888888888");
                sessionManager.setUserDetails("", guest);
                Toast.makeText(this, "OTP Not Match", Toast.LENGTH_LONG).show();
                finish();
            }
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Invalid OTP format", Toast.LENGTH_SHORT).show();
        }
    }

    private void sendVerificationCode(String mobile) {
        try {
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("mobile", mobile);

            RequestBody bodyRequest = RequestBody.create(jsonObject.toString(), MediaType.parse("application/json"));
            Call<JsonObject> call = APIClient.getInterface().send_otp(bodyRequest);

            GetResult getResult = new GetResult();
            getResult.setMyListener(this);
            getResult.callForLogin(call, "1");
            custPrograssbar.prograssCreate(this);
        } catch (JSONException e) {
            e.printStackTrace();
        }
    }

    private void createUser() {
        custPrograssbar.prograssCreate(this);
        JSONObject jsonObject = new JSONObject();
        try {
            jsonObject.put("name", user.getName());
            jsonObject.put("ccode", user.getCcode());
            jsonObject.put("mobile", user.getMobile());
            jsonObject.put("password", user.getPassword());
            jsonObject.put("refercode", user.getRefercode());
        } catch (Exception e) {
            e.printStackTrace();
        }

        RequestBody bodyRequest = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
        Call<JsonObject> call = APIClient.getInterface().createUser(bodyRequest);
        GetResult getResult = new GetResult();
        getResult.setMyListener(this);
        getResult.callForLogin(call, "2");
    }

    private void startTimer() {
        new CountDownTimer(60000, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                long seconds = TimeUnit.MILLISECONDS.toSeconds(millisUntilFinished);
                binding.btnTimer.setText(seconds + " Second Wait");
            }

            @Override
            public void onFinish() {
                binding.btnReenter.setVisibility(View.VISIBLE);
                binding.btnTimer.setVisibility(View.GONE);
            }
        }.start();
    }

    @Override
    public void callback(JsonObject result, String callNo) {
        try {
            custPrograssbar.closePrograssBar();
            Log.e("response", result.toString());

            if (callNo.equals("2")) {
                isvarification = -1;
                Gson gson = new Gson();
                Login loginUser = gson.fromJson(result.toString(), Login.class);
                Toast.makeText(this, loginUser.getResponseMsg(), Toast.LENGTH_LONG).show();

                if (loginUser.getResult().equalsIgnoreCase("true")) {
                    sessionManager.setUserDetails("", loginUser.getUserLogin());
                    sessionManager.setBooleanData(login, true);
                    sessionManager.setBooleanData(SessionManager.isGuest, false); // Clear guest flag
                    OneSignal.getUser().addTag("userid", loginUser.getUserLogin().getId());

                    Intent intent = new Intent(this, MapActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                }

            } else if (callNo.equals("1")) {
                Gson gson = new Gson();
                RestResponse response = gson.fromJson(result.toString(), RestResponse.class);
                if (response.getResult().equalsIgnoreCase("true")) {
                    verificationOTP = response.getOtp();
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public boolean validation() {
        if (binding.edOtp1.getText().toString().isEmpty()) {
            binding.edOtp1.setError("");
            return false;
        }
        if (binding.edOtp2.getText().toString().isEmpty()) {
            binding.edOtp2.setError("");
            return false;
        }
        if (binding.edOtp3.getText().toString().isEmpty()) {
            binding.edOtp3.setError("");
            return false;
        }
        if (binding.edOtp4.getText().toString().isEmpty()) {
            binding.edOtp4.setError("");
            return false;
        }
        if (binding.edOtp5.getText().toString().isEmpty()) {
            binding.edOtp5.setError("");
            return false;
        }
        if (binding.edOtp6.getText().toString().isEmpty()) {
            binding.edOtp6.setError("");
            return false;
        }
        return true;
    }
}

package com.cscodetech.foodzippy.activity;

import static com.cscodetech.foodzippy.utiles.SessionManager.login;
import static com.cscodetech.foodzippy.utiles.Utility.isvarification;
import static com.cscodetech.foodzippy.utiles.Utility.walletActivat;

import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;

import com.cscodetech.foodzippy.databinding.ActivityOtpBinding;
import com.cscodetech.foodzippy.model.Login;
import com.cscodetech.foodzippy.model.User;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.retrofit.GetResult;
import com.cscodetech.foodzippy.utiles.CustPrograssbar;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.cscodetech.foodzippy.utiles.Utility;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.FirebaseException;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.PhoneAuthCredential;
import com.google.firebase.auth.PhoneAuthOptions;
import com.google.firebase.auth.PhoneAuthProvider;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.onesignal.OneSignal;

import org.json.JSONObject;

import java.util.concurrent.TimeUnit;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;

public class VerifyPhoneActivity extends BaseActivity implements GetResult.MyListener {

    private static final String TAG = "VerifyPhoneActivity";
    private ActivityOtpBinding binding;

    private CustPrograssbar custPrograssbar;
    private SessionManager sessionManager;
    private User user;

    // Firebase Phone Auth
    private FirebaseAuth mAuth;
    private String mVerificationId;
    private PhoneAuthProvider.ForceResendingToken mResendToken;
    private PhoneAuthProvider.OnVerificationStateChangedCallbacks mCallbacks;
    private boolean isAutoVerifying = false;
    private String pendingAutoCode;
    private boolean isAutoFilling = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityOtpBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        sessionManager = new SessionManager(this);
        custPrograssbar = new CustPrograssbar();

        // Initialize Firebase Auth
        mAuth = FirebaseAuth.getInstance();

        // Always get user from session manager
        user = sessionManager.getUserDetails("");
        
        if (user == null) {
            Toast.makeText(this, "User data not found. Please try again.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Setup Firebase callbacks
        setupFirebaseCallbacks();

        // Send OTP via Firebase
        String phoneNumber = user.getCcode() + user.getMobile();
        
        // Ensure phone number starts with +
        if (!phoneNumber.startsWith("+")) {
            phoneNumber = "+" + phoneNumber;
        }
        
        Log.d(TAG, "========= FIREBASE OTP DEBUG =========");
        Log.d(TAG, "Country Code: " + user.getCcode());
        Log.d(TAG, "Mobile: " + user.getMobile());
        Log.d(TAG, "Full Phone Number: " + phoneNumber);
        Log.d(TAG, "======================================");
        
        sendVerificationCode(phoneNumber);

        binding.txtMob.setText("OTP sent to " + user.getCcode() + "-" + user.getMobile());
        
        // Safety timeout - close loader after 15 seconds if no callback received
        new android.os.Handler().postDelayed(() -> {
            if (custPrograssbar != null) {
                custPrograssbar.closePrograssBar();
            }
        }, 15000);

        startTimer();
        
        // Set focus on first OTP field and open keyboard
        binding.edOtp1.requestFocus();

        addOtpTextWatcher(binding.edOtp1, binding.edOtp2);
        addOtpTextWatcher(binding.edOtp2, binding.edOtp3);
        addOtpTextWatcher(binding.edOtp3, binding.edOtp4);
        addOtpTextWatcher(binding.edOtp4, binding.edOtp5);
        addOtpTextWatcher(binding.edOtp5, binding.edOtp6);
        addOtpTextWatcher(binding.edOtp6, binding.edOtp6);

        binding.btnSend.setOnClickListener(view -> {
            if (validation()) {
                String code = getEnteredOtp();
                verifyCode(code);
            }
        });

        binding.btnReenter.setOnClickListener(view -> {
            binding.btnReenter.setVisibility(View.GONE);
            binding.btnTimer.setVisibility(View.VISIBLE);
            startTimer();
            resendVerificationCode(user.getCcode() + user.getMobile());
        });
        
        binding.imgBack.setOnClickListener(view -> {
            finish();
        });
    }

    private void setupFirebaseCallbacks() {
        mCallbacks = new PhoneAuthProvider.OnVerificationStateChangedCallbacks() {

            @Override
            public void onVerificationCompleted(@NonNull PhoneAuthCredential credential) {
                // Auto-verification (instant verification or auto-retrieval)
                // This means Firebase verified the number automatically WITHOUT sending SMS
                Log.d(TAG, "✓ onVerificationCompleted - Auto verified without OTP SMS");
                runOnUiThread(() -> {
                    isAutoVerifying = true;
                    custPrograssbar.closePrograssBar();
                    Toast.makeText(VerifyPhoneActivity.this, "Successfully Login", Toast.LENGTH_SHORT).show();
                    
                    String code = credential.getSmsCode();
                    if (code != null) {
                        Log.d(TAG, "SMS Code received: " + code);
                        // Auto-fill OTP fields
                        if (code.length() == 6) {
                            fillOtpFields(code);
                        }
                    } else {
                        Log.d(TAG, "No SMS code - Instant verification");
                    }
                    
                    // Sign in with credential
                    signInWithPhoneAuthCredential(credential, true);
                });
            }

            @Override
            public void onVerificationFailed(@NonNull FirebaseException e) {
                Log.e(TAG, "✗ onVerificationFailed: " + e.getMessage());
                Log.e(TAG, "Error class: " + e.getClass().getSimpleName());
                e.printStackTrace();
                runOnUiThread(() -> {
                    isAutoVerifying = false;
                    custPrograssbar.closePrograssBar();
                    Toast.makeText(VerifyPhoneActivity.this, "Verification Failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
            }

            @Override
            public void onCodeSent(@NonNull String verificationId, @NonNull PhoneAuthProvider.ForceResendingToken token) {
                Log.d(TAG, "✓ onCodeSent - OTP SMS has been sent! Verification ID: " + verificationId);
                runOnUiThread(() -> {
                    custPrograssbar.closePrograssBar();
                    
                    // Save verification ID and resending token
                    mVerificationId = verificationId;
                    mResendToken = token;

                    if (!TextUtils.isEmpty(pendingAutoCode)) {
                        String codeToVerify = pendingAutoCode;
                        pendingAutoCode = null;
                        isAutoVerifying = true;
                        verifyCode(codeToVerify, true);
                    }
                    
                    Toast.makeText(VerifyPhoneActivity.this, "OTP Sent! Check your SMS", Toast.LENGTH_SHORT).show();
                });
            }
            
            @Override
            public void onCodeAutoRetrievalTimeOut(@NonNull String verificationId) {
                Log.d(TAG, "⏱ onCodeAutoRetrievalTimeOut - Auto retrieval timed out");
                runOnUiThread(() -> {
                    custPrograssbar.closePrograssBar();
                });
            }
        };
    }

    private void sendVerificationCode(String phoneNumber) {
        custPrograssbar.prograssCreate(this);
        
        PhoneAuthOptions options = PhoneAuthOptions.newBuilder(mAuth)
                .setPhoneNumber(phoneNumber)
                .setTimeout(60L, TimeUnit.SECONDS)
                .setActivity(this)
                .setCallbacks(mCallbacks)
                .build();
        
        PhoneAuthProvider.verifyPhoneNumber(options);
        Log.d(TAG, "Sending OTP to: " + phoneNumber);
    }

    private void resendVerificationCode(String phoneNumber) {
        custPrograssbar.prograssCreate(this);
        
        PhoneAuthOptions options = PhoneAuthOptions.newBuilder(mAuth)
                .setPhoneNumber(phoneNumber)
                .setTimeout(60L, TimeUnit.SECONDS)
                .setActivity(this)
                .setCallbacks(mCallbacks)
                .setForceResendingToken(mResendToken)
                .build();
        
        PhoneAuthProvider.verifyPhoneNumber(options);
    }

    private String getEnteredOtp() {
        return binding.edOtp1.getText().toString()
                + binding.edOtp2.getText().toString()
                + binding.edOtp3.getText().toString()
                + binding.edOtp4.getText().toString()
                + binding.edOtp5.getText().toString()
                + binding.edOtp6.getText().toString();
    }

    private boolean isOtpComplete() {
        return binding.edOtp1.getText().length() == 1
                && binding.edOtp2.getText().length() == 1
                && binding.edOtp3.getText().length() == 1
                && binding.edOtp4.getText().length() == 1
                && binding.edOtp5.getText().length() == 1
                && binding.edOtp6.getText().length() == 1;
    }

    private void handleOtpPaste(String rawValue) {
        String digits = rawValue.replaceAll("\\D", "");
        if (digits.length() >= 6) {
            fillOtpFields(digits.substring(0, 6));
        }
    }

    private void fillOtpFields(String otp) {
        if (TextUtils.isEmpty(otp) || otp.length() < 6) {
            return;
        }

        isAutoFilling = true;
        binding.edOtp1.setText(String.valueOf(otp.charAt(0)));
        binding.edOtp2.setText(String.valueOf(otp.charAt(1)));
        binding.edOtp3.setText(String.valueOf(otp.charAt(2)));
        binding.edOtp4.setText(String.valueOf(otp.charAt(3)));
        binding.edOtp5.setText(String.valueOf(otp.charAt(4)));
        binding.edOtp6.setText(String.valueOf(otp.charAt(5)));
        binding.edOtp6.requestFocus();
        isAutoFilling = false;

        checkAndAutoVerifyOtp();
    }

    private void checkAndAutoVerifyOtp() {
        if (isAutoVerifying || !isOtpComplete()) {
            return;
        }

        String code = getEnteredOtp();
        if (TextUtils.isEmpty(code) || code.length() != 6) {
            return;
        }

        if (mVerificationId == null) {
            pendingAutoCode = code;
            return;
        }

        isAutoVerifying = true;
        verifyCode(code, true);
    }

    private void verifyCode(String code) {
        verifyCode(code, false);
    }

    private void verifyCode(String code, boolean isAuto) {
        if (mVerificationId == null) {
            if (!isAuto) {
                Toast.makeText(this, "Please wait for OTP to be sent", Toast.LENGTH_SHORT).show();
            } else {
                pendingAutoCode = code;
            }
            return;
        }
        
        if (isAuto) {
            isAutoVerifying = true;
        }

        custPrograssbar.prograssCreate(this);
        PhoneAuthCredential credential = PhoneAuthProvider.getCredential(mVerificationId, code);
        signInWithPhoneAuthCredential(credential, isAuto);
    }

    private void signInWithPhoneAuthCredential(PhoneAuthCredential credential) {
        signInWithPhoneAuthCredential(credential, false);
    }

    private void signInWithPhoneAuthCredential(PhoneAuthCredential credential, boolean isAuto) {
        mAuth.signInWithCredential(credential)
                .addOnCompleteListener(this, new OnCompleteListener<AuthResult>() {
                    @Override
                    public void onComplete(@NonNull Task<AuthResult> task) {
                        custPrograssbar.closePrograssBar();
                        
                        if (task.isSuccessful()) {
                            Log.d(TAG, "signInWithCredential:success");
                            Toast.makeText(VerifyPhoneActivity.this, "OTP Verified Successfully!", Toast.LENGTH_SHORT).show();
                            
                            // OTP verified, proceed based on verification type
                            switch (Utility.isvarification) {
                                case 0:
                                    // Forgot password flow
                                    Intent intent = new Intent(VerifyPhoneActivity.this, ChanegPasswordActivity.class);
                                    intent.putExtra("phone", user.getMobile());
                                    startActivity(intent);
                                    finish();
                                    break;
                                case 1:
                                    // Signup flow - create user in backend then navigate to login
                                    createUser();
                                    break;
                                case 2:
                                    // Login flow - call login API with mobile only
                                    loginUser();
                                    break;
                                case 3:
                                    // Wallet activation
                                    walletActivat = true;
                                    finish();
                                    break;
                                default:
                                    break;
                            }
                        } else {
                            Log.e(TAG, "signInWithCredential:failure", task.getException());
                            
                            if (task.getException() instanceof FirebaseAuthInvalidCredentialsException) {
                                Toast.makeText(VerifyPhoneActivity.this, "Invalid OTP. Please try again.", Toast.LENGTH_LONG).show();
                            } else {
                                Toast.makeText(VerifyPhoneActivity.this, "Verification failed: " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
                            }
                        }

                        if (isAuto) {
                            isAutoVerifying = false;
                        }
                    }
                });
    }

    private void addOtpTextWatcher(EditText current, EditText next) {
        current.addTextChangedListener(new TextWatcher() {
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

                if (value.length() == 1) {
                    next.requestFocus();
                } else if (value.length() == 0 && next != current) {
                    current.requestFocus();
                }
            }

            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void afterTextChanged(Editable s) {
                if (!isAutoFilling) {
                    checkAndAutoVerifyOtp();
                }
            }
        });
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

    private void loginUser() {
        custPrograssbar.prograssCreate(this);
        JSONObject jsonObject = new JSONObject();
        try {
            jsonObject.put("mobile", user.getMobile());
        } catch (Exception e) {
            e.printStackTrace();
        }

        RequestBody bodyRequest = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
        Call<JsonObject> call = APIClient.getInterface().loginUser(bodyRequest);
        GetResult getResult = new GetResult();
        getResult.setMyListener(this);
        getResult.callForLogin(call, "3");
    }

    private void startTimer() {
        new CountDownTimer(60000, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                long seconds = TimeUnit.MILLISECONDS.toSeconds(millisUntilFinished);
                long minutes = seconds / 60;
                long secs = seconds % 60;
                binding.btnTimer.setText(String.format("%02d:%02d", minutes, secs));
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
                Gson gson = new Gson();
                Login loginUser = gson.fromJson(result.toString(), Login.class);

                if (loginUser.getResult().equalsIgnoreCase("true")) {
                    // Registration successful — auto-login to go directly to GuestHomeActivity
                    Toast.makeText(this, "Account created successfully!", Toast.LENGTH_SHORT).show();
                    loginUser(); // triggers callNo "3" which navigates to GuestHomeActivity
                } else {
                    isvarification = -1;
                    Toast.makeText(this, loginUser.getResponseMsg(), Toast.LENGTH_LONG).show();
                }
            } else if (callNo.equals("3")) {
                // Login flow response
                isvarification = -1;
                Gson gson = new Gson();
                Login loginUser = gson.fromJson(result.toString(), Login.class);
                Toast.makeText(this, loginUser.getResponseMsg(), Toast.LENGTH_LONG).show();

                if (loginUser.getResult().equalsIgnoreCase("true")) {
                    // Login successful - save user data and navigate to GuestHomeActivity
                    sessionManager.setUserDetails("", loginUser.getUserLogin());
                    sessionManager.setIntData(SessionManager.wallet, Integer.parseInt(loginUser.getUserLogin().getWallet()));
                    sessionManager.setBooleanData(SessionManager.login, true);
                    sessionManager.setBooleanData(SessionManager.isGuest, false);
                    sessionManager.setBooleanData(SessionManager.intro, true);
                    
                    OneSignal.getUser().addTag("userid", loginUser.getUserLogin().getId());
                    
                    Toast.makeText(this, "Login Successful!", Toast.LENGTH_SHORT).show();
                    Intent intent = new Intent(this, GuestHomeActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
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

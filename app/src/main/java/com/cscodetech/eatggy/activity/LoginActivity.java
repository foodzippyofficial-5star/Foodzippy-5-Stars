package com.cscodetech.eatggy.activity;

import static com.cscodetech.eatggy.utiles.SessionManager.login;
import static com.cscodetech.eatggy.utiles.SessionManager.wallet;
import static com.cscodetech.eatggy.utiles.Utility.isvarification;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import com.cscodetech.eatggy.R;
import com.cscodetech.eatggy.databinding.ActivityLoginBinding;
import com.cscodetech.eatggy.model.Contry;
import com.cscodetech.eatggy.model.CountryCodeItem;
import com.cscodetech.eatggy.model.Login;
import com.cscodetech.eatggy.model.User;
import com.cscodetech.eatggy.retrofit.APIClient;
import com.cscodetech.eatggy.retrofit.GetResult;
import com.cscodetech.eatggy.utiles.CustPrograssbar;
import com.cscodetech.eatggy.utiles.SessionManager;
import com.cscodetech.eatggy.utiles.Utility;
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
                    // Temporarily bypass OTP verification - navigate directly to GuestHome
                    // TODO: Re-enable OTP verification when Firebase reCAPTCHA issue is fixed
                    Toast.makeText(LoginActivity.this, "Login successful!", Toast.LENGTH_SHORT).show();
                    
                    // Save user details from API response (contains proper user ID)
                    User user = login.getUserLogin();
                    if (user != null) {
                        // Use the user data from API which includes proper ID
                        sessionManager.setUserDetails("", user);
                    } else {
                        // Fallback: create user with mobile only (legacy behavior)
                        User fallbackUser = new User();
                        fallbackUser.setCcode(codeSelect);
                        fallbackUser.setMobile(binding.edMobilenumber.getText().toString());
                        fallbackUser.setId("0"); // Set default ID to avoid null
                        sessionManager.setUserDetails("", fallbackUser);
                    }
                    
                    // Mark user as logged in
                    sessionManager.setBooleanData(SessionManager.login, true);
                    
                    // Navigate to GuestHomeActivity instead of OTP verification
                    Intent intent = new Intent(LoginActivity.this, GuestHomeActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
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
}

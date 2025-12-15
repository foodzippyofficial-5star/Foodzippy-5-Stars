package com.cscodetech.eatggy.activity;

import static com.cscodetech.eatggy.utiles.SessionManager.login;
import static com.cscodetech.eatggy.utiles.SessionManager.wallet;
import static com.cscodetech.eatggy.utiles.Utility.isvarification;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;

import com.cscodetech.eatggy.databinding.ActivityLoginBinding;
import com.cscodetech.eatggy.model.Login;
import com.cscodetech.eatggy.retrofit.APIClient;
import com.cscodetech.eatggy.retrofit.GetResult;
import com.cscodetech.eatggy.utiles.CustPrograssbar;
import com.cscodetech.eatggy.utiles.SessionManager;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.onesignal.OneSignal;

import org.json.JSONObject;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;

public class LoginActivity extends BaseActivity implements GetResult.MyListener {

    private ActivityLoginBinding binding;
    private CustPrograssbar custPrograssbar;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        custPrograssbar = new CustPrograssbar();
        sessionManager = new SessionManager(LoginActivity.this);

        binding.btnLogin.setOnClickListener(v -> {
            if (validationCreate()) {
                loginuser();
            }
        });

        binding.lvlCreate.setOnClickListener(v -> {
            startActivity(new Intent(LoginActivity.this, CreateAcountActivity.class));
        });

        binding.lvlOffer.setOnClickListener(v -> {
            startActivity(new Intent(LoginActivity.this, OffersActivity.class));
        });

        binding.lvlSendfeedback.setOnClickListener(v -> {
            startActivity(new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:support@cscodetech.com")));
        });

        binding.txtForgot.setOnClickListener(v -> {
            startActivity(new Intent(LoginActivity.this, ForgotActivity.class));
        });
    }

    private void loginuser() {
        custPrograssbar.prograssCreate(this);
        JSONObject jsonObject = new JSONObject();
        try {
            jsonObject.put("mobile", binding.edMobilenumber.getText().toString());
            jsonObject.put("password", binding.edPassword.getText().toString());
        } catch (Exception e) {
            e.printStackTrace();
        }

        RequestBody bodyRequest = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
        Call<JsonObject> call = APIClient.getInterface().loginUser(bodyRequest);
        GetResult getResult = new GetResult();
        getResult.setMyListener(this);
        getResult.callForLogin(call, "1");
    }

    public boolean validationCreate() {
        if (TextUtils.isEmpty(binding.edMobilenumber.getText().toString())) {
            binding.edMobilenumber.setError("Enter Mobile");
            return false;
        }

        if (TextUtils.isEmpty(binding.edPassword.getText().toString())) {
            binding.edPassword.setError("Enter Password");
            return false;
        }

        return true;
    }

    @Override
    public void callback(JsonObject result, String callNo) {
        try {
            if (callNo.equalsIgnoreCase("1")) {
                isvarification = -1;
                Gson gson = new Gson();
                Login loginUser = gson.fromJson(result.toString(), Login.class);
                Toast.makeText(this, loginUser.getResponseMsg(), Toast.LENGTH_LONG).show();
                if (loginUser.getResult().equalsIgnoreCase("true")) {
                    sessionManager.setUserDetails("", loginUser.getUserLogin());
                    sessionManager.setIntData(wallet, Integer.parseInt(loginUser.getUserLogin().getWallet()));
                    sessionManager.setBooleanData(login, true);
                    sessionManager.setBooleanData(SessionManager.isGuest, false); // Clear guest flag
                    OneSignal.getUser().addTag("userid", loginUser.getUserLogin().getId());

                    startActivity(new Intent(this, MapActivity.class).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}

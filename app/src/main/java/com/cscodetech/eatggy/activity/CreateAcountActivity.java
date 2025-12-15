package com.cscodetech.eatggy.activity;

import static com.cscodetech.eatggy.utiles.SessionManager.login;
import static com.cscodetech.eatggy.utiles.Utility.isvarification;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import com.cscodetech.eatggy.R;
import com.cscodetech.eatggy.databinding.ActivityCreateAcountBinding; // Generated ViewBinding class
import com.cscodetech.eatggy.model.Contry;
import com.cscodetech.eatggy.model.CountryCodeItem;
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

import java.util.ArrayList;
import java.util.List;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;

public class CreateAcountActivity extends BaseActivity implements GetResult.MyListener {
    private ActivityCreateAcountBinding binding; // ViewBinding instance
    List<CountryCodeItem> cCodes = new ArrayList<>();
    String codeSelect;
    SessionManager sessionManager;
    CustPrograssbar custPrograssbar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCreateAcountBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        custPrograssbar = new CustPrograssbar();
        sessionManager = new SessionManager(CreateAcountActivity.this);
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

        // Set click listener for btn_create
        binding.btnCreate.setOnClickListener(v -> {
            if (validationCreate()) {
                MobileCheck();
            }
        });
    }

    private void getCode() {
        JSONObject jsonObject = new JSONObject();
        RequestBody bodyRequest = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
        Call<JsonObject> call = APIClient.getInterface().getCodelist(bodyRequest);
        GetResult getResult = new GetResult();
        getResult.setMyListener(this);
        getResult.callForLogin(call, "1");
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
                custPrograssbar.closePrograssBar();
                Gson gson = new Gson();
                RestResponse response = gson.fromJson(result.toString(), RestResponse.class);
                if (response.getResult().equals("true")) {
                    if (response.getOtpAuth().equalsIgnoreCase("No")) {
                        User user = new User();
                        user.setCcode(codeSelect);
                        user.setName("" + binding.edName.getText().toString());
                        user.setMobile("" + binding.edMobilenumber.getText().toString());
                        user.setPassword("" + binding.edPassword.getText().toString());
                        user.setRefercode("" + binding.edRefercode.getText().toString());
                        sessionManager.setUserDetails("", user);
                        createUser();
                    } else {
                        Utility.isvarification = 1;
                        User user = new User();
                        user.setCcode(codeSelect);
                        user.setName("" + binding.edName.getText().toString());
                        user.setMobile("" + binding.edMobilenumber.getText().toString());
                        user.setPassword("" + binding.edPassword.getText().toString());
                        user.setRefercode("" + binding.edRefercode.getText().toString());
                        sessionManager.setUserDetails("", user);
                        startActivity(new Intent(this, VerifyPhoneActivity.class));
                    }
                } else {
                    Toast.makeText(CreateAcountActivity.this, response.getResponseMsg(), Toast.LENGTH_LONG).show();
                }
            } else if (callNo.equalsIgnoreCase("3")) {
                isvarification = -1;
                Gson gson = new Gson();
                Login loginUser = gson.fromJson(result.toString(), Login.class);
                Toast.makeText(this, loginUser.getResponseMsg(), Toast.LENGTH_LONG).show();
                if (loginUser.getResult().equalsIgnoreCase("true")) {
                    sessionManager.setBooleanData(login, true);
                    sessionManager.setBooleanData(SessionManager.isGuest, false); // Clear guest flag
                    OneSignal.getUser().addTag("userid", loginUser.getUserLogin().getId());
                    sessionManager.setUserDetails("", loginUser.getUserLogin());
                    startActivity(new Intent(this, MapActivity.class).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public boolean validationCreate() {
        if (TextUtils.isEmpty(binding.edName.getText().toString())) {
            binding.edName.setError(getString(R.string.name));
            return false;
        }
        if (TextUtils.isEmpty(binding.edMobilenumber.getText().toString())) {
            binding.edMobilenumber.setError(getString(R.string.emobile));
            return false;
        }
        if (TextUtils.isEmpty(binding.edPassword.getText().toString())) {
            binding.edPassword.setError(getString(R.string.epassword));
            return false;
        }
        return true;
    }

    private void MobileCheck() {
        JSONObject jsonObject = new JSONObject();
        try {
            jsonObject.put("mobile", binding.edMobilenumber.getText().toString());
            jsonObject.put("ccode", codeSelect);
            RequestBody bodyRequest = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
            Call<JsonObject> call = APIClient.getInterface().getMobileCheck(bodyRequest);
            GetResult getResult = new GetResult();
            getResult.setMyListener(this);
            getResult.callForLogin(call, "2");
            custPrograssbar.prograssCreate(CreateAcountActivity.this);
        } catch (JSONException e) {
            e.printStackTrace();
        }
    }

    private void createUser() {
        User user = sessionManager.getUserDetails("");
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
        getResult.callForLogin(call, "3");
    }
}
package com.cscodetech.foodzippy.activity;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.MenuItem;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.databinding.ActivityForgotBinding;
import com.cscodetech.foodzippy.model.Contry;
import com.cscodetech.foodzippy.model.CountryCodeItem;
import com.cscodetech.foodzippy.model.RestResponse;
import com.cscodetech.foodzippy.model.User;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.retrofit.GetResult;
import com.cscodetech.foodzippy.utiles.CustPrograssbar;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.cscodetech.foodzippy.utiles.Utility;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;

public class ForgotActivity extends BaseActivity implements GetResult.MyListener {

    private ActivityForgotBinding binding;
    private SessionManager sessionManager;
    private CustPrograssbar custPrograssbar;
    private List<CountryCodeItem> cCodes = new ArrayList<>();
    private String codeSelect;

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish(); // Go back
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityForgotBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        custPrograssbar = new CustPrograssbar();
        sessionManager = new SessionManager(this);

        getCode();

        binding.spinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                codeSelect = cCodes.get(position).getCcode();
            }

            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) {
                Log.e("Spinner", "Nothing selected");
            }
        });

        binding.btnSend.setOnClickListener(v -> {
            if (validation()) {
                forgotPassword();
            }
        });

        binding.imgBack.setOnClickListener(v -> finish());
    }

    private boolean validation() {
        if (binding.edMobile.getText().toString().isEmpty()) {
            binding.edMobile.setError(getString(R.string.emobile));
            return false;
        }
        return true;
    }

    private void forgotPassword() {
        JSONObject jsonObject = new JSONObject();
        try {
            jsonObject.put("mobile", binding.edMobile.getText().toString());
            jsonObject.put("ccode", codeSelect);

            RequestBody bodyRequest = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
            Call<JsonObject> call = APIClient.getInterface().getMobileCheck(bodyRequest);
            GetResult getResult = new GetResult();
            getResult.setMyListener(this);
            getResult.callForLogin(call, "1");
            custPrograssbar.prograssCreate(ForgotActivity.this);
        } catch (JSONException e) {
            e.printStackTrace();
        }
    }

    private void getCode() {
        JSONObject jsonObject = new JSONObject();
        RequestBody bodyRequest = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
        Call<JsonObject> call = APIClient.getInterface().getCodelist(bodyRequest);
        GetResult getResult = new GetResult();
        getResult.setMyListener(this);
        getResult.callForLogin(call, "2");
    }

    @Override
    public void callback(JsonObject result, String callNo) {
        try {
            custPrograssbar.closePrograssBar();
            Gson gson = new Gson();

            if (callNo.equalsIgnoreCase("1")) {
                RestResponse response = gson.fromJson(result.toString(), RestResponse.class);
                if (response.getResult().equals("true")) {
                    Toast.makeText(this, R.string.checkmobile, Toast.LENGTH_LONG).show();
                } else {
                    if (response.getOtpAuth().equalsIgnoreCase("No")) {
                        Intent intent = new Intent(this, ChanegPasswordActivity.class);
                        intent.putExtra("phone", binding.edMobile.getText().toString());
                        startActivity(intent);
                    } else {
                        Utility.isvarification = 0;
                        User user = new User();
                        user.setCcode(codeSelect);
                        user.setMobile(binding.edMobile.getText().toString());
                        sessionManager.setUserDetails("", user);
                        startActivity(new Intent(ForgotActivity.this, VerifyPhoneActivity.class));
                    }
                }
            } else if (callNo.equalsIgnoreCase("2")) {
                Contry contry = gson.fromJson(result.toString(), Contry.class);
                cCodes = contry.getCountryCode();

                List<String> codeList = new ArrayList<>();
                for (CountryCodeItem item : cCodes) {
                    if ("1".equalsIgnoreCase(item.getStatus())) {
                        codeList.add(item.getCcode());
                    }
                }

                ArrayAdapter<String> dataAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, codeList);
                dataAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                binding.spinner.setAdapter(dataAdapter);
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}

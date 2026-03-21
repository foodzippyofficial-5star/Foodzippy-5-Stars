package com.cscodetech.foodzippy.activity;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.databinding.ActivityChanegPasswordBinding; // Generated ViewBinding class
import com.cscodetech.foodzippy.model.RestResponse;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.retrofit.GetResult;
import com.cscodetech.foodzippy.utiles.CustPrograssbar;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import org.json.JSONException;
import org.json.JSONObject;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;

public class ChanegPasswordActivity extends BaseActivity implements GetResult.MyListener {

    private ActivityChanegPasswordBinding binding; // ViewBinding instance
    String phoneNumber;
    CustPrograssbar custPrograssbar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityChanegPasswordBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        phoneNumber = getIntent().getStringExtra("phone");
        custPrograssbar = new CustPrograssbar();

        // Set click listener for btnSubmit
        binding.btnSubmit.setOnClickListener(v -> {
            if (validation())
                setPassword();
        });
    }

    public boolean validation() {
        if (binding.edPassword.getText().toString().isEmpty()) {
            binding.edPassword.setError(getString(R.string.epassword));
            return false;
        }
        if (binding.edConpassword1.getText().toString().isEmpty()) {
            binding.edConpassword1.setError(getString(R.string.econf));
            return false;
        }
        if (!binding.edConpassword1.getText().toString().equals(binding.edPassword.getText().toString())) {
            binding.edConpassword1.setError("Mismatch Password");
            binding.edPassword.setError("Mismatch Password");
            return false;
        }
        return true;
    }

    private void setPassword() {
        custPrograssbar.prograssCreate(ChanegPasswordActivity.this);
        JSONObject jsonObject = new JSONObject();
        try {
            jsonObject.put("mobile", phoneNumber);
            jsonObject.put("password", binding.edPassword.getText().toString());
            RequestBody bodyRequest = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
            Call<JsonObject> call = APIClient.getInterface().getForgot(bodyRequest);
            GetResult getResult = new GetResult();
            getResult.setMyListener(this);
            getResult.callForLogin(call, "1");
        } catch (JSONException e) {
            e.printStackTrace();
        }
    }

    @Override
    public void callback(JsonObject result, String callNo) {
        try {
            custPrograssbar.closePrograssBar();
            Gson gson = new Gson();
            RestResponse response = gson.fromJson(result.toString(), RestResponse.class);
            Toast.makeText(ChanegPasswordActivity.this, "" + response.getResponseMsg(), Toast.LENGTH_LONG).show();
            if (response.getResult().equals("true")) {
                Intent intent = new Intent(ChanegPasswordActivity.this, LoginActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
package com.cscodetech.foodzippy.activity;

import static com.cscodetech.foodzippy.utiles.Utility.isvarification;
import static com.cscodetech.foodzippy.utiles.Utility.walletActivat;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.databinding.ActivityActivateMunnyBinding;
import com.cscodetech.foodzippy.model.Login;
import com.cscodetech.foodzippy.model.User;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.retrofit.GetResult;
import com.cscodetech.foodzippy.utiles.CustPrograssbar;
import com.cscodetech.foodzippy.utiles.MyDatePickerDialog;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import org.json.JSONObject;

import java.util.Calendar;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;

public class ActivateMunnyActivity extends AppCompatActivity implements GetResult.MyListener {

    private ActivityActivateMunnyBinding binding;
    CustPrograssbar custPrograssbar;
    SessionManager sessionManager;
    User user;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityActivateMunnyBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        custPrograssbar = new CustPrograssbar();
        sessionManager = new SessionManager(ActivateMunnyActivity.this);
        user = sessionManager.getUserDetails("");

        String[] codeSelect = getResources().getStringArray(R.array.codeSelect);
        binding.txtMobile.setText("" + user.getCcode() + user.getMobile());
        binding.edFname.setText("" + user.getName());

        ArrayAdapter<String> dataAdapter = new ArrayAdapter<>(this, R.layout.spinnercode_layout, codeSelect);
        dataAdapter.setDropDownViewResource(R.layout.spinnercode_layout);
        binding.spinner.setAdapter(dataAdapter);

        binding.spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                binding.edGovid.setHint("" + binding.spinner.getSelectedItem().toString());
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) { }
        });

        binding.imgBack.setOnClickListener(v -> finish());

        binding.btnConfirm.setOnClickListener(v -> {
            if (validationCreate()) {
                isvarification = 3;
                startActivity(new Intent(ActivateMunnyActivity.this, VerifyPhoneActivity.class));
            }
        });

        binding.edBirdate.setOnClickListener(v -> {
            MyDatePickerDialog dialog = new MyDatePickerDialog(this);
            dialog.setTitle("Select your Date of Birth");
            dialog.showDatePicker((view, year, month, dayOfMonth) -> {
                binding.edBirdate.setText(dayOfMonth + "/" + (month + 1) + "/" + year);
            }, Calendar.getInstance());
        });
    }

    private void activateWallet() {
        custPrograssbar.prograssCreate(this);
        JSONObject jsonObject = new JSONObject();
        try {
            jsonObject.put("uid", user.getId());
            jsonObject.put("fname", binding.edFname.getText().toString());
            jsonObject.put("lname", binding.edLname.getText().toString());
            jsonObject.put("mobile", user.getMobile());
            jsonObject.put("dob", binding.edBirdate.getText().toString());
            jsonObject.put("title", binding.spinner.getSelectedItem().toString());
            jsonObject.put("gnum", binding.edGovid.getText().toString());
        } catch (Exception e) {
            e.printStackTrace();
        }

        RequestBody bodyRequest = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
        Call<JsonObject> call = APIClient.getInterface().walletActivate(bodyRequest);
        GetResult getResult = new GetResult();
        getResult.setMyListener(this);
        getResult.callForLogin(call, "2");
    }

    public boolean validationCreate() {
        if (TextUtils.isEmpty(binding.edFname.getText().toString())) {
            binding.edFname.setError(getString(R.string.name));
            return false;
        }

        if (TextUtils.isEmpty(binding.edLname.getText().toString())) {
            binding.edLname.setError(getString(R.string.lname));
            return false;
        }

        if (TextUtils.isEmpty(binding.edBirdate.getText().toString())) {
            binding.edBirdate.setError(getString(R.string.bday));
            return false;
        }

        if (TextUtils.isEmpty(binding.edGovid.getText().toString())) {
            binding.edGovid.setError(getString(R.string.egovernment));
            return false;
        }

        return true;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (walletActivat) {
            walletActivat = false;
            activateWallet();
        }
    }

    @Override
    public void callback(JsonObject result, String callNo) {
        try {
            Gson gson = new Gson();
            Login loginUser = gson.fromJson(result.toString(), Login.class);
            Toast.makeText(this, loginUser.getResponseMsg(), Toast.LENGTH_LONG).show();
            if (loginUser.getResult().equalsIgnoreCase("true")) {
                sessionManager.setUserDetails("", loginUser.getUserLogin());
                startActivity(new Intent(this, HomeActivity.class).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}

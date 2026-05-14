package com.cscodetech.foodzippy.activity;

import static com.cscodetech.foodzippy.utiles.SessionManager.login;
import static com.cscodetech.foodzippy.utiles.Utility.isvarification;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.IntentSenderRequest;
import androidx.activity.result.contract.ActivityResultContracts;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.databinding.ActivityCreateAcountBinding; // Generated ViewBinding class
import com.cscodetech.foodzippy.model.Contry;
import com.cscodetech.foodzippy.model.CountryCodeItem;
import com.cscodetech.foodzippy.model.Login;
import com.cscodetech.foodzippy.model.RestResponse;
import com.cscodetech.foodzippy.model.User;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.retrofit.GetResult;
import com.cscodetech.foodzippy.utiles.CustPrograssbar;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.cscodetech.foodzippy.utiles.Utility;
import com.google.android.gms.auth.api.identity.GetPhoneNumberHintIntentRequest;
import com.google.android.gms.auth.api.identity.Identity;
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
    String codeSelect = "+91";
    SessionManager sessionManager;
    CustPrograssbar custPrograssbar;
    private ActivityResultLauncher<IntentSenderRequest> phoneHintLauncher;
    private String pendingAutoPhoneNumber;
    private final InputFilter alphaNumericNameFilter = (source, start, end, dest, dstart, dend) -> {
        for (int i = start; i < end; i++) {
            char ch = source.charAt(i);
            if (!Character.isLetterOrDigit(ch) && ch != ' ') {
                return "";
            }
        }
        return null;
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCreateAcountBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        custPrograssbar = new CustPrograssbar();
        sessionManager = new SessionManager(CreateAcountActivity.this);
        binding.edName.setFilters(new InputFilter[]{alphaNumericNameFilter});

        setupPhoneHintLauncher();
        String prefillCcode = getIntent().getStringExtra("ccode");
        String prefillMobile = getIntent().getStringExtra("mobile");
        if (!TextUtils.isEmpty(prefillCcode) || !TextUtils.isEmpty(prefillMobile)) {
            String ccodeValue = TextUtils.isEmpty(prefillCcode) ? "" : prefillCcode.trim();
            if (!TextUtils.isEmpty(ccodeValue) && !ccodeValue.startsWith("+")) {
                ccodeValue = "+" + ccodeValue;
            }
            String combined = ccodeValue + (prefillMobile == null ? "" : prefillMobile.trim());
            pendingAutoPhoneNumber = normalizePhoneNumber(combined);
        }

        getCode();

        if (TextUtils.isEmpty(pendingAutoPhoneNumber)) {
            requestPhoneNumberHint();
        }
        
        // Back button click listener
        binding.imgBack.setOnClickListener(v -> finish());
        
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

    private void setupPhoneHintLauncher() {
        phoneHintLauncher = registerForActivityResult(
            new ActivityResultContracts.StartIntentSenderForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    try {
                        String phoneNumber = Identity.getSignInClient(this)
                            .getPhoneNumberFromIntent(result.getData());
                        applyPhoneNumberHint(phoneNumber);
                    } catch (Exception e) {
                        Log.d("CreateAcount", "Phone hint parse failed: " + e.getMessage());
                    }
                }
            }
        );
    }

    private void requestPhoneNumberHint() {
        if (!TextUtils.isEmpty(binding.edMobilenumber.getText().toString())) {
            return;
        }
        GetPhoneNumberHintIntentRequest request =
            GetPhoneNumberHintIntentRequest.builder().build();
        Identity.getSignInClient(this)
            .getPhoneNumberHintIntent(request)
            .addOnSuccessListener(pendingIntent -> {
                IntentSenderRequest intentSenderRequest =
                    new IntentSenderRequest.Builder(pendingIntent).build();
                phoneHintLauncher.launch(intentSenderRequest);
            })
            .addOnFailureListener(e -> Log.d("CreateAcount", "Phone number hint unavailable", e));
    }

    private void applyPhoneNumberHint(String rawPhoneNumber) {
        if (TextUtils.isEmpty(rawPhoneNumber)) {
            return;
        }
        if (!TextUtils.isEmpty(binding.edMobilenumber.getText().toString())) {
            return;
        }

        String normalized = normalizePhoneNumber(rawPhoneNumber);
        if (TextUtils.isEmpty(normalized)) {
            return;
        }

        if (cCodes == null || cCodes.isEmpty()) {
            pendingAutoPhoneNumber = normalized;
            return;
        }

        String matchedCode = null;
        for (CountryCodeItem item : cCodes) {
            if (item == null || TextUtils.isEmpty(item.getCcode())) {
                continue;
            }
            String code = item.getCcode().trim();
            if (!code.startsWith("+")) {
                code = "+" + code;
            }
            if (normalized.startsWith(code)
                && (matchedCode == null || code.length() > matchedCode.length())) {
                matchedCode = code;
            }
        }

        String mobilePart = normalized;
        if (matchedCode != null) {
            mobilePart = normalized.substring(matchedCode.length());
            setSpinnerByCode(matchedCode);
            codeSelect = matchedCode;
        } else if (normalized.startsWith("+")) {
            mobilePart = normalized.substring(1);
        }

        binding.edMobilenumber.setText(mobilePart);
        if (!TextUtils.isEmpty(mobilePart)) {
            binding.edMobilenumber.setSelection(mobilePart.length());
        }
    }

    private String normalizePhoneNumber(String rawPhoneNumber) {
        return rawPhoneNumber.trim().replaceAll("[^\\d+]", "");
    }

    private void setSpinnerByCode(String code) {
        if (binding.spinner.getAdapter() instanceof ArrayAdapter) {
            ArrayAdapter<String> adapter = (ArrayAdapter<String>) binding.spinner.getAdapter();
            int index = adapter.getPosition(code);
            if (index >= 0) {
                binding.spinner.setSelection(index);
            }
        }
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

                if (!TextUtils.isEmpty(pendingAutoPhoneNumber)) {
                    applyPhoneNumberHint(pendingAutoPhoneNumber);
                    pendingAutoPhoneNumber = null;
                }
            } else if (callNo.equalsIgnoreCase("2")) {
                custPrograssbar.closePrograssBar();
                Gson gson = new Gson();
                RestResponse response = gson.fromJson(result.toString(), RestResponse.class);
                if (response.getResult().equals("true")) {
                    // Force OTP verification for all signups
                    Utility.isvarification = 1;
                    User user = new User();
                    user.setCcode(codeSelect);
                    user.setName("" + binding.edName.getText().toString());
                    user.setMobile("" + binding.edMobilenumber.getText().toString());
                    user.setPassword("");
                    user.setRefercode("");
                    sessionManager.setUserDetails("", user);
                    startActivity(new Intent(this, VerifyPhoneActivity.class));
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
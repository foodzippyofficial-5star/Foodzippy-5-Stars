package com.cscodetech.foodzippy.activity;

import static com.cscodetech.foodzippy.utiles.SessionManager.coupon;
import static com.cscodetech.foodzippy.utiles.SessionManager.couponid;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.GridLayoutManager;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.adepter.CouponAdpOne;
import com.cscodetech.foodzippy.databinding.ActivityCoupunBinding;
import com.cscodetech.foodzippy.model.Coupon;
import com.cscodetech.foodzippy.model.CouponItem;
import com.cscodetech.foodzippy.model.RestResponse;
import com.cscodetech.foodzippy.model.User;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.retrofit.GetResult;
import com.cscodetech.foodzippy.utiles.CustPrograssbar;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import org.json.JSONException;
import org.json.JSONObject;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;

public class CoupunActivity extends BaseActivity implements GetResult.MyListener, CouponAdpOne.RecyclerTouchListener {
    private ActivityCoupunBinding binding;
    User user;
    SessionManager sessionManager;
    int amount = 0;
    CustPrograssbar custPrograssbar;
    String rid;
    private List<CouponItem> couponList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCoupunBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        amount = getIntent().getIntExtra("amount", 0);
        rid = getIntent().getStringExtra("rid");
        custPrograssbar = new CustPrograssbar();
        sessionManager = new SessionManager(CoupunActivity.this);
        user = sessionManager.getUserDetails("");
        binding.recyclerView.setLayoutManager(new GridLayoutManager(this, 1));
        binding.recyclerView.setItemAnimator(new DefaultItemAnimator());
        
        // Display cart amount
        binding.txtCartAmount.setText("Your Cart: " + sessionManager.getStringData(SessionManager.currency) + amount);
        
        // Load coupons from API
        getCoupuns();

        // Set click listener for img_back
        binding.imgBack.setOnClickListener(v -> finish());
        
        // Set click listener for apply button
        binding.btnApply.setOnClickListener(v -> {
            String couponCode = binding.edCouponCode.getText().toString().trim();
            if (couponCode.isEmpty()) {
                Toast.makeText(this, "Please enter a coupon code", Toast.LENGTH_SHORT).show();
                return;
            }
            // Find matching coupon from loaded list
            CouponItem matched = null;
            for (CouponItem item : couponList) {
                if (item.getCouponCode() != null &&
                        item.getCouponCode().equalsIgnoreCase(couponCode)) {
                    matched = item;
                    break;
                }
            }
            if (matched == null) {
                Toast.makeText(this, "Invalid coupon code", Toast.LENGTH_SHORT).show();
                return;
            }
            if (matched.getMinAmt() >= amount) {
                Toast.makeText(this, getResources().getString(R.string.sorrynotapply), Toast.LENGTH_LONG).show();
                return;
            }
            try {
                sessionManager.setIntData(coupon, Integer.parseInt(matched.getCValue()));
                sessionManager.setIntData(couponid, Integer.parseInt(matched.getId()));
                chalkCoupons(matched.getId());
            } catch (Exception e) {
                Log.e("CoupunActivity", "Apply button error: " + e.getMessage());
            }
        });
    }

    private void getCoupuns() {
        custPrograssbar.prograssCreate(CoupunActivity.this);
        try {
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("rid", rid);
            RequestBody bodyRequest = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
            Call<JsonObject> call = APIClient.getInterface().getCouponList(bodyRequest);
            GetResult getResult = new GetResult();
            getResult.setMyListener(this);
            getResult.callForLogin(call, "1");
        } catch (JSONException e) {
            e.printStackTrace();
        }
    }

    private void chalkCoupons(String cid) {
        try {
            custPrograssbar.prograssCreate(CoupunActivity.this);
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("uid", user.getId());
            jsonObject.put("cid", cid);
            RequestBody bodyRequest = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
            Call<JsonObject> call = APIClient.getInterface().checkCoupon(bodyRequest);
            GetResult getResult = new GetResult();
            getResult.setMyListener(this);
            getResult.callForLogin(call, "2");
        } catch (JSONException e) {
            e.printStackTrace();
        }
    }

    @Override
    public void callback(JsonObject result, String callNo) {
        try {
            custPrograssbar.closePrograssBar();
            if (callNo.equalsIgnoreCase("1")) {
                Log.d("CoupunActivity", "Raw API response: " + result.toString());
                Gson gson = new Gson();
                Coupon couponResponse = gson.fromJson(result.toString(), Coupon.class);

                String resultFlag = couponResponse.getResult();
                Log.d("CoupunActivity", "Result flag: " + resultFlag);

                // Accept "true" (case-insensitive) OR "1" OR "True"
                boolean isSuccess = resultFlag != null &&
                        (resultFlag.equalsIgnoreCase("true") || resultFlag.equals("1"));

                if (isSuccess) {
                    List<CouponItem> list = couponResponse.getCouponlist();
                    if (list != null && !list.isEmpty()) {
                        Log.d("CoupunActivity", "Coupons loaded: " + list.size());
                        couponList = list; // save for Apply button lookup
                        CouponAdpOne couponAdp = new CouponAdpOne(this, list, this, amount);
                        binding.recyclerView.setAdapter(couponAdp);
                    } else {
                        Log.w("CoupunActivity", "Coupon list is null or empty");
                        Toast.makeText(this, "No coupons available", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    String msg = couponResponse.getResponseMsg();
                    Log.w("CoupunActivity", "API returned false. Msg: " + msg);
                    Toast.makeText(this, msg != null ? msg : "No coupons available", Toast.LENGTH_LONG).show();
                    // Do NOT finish() — stay on screen so user can go back manually
                }
            } else if (callNo.equalsIgnoreCase("2")) {
                Gson gson = new Gson();
                RestResponse response = gson.fromJson(result.toString(), RestResponse.class);
                Toast.makeText(CoupunActivity.this, response.getResponseMsg(), Toast.LENGTH_LONG).show();
                if (response.getResult().equalsIgnoreCase("true")) {
                    finish();
                } else {
                    sessionManager.setIntData(coupon, 0);
                }
            }
        } catch (Exception e) {
            Log.e("CoupunActivity", "callback error: " + e.getMessage(), e);
            custPrograssbar.closePrograssBar();
            sessionManager.setIntData(coupon, 0);
        }
    }

    @Override
    public void onClickItem(View v, CouponItem coupons) {
        try {
            if (coupons.getMinAmt() < amount) {
                Log.e("vvvv", "" + Integer.parseInt(coupons.getCValue()));
                sessionManager.setIntData(coupon, Integer.parseInt(coupons.getCValue()));
                sessionManager.setIntData(couponid, Integer.parseInt(coupons.getId()));
                chalkCoupons(coupons.getId());
            } else {
                Toast.makeText(CoupunActivity.this, getResources().getString(R.string.sorrynotapply), Toast.LENGTH_LONG).show();
            }
        } catch (Exception e) {
            Log.e("Error ", "-->" + e.toString());
            e.printStackTrace();
        }
    }
}
package com.cscodetech.eatggy.activity;

import static com.cscodetech.eatggy.utiles.SessionManager.coupon;
import static com.cscodetech.eatggy.utiles.SessionManager.couponid;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Toast;

import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.GridLayoutManager;

import com.cscodetech.eatggy.R;
import com.cscodetech.eatggy.adepter.CouponAdpOne;
import com.cscodetech.eatggy.databinding.ActivityCoupunBinding;
import com.cscodetech.eatggy.model.Coupon;
import com.cscodetech.eatggy.model.CouponItem;
import com.cscodetech.eatggy.model.RestResponse;
import com.cscodetech.eatggy.model.User;
import com.cscodetech.eatggy.retrofit.APIClient;
import com.cscodetech.eatggy.retrofit.GetResult;
import com.cscodetech.eatggy.utiles.CustPrograssbar;
import com.cscodetech.eatggy.utiles.SessionManager;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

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
        
        // Load static coupon data
        loadStaticCoupons();

        // Set click listener for img_back
        binding.imgBack.setOnClickListener(v -> finish());
        
        // Set click listener for apply button
        binding.btnApply.setOnClickListener(v -> {
            String couponCode = binding.edCouponCode.getText().toString().trim();
            if (!couponCode.isEmpty()) {
                Toast.makeText(this, "Please select a coupon from the list", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Please enter a coupon code", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadStaticCoupons() {
        List<CouponItem> couponList = new ArrayList<>();
        
        // Create static coupon 1
        CouponItem coupon1 = new CouponItem();
        coupon1.setId("1");
        coupon1.setCouponCode("ZIPPYIT");
        coupon1.setCouponTitle("ZIPPYIT");
        coupon1.setSubtitle("Add 199 more to avail this offer\nGet 40% off");
        coupon1.setCDesc("Use code ZIPPYIT & get 40% off on orders above 199. Maximum discount: 80");
        coupon1.setCValue("80");
        coupon1.setMinAmt(199);
        couponList.add(coupon1);
        
        // Create static coupon 2
        CouponItem coupon2 = new CouponItem();
        coupon2.setId("2");
        coupon2.setCouponCode("ZIPPYIT");
        coupon2.setCouponTitle("ZIPPYIT");
        coupon2.setSubtitle("Add 199 more to avail this offer\nGet 40% off");
        coupon2.setCDesc("Use code ZIPPYIT & get 40% off on orders above 199. Maximum discount: 80");
        coupon2.setCValue("80");
        coupon2.setMinAmt(199);
        couponList.add(coupon2);
        
        // Create static coupon 3
        CouponItem coupon3 = new CouponItem();
        coupon3.setId("3");
        coupon3.setCouponCode("ZIPPYIT");
        coupon3.setCouponTitle("ZIPPYIT");
        coupon3.setSubtitle("Add 199 more to avail this offer\nGet 40% off");
        coupon3.setCDesc("Use code ZIPPYIT & get 40% off on orders above 199. Maximum discount: 80");
        coupon3.setCValue("80");
        coupon3.setMinAmt(199);
        couponList.add(coupon3);
        
        // Set adapter with static data
        CouponAdpOne couponAdp = new CouponAdpOne(this, couponList, this, amount);
        binding.recyclerView.setAdapter(couponAdp);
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
                Gson gson = new Gson();
                Coupon coupon = gson.fromJson(result.toString(), Coupon.class);
                if (coupon.getResult().equalsIgnoreCase("true")) {
                    CouponAdpOne couponAdp = new CouponAdpOne(this, coupon.getCouponlist(), this, amount);
                    binding.recyclerView.setAdapter(couponAdp);
                } else {
                    Toast.makeText(CoupunActivity.this, coupon.getResponseMsg(), Toast.LENGTH_LONG).show();
                    finish();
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
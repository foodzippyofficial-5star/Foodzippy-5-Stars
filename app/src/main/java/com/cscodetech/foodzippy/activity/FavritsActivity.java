package com.cscodetech.foodzippy.activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cscodetech.foodzippy.databinding.ActivityFavritsBinding;
import com.cscodetech.foodzippy.adepter.RestaurantsAdp;
import com.cscodetech.foodzippy.model.MyAddress;
import com.cscodetech.foodzippy.model.RetorentList;
import com.cscodetech.foodzippy.model.User;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.retrofit.GetResult;
import com.cscodetech.foodzippy.utiles.CustPrograssbar

        ;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import org.json.JSONObject;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;

public class FavritsActivity extends BaseActivity implements GetResult.MyListener, RestaurantsAdp.RecyclerTouchListener {
    private ActivityFavritsBinding binding;
    CustPrograssbar custPrograssbar;
    SessionManager sessionManager;
    User user;
    MyAddress myAddress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityFavritsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        sessionManager = new SessionManager(this);
        user = sessionManager.getUserDetails("");
        myAddress = sessionManager.getAddress();
        custPrograssbar = new CustPrograssbar();
        LinearLayoutManager mLayoutManager13 = new LinearLayoutManager(this);
        mLayoutManager13.setOrientation(LinearLayoutManager.VERTICAL);
        binding.myRecyclerView.setLayoutManager(mLayoutManager13);
        binding.myRecyclerView.setItemAnimator(new DefaultItemAnimator());

        binding.imgBack.setOnClickListener(v -> finish());

        getRetorantList();
    }

    private void getRetorantList() {
        custPrograssbar.prograssCreate(this);
        JSONObject jsonObject = new JSONObject();
        try {
            jsonObject.put("uid", user.getId());
            jsonObject.put("lats", myAddress.getLatMap());
            jsonObject.put("longs", myAddress.getLongMap());
        } catch (Exception e) {
            e.printStackTrace();
        }
        RequestBody bodyRequest = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
        Call<JsonObject> call = APIClient.getInterface().getFavrits(bodyRequest);
        GetResult getResult = new GetResult();
        getResult.setMyListener(this);
        getResult.callForLogin(call, "1");
    }

    @Override
    public void callback(JsonObject result, String callNo) {
        try {
            custPrograssbar.closePrograssBar();
            if (callNo.equalsIgnoreCase("1")) {
                Gson gson = new Gson();
                RetorentList home = gson.fromJson(result.toString(), RetorentList.class);
                if (home.getResult().equalsIgnoreCase("true")) {
                    if (home.getRestuarantData().size() != 0) {
                        binding.lvlNotfound.setVisibility(View.GONE);
                        binding.myRecyclerView.setVisibility(View.VISIBLE);
                        RestaurantsAdp adapter  = new RestaurantsAdp(this, home.getRestuarantData(), this);
                        binding.myRecyclerView.setAdapter(adapter);
                    } else {
                        binding.lvlNotfound.setVisibility(View.VISIBLE);
                        binding.myRecyclerView.setVisibility(View.GONE);
                    }
                } else {
                    binding.lvlNotfound.setVisibility(View.VISIBLE);
                    binding.myRecyclerView.setVisibility(View.GONE);
                }
            }
        } catch (Exception e) {
            e.toString();
        }
    }

    @Override
    public void onRestaurantsItem(String rid, int position) {
        startActivity(new Intent(this, RestaurantsActivity.class).putExtra("rid", rid));
    }
}
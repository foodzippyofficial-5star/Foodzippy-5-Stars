package com.cscodetech.eatggy.activity;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.cscodetech.eatggy.R;
import com.cscodetech.eatggy.adepter.RestaurantsAdp;
import com.cscodetech.eatggy.databinding.ActivityRestorentListBinding;
import com.cscodetech.eatggy.model.MyAddress;
import com.cscodetech.eatggy.model.RetorentList;
import com.cscodetech.eatggy.model.User;
import com.cscodetech.eatggy.retrofit.APIClient;
import com.cscodetech.eatggy.retrofit.GetResult;
import com.cscodetech.eatggy.utiles.CustPrograssbar;
import com.cscodetech.eatggy.utiles.SessionManager;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import org.json.JSONObject;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;

public class RestorentListActivity extends BaseActivity implements RestaurantsAdp.RecyclerTouchListener, GetResult.MyListener {

    private ActivityRestorentListBinding binding;
    CustPrograssbar custPrograssbar;
    SessionManager sessionManager;
    User user;
    MyAddress myAddress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRestorentListBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        sessionManager = new SessionManager(this);
        custPrograssbar = new CustPrograssbar();
        user = sessionManager.getUserDetails("");
        myAddress = sessionManager.getAddress();

        binding.txtTitle.setText("" + getIntent().getExtras().get("title"));

        LinearLayoutManager mLayoutManager13 = new LinearLayoutManager(this);
        mLayoutManager13.setOrientation(LinearLayoutManager.VERTICAL);
        binding.myRecyclerView.setLayoutManager(mLayoutManager13);
        binding.myRecyclerView.setItemAnimator(new DefaultItemAnimator());

        getRetorantList();

        binding.imgBack.setOnClickListener(v -> finish());
        binding.txtBrestorent.setOnClickListener(v -> finish());
    }

    private void getRetorantList() {
        custPrograssbar.prograssCreate(this);
        JSONObject jsonObject = new JSONObject();
        try {
            jsonObject.put("cid", getIntent().getExtras().get("cid"));
            jsonObject.put("lats", myAddress.getLatMap());
            jsonObject.put("longs", myAddress.getLongMap());
        } catch (Exception e) {
            e.printStackTrace();
        }
        RequestBody bodyRequest = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
        Call<JsonObject> call = APIClient.getInterface().getCarData(bodyRequest);
        GetResult getResult = new GetResult();
        getResult.setMyListener(this);
        getResult.callForLogin(call, "1");
    }

    @Override
    public void onRestaurantsItem(String rid, int position) {
        startActivity(new Intent(this, RestaurantsActivity.class).putExtra("rid", rid));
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
                        RestaurantsAdp adapter3 = new RestaurantsAdp(this, home.getRestuarantData(), this);
                        binding.myRecyclerView.setAdapter(adapter3);
                    } else {
                        binding.lvlNotfound.setVisibility(View.VISIBLE);
                        binding.myRecyclerView.setVisibility(View.GONE);
                    }
                }
            }
        } catch (Exception e) {
            Log.e("error", "" + e.toString());
        }
    }
}

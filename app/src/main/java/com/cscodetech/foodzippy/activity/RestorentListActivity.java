package com.cscodetech.foodzippy.activity;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.adepter.RestaurantsAdp;
import com.cscodetech.foodzippy.databinding.ActivityRestorentListBinding;
import com.cscodetech.foodzippy.model.MyAddress;
import com.cscodetech.foodzippy.model.RetorentList;
import com.cscodetech.foodzippy.model.User;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.retrofit.GetResult;
import com.cscodetech.foodzippy.utiles.CustPrograssbar;
import com.cscodetech.foodzippy.utiles.SessionManager;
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

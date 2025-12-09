package com.cscodetech.eatggy.activity;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.inputmethod.EditorInfo;

import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cscodetech.eatggy.R;
import com.cscodetech.eatggy.adepter.RestaurantsAdp;
import com.cscodetech.eatggy.databinding.ActivitySearchRestorentBinding;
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

public class SearchRestorentActivity extends BaseActivity implements GetResult.MyListener, RestaurantsAdp.RecyclerTouchListener {

    private ActivitySearchRestorentBinding binding;
    private CustPrograssbar custPrograssbar;
    private SessionManager sessionManager;
    private MyAddress myAddress;
    private User user;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySearchRestorentBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        sessionManager = new SessionManager(this);
        custPrograssbar = new CustPrograssbar();
        myAddress = sessionManager.getAddress();
        user = sessionManager.getUserDetails("");

        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        layoutManager.setOrientation(LinearLayoutManager.VERTICAL);
        binding.myRecyclerView.setLayoutManager(layoutManager);
        binding.myRecyclerView.setItemAnimator(new DefaultItemAnimator());

        binding.edSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                if (!binding.edSearch.getText().toString().isEmpty()) {
                    getSearchRestorent(binding.edSearch.getText().toString());
                }
                return true;
            }
            return false;
        });

        binding.imgBack.setOnClickListener(v -> finish());

        binding.imgSearch.setOnClickListener(v -> {
            if (!binding.edSearch.getText().toString().isEmpty()) {
                getSearchRestorent(binding.edSearch.getText().toString());
            }
        });
    }

    private void getSearchRestorent(String keyword) {
        custPrograssbar.prograssCreate(this);

        JSONObject jsonObject = new JSONObject();
        try {
            jsonObject.put("uid", user.getId());
            jsonObject.put("keyword", keyword);
            jsonObject.put("lats", myAddress.getLatMap());
            jsonObject.put("longs", myAddress.getLongMap());
        } catch (Exception e) {
            e.printStackTrace();
        }

        RequestBody bodyRequest = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
        Call<JsonObject> call = APIClient.getInterface().getSearchRestorent(bodyRequest);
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
                RetorentList response = gson.fromJson(result.toString(), RetorentList.class);

                if (response.getRestuarantData().size() != 0) {
                    binding.lvlNotfound.setVisibility(View.GONE);
                    binding.myRecyclerView.setVisibility(View.VISIBLE);
                    RestaurantsAdp adapter = new RestaurantsAdp(this, response.getRestuarantData(), this);
                    binding.myRecyclerView.setAdapter(adapter);
                } else {
                    binding.lvlNotfound.setVisibility(View.VISIBLE);
                    binding.myRecyclerView.setVisibility(View.GONE);
                }
            }

        } catch (Exception e) {
            Log.e("error", "" + e.toString());
        }
    }

    @Override
    public void onRestaurantsItem(String rid, int position) {
        startActivity(new Intent(this, RestaurantsActivity.class).putExtra("rid", rid));
    }
}

package com.cscodetech.foodzippy.activity;

import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.adepter.ProductAdp;
import com.cscodetech.foodzippy.databinding.ActivitySearchProductBinding;
import com.cscodetech.foodzippy.model.SearchP;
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

public class SearchProductActivity extends BaseActivity implements GetResult.MyListener {

    private ActivitySearchProductBinding binding;
    CustPrograssbar custPrograssbar;
    SessionManager sessionManager;

    String rID;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySearchProductBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        custPrograssbar = new CustPrograssbar();
        sessionManager = new SessionManager(this);

        rID = getIntent().getStringExtra("rid");

        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        layoutManager.setOrientation(LinearLayoutManager.VERTICAL);
        binding.myRecyclerView.setLayoutManager(layoutManager);
        binding.myRecyclerView.setItemAnimator(new DefaultItemAnimator());

        binding.edSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                if (!binding.edSearch.getText().toString().isEmpty()) {
                    getSearchList(binding.edSearch.getText().toString());
                }
                return true;
            }
            return false;
        });

        binding.imgBack.setOnClickListener(v -> finish());

        binding.imgSearch.setOnClickListener(v -> {
            if (!binding.edSearch.getText().toString().isEmpty()) {
                getSearchList(binding.edSearch.getText().toString());
            }
        });
    }

    private void getSearchList(String keyword) {
        custPrograssbar.prograssCreate(this);
        JSONObject jsonObject = new JSONObject();
        try {
            jsonObject.put("keyword", keyword);
            jsonObject.put("rid", rID);
        } catch (Exception e) {
            e.printStackTrace();
        }
        RequestBody bodyRequest = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
        Call<JsonObject> call = APIClient.getInterface().getSearchProduct(bodyRequest);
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
                SearchP searchP = gson.fromJson(result.toString(), SearchP.class);
                if (searchP.getResult().equalsIgnoreCase("true")) {
                    if (searchP.getProductSearchData().size() != 0) {
                        binding.lvlNotfound.setVisibility(View.GONE);
                        binding.myRecyclerView.setVisibility(View.VISIBLE);
                        binding.myRecyclerView.setAdapter(new ProductAdp(this, searchP.getProductSearchData(), 1));
                    } else {
                        binding.lvlNotfound.setVisibility(View.VISIBLE);
                        binding.myRecyclerView.setVisibility(View.GONE);
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}

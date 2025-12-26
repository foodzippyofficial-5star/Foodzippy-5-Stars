package com.cscodetech.eatggy.activity;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cscodetech.eatggy.R;
import com.cscodetech.eatggy.adapter.MySubscriptionAdapter;
import com.cscodetech.eatggy.model.User;
import com.cscodetech.eatggy.model.subscription.ActiveSubscription;
import com.cscodetech.eatggy.model.subscription.MySubscriptionResponse;
import com.cscodetech.eatggy.retrofit.APIClient;
import com.cscodetech.eatggy.utiles.SessionManager;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MySubscriptionsActivity extends AppCompatActivity implements MySubscriptionAdapter.OnSubscriptionClickListener {

    private static final String TAG = "MySubscriptionsActivity";

    private RecyclerView recyclerSubscriptions;
    private LinearLayout layoutLoading, layoutEmpty;
    private ImageView imgBack;

    private SessionManager sessionManager;
    private User user;
    private List<ActiveSubscription> subscriptionList = new ArrayList<>();
    private MySubscriptionAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_subscriptions);

        sessionManager = new SessionManager(this);
        user = sessionManager.getUserDetails("");

        initViews();
        setupRecyclerView();
        loadSubscriptions();
    }

    private void initViews() {
        recyclerSubscriptions = findViewById(R.id.recycler_subscriptions);
        layoutLoading = findViewById(R.id.layout_loading);
        layoutEmpty = findViewById(R.id.layout_empty);
        imgBack = findViewById(R.id.img_back);

        imgBack.setOnClickListener(v -> finish());

        findViewById(R.id.btn_browse_plans).setOnClickListener(v -> {
            // Navigate to subscription plans
            finish();
        });
    }

    private void setupRecyclerView() {
        adapter = new MySubscriptionAdapter(this, subscriptionList, this);
        recyclerSubscriptions.setLayoutManager(new LinearLayoutManager(this));
        recyclerSubscriptions.setAdapter(adapter);
    }

    private void loadSubscriptions() {
        if (user == null || user.getId() == null) {
            showEmptyState();
            return;
        }

        showLoading();

        try {
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("user_id", user.getId());

            RequestBody requestBody = RequestBody.create(
                    MediaType.parse("application/json"),
                    jsonObject.toString()
            );

            APIClient.getInterface().getUserSubscriptions(requestBody).enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    hideLoading();
                    
                    if (response.isSuccessful() && response.body() != null) {
                        try {
                            Log.d(TAG, "Response: " + response.body().toString());
                            
                            MySubscriptionResponse subscriptionResponse = new Gson().fromJson(
                                    response.body().toString(),
                                    MySubscriptionResponse.class
                            );

                            if (subscriptionResponse != null && 
                                "1".equals(subscriptionResponse.getResponseCode()) &&
                                subscriptionResponse.getActiveOrders() != null &&
                                !subscriptionResponse.getActiveOrders().isEmpty()) {
                                
                                subscriptionList.clear();
                                subscriptionList.addAll(subscriptionResponse.getActiveOrders());
                                adapter.notifyDataSetChanged();
                                showContent();
                            } else {
                                showEmptyState();
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Parse error: " + e.getMessage());
                            e.printStackTrace();
                            showEmptyState();
                        }
                    } else {
                        showEmptyState();
                    }
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    hideLoading();
                    Log.e(TAG, "API Error: " + t.getMessage());
                    showEmptyState();
                    Toast.makeText(MySubscriptionsActivity.this, 
                            "Failed to load subscriptions", Toast.LENGTH_SHORT).show();
                }
            });
        } catch (Exception e) {
            hideLoading();
            Log.e(TAG, "Error: " + e.getMessage());
            showEmptyState();
        }
    }

    private void showLoading() {
        layoutLoading.setVisibility(View.VISIBLE);
        layoutEmpty.setVisibility(View.GONE);
        recyclerSubscriptions.setVisibility(View.GONE);
    }

    private void hideLoading() {
        layoutLoading.setVisibility(View.GONE);
    }

    private void showEmptyState() {
        layoutEmpty.setVisibility(View.VISIBLE);
        recyclerSubscriptions.setVisibility(View.GONE);
    }

    private void showContent() {
        layoutEmpty.setVisibility(View.GONE);
        recyclerSubscriptions.setVisibility(View.VISIBLE);
    }

    @Override
    public void onSubscriptionClick(ActiveSubscription subscription) {
        Intent intent = new Intent(this, SubscriptionScheduleActivity.class);
        intent.putExtra("subscription", subscription);
        startActivity(intent);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadSubscriptions();
    }
}

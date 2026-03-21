package com.cscodetech.foodzippy.activity;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.adepter.OfferRestaurantAdapter;
import com.cscodetech.foodzippy.model.OfferDetail;
import com.cscodetech.foodzippy.model.OfferRestaurantItem;
import com.cscodetech.foodzippy.model.OfferRestaurantsData;
import com.cscodetech.foodzippy.model.User;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.utiles.SessionManager;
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

public class OfferRestaurantsActivity extends BaseActivity implements OfferRestaurantAdapter.OnRestaurantClickListener {

    private static final String TAG = "OfferRestaurants";

    private ImageView imgBack;
    private TextView txtOfferTitle;
    private ProgressBar progressBar;
    private RecyclerView recyclerRestaurants;
    private LinearLayout layoutEmpty;

    private SessionManager sessionManager;
    private User user;
    private String offerId;
    private String offerTitle;

    private OfferRestaurantAdapter adapter;
    private List<OfferRestaurantItem> restaurantList = new ArrayList<>();
    private String discountText = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_offer_restaurants);

        sessionManager = new SessionManager(this);
        user = sessionManager.getUserDetails("");

        // Get data from Intent
        offerId = getIntent().getStringExtra("offer_id");
        offerTitle = getIntent().getStringExtra("offer_title");

        if (offerId == null || offerId.isEmpty()) {
            Toast.makeText(this, "Invalid offer", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        initViews();
        setupRecyclerView();
        loadOfferRestaurants();
    }

    private void initViews() {
        imgBack = findViewById(R.id.img_back);
        txtOfferTitle = findViewById(R.id.txt_offer_title);
        progressBar = findViewById(R.id.progress_bar);
        recyclerRestaurants = findViewById(R.id.recycler_restaurants);
        layoutEmpty = findViewById(R.id.layout_empty);

        if (offerTitle != null && !offerTitle.isEmpty()) {
            txtOfferTitle.setText(offerTitle);
        }

        imgBack.setOnClickListener(v -> finish());
    }

    private void setupRecyclerView() {
        recyclerRestaurants.setLayoutManager(new LinearLayoutManager(this));
        adapter = new OfferRestaurantAdapter(this, restaurantList, discountText);
        adapter.setOnRestaurantClickListener(this);
        recyclerRestaurants.setAdapter(adapter);
    }

    private void loadOfferRestaurants() {
        // Show progress bar
        progressBar.setVisibility(View.VISIBLE);
        recyclerRestaurants.setVisibility(View.GONE);
        layoutEmpty.setVisibility(View.GONE);

        try {
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("uid", user != null ? user.getId() : "1");
            jsonObject.put("offer_id", offerId);

            Log.d(TAG, "Request: " + jsonObject.toString());

            RequestBody bodyRequest = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
            Call<JsonObject> call = APIClient.getInterface().getOfferRestaurants(bodyRequest);

            call.enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    progressBar.setVisibility(View.GONE);

                    if (response.isSuccessful() && response.body() != null) {
                        try {
                            Log.d(TAG, "Response: " + response.body().toString());

                            Gson gson = new Gson();
                            OfferRestaurantsData data = gson.fromJson(response.body().toString(), OfferRestaurantsData.class);

                            if (data != null && data.getResult() != null && data.getResult().equalsIgnoreCase("true")) {
                                // Update offer details
                                updateOfferDetails(data.getOffer());

                                // Get restaurants
                                List<OfferRestaurantItem> restaurants = data.getRestaurants();

                                if (restaurants != null && !restaurants.isEmpty()) {
                                    Log.d(TAG, "Found " + restaurants.size() + " restaurants");
                                    restaurantList.clear();
                                    restaurantList.addAll(restaurants);
                                    adapter.notifyDataSetChanged();

                                    recyclerRestaurants.setVisibility(View.VISIBLE);
                                    layoutEmpty.setVisibility(View.GONE);
                                } else {
                                    showEmptyState();
                                }
                            } else {
                                String errorMsg = data != null ? data.getResponseMsg() : "Unknown error";
                                Log.e(TAG, "API error: " + errorMsg);
                                Toast.makeText(OfferRestaurantsActivity.this, errorMsg, Toast.LENGTH_SHORT).show();
                                showEmptyState();
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Error parsing response: " + e.getMessage(), e);
                            Toast.makeText(OfferRestaurantsActivity.this, "Error loading restaurants", Toast.LENGTH_SHORT).show();
                            showEmptyState();
                        }
                    } else {
                        Log.e(TAG, "Response unsuccessful: " + response.code());
                        Toast.makeText(OfferRestaurantsActivity.this, "Failed to load restaurants", Toast.LENGTH_SHORT).show();
                        showEmptyState();
                    }
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    progressBar.setVisibility(View.GONE);
                    Log.e(TAG, "API call failed: " + t.getMessage(), t);
                    Toast.makeText(OfferRestaurantsActivity.this, "Network error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                    showEmptyState();
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "Error creating API request: " + e.getMessage(), e);
            progressBar.setVisibility(View.GONE);
            Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            showEmptyState();
        }
    }

    private void updateOfferDetails(OfferDetail offer) {
        if (offer != null) {
            if (offer.getTitle() != null && !offer.getTitle().isEmpty()) {
                txtOfferTitle.setText(offer.getTitle());
            }
            if (offer.getDiscountText() != null && !offer.getDiscountText().isEmpty()) {
                discountText = offer.getDiscountText();
                // Update adapter with new discount text
                adapter = new OfferRestaurantAdapter(this, restaurantList, discountText);
                adapter.setOnRestaurantClickListener(this);
                recyclerRestaurants.setAdapter(adapter);
            }
        }
    }

    private void showEmptyState() {
        recyclerRestaurants.setVisibility(View.GONE);
        layoutEmpty.setVisibility(View.VISIBLE);
    }

    @Override
    public void onRestaurantClick(OfferRestaurantItem restaurant, int position) {
        // Open restaurant details
        Log.d(TAG, "Restaurant clicked: " + restaurant.getRestTitle());
        Intent intent = new Intent(this, RestaurantsActivity.class);
        intent.putExtra("rid", String.valueOf(restaurant.getRestId()));
        startActivity(intent);
    }
}

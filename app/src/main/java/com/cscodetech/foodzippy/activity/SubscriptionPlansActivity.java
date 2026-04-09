package com.cscodetech.foodzippy.activity;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.adapter.SubscriptionPlanAdapter;
import com.cscodetech.foodzippy.model.User;
import com.cscodetech.foodzippy.model.subscription.ActiveSubscription;
import com.cscodetech.foodzippy.model.subscription.MySubscriptionResponse;
import com.cscodetech.foodzippy.model.subscription.SubscriptionPlan;
import com.cscodetech.foodzippy.model.subscription.SubscriptionPlansResponse;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.facebook.shimmer.ShimmerFrameLayout;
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

public class SubscriptionPlansActivity extends AppCompatActivity implements SubscriptionPlanAdapter.OnPlanClickListener {

    private static final String TAG = "SubscriptionPlans";

    private ImageView imgBack, imgRestaurant;
    private TextView txtRestaurantName, txtRestaurantAddress;
    private RecyclerView recyclerPlans;
    private ShimmerFrameLayout shimmerViewContainer;
    private LinearLayout layoutEmpty;

    private SessionManager sessionManager;
    private User user;
    private SubscriptionPlanAdapter planAdapter;
    private List<SubscriptionPlan> planList = new ArrayList<>();
    private List<String> subscribedPlanIds = new ArrayList<>();
    private boolean hasActiveSubscription = false;

    // Restaurant data from intent
    private String restaurantId = "";
    private String restaurantTitle = "";
    private String restaurantImg = "";
    private String restaurantAddress = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_subscription_plans);

        sessionManager = new SessionManager(this);
        user = sessionManager.getUserDetails("");

        // Get restaurant data from intent
        if (getIntent() != null) {
            restaurantId = getIntent().getStringExtra("rest_id");
            restaurantTitle = getIntent().getStringExtra("rest_title");
            restaurantImg = getIntent().getStringExtra("rest_img");
            restaurantAddress = getIntent().getStringExtra("rest_address");

            if (restaurantId == null) restaurantId = "14";
            if (restaurantTitle == null) restaurantTitle = "";
            if (restaurantImg == null) restaurantImg = "";
            if (restaurantAddress == null) restaurantAddress = "";
        }

        initViews();
        setupRecyclerView();
        fetchUserSubscriptions();
    }

    private void initViews() {
        imgBack = findViewById(R.id.img_back);
        imgRestaurant = findViewById(R.id.img_restaurant);
        txtRestaurantName = findViewById(R.id.txt_restaurant_name);
        txtRestaurantAddress = findViewById(R.id.txt_restaurant_address);
        recyclerPlans = findViewById(R.id.recycler_plans);
        shimmerViewContainer = findViewById(R.id.shimmer_view_container);
        layoutEmpty = findViewById(R.id.layout_empty);

        imgBack.setOnClickListener(v -> finish());

        // Set restaurant info
        txtRestaurantName.setText(restaurantTitle);
        txtRestaurantAddress.setText(restaurantAddress);

        if (!restaurantImg.isEmpty()) {
            String imgUrl = restaurantImg;
            if (!imgUrl.startsWith("http")) {
                imgUrl = APIClient.baseUrl + "/" + imgUrl;
            }
            Glide.with(this)
                    .load(imgUrl)
                    .placeholder(R.drawable.placeholder)
                    .into(imgRestaurant);
        }
    }

    private void setupRecyclerView() {
        planAdapter = new SubscriptionPlanAdapter(this, planList, this);
        recyclerPlans.setLayoutManager(new LinearLayoutManager(this));
        recyclerPlans.setAdapter(planAdapter);
    }
    
    private void fetchUserSubscriptions() {
        try {
            hasActiveSubscription = false;
            subscribedPlanIds.clear();

            String userId = "0";
            if (user != null && user.getId() != null) {
                userId = user.getId();
            }
            
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("user_id", userId);
            
            Log.d(TAG, "Fetching user subscriptions for user_id: " + userId);
            
            RequestBody requestBody = RequestBody.create(
                    MediaType.parse("application/json; charset=utf-8"),
                    jsonObject.toString()
            );
            
            APIClient.getInterface().getUserSubscriptions(requestBody).enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    if (response.isSuccessful() && response.body() != null) {
                        try {
                            Log.d(TAG, "User subscriptions response: " + response.body().toString());
                            
                            MySubscriptionResponse subscriptionResponse = new Gson().fromJson(
                                    response.body().toString(),
                                    MySubscriptionResponse.class
                            );
                            
                            if (subscriptionResponse != null &&
                                "true".equalsIgnoreCase(subscriptionResponse.getResult()) &&
                                subscriptionResponse.getActiveOrders() != null) {
                                
                                hasActiveSubscription = !subscriptionResponse.getActiveOrders().isEmpty();
                                for (ActiveSubscription sub : subscriptionResponse.getActiveOrders()) {
                                    if (sub.getSubscriptionId() != null) {
                                        subscribedPlanIds.add(sub.getSubscriptionId());
                                        Log.d(TAG, "User has subscribed to plan ID: " + sub.getSubscriptionId());
                                    }
                                }

                                if (hasActiveSubscription) {
                                    Log.d(TAG, "User already has an active subscription. New purchase disabled.");
                                }
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Error parsing user subscriptions: " + e.getMessage());
                        }
                    }
                    // Always fetch plans after checking subscriptions (even if API fails)
                    fetchSubscriptionPlans();
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    Log.e(TAG, "Failed to fetch user subscriptions: " + t.getMessage());
                    // Continue to fetch plans even if subscription check fails
                    fetchSubscriptionPlans();
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "Error creating user subscriptions request: " + e.getMessage());
            // Continue to fetch plans even if there's an error
            fetchSubscriptionPlans();
        }
    }

    private void fetchSubscriptionPlans() {
        // Show shimmer loading
        shimmerViewContainer.setVisibility(View.VISIBLE);
        shimmerViewContainer.startShimmer();
        recyclerPlans.setVisibility(View.GONE);
        layoutEmpty.setVisibility(View.GONE);

        try {
            JSONObject jsonObject = new JSONObject();

            // Get location with null safety
            String lats = "26.9124";
            String longs = "75.7873";

            try {
                if (sessionManager.getAddress() != null) {
                    lats = sessionManager.getAddress().getLatMap() != null ? sessionManager.getAddress().getLatMap() : "26.9124";
                    longs = sessionManager.getAddress().getLongMap() != null ? sessionManager.getAddress().getLongMap() : "75.7873";
                }
            } catch (Exception e) {
                Log.e(TAG, "Error getting location: " + e.getMessage());
            }

            jsonObject.put("rid", restaurantId);
            jsonObject.put("lats", lats);
            jsonObject.put("longs", longs);

            Log.d(TAG, "API Request: " + jsonObject.toString());

            RequestBody requestBody = RequestBody.create(
                    MediaType.parse("application/json; charset=utf-8"),
                    jsonObject.toString()
            );

            APIClient.getInterface().getSubscriptionPlans(requestBody).enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    // Hide shimmer
                    shimmerViewContainer.stopShimmer();
                    shimmerViewContainer.setVisibility(View.GONE);

                    Log.d(TAG, "API Response: " + (response.body() != null ? response.body().toString() : "null"));

                    if (response.isSuccessful() && response.body() != null) {
                        try {
                            SubscriptionPlansResponse plansResponse = new Gson().fromJson(
                                    response.body().toString(),
                                    SubscriptionPlansResponse.class
                            );

                            if (plansResponse != null && "true".equalsIgnoreCase(plansResponse.getResult())) {
                                if (plansResponse.getSubscriptionPlans() != null && !plansResponse.getSubscriptionPlans().isEmpty()) {
                                    planList.clear();
                                    planList.addAll(plansResponse.getSubscriptionPlans());
                                    
                                    // Mark plans as subscribed if user already has them
                                    for (SubscriptionPlan plan : planList) {
                                        if (hasActiveSubscription || subscribedPlanIds.contains(plan.getPlanId())) {
                                            plan.setSubscribed(true);
                                            Log.d(TAG, "Plan " + plan.getPlanId() + " marked as subscribed");
                                        }
                                    }
                                    
                                    planAdapter.notifyDataSetChanged();

                                    recyclerPlans.setVisibility(View.VISIBLE);
                                    layoutEmpty.setVisibility(View.GONE);
                                } else {
                                    showEmptyState();
                                }
                            } else {
                                showEmptyState();
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Parse error: " + e.getMessage());
                            showEmptyState();
                        }
                    } else {
                        showEmptyState();
                    }
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    // Hide shimmer
                    shimmerViewContainer.stopShimmer();
                    shimmerViewContainer.setVisibility(View.GONE);

                    Log.e(TAG, "API failed: " + t.getMessage());
                    Toast.makeText(SubscriptionPlansActivity.this, "Failed to load subscription plans", Toast.LENGTH_SHORT).show();
                    showEmptyState();
                }
            });

        } catch (Exception e) {
            Log.e(TAG, "Error creating request: " + e.getMessage());
            shimmerViewContainer.stopShimmer();
            shimmerViewContainer.setVisibility(View.GONE);
            showEmptyState();
        }
    }

    private void showEmptyState() {
        recyclerPlans.setVisibility(View.GONE);
        layoutEmpty.setVisibility(View.VISIBLE);
    }

    @Override
    public void onPlanClick(SubscriptionPlan plan) {
        if (hasActiveSubscription) {
            Toast.makeText(this, "You already have an active subscription. You cannot buy another plan right now.", Toast.LENGTH_SHORT).show();
            return;
        }

        // Don't navigate if already subscribed
        if (plan.isSubscribed()) {
            Toast.makeText(this, "You have already subscribed to this plan", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Open plan detail activity
        Intent intent = new Intent(this, SubscriptionPlanDetailActivity.class);
        intent.putExtra("plan", plan);
        intent.putExtra("rest_title", restaurantTitle);
        intent.putExtra("rest_img", restaurantImg);
        intent.putExtra("rest_id", restaurantId);
        startActivity(intent);
    }

    @Override
    public void onBuyClick(SubscriptionPlan plan) {
        if (hasActiveSubscription) {
            Toast.makeText(this, "You already have an active subscription. You cannot buy another plan right now.", Toast.LENGTH_SHORT).show();
            return;
        }

        // Show payment dialog directly
        showPaymentDialog(plan);
    }

    private void showPaymentDialog(SubscriptionPlan plan) {
        // Show date picker first to select subscription start date
        showStartDatePicker(plan);
    }
    
    private void showStartDatePicker(SubscriptionPlan plan) {
        android.app.DatePickerDialog datePickerDialog = new android.app.DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    // Format date as yyyy-MM-dd
                    String selectedDate = String.format(java.util.Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth);
                    
                    // Show payment dialog with selected start date
                    PaymentBottomSheetFragment paymentSheet = PaymentBottomSheetFragment.newInstance(
                            plan.getPlanTitle(),
                            plan.getTotalPriceValue(),
                            "subscription",
                            plan.getPlanId(),
                            restaurantId,
                            selectedDate
                    );
                    paymentSheet.show(getSupportFragmentManager(), "PaymentBottomSheet");
                },
                java.util.Calendar.getInstance().get(java.util.Calendar.YEAR),
                java.util.Calendar.getInstance().get(java.util.Calendar.MONTH),
                java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_MONTH)
        );
        
        // Set minimum date to today
        datePickerDialog.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
        
        // Set title
        datePickerDialog.setTitle("Select Subscription Start Date");
        datePickerDialog.show();
    }
}

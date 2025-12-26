package com.cscodetech.eatggy.activity;

import android.app.AlertDialog;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.widget.NestedScrollView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.cscodetech.eatggy.R;
import com.cscodetech.eatggy.adapter.DailyMealAdapter;
import com.cscodetech.eatggy.model.User;
import com.cscodetech.eatggy.model.subscription.ActiveSubscription;
import com.cscodetech.eatggy.model.subscription.DailyMeal;
import com.cscodetech.eatggy.model.subscription.MySubscriptionResponse;
import com.cscodetech.eatggy.retrofit.APIClient;
import com.cscodetech.eatggy.utiles.SessionManager;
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

public class SubscriptionScheduleActivity extends AppCompatActivity implements DailyMealAdapter.OnSkipMealListener {

    private static final String TAG = "SubscriptionSchedule";

    private ImageView imgBack, imgRestaurant, imgTodayMeal, imgTodayVeg;
    private TextView txtHeaderTitle, txtOrderId, txtPlanTitle, txtRestaurantName, txtPlanDays;
    private TextView txtDaysRemaining, txtCompleted, txtUpcoming, txtHolidays;
    private TextView txtStartDate, txtEndDate;
    private TextView txtTodayMealTitle, txtTodayDate, txtTodayStatus;
    private CardView cardTodayMeal;
    private RecyclerView recyclerSchedule;
    private View progressLoading;
    private ShimmerFrameLayout shimmerLayout;
    private NestedScrollView nestedScrollContent;

    private SessionManager sessionManager;
    private User user;
    private ActiveSubscription subscription;
    private String orderId;
    private List<DailyMeal> dailyMealList = new ArrayList<>();
    private DailyMealAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_subscription_schedule);

        sessionManager = new SessionManager(this);
        user = sessionManager.getUserDetails("");

        // Get order ID from intent
        orderId = getIntent().getStringExtra("order_id");
        subscription = (ActiveSubscription) getIntent().getSerializableExtra("subscription");

        initViews();
        setupRecyclerView();
        
        // Fetch fresh data from API
        fetchSubscriptionDetails();
    }

    private void initViews() {
        imgBack = findViewById(R.id.img_back);
        imgRestaurant = findViewById(R.id.img_restaurant);
        txtHeaderTitle = findViewById(R.id.txt_header_title);
        txtOrderId = findViewById(R.id.txt_order_id);
        txtPlanTitle = findViewById(R.id.txt_plan_title);
        txtRestaurantName = findViewById(R.id.txt_restaurant_name);
        txtPlanDays = findViewById(R.id.txt_plan_days);
        txtDaysRemaining = findViewById(R.id.txt_days_remaining);
        txtCompleted = findViewById(R.id.txt_completed);
        txtUpcoming = findViewById(R.id.txt_upcoming);
        txtHolidays = findViewById(R.id.txt_holidays);
        txtStartDate = findViewById(R.id.txt_start_date);
        txtEndDate = findViewById(R.id.txt_end_date);
        cardTodayMeal = findViewById(R.id.card_today_meal);
        txtTodayMealTitle = findViewById(R.id.txt_today_meal_title);
        txtTodayDate = findViewById(R.id.txt_today_date);
        txtTodayStatus = findViewById(R.id.txt_today_status);
        imgTodayMeal = findViewById(R.id.img_today_meal);
        imgTodayVeg = findViewById(R.id.img_today_veg);
        recyclerSchedule = findViewById(R.id.recycler_schedule);
        shimmerLayout = findViewById(R.id.shimmer_layout);
        nestedScrollContent = findViewById(R.id.nested_scroll_content);

        imgBack.setOnClickListener(v -> finish());
    }

    private void setupRecyclerView() {
        adapter = new DailyMealAdapter(this, dailyMealList, this);
        recyclerSchedule.setLayoutManager(new LinearLayoutManager(this));
        recyclerSchedule.setNestedScrollingEnabled(false);
        recyclerSchedule.setHasFixedSize(false);
        recyclerSchedule.setAdapter(adapter);
    }
    
    private void fetchSubscriptionDetails() {
        // Show shimmer and hide content
        showLoading(true);
        
        try {
            String userId = "0";
            if (user != null && user.getId() != null) {
                userId = user.getId();
            }
            
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("user_id", userId);
            
            // If we have order_id, add it to get specific subscription
            if (orderId != null && !orderId.isEmpty()) {
                jsonObject.put("order_id", orderId);
            } else if (subscription != null && subscription.getOrderId() != null) {
                jsonObject.put("order_id", subscription.getOrderId());
            }
            
            Log.d(TAG, "Fetching subscription with request: " + jsonObject.toString());
            
            RequestBody requestBody = RequestBody.create(
                    MediaType.parse("application/json; charset=utf-8"),
                    jsonObject.toString()
            );
            
            APIClient.getInterface().getUserSubscriptions(requestBody).enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    showLoading(false);
                    
                    if (response.isSuccessful() && response.body() != null) {
                        try {
                            Log.d(TAG, "API Response: " + response.body().toString());
                            
                            MySubscriptionResponse subscriptionResponse = new Gson().fromJson(
                                    response.body().toString(),
                                    MySubscriptionResponse.class
                            );
                            
                            if (subscriptionResponse != null && 
                                "true".equalsIgnoreCase(subscriptionResponse.getResult()) &&
                                subscriptionResponse.getActiveOrders() != null &&
                                !subscriptionResponse.getActiveOrders().isEmpty()) {
                                
                                // Find matching subscription by order_id or use first one
                                ActiveSubscription foundSubscription = null;
                                String targetOrderId = orderId != null ? orderId : 
                                        (subscription != null ? subscription.getOrderId() : null);
                                
                                for (ActiveSubscription sub : subscriptionResponse.getActiveOrders()) {
                                    if (targetOrderId != null && targetOrderId.equals(sub.getOrderId())) {
                                        foundSubscription = sub;
                                        break;
                                    }
                                }
                                
                                // If not found by ID, use first one
                                if (foundSubscription == null) {
                                    foundSubscription = subscriptionResponse.getActiveOrders().get(0);
                                }
                                
                                subscription = foundSubscription;
                                
                                // Log daily schedule count
                                if (subscription.getDailySchedule() != null) {
                                    Log.d(TAG, "Daily schedule items from API: " + subscription.getDailySchedule().size());
                                }
                                
                                populateData();
                            } else {
                                // Fallback to passed subscription if API fails
                                if (subscription != null) {
                                    populateData();
                                } else {
                                    Toast.makeText(SubscriptionScheduleActivity.this, 
                                            "Failed to load subscription details", Toast.LENGTH_SHORT).show();
                                    finish();
                                }
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Parse error: " + e.getMessage());
                            e.printStackTrace();
                            if (subscription != null) {
                                populateData();
                            }
                        }
                    } else {
                        if (subscription != null) {
                            populateData();
                        }
                    }
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    showLoading(false);
                    
                    Log.e(TAG, "API failed: " + t.getMessage());
                    // Fallback to passed subscription
                    if (subscription != null) {
                        populateData();
                    } else {
                        Toast.makeText(SubscriptionScheduleActivity.this, 
                                "Network error", Toast.LENGTH_SHORT).show();
                        finish();
                    }
                }
            });
        } catch (Exception e) {
            showLoading(false);
            
            Log.e(TAG, "Error: " + e.getMessage());
            if (subscription != null) {
                populateData();
            }
        }
    }

    private void populateData() {
        if (subscription == null) {
            Toast.makeText(this, "No subscription data", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        
        // Header
        txtHeaderTitle.setText(subscription.getPlanTitle());
        txtOrderId.setText("#" + subscription.getOrderId());

        // Plan info
        txtPlanTitle.setText(subscription.getPlanTitle());
        txtPlanDays.setText(subscription.getPlanDays() + " Days Plan");

        // Restaurant info
        if (subscription.getRestaurant() != null) {
            txtRestaurantName.setText(subscription.getRestaurant().getName());
            
            String imageUrl = subscription.getRestaurant().getImage();
            if (imageUrl != null && !imageUrl.isEmpty()) {
                if (!imageUrl.startsWith("http")) {
                    // Add leading slash if missing
                    if (!imageUrl.startsWith("/")) {
                        imageUrl = "/" + imageUrl;
                    }
                    imageUrl = APIClient.baseUrl + imageUrl;
                }
                Glide.with(this)
                        .load(imageUrl)
                        .placeholder(R.drawable.placeholder)
                        .error(R.drawable.placeholder)
                        .into(imgRestaurant);
            }
        }

        // Stats
        txtDaysRemaining.setText(String.valueOf(subscription.getDaysRemaining()));
        
        if (subscription.getStatistics() != null) {
            txtCompleted.setText(String.valueOf(subscription.getStatistics().getCompletedDeliveries()));
            txtUpcoming.setText(String.valueOf(subscription.getStatistics().getUpcomingDeliveries()));
            txtHolidays.setText(String.valueOf(subscription.getStatistics().getHolidayDeliveries()));
        }

        // Dates
        txtStartDate.setText(subscription.getStartDateFormatted() != null ? 
                subscription.getStartDateFormatted() : subscription.getStartDate());
        txtEndDate.setText(subscription.getEndDateFormatted() != null ? 
                subscription.getEndDateFormatted() : subscription.getEndDate());

        // Today's meal
        if (subscription.getTodayDelivery() != null) {
            cardTodayMeal.setVisibility(View.VISIBLE);
            DailyMeal today = subscription.getTodayDelivery();
            
            txtTodayMealTitle.setText(today.getItemTitle());
            txtTodayDate.setText(today.getDayName() + ", " + today.getDateFormatted());
            
            String status = today.getStatus();
            if (status != null) {
                txtTodayStatus.setText(capitalizeFirst(status));
                if ("delivered".equalsIgnoreCase(status)) {
                    txtTodayStatus.setBackgroundResource(R.drawable.badge_bg_green);
                } else if ("holiday".equalsIgnoreCase(status)) {
                    txtTodayStatus.setBackgroundResource(R.drawable.badge_holiday);
                } else {
                    txtTodayStatus.setBackgroundResource(R.drawable.badge_scheduled);
                }
            }

            // Veg indicator
            if (today.isVeg()) {
                imgTodayVeg.setColorFilter(getResources().getColor(android.R.color.holo_green_dark));
            } else {
                imgTodayVeg.setColorFilter(getResources().getColor(android.R.color.holo_red_dark));
            }

            String mealImg = today.getItemImg();
            if (mealImg != null && !mealImg.isEmpty()) {
                if (!mealImg.startsWith("http")) {
                    // Add leading slash if missing
                    if (!mealImg.startsWith("/")) {
                        mealImg = "/" + mealImg;
                    }
                    mealImg = APIClient.baseUrl + mealImg;
                }
                Glide.with(this)
                        .load(mealImg)
                        .placeholder(R.drawable.hotel_menu)
                        .error(R.drawable.hotel_menu)
                        .into(imgTodayMeal);
            }
        } else {
            cardTodayMeal.setVisibility(View.GONE);
        }

        // Daily schedule
        if (subscription.getDailySchedule() != null && !subscription.getDailySchedule().isEmpty()) {
            dailyMealList.clear();
            dailyMealList.addAll(subscription.getDailySchedule());
            Log.d(TAG, "Total schedule items loaded: " + dailyMealList.size());
            adapter.notifyDataSetChanged();
        } else {
            Log.d(TAG, "No daily schedule data available");
        }
    }

    private String capitalizeFirst(String str) {
        if (str == null || str.isEmpty()) return str;
        return str.substring(0, 1).toUpperCase() + str.substring(1).toLowerCase();
    }

    @Override
    public void onSkipMeal(DailyMeal meal, int position) {
        // Create dialog with EditText for reason input
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Skip Meal");
        builder.setMessage("Please provide a reason for skipping the meal on " + meal.getDateFormatted());
        
        // Create EditText for reason input
        final EditText input = new EditText(this);
        input.setHint("Enter reason (e.g., Family function)");
        input.setPadding(50, 20, 50, 20);
        builder.setView(input);
        
        builder.setPositiveButton("Submit", (dialog, which) -> {
            String reason = input.getText().toString().trim();
            if (reason.isEmpty()) {
                Toast.makeText(this, "Please enter a reason", Toast.LENGTH_SHORT).show();
                return;
            }
            requestHolidayApi(meal, position, reason);
        });
        
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void requestHolidayApi(DailyMeal meal, int position, String reason) {
        try {
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("order_id", subscription.getOrderId());
            jsonObject.put("user_id", user.getId());
            jsonObject.put("requested_date", meal.getDeliveryDate()); // Format: 2025-12-29
            jsonObject.put("reason", reason);

            Log.d(TAG, "Request holiday body: " + jsonObject.toString());

            RequestBody requestBody = RequestBody.create(
                    MediaType.parse("application/json; charset=utf-8"),
                    jsonObject.toString()
            );

            APIClient.getInterface().requestHoliday(requestBody).enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    if (response.isSuccessful() && response.body() != null) {
                        try {
                            Log.d(TAG, "Request holiday response: " + response.body().toString());
                            
                            String result = response.body().has("result") ? 
                                    response.body().get("result").getAsString() : "";
                            String responseMsg = response.body().has("ResponseMsg") ? 
                                    response.body().get("ResponseMsg").getAsString() : "";
                            
                            if ("true".equalsIgnoreCase(result) || "1".equals(result)) {
                                // Update local data
                                meal.setHoliday(true);
                                meal.setStatus("holiday");
                                adapter.notifyItemChanged(position);
                                
                                String message = !responseMsg.isEmpty() ? responseMsg : "Holiday request submitted successfully!";
                                Toast.makeText(SubscriptionScheduleActivity.this, message, Toast.LENGTH_SHORT).show();
                            } else {
                                String msg = !responseMsg.isEmpty() ? responseMsg : "Failed to request holiday";
                                Toast.makeText(SubscriptionScheduleActivity.this, msg, Toast.LENGTH_SHORT).show();
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Parse error: " + e.getMessage());
                            Toast.makeText(SubscriptionScheduleActivity.this, 
                                    "Error processing response", Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        Toast.makeText(SubscriptionScheduleActivity.this, 
                                "Failed to request holiday", Toast.LENGTH_SHORT).show();
                    }
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    Log.e(TAG, "API Error: " + t.getMessage());
                    Toast.makeText(SubscriptionScheduleActivity.this, 
                            "Network error. Please try again.", Toast.LENGTH_SHORT).show();
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "Error: " + e.getMessage());
            Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
    
    private void showLoading(boolean show) {
        if (show) {
            shimmerLayout.setVisibility(View.VISIBLE);
            shimmerLayout.startShimmer();
            nestedScrollContent.setVisibility(View.GONE);
        } else {
            shimmerLayout.stopShimmer();
            shimmerLayout.setVisibility(View.GONE);
            nestedScrollContent.setVisibility(View.VISIBLE);
        }
    }
}

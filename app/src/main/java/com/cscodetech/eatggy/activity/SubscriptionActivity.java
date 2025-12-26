package com.cscodetech.eatggy.activity;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.cscodetech.eatggy.R;
import com.cscodetech.eatggy.adepter.ServiceRestaurantAdapter;
import com.cscodetech.eatggy.databinding.ActivitySubscriptionBinding;
import com.cscodetech.eatggy.model.Home;
import com.cscodetech.eatggy.model.RestuarantDataItem;
import com.cscodetech.eatggy.model.ServicesBannerDatum;
import com.cscodetech.eatggy.model.subscription.ActiveSubscription;
import com.cscodetech.eatggy.model.subscription.MySubscriptionResponse;
import com.cscodetech.eatggy.retrofit.APIClient;
import com.cscodetech.eatggy.retrofit.UserService;
import com.cscodetech.eatggy.utiles.BannerHelper;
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

public class SubscriptionActivity extends AppCompatActivity {

    private static final String TAG = "SubscriptionActivity";
    private ActivitySubscriptionBinding binding;
    private TextView selectedMealTab;
    private TextView selectedFoodTab;
    private BannerHelper bannerHelper;
    private SessionManager sessionManager;
    private ServiceRestaurantAdapter restaurantAdapter;
    private List<RestuarantDataItem> restaurantList = new ArrayList<>();
    private ActiveSubscription currentSubscription;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySubscriptionBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        sessionManager = new SessionManager(this);

        // Back button
        binding.imgBack.setOnClickListener(v -> finish());
        binding.imgBackOverlay.setOnClickListener(v -> finish());
        
        // Initialize banner helper and fetch banner
        bannerHelper = new BannerHelper(this);
        fetchSubscriptionBanner();

        // Subscription card click - opens detail screen with subscription data
        binding.cardSubscription.setOnClickListener(v -> {
            if (currentSubscription != null) {
                Intent intent = new Intent(SubscriptionActivity.this, SubscriptionScheduleActivity.class);
                intent.putExtra("subscription", currentSubscription);
                intent.putExtra("order_id", currentSubscription.getOrderId());
                startActivity(intent);
            }
        });

        // Horizontal meal cards click -> open detail screen
        try {
            binding.cardMeal1.setOnClickListener(v -> {
                startActivity(new Intent(SubscriptionActivity.this, SubscriptionDetailActivity.class));
            });
        } catch (Exception ignored) {}

        try {
            binding.cardMeal2.setOnClickListener(v -> {
                startActivity(new Intent(SubscriptionActivity.this,SubscriptionDetailActivity.class));
            });
        } catch (Exception ignored) {}

        // Setup meal tabs (Breakfast, Lunch, Dinner in subscription card)
        setupMealTabs();

        // Setup food filter tabs (All, Breakfast, Lunch, Dinner)
        setupFoodTabs();
        
        // Setup RecyclerView and fetch data
        setupRecyclerView();
        fetchRestaurantData();
        
        // Fetch user's subscriptions
        fetchUserSubscriptions();
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        // Refresh subscriptions when returning to screen
        fetchUserSubscriptions();
    }
    
    private void fetchUserSubscriptions() {
        try {
            String userId = "0";
            if (sessionManager.getUserDetails(SessionManager.user) != null) {
                String tempId = sessionManager.getUserDetails(SessionManager.user).getId();
                userId = (tempId != null && !tempId.isEmpty()) ? tempId : "0";
            }
            
            if ("0".equals(userId)) {
                // User not logged in, hide subscription section
                binding.mySubscriptionsSection.setVisibility(View.GONE);
                return;
            }
            
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("user_id", userId);
            
            RequestBody requestBody = RequestBody.create(
                    MediaType.parse("application/json; charset=utf-8"),
                    jsonObject.toString()
            );
            
            UserService userService = APIClient.getInterface();
            userService.getUserSubscriptions(requestBody).enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    if (response.isSuccessful() && response.body() != null) {
                        try {
                            MySubscriptionResponse subscriptionResponse = new Gson().fromJson(
                                    response.body().toString(),
                                    MySubscriptionResponse.class
                            );
                            
                            if (subscriptionResponse != null && 
                                "true".equalsIgnoreCase(subscriptionResponse.getResult()) && 
                                subscriptionResponse.getActiveOrders() != null &&
                                !subscriptionResponse.getActiveOrders().isEmpty()) {
                                
                                // Show the first active subscription
                                currentSubscription = subscriptionResponse.getActiveOrders().get(0);
                                displaySubscription(currentSubscription);
                                binding.mySubscriptionsSection.setVisibility(View.VISIBLE);
                            } else {
                                // No active subscriptions
                                binding.mySubscriptionsSection.setVisibility(View.GONE);
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Parse error: " + e.getMessage());
                            binding.mySubscriptionsSection.setVisibility(View.GONE);
                        }
                    } else {
                        binding.mySubscriptionsSection.setVisibility(View.GONE);
                    }
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    Log.e(TAG, "Subscription API failed: " + t.getMessage());
                    binding.mySubscriptionsSection.setVisibility(View.GONE);
                }
            });
            
        } catch (Exception e) {
            Log.e(TAG, "Error fetching subscriptions: " + e.getMessage());
            binding.mySubscriptionsSection.setVisibility(View.GONE);
        }
    }
    
    private void displaySubscription(ActiveSubscription subscription) {
        // Plan title
        binding.txtPlanTitle.setText(subscription.getPlanTitle() != null ? 
                subscription.getPlanTitle() : "Subscription Plan");
        
        // Restaurant name
        if (subscription.getRestaurant() != null && subscription.getRestaurant().getName() != null) {
            binding.txtRestaurantName.setText(subscription.getRestaurant().getName());
        } else {
            binding.txtRestaurantName.setVisibility(View.GONE);
        }
        
        // Status badge
        String status = subscription.getStatus();
        if (status != null) {
            binding.txtSubscriptionStatus.setText(capitalizeFirst(status));
            if ("active".equalsIgnoreCase(status)) {
                binding.txtSubscriptionStatus.setBackgroundResource(R.drawable.badge_bg_green);
            } else if ("expired".equalsIgnoreCase(status)) {
                binding.txtSubscriptionStatus.setBackgroundResource(R.drawable.badge_holiday);
            } else {
                binding.txtSubscriptionStatus.setBackgroundResource(R.drawable.badge_scheduled);
            }
        }
        
        // Dates
        binding.txtStartDate.setText(subscription.getStartDateFormatted() != null ? 
                subscription.getStartDateFormatted() : subscription.getStartDate());
        binding.txtEndDate.setText(subscription.getEndDateFormatted() != null ? 
                subscription.getEndDateFormatted() : subscription.getEndDate());
        
        // Days remaining
        binding.txtDaysRemaining.setText(subscription.getDaysRemaining() + " days");
        
        // Completed deliveries
        if (subscription.getStatistics() != null) {
            binding.txtCompletedDeliveries.setText(
                    subscription.getStatistics().getCompletedDeliveries() + " deliveries");
        } else {
            binding.txtCompletedDeliveries.setText("0 deliveries");
        }
        
        // Next delivery info
        if (subscription.getNextDelivery() != null) {
            String nextDate = subscription.getNextDelivery().getDateFormatted();
            String dayName = subscription.getNextDelivery().getDayName();
            if (subscription.getNextDelivery().isToday()) {
                binding.txtNextDelivery.setText("Today");
            } else if (dayName != null && nextDate != null) {
                binding.txtNextDelivery.setText(dayName + ", " + nextDate);
            } else if (nextDate != null) {
                binding.txtNextDelivery.setText(nextDate);
            }
        } else if (subscription.getTodayDelivery() != null) {
            binding.txtNextDelivery.setText("Today");
        } else {
            binding.txtNextDelivery.setText("Check schedule");
        }
    }
    
    private String capitalizeFirst(String str) {
        if (str == null || str.isEmpty()) return str;
        return str.substring(0, 1).toUpperCase() + str.substring(1).toLowerCase();
    }
    
    private void setupRecyclerView() {
        restaurantAdapter = new ServiceRestaurantAdapter(this, restaurantList, restaurant -> {
            // Navigate to SubscriptionPlansActivity to show all plans for this restaurant
            Intent intent = new Intent(SubscriptionActivity.this, SubscriptionPlansActivity.class);
            intent.putExtra("rest_id", restaurant.getRestId());
            intent.putExtra("rest_title", restaurant.getRestTitle());
            intent.putExtra("rest_img", restaurant.getRestImg());
            intent.putExtra("rest_address", restaurant.getRestFullAddress());
            startActivity(intent);
        });
        
        binding.recyclerRestaurants.setLayoutManager(new LinearLayoutManager(this));
        binding.recyclerRestaurants.setAdapter(restaurantAdapter);
        binding.recyclerRestaurants.setNestedScrollingEnabled(false);
    }
    
    private void fetchRestaurantData() {
        // Show shimmer loading
        binding.shimmerViewContainer.setVisibility(View.VISIBLE);
        binding.shimmerViewContainer.startShimmer();
        binding.recyclerRestaurants.setVisibility(View.GONE);
        
        try {
            JSONObject jsonObject = new JSONObject();
            
            // Get user details with null safety
            String uid = "0";
            String lats = "26.9124";
            String longs = "75.7873";
            
            try {
                if (sessionManager.getUserDetails(SessionManager.user) != null) {
                    String tempId = sessionManager.getUserDetails(SessionManager.user).getId();
                    uid = (tempId != null && !tempId.isEmpty()) ? tempId : "0";
                }
                if (sessionManager.getAddress() != null) {
                    lats = sessionManager.getAddress().getLatMap() != null ? sessionManager.getAddress().getLatMap() : "26.9124";
                    longs = sessionManager.getAddress().getLongMap() != null ? sessionManager.getAddress().getLongMap() : "75.7873";
                }
            } catch (Exception e) {
                Log.e(TAG, "Error getting user data: " + e.getMessage());
            }
            
            jsonObject.put("uid", uid);
            jsonObject.put("lats", lats);
            jsonObject.put("longs", longs);
            jsonObject.put("service_type", "Subscription");
            
            Log.d(TAG, "API Request: " + jsonObject.toString());
            
            RequestBody requestBody = RequestBody.create(
                    MediaType.parse("application/json; charset=utf-8"),
                    jsonObject.toString()
            );
            
            UserService userService = APIClient.getInterface();
            userService.getHome(requestBody).enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    // Hide shimmer
                    binding.shimmerViewContainer.stopShimmer();
                    binding.shimmerViewContainer.setVisibility(View.GONE);
                    binding.recyclerRestaurants.setVisibility(View.VISIBLE);
                    
                    if (response.isSuccessful() && response.body() != null) {
                        try {
                            Home home = new Gson().fromJson(
                                    response.body().toString(), 
                                    Home.class
                            );
                            
                            if (home != null && "true".equalsIgnoreCase(home.getResult())) {
                                if (home.getResultData() != null && 
                                    home.getResultData().getRestuarantData() != null) {
                                    
                                    restaurantList.clear();
                                    restaurantList.addAll(home.getResultData().getRestuarantData());
                                    restaurantAdapter.notifyDataSetChanged();
                                    
                                    if (restaurantList.isEmpty()) {
                                        binding.txtNoRestaurants.setVisibility(View.VISIBLE);
                                    } else {
                                        binding.txtNoRestaurants.setVisibility(View.GONE);
                                    }
                                }
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Parse error: " + e.getMessage());
                        }
                    }
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    // Hide shimmer
                    binding.shimmerViewContainer.stopShimmer();
                    binding.shimmerViewContainer.setVisibility(View.GONE);
                    binding.recyclerRestaurants.setVisibility(View.VISIBLE);
                    
                    Log.e(TAG, "API failed: " + t.getMessage());
                    Toast.makeText(SubscriptionActivity.this, "Failed to load restaurants", Toast.LENGTH_SHORT).show();
                }
            });
            
        } catch (Exception e) {
            Log.e(TAG, "Error creating request: " + e.getMessage());
        }
    }
    
    private void fetchSubscriptionBanner() {
        bannerHelper.fetchBanner("Subcription", new BannerHelper.BannerLoadCallback() {
            @Override
            public void onBannerLoaded(ServicesBannerDatum banner) {
                Log.d(TAG, "Banner loaded: " + banner.getImg());
                // Hide default header and show banner
                binding.defaultHeader.setVisibility(View.GONE);
                binding.imgBackOverlay.setVisibility(View.VISIBLE);
                
                // Display the banner - supports mp4, gif, png
                BannerHelper.displayBanner(SubscriptionActivity.this, banner, 
                    binding.imgBanner, binding.videoBanner);
            }

            @Override
            public void onBannerFailed(String error) {
                Log.e(TAG, "Banner failed: " + error);
                // Keep default header visible
                binding.defaultHeader.setVisibility(View.VISIBLE);
            }
        });
    }

    private void setupMealTabs() {
        View.OnClickListener mealTabListener = v -> {
            if (selectedMealTab != null) {
                selectedMealTab.setBackgroundColor(getResources().getColor(android.R.color.transparent));
                selectedMealTab.setTextColor(getResources().getColor(android.R.color.black));
            }
            selectedMealTab = (TextView) v;
            selectedMealTab.setBackgroundColor(getResources().getColor(android.R.color.white));
            selectedMealTab.setTextColor(getResources().getColor(android.R.color.black));
        };

        binding.tabBreakfast.setOnClickListener(mealTabListener);
        binding.tabLunch.setOnClickListener(mealTabListener);
        binding.tabDinner.setOnClickListener(mealTabListener);

        // Set Breakfast as default
        binding.tabBreakfast.performClick();
    }

    private void setupFoodTabs() {
        View.OnClickListener foodTabListener = v -> {
            if (selectedFoodTab != null) {
                selectedFoodTab.setBackgroundResource(android.R.color.transparent);
                selectedFoodTab.setTextColor(getResources().getColor(android.R.color.black));
            }
            selectedFoodTab = (TextView) v;
            selectedFoodTab.setBackgroundColor(getResources().getColor(android.R.color.holo_red_light));
            selectedFoodTab.setTextColor(getResources().getColor(android.R.color.white));
        };

        binding.chipAll.setOnClickListener(foodTabListener);
        binding.chipBreakfast.setOnClickListener(foodTabListener);
        binding.chipLunch.setOnClickListener(foodTabListener);
        binding.chipDinner.setOnClickListener(foodTabListener);

        // Set All as default
        binding.chipAll.performClick();
    }
}

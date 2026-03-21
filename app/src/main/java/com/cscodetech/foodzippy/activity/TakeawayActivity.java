package com.cscodetech.foodzippy.activity;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.adepter.ServiceRestaurantAdapter;
import com.cscodetech.foodzippy.databinding.ActivityTakeawayBinding;
import com.cscodetech.foodzippy.model.Home;
import com.cscodetech.foodzippy.model.RestuarantDataItem;
import com.cscodetech.foodzippy.model.ServicesBannerDatum;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.retrofit.UserService;
import com.cscodetech.foodzippy.utiles.BannerHelper;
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

public class TakeawayActivity extends AppCompatActivity {

    private static final String TAG = "TakeawayActivity";
    private ActivityTakeawayBinding binding;
    private boolean isNearbySelected = true;
    private boolean isOpenNowSelected = false;
    private boolean isFastPickupSelected = false;
    private boolean isVegOnly = false;
    private BannerHelper bannerHelper;
    private SessionManager sessionManager;
    private ServiceRestaurantAdapter restaurantAdapter;
    private List<RestuarantDataItem> restaurantList = new ArrayList<>();
    private List<RestuarantDataItem> allRestaurantList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityTakeawayBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        sessionManager = new SessionManager(this);

        binding.imgBack.setOnClickListener(v -> finish());
        binding.imgBackOverlay.setOnClickListener(v -> finish());
        
        // Initialize banner helper and fetch banner
        bannerHelper = new BannerHelper(this);
        fetchTakeawayBanner();
        
        setupFilterChips();
        setupVegToggle();
        setupRecyclerView();
        
        // Fetch restaurant data from API
        fetchRestaurantData();
    }
    
    private void setupVegToggle() {
        binding.switchVeg.setOnCheckedChangeListener((buttonView, isChecked) -> {
            isVegOnly = isChecked;
            filterRestaurants();
        });
    }
    
    private void setupRecyclerView() {
        restaurantAdapter = new ServiceRestaurantAdapter(this, restaurantList, restaurant -> {
            Intent intent = new Intent(TakeawayActivity.this, TakeawayDetailActivity.class);
            intent.putExtra("rest_id", restaurant.getRestId());
            intent.putExtra("rest_title", restaurant.getRestTitle());
            intent.putExtra("rest_img", restaurant.getRestImg());
            intent.putExtra("rest_rating", restaurant.getRestRating());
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
            jsonObject.put("service_type", "Take-Away");
            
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
                                    
                                    allRestaurantList.clear();
                                    allRestaurantList.addAll(home.getResultData().getRestuarantData());
                                    
                                    filterRestaurants();
                                    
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
                    Toast.makeText(TakeawayActivity.this, "Failed to load restaurants", Toast.LENGTH_SHORT).show();
                }
            });
            
        } catch (Exception e) {
            Log.e(TAG, "Error creating request: " + e.getMessage());
        }
    }
    
    private void fetchTakeawayBanner() {
        bannerHelper.fetchBanner("Take-Away", new BannerHelper.BannerLoadCallback() {
            @Override
            public void onBannerLoaded(ServicesBannerDatum banner) {
                Log.d(TAG, "Banner loaded: " + banner.getImg());
                // Hide default header and show banner
                binding.defaultHeader.setVisibility(View.GONE);
                binding.imgBackOverlay.setVisibility(View.VISIBLE);
                
                // Display the banner - supports mp4, gif, png
                BannerHelper.displayBanner(TakeawayActivity.this, banner, 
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

    private void setupFilterChips() {
        binding.chipNearby.setOnClickListener(v -> {
            isNearbySelected = !isNearbySelected;
            updateChipStyle(binding.chipNearby, isNearbySelected);
        });

        binding.chipOpenNow.setOnClickListener(v -> {
            isOpenNowSelected = !isOpenNowSelected;
            updateChipStyle(binding.chipOpenNow, isOpenNowSelected);
        });

        binding.chipFastPickup.setOnClickListener(v -> {
            isFastPickupSelected = !isFastPickupSelected;
            updateChipStyle(binding.chipFastPickup, isFastPickupSelected);
        });
    }

    private void updateChipStyle(TextView chip, boolean isSelected) {
        if (isSelected) {
            chip.setBackgroundResource(R.drawable.rounded_red_bg);
            chip.setTextColor(Color.WHITE);
        } else {
            chip.setBackgroundResource(R.drawable.search_bg);
            chip.setTextColor(Color.BLACK);
        }
    }
    
    private void filterRestaurants() {
        restaurantList.clear();
        
        if (isVegOnly) {
            // Filter only veg restaurants (restIsVeg == 1)
            for (RestuarantDataItem restaurant : allRestaurantList) {
                if (restaurant.getRestIsVeg() == 1) {
                    restaurantList.add(restaurant);
                }
            }
        } else {
            // Show all restaurants
            restaurantList.addAll(allRestaurantList);
        }
        
        restaurantAdapter.notifyDataSetChanged();
        
        // Update visibility of no restaurants message
        if (restaurantList.isEmpty()) {
            binding.txtNoRestaurants.setVisibility(View.VISIBLE);
            binding.txtNoRestaurants.setText(isVegOnly ? 
                "No vegetarian restaurants available" : 
                "No restaurants available nearby");
        } else {
            binding.txtNoRestaurants.setVisibility(View.GONE);
        }
    }
}

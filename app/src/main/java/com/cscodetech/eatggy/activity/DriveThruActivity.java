package com.cscodetech.eatggy.activity;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.cscodetech.eatggy.R;
import com.cscodetech.eatggy.adepter.ServiceRestaurantAdapter;
import com.cscodetech.eatggy.databinding.ActivityDriveThruBinding;
import com.cscodetech.eatggy.model.Home;
import com.cscodetech.eatggy.model.RestuarantDataItem;
import com.cscodetech.eatggy.model.ServicesBannerDatum;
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

public class DriveThruActivity extends AppCompatActivity {

    private static final String TAG = "DriveThruActivity";
    private ActivityDriveThruBinding binding;
    private boolean isNearbySelected = true;
    private boolean isOpenNowSelected = false;
    private boolean isFastPickupSelected = false;
    private boolean isRating40Selected = false;
    private BannerHelper bannerHelper;
    private SessionManager sessionManager;
    private ServiceRestaurantAdapter restaurantAdapter;
    private List<RestuarantDataItem> restaurantList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityDriveThruBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        sessionManager = new SessionManager(this);

        setupUI();
        
        // Initialize banner helper and fetch banner
        bannerHelper = new BannerHelper(this);
        fetchDriveThruBanner();
        
        setupFilterChips();
        setupRecyclerView();
        
        // Fetch restaurant data from API
        fetchRestaurantData();
    }

    private void setupUI() {
        // Setup back button
        binding.imgBack.setOnClickListener(v -> finish());
        binding.imgBackOverlay.setOnClickListener(v -> finish());
    }
    
    private void setupRecyclerView() {
        restaurantAdapter = new ServiceRestaurantAdapter(this, restaurantList, restaurant -> {
            Intent intent = new Intent(this, DriveThruMenuActivity.class);
            intent.putExtra("restaurant_name", restaurant.getRestTitle());
            intent.putExtra("delivery_time", restaurant.getRestDeliverytime());
            intent.putExtra("location", restaurant.getRestFullAddress());
            intent.putExtra("rating", restaurant.getRestRating());
            intent.putExtra("rest_id", restaurant.getRestId());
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
            jsonObject.put("service_type", "Drive-Thru");
            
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
                    Toast.makeText(DriveThruActivity.this, "Failed to load restaurants", Toast.LENGTH_SHORT).show();
                }
            });
            
        } catch (Exception e) {
            Log.e(TAG, "Error creating request: " + e.getMessage());
        }
    }
    
    private void fetchDriveThruBanner() {
        bannerHelper.fetchBanner("Drive-Thru", new BannerHelper.BannerLoadCallback() {
            @Override
            public void onBannerLoaded(ServicesBannerDatum banner) {
                Log.d(TAG, "Banner loaded: " + banner.getImg());
                // Hide default header and show banner
                binding.defaultHeader.setVisibility(View.GONE);
                binding.imgBackOverlay.setVisibility(View.VISIBLE);
                
                // Display the banner - supports mp4, gif, png
                BannerHelper.displayBanner(DriveThruActivity.this, banner, 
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

        binding.chipRating40.setOnClickListener(v -> {
            isRating40Selected = !isRating40Selected;
            updateChipStyle(binding.chipRating40, isRating40Selected);
        });
    }

    private void updateChipStyle(TextView chip, boolean isSelected) {
        if (isSelected) {
            chip.setBackgroundResource(R.drawable.rounded_red_bg);
            chip.setTextColor(Color.WHITE);
        } else {
            chip.setBackgroundResource(R.drawable.rounded_white_bg);
            chip.setTextColor(Color.BLACK);
        }
    }
}

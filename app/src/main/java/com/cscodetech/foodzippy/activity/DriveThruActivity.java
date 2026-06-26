package com.cscodetech.foodzippy.activity;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.adepter.ServiceRestaurantAdapter;
import com.cscodetech.foodzippy.databinding.ActivityDriveThruBinding;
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
    private List<RestuarantDataItem> fullRestaurantList = new ArrayList<>();
    private String searchQuery = "";

    private String nextCursor = null;
    private boolean isLoadingMore = false;
    private boolean hasMoreData = true;
    private static final int PAGE_LIMIT = 7;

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

        binding.nestedScrollView.setOnScrollChangeListener(
            (androidx.core.widget.NestedScrollView.OnScrollChangeListener)
            (v, scrollX, scrollY, oldScrollX, oldScrollY) -> {
                if (scrollY > oldScrollY) {
                    int totalContentHeight = v.getChildAt(0).getMeasuredHeight();
                    int visibleHeight = v.getMeasuredHeight();
                    if (scrollY >= totalContentHeight - visibleHeight - 300) {
                        loadMoreRestaurants();
                    }
                }
            });
    }

    private void setupUI() {
        // Setup back button
        binding.imgBack.setOnClickListener(v -> finish());
        binding.imgBackOverlay.setOnClickListener(v -> finish());
        
        // Setup search functionality
        binding.editSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s.toString().toLowerCase().trim();
                filterRestaurants();
                
                // Show/hide clear button
                if (searchQuery.isEmpty()) {
                    binding.imgClearSearch.setVisibility(View.GONE);
                } else {
                    binding.imgClearSearch.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
        
        // Setup clear search button
        binding.imgClearSearch.setOnClickListener(v -> {
            binding.editSearch.setText("");
            binding.imgClearSearch.setVisibility(View.GONE);
        });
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
        nextCursor = null;
        hasMoreData = true;
        isLoadingMore = false;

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
            jsonObject.put("limit", PAGE_LIMIT);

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

                                    fullRestaurantList.clear();
                                    fullRestaurantList.addAll(home.getResultData().getRestuarantData());
                                    updatePaginationState(home);
                                    filterRestaurants();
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
                    isLoadingMore = false;

                    Log.e(TAG, "API failed: " + t.getMessage());
                    Toast.makeText(DriveThruActivity.this, "Failed to load restaurants", Toast.LENGTH_SHORT).show();
                }
            });

        } catch (Exception e) {
            Log.e(TAG, "Error creating request: " + e.getMessage());
        }
    }

    private void loadMoreRestaurants() {
        if (isLoadingMore || !hasMoreData || nextCursor == null) return;
        isLoadingMore = true;

        try {
            JSONObject jsonObject = new JSONObject();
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
            jsonObject.put("limit", PAGE_LIMIT);
            jsonObject.put("cursor", nextCursor);

            RequestBody requestBody = RequestBody.create(
                    MediaType.parse("application/json; charset=utf-8"),
                    jsonObject.toString()
            );

            UserService userService = APIClient.getInterface();
            userService.getHome(requestBody).enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    isLoadingMore = false;
                    if (response.isSuccessful() && response.body() != null) {
                        try {
                            Home home = new Gson().fromJson(response.body().toString(), Home.class);
                            if (home != null && "true".equalsIgnoreCase(home.getResult()) &&
                                    home.getResultData() != null &&
                                    home.getResultData().getRestuarantData() != null) {
                                fullRestaurantList.addAll(home.getResultData().getRestuarantData());
                                updatePaginationState(home);
                                filterRestaurants();
                            } else {
                                hasMoreData = false;
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Load more parse error: " + e.getMessage());
                        }
                    }
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    isLoadingMore = false;
                    Log.e(TAG, "Load more API failed: " + t.getMessage());
                }
            });
        } catch (Exception e) {
            isLoadingMore = false;
            Log.e(TAG, "Load more request error: " + e.getMessage());
        }
    }

    private void updatePaginationState(Home home) {
        if (home == null || home.getResultData() == null) { hasMoreData = false; nextCursor = null; return; }
        com.cscodetech.foodzippy.model.Pagination pag = home.getResultData().getPagination();
        if (pag == null) { hasMoreData = false; nextCursor = null; return; }
        hasMoreData = pag.isHasMore();
        nextCursor = pag.getNextCursor();
        Log.d(TAG, "Pagination — hasMore=" + hasMoreData + " cursor=" + nextCursor);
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
            filterRestaurants();
        });

        binding.chipOpenNow.setOnClickListener(v -> {
            isOpenNowSelected = !isOpenNowSelected;
            updateChipStyle(binding.chipOpenNow, isOpenNowSelected);
            filterRestaurants();
        });

        binding.chipFastPickup.setOnClickListener(v -> {
            isFastPickupSelected = !isFastPickupSelected;
            updateChipStyle(binding.chipFastPickup, isFastPickupSelected);
            filterRestaurants();
        });

        binding.chipRating40.setOnClickListener(v -> {
            isRating40Selected = !isRating40Selected;
            updateChipStyle(binding.chipRating40, isRating40Selected);
            filterRestaurants();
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
    
    private void filterRestaurants() {
        restaurantList.clear();
        
        for (RestuarantDataItem restaurant : fullRestaurantList) {
            boolean shouldShow = true;
            
            // Search filter - check restaurant name and description
            if (!searchQuery.isEmpty() && shouldShow) {
                String restaurantName = restaurant.getRestTitle() != null ? restaurant.getRestTitle().toLowerCase() : "";
                String description = restaurant.getRestSdesc() != null ? restaurant.getRestSdesc().toLowerCase() : "";
                
                if (!restaurantName.contains(searchQuery) && !description.contains(searchQuery)) {
                    shouldShow = false;
                }
            }
            
            // Fast Pickup filter - delivery time <= 10 minutes
            if (isFastPickupSelected && shouldShow) {
                try {
                    String deliveryTime = restaurant.getRestDeliverytime();
                    if (deliveryTime != null && !deliveryTime.isEmpty()) {
                        // Extract numbers from string like "15-20 min" or "10 min"
                        String[] parts = deliveryTime.replaceAll("[^0-9-]", "").split("-");
                        int minTime = Integer.parseInt(parts[0]);
                        if (minTime > 10) {
                            shouldShow = false;
                        }
                    } else {
                        shouldShow = false;
                    }
                } catch (Exception e) {
                    shouldShow = false;
                }
            }
            
            // Rating 4.0+ filter
            if (isRating40Selected && shouldShow) {
                try {
                    String rating = restaurant.getRestRating();
                    if (rating != null && !rating.isEmpty()) {
                        double ratingValue = Double.parseDouble(rating);
                        if (ratingValue < 4.0) {
                            shouldShow = false;
                        }
                    } else {
                        shouldShow = false;
                    }
                } catch (Exception e) {
                    shouldShow = false;
                }
            }
            
            // Open Now filter - check if restaurant is currently open
            if (isOpenNowSelected && shouldShow) {
                // Check restaurant open status (1 = open, 0 = closed)
                if (restaurant.getRestIsopen() != 1) {
                    shouldShow = false;
                }
            }
            
            // Nearby filter - not implemented as distance data might not be available
            // If you have distance data, add similar logic here
            
            if (shouldShow) {
                restaurantList.add(restaurant);
            }
        }
        
        restaurantAdapter.notifyDataSetChanged();
        
        // Show/hide no restaurants message
        if (restaurantList.isEmpty()) {
            binding.txtNoRestaurants.setVisibility(View.VISIBLE);
            binding.txtNoRestaurants.setText("No restaurants match your filters");
        } else {
            binding.txtNoRestaurants.setVisibility(View.GONE);
        }
    }
}

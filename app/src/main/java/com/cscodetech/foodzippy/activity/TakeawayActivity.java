package com.cscodetech.foodzippy.activity;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.view.animation.LayoutAnimationController;
import android.view.animation.ScaleAnimation;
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
    private boolean isRatingSelected = false;
    private boolean isVegOnly = false;
    private String searchQuery = "";
    private BannerHelper bannerHelper;
    private SessionManager sessionManager;
    private ServiceRestaurantAdapter restaurantAdapter;
    private List<RestuarantDataItem> restaurantList = new ArrayList<>();
    private List<RestuarantDataItem> allRestaurantList = new ArrayList<>();

    private String nextCursor = null;
    private boolean isLoadingMore = false;
    private boolean hasMoreData = true;
    private static final int PAGE_LIMIT = 7;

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
        setupSearch();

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
    
    private void setupVegToggle() {
        binding.switchVeg.setOnCheckedChangeListener((buttonView, isChecked) -> {
            isVegOnly = isChecked;
            filterRestaurants();
        });
    }

    private void setupSearch() {
        binding.edSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s.toString().trim();
                binding.imgClearSearch.setVisibility(searchQuery.isEmpty() ? View.GONE : View.VISIBLE);
                filterRestaurants();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        binding.imgClearSearch.setOnClickListener(v -> {
            binding.edSearch.setText("");
            searchQuery = "";
            binding.imgClearSearch.setVisibility(View.GONE);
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

        // Item entry animation
        Animation fadeIn = AnimationUtils.loadAnimation(this, R.anim.fade_in);
        LayoutAnimationController animController = new LayoutAnimationController(fadeIn, 0.15f);
        binding.recyclerRestaurants.setLayoutAnimation(animController);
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
            jsonObject.put("service_type", "Take-Away");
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

                                    allRestaurantList.clear();
                                    allRestaurantList.addAll(home.getResultData().getRestuarantData());
                                    updatePaginationState(home);

                                    filterRestaurants();
                                    binding.recyclerRestaurants.scheduleLayoutAnimation();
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
                    Toast.makeText(TakeawayActivity.this, "Failed to load restaurants", Toast.LENGTH_SHORT).show();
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
            jsonObject.put("service_type", "Take-Away");
            jsonObject.put("limit", PAGE_LIMIT);
            jsonObject.put("cursor", nextCursor);

            RequestBody requestBody = RequestBody.create(
                    MediaType.parse("application/json; charset=utf-8"),
                    jsonObject.toString()
            );

            APIClient.getInterface().getHome(requestBody).enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    isLoadingMore = false;
                    if (response.isSuccessful() && response.body() != null) {
                        try {
                            Home home = new Gson().fromJson(response.body().toString(), Home.class);
                            if (home != null && "true".equalsIgnoreCase(home.getResult()) &&
                                    home.getResultData() != null &&
                                    home.getResultData().getRestuarantData() != null) {
                                allRestaurantList.addAll(home.getResultData().getRestuarantData());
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
        updateChipStyle(binding.chipNearby, isNearbySelected); // initial selected state

        binding.chipNearby.setOnClickListener(v -> {
            isNearbySelected = !isNearbySelected;
            updateChipStyle(binding.chipNearby, isNearbySelected);
            animateChip(binding.chipNearby);
            filterRestaurants();
        });

        binding.chipOpenNow.setOnClickListener(v -> {
            isOpenNowSelected = !isOpenNowSelected;
            updateChipStyle(binding.chipOpenNow, isOpenNowSelected);
            animateChip(binding.chipOpenNow);
            filterRestaurants();
        });

        binding.chipFastPickup.setOnClickListener(v -> {
            isFastPickupSelected = !isFastPickupSelected;
            updateChipStyle(binding.chipFastPickup, isFastPickupSelected);
            animateChip(binding.chipFastPickup);
            filterRestaurants();
        });

        binding.chipRating.setOnClickListener(v -> {
            isRatingSelected = !isRatingSelected;
            updateChipStyle(binding.chipRating, isRatingSelected);
            animateChip(binding.chipRating);
            filterRestaurants();
        });
    }

    private void animateChip(View chip) {
        ScaleAnimation scale = new ScaleAnimation(
                0.9f, 1.0f, 0.9f, 1.0f,
                Animation.RELATIVE_TO_SELF, 0.5f,
                Animation.RELATIVE_TO_SELF, 0.5f);
        scale.setDuration(150);
        chip.startAnimation(scale);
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

        for (RestuarantDataItem restaurant : allRestaurantList) {
            // Search text filter
            if (!searchQuery.isEmpty()) {
                String name = restaurant.getRestTitle() != null ? restaurant.getRestTitle().toLowerCase() : "";
                String address = restaurant.getRestFullAddress() != null ? restaurant.getRestFullAddress().toLowerCase() : "";
                if (!name.contains(searchQuery.toLowerCase()) && !address.contains(searchQuery.toLowerCase())) {
                    continue;
                }
            }

            // Veg filter
            if (isVegOnly && restaurant.getRestIsVeg() != 1) {
                continue;
            }

            // Open Now filter
            if (isOpenNowSelected && restaurant.getRestIsopen() != 1) {
                continue;
            }

            // Rating 4.0+ filter
            if (isRatingSelected) {
                try {
                    double rating = Double.parseDouble(
                            restaurant.getRestRating() != null ? restaurant.getRestRating().trim() : "0");
                    if (rating < 4.0) continue;
                } catch (NumberFormatException e) {
                    continue;
                }
            }

            // Fast Pickup filter — delivery time <= 20 mins
            if (isFastPickupSelected && !isFastPickup(restaurant.getRestDeliverytime())) {
                continue;
            }

            restaurantList.add(restaurant);
        }

        // Nearby: sort by distance ascending
        if (isNearbySelected) {
            restaurantList.sort((a, b) -> Double.compare(
                    parseDistance(a.getRestDistance()),
                    parseDistance(b.getRestDistance())));
        }

        restaurantAdapter.notifyDataSetChanged();
        binding.recyclerRestaurants.scheduleLayoutAnimation();

        if (restaurantList.isEmpty()) {
            binding.txtNoRestaurants.setVisibility(View.VISIBLE);
            if (!searchQuery.isEmpty()) {
                binding.txtNoRestaurants.setText("No results for \"" + searchQuery + "\"");
            } else if (isVegOnly) {
                binding.txtNoRestaurants.setText("No vegetarian restaurants available");
            } else {
                binding.txtNoRestaurants.setText("No restaurants available nearby");
            }
        } else {
            binding.txtNoRestaurants.setVisibility(View.GONE);
        }
    }

    /** Returns true if the time string represents <= 20 minutes. */
    private boolean isFastPickup(String timeStr) {
        if (timeStr == null || timeStr.isEmpty()) return false;
        try {
            String cleaned = timeStr.replaceAll("[^0-9\\-]", "").trim();
            if (cleaned.contains("-")) {
                String[] parts = cleaned.split("-");
                int max = Integer.parseInt(parts[parts.length - 1].trim());
                return max <= 20;
            }
            return Integer.parseInt(cleaned) <= 20;
        } catch (Exception e) {
            return false;
        }
    }

    private double parseDistance(String distStr) {
        if (distStr == null || distStr.isEmpty()) return Double.MAX_VALUE;
        try {
            return Double.parseDouble(distStr.replaceAll("[^0-9.]", "").trim());
        } catch (Exception e) {
            return Double.MAX_VALUE;
        }
    }
}

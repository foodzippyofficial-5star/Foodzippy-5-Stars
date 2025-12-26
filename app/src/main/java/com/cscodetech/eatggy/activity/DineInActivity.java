package com.cscodetech.eatggy.activity;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.VideoView;
import android.widget.Toast;

import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cscodetech.eatggy.R;
import com.cscodetech.eatggy.adepter.PopularBrandAdapter;
import com.cscodetech.eatggy.adepter.ServiceRestaurantAdapter;
import com.cscodetech.eatggy.model.Home;
import com.cscodetech.eatggy.model.RestuarantDataItem;
import com.cscodetech.eatggy.model.ServicesBannerDatum;
import com.cscodetech.eatggy.retrofit.APIClient;
import com.cscodetech.eatggy.retrofit.UserService;
import com.cscodetech.eatggy.utiles.BannerHelper;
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

public class DineInActivity extends BaseActivity {

    private static final String TAG = "DineInActivity";
    
    VideoView videoBanner;
    ImageView imgBack, imgBanner;
    CardView cardRestaurant1, cardRestaurant2, cardRestaurant3;
    CardView cardSpotlight1, cardSpotlight2, cardSpotlight3;
    CardView cardEvents, cardBuffets, cardBudget, cardRooftops;
    CardView cardCafes, cardPubs, cardFamily, cardRooftops2;
    
    private BannerHelper bannerHelper;
    private SessionManager sessionManager;
    private ServiceRestaurantAdapter restaurantAdapter;
    private List<RestuarantDataItem> restaurantList = new ArrayList<>();
    private List<RestuarantDataItem> popularBrandsList = new ArrayList<>();
    
    // RecyclerView and Shimmer
    private RecyclerView recyclerRestaurants;
    private RecyclerView recyclerPopularBrands;
    private ShimmerFrameLayout shimmerViewContainer;
    private TextView txtNoRestaurants;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dine_in);

        sessionManager = new SessionManager(this);

        videoBanner = findViewById(R.id.video_banner);
        imgBanner = findViewById(R.id.img_banner);
        imgBack = findViewById(R.id.img_back);
        cardRestaurant1 = findViewById(R.id.card_restaurant_1);
        cardRestaurant2 = findViewById(R.id.card_restaurant_2);
        cardRestaurant3 = findViewById(R.id.card_restaurant_3);
        cardSpotlight1 = findViewById(R.id.card_spotlight_1);
        cardSpotlight2 = findViewById(R.id.card_spotlight_2);
        cardSpotlight3 = findViewById(R.id.card_spotlight_3);
        
        // RecyclerView and Shimmer
        recyclerRestaurants = findViewById(R.id.recycler_restaurants);
        shimmerViewContainer = findViewById(R.id.shimmer_view_container);
        txtNoRestaurants = findViewById(R.id.txt_no_restaurants);
        recyclerPopularBrands = findViewById(R.id.recycler_popular_brands);
        
        cardCafes = findViewById(R.id.card_cafes);
        cardPubs = findViewById(R.id.card_pubs);
        cardFamily = findViewById(R.id.card_family);
        cardRooftops2 = findViewById(R.id.card_rooftops_2);

        // Initialize banner helper and fetch banner from API
        bannerHelper = new BannerHelper(this);
        fetchDineInBanner();

        // Back button
        imgBack.setOnClickListener(v -> finish());

        // Restaurant card click listeners
        setupRestaurantCards();
        
        // Spotlight card click listeners
        setupSpotlightCards();
        
        // Category card click listeners
        setupCategoryCards();
        
        // Setup RecyclerView and fetch restaurant data
        setupRecyclerView();
        fetchRestaurantData();
    }
    
    private void setupRecyclerView() {
        if (recyclerRestaurants == null) return;
        
        restaurantAdapter = new ServiceRestaurantAdapter(this, restaurantList, restaurant -> {
            Intent intent = new Intent(DineInActivity.this, DineInRestaurantDetailActivity.class);
            intent.putExtra("restaurant_name", restaurant.getRestTitle());
            intent.putExtra("rest_id", restaurant.getRestId());
            intent.putExtra("rest_img", restaurant.getRestImg());
            intent.putExtra("rest_rating", restaurant.getRestRating());
            intent.putExtra("rest_lats", restaurant.getRestLats());
            intent.putExtra("rest_longs", restaurant.getRestLongs());
            startActivity(intent);
        });
        
        recyclerRestaurants.setLayoutManager(new LinearLayoutManager(this));
        recyclerRestaurants.setAdapter(restaurantAdapter);
        recyclerRestaurants.setNestedScrollingEnabled(false);
    }
    
    private void fetchRestaurantData() {
        if (shimmerViewContainer == null || recyclerRestaurants == null) {
            Log.e(TAG, "Views are null - shimmer: " + (shimmerViewContainer == null) + ", recycler: " + (recyclerRestaurants == null));
            return;
        }
        
        // Show shimmer loading
        shimmerViewContainer.setVisibility(View.VISIBLE);
        shimmerViewContainer.startShimmer();
        recyclerRestaurants.setVisibility(View.GONE);
        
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
            jsonObject.put("service_type", "Dine-In");
            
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
                    shimmerViewContainer.stopShimmer();
                    shimmerViewContainer.setVisibility(View.GONE);
                    recyclerRestaurants.setVisibility(View.VISIBLE);
                    
                    Log.d(TAG, "API Response received: " + (response.body() != null ? response.body().toString() : "null"));
                    
                    if (response.isSuccessful() && response.body() != null) {
                        try {
                            Home home = new Gson().fromJson(
                                    response.body().toString(), 
                                    Home.class
                            );
                            
                            Log.d(TAG, "Home parsed: result=" + (home != null ? home.getResult() : "null"));
                            
                            if (home != null && "true".equalsIgnoreCase(home.getResult())) {
                                Log.d(TAG, "HomeData content: " + (home.getResultData() != null ? "exists" : "null"));
                                
                                if (home.getResultData() != null) {
                                    Log.d(TAG, "Restaurant data: " + (home.getResultData().getRestuarantData() != null ? 
                                            "size=" + home.getResultData().getRestuarantData().size() : "null"));
                                }
                                
                                if (home.getResultData() != null && 
                                    home.getResultData().getRestuarantData() != null) {
                                    
                                    restaurantList.clear();
                                    restaurantList.addAll(home.getResultData().getRestuarantData());
                                    restaurantAdapter.notifyDataSetChanged();
                                    
                                    Log.d(TAG, "Restaurants added to list: " + restaurantList.size());
                                    
                                    if (restaurantList.isEmpty() && txtNoRestaurants != null) {
                                        txtNoRestaurants.setVisibility(View.VISIBLE);
                                    } else if (txtNoRestaurants != null) {
                                        txtNoRestaurants.setVisibility(View.GONE);
                                    }
                                    
                                    // Load popular brands/restaurants
                                    if (home.getResultData().getPopularRestuarant() != null && 
                                        !home.getResultData().getPopularRestuarant().isEmpty()) {
                                        loadPopularBrands(home.getResultData().getPopularRestuarant());
                                    }
                                } else {
                                    Log.e(TAG, "Restaurant data is null");
                                    if (txtNoRestaurants != null) {
                                        txtNoRestaurants.setVisibility(View.VISIBLE);
                                    }
                                }
                            } else {
                                Log.e(TAG, "Result is not true or home is null");
                                if (txtNoRestaurants != null) {
                                    txtNoRestaurants.setVisibility(View.VISIBLE);
                                }
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Parse error: " + e.getMessage());
                            e.printStackTrace();
                        }
                    }
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    // Hide shimmer
                    shimmerViewContainer.stopShimmer();
                    shimmerViewContainer.setVisibility(View.GONE);
                    recyclerRestaurants.setVisibility(View.VISIBLE);
                    
                    Log.e(TAG, "API failed: " + t.getMessage());
                    Toast.makeText(DineInActivity.this, "Failed to load restaurants", Toast.LENGTH_SHORT).show();
                }
            });
            
        } catch (Exception e) {
            Log.e(TAG, "Error creating request: " + e.getMessage());
        }
    }
    
    private void loadPopularBrands(List<RestuarantDataItem> brands) {
        if (recyclerPopularBrands == null || brands == null || brands.isEmpty()) {
            Log.e(TAG, "Cannot load popular brands - recycler null or no data");
            return;
        }
        
        Log.d(TAG, "Loading popular brands: " + brands.size());
        popularBrandsList.clear();
        popularBrandsList.addAll(brands);
        
        // Create adapter for popular brands (grid layout - 3 columns)
        PopularBrandAdapter brandsAdapter = new PopularBrandAdapter(
            this, 
            popularBrandsList, 
            restaurant -> {
                Intent intent = new Intent(DineInActivity.this, DineInRestaurantDetailActivity.class);
                intent.putExtra("restaurant_name", restaurant.getRestTitle());
                intent.putExtra("rest_id", restaurant.getRestId());
                intent.putExtra("rest_img", restaurant.getRestImg());
                intent.putExtra("rest_rating", restaurant.getRestRating());
                intent.putExtra("rest_lats", restaurant.getRestLats());
                intent.putExtra("rest_longs", restaurant.getRestLongs());
                startActivity(intent);
            }
        );
        
        androidx.recyclerview.widget.GridLayoutManager gridLayoutManager = 
            new androidx.recyclerview.widget.GridLayoutManager(this, 3);
        recyclerPopularBrands.setLayoutManager(gridLayoutManager);
        recyclerPopularBrands.setAdapter(brandsAdapter);
        recyclerPopularBrands.setNestedScrollingEnabled(false);
        
        Log.d(TAG, "Popular brands loaded successfully");
    }

    private void setupRestaurantCards() {
        if (cardRestaurant1 != null)
            cardRestaurant1.setOnClickListener(v -> openRestaurantDetail("Dutch coffee House"));
        if (cardRestaurant2 != null)
            cardRestaurant2.setOnClickListener(v -> openRestaurantDetail("Kohna"));
        if (cardRestaurant3 != null)
            cardRestaurant3.setOnClickListener(v -> openRestaurantDetail("Restaurant 3"));
    }

    private void setupSpotlightCards() {
        if (cardSpotlight1 != null)
            cardSpotlight1.setOnClickListener(v -> openRestaurantDetail("Cafe Havana"));
        if (cardSpotlight2 != null)
            cardSpotlight2.setOnClickListener(v -> openRestaurantDetail("Spotlight Restaurant 2"));
        if (cardSpotlight3 != null)
            cardSpotlight3.setOnClickListener(v -> openRestaurantDetail("Spotlight Restaurant 3"));
    }
    
    private void setupCategoryCards() {
        if (cardEvents != null)
            cardEvents.setOnClickListener(v -> openRestaurantDetail("Events & Experiences"));
        if (cardBuffets != null)
            cardBuffets.setOnClickListener(v -> openRestaurantDetail("Buffets Restaurant"));
        if (cardBudget != null)
            cardBudget.setOnClickListener(v -> openRestaurantDetail("Budget Friendly Restaurant"));
        if (cardRooftops != null)
            cardRooftops.setOnClickListener(v -> openRestaurantDetail("Rooftops & Outdoors"));
        if (cardCafes != null)
            cardCafes.setOnClickListener(v -> openRestaurantDetail("Cafes"));
        if (cardPubs != null)
            cardPubs.setOnClickListener(v -> openRestaurantDetail("Pubs & Bars"));
        if (cardFamily != null)
            cardFamily.setOnClickListener(v -> openRestaurantDetail("Family & Friends Restaurant"));
        if (cardRooftops2 != null)
            cardRooftops2.setOnClickListener(v -> openRestaurantDetail("Rooftops & Outdoors"));
    }

    private void openRestaurantDetail(String restaurantName) {
        Intent intent = new Intent(DineInActivity.this, DineInRestaurantDetailActivity.class);
        intent.putExtra("restaurant_name", restaurantName);
        startActivity(intent);
    }
    
    private void fetchDineInBanner() {
        bannerHelper.fetchBanner("Dine-In", new BannerHelper.BannerLoadCallback() {
            @Override
            public void onBannerLoaded(ServicesBannerDatum banner) {
                Log.d(TAG, "Banner loaded: " + banner.getImg());
                // Display the banner - supports mp4, gif, png
                BannerHelper.displayBanner(DineInActivity.this, banner, imgBanner, videoBanner);
            }

            @Override
            public void onBannerFailed(String error) {
                Log.e(TAG, "Banner failed: " + error);
                // No fallback video available - raw animation files not included
                // Uri videoUri = Uri.parse("android.resource://" + getPackageName() + "/" + R.raw.dinein_animation);
                // videoBanner.setVideoURI(videoUri);
                // videoBanner.setOnPreparedListener(mp -> {
                //     mp.setLooping(true);
                //     videoBanner.start();
                // });
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (videoBanner != null && !videoBanner.isPlaying()) {
            videoBanner.start();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (videoBanner != null && videoBanner.isPlaying()) {
            videoBanner.pause();
        }
    }
}

package com.cscodetech.eatggy.activity;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.content.res.ColorStateList;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.VideoView;
import android.widget.Toast;
 
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cscodetech.eatggy.R;
import com.cscodetech.eatggy.adepter.BannerAdp;
import com.cscodetech.eatggy.adepter.FacilityAdapter;
import com.cscodetech.eatggy.adepter.PopularBrandAdapter;
import com.cscodetech.eatggy.adepter.ServiceRestaurantAdapter;
import com.cscodetech.eatggy.model.BannerItem;
import com.cscodetech.eatggy.model.Facility;
import com.cscodetech.eatggy.model.FacilityResponse;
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

public class DineInActivity extends BaseActivity implements BannerAdp.RecyclerTouchListener {

    private static final String TAG = "DineInActivity";
    
    VideoView videoBanner;
    ImageView imgBack, imgBanner;
    CardView cardRestaurant1, cardRestaurant2, cardRestaurant3;
    ImageView imgFav1, imgFav2, imgFav3;
    boolean isFav1 = false, isFav2 = false, isFav3 = false;
    
    private BannerHelper bannerHelper;
    private SessionManager sessionManager;
    private ServiceRestaurantAdapter restaurantAdapter;
    private List<RestuarantDataItem> restaurantList = new ArrayList<>();
    
    // Popular Brands
    private RecyclerView recyclerPopularBrands;
    private PopularBrandAdapter popularBrandAdapter;
    private List<RestuarantDataItem> popularBrandList = new ArrayList<>();
    private TextView txtNoPopularBrands;

    // Banner/Spotlight fields
    private RecyclerView recyclerSpotlightBanners;
    private BannerAdp spotlightBannerAdapter;
    private List<BannerItem> spotlightBannerList = new ArrayList<>();
    
    // RecyclerView and Shimmer
    private RecyclerView recyclerRestaurants;
    private RecyclerView recyclerFacilities;
    private ShimmerFrameLayout shimmerViewContainer;
    private ShimmerFrameLayout shimmerFacilities;
    private TextView txtNoRestaurants;
    private TextView txtNoFacilities;
    private FacilityAdapter facilityAdapter;
    private List<Facility> facilityList = new ArrayList<>();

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
        imgFav1 = findViewById(R.id.img_fav_1);
        imgFav2 = findViewById(R.id.img_fav_2);
        imgFav3 = findViewById(R.id.img_fav_3);
        
        // RecyclerView and Shimmer
        recyclerRestaurants = findViewById(R.id.recycler_restaurants);
        shimmerViewContainer = findViewById(R.id.shimmer_view_container);
        txtNoRestaurants = findViewById(R.id.txt_no_restaurants);
        recyclerFacilities = findViewById(R.id.recycler_facilities);
        shimmerFacilities = findViewById(R.id.shimmer_facilities);
        txtNoFacilities = findViewById(R.id.txt_no_facilities);
        recyclerSpotlightBanners = findViewById(R.id.recycler_spotlight_banners);
        recyclerPopularBrands = findViewById(R.id.recycler_popular_brands);
        txtNoPopularBrands = findViewById(R.id.txt_no_popular_brands);

        // Initialize banner helper and fetch banner from API
        bannerHelper = new BannerHelper(this);
        fetchDineInBanner();

        // Back button
        imgBack.setOnClickListener(v -> finish());

        // Restaurant card click listeners
        setupRestaurantCards();
        
        // Setup RecyclerView and fetch restaurant data
        setupRecyclerView();
        setupFacilitiesRecyclerView();
        setupSpotlightBannersRecyclerView();
        setupPopularBrandsRecyclerView();
        fetchRestaurantData();
        fetchFacilities();
        fetchSpotlightBanners();
    }
    
    private void setupPopularBrandsRecyclerView() {
        if (recyclerPopularBrands == null) return;

        popularBrandAdapter = new PopularBrandAdapter(this, popularBrandList, brand -> {
            Intent intent = new Intent(DineInActivity.this, DineInRestaurantDetailActivity.class);
            intent.putExtra("restaurant_name", brand.getRestTitle());
            intent.putExtra("rest_id", brand.getRestId());
            intent.putExtra("rest_img", brand.getRestImg());
            intent.putExtra("rest_rating", brand.getRestRating());
            intent.putExtra("rest_lats", brand.getRestLats());
            intent.putExtra("rest_longs", brand.getRestLongs());
            startActivity(intent);
        });

        // 3 columns grid for popular brands
        recyclerPopularBrands.setLayoutManager(new GridLayoutManager(this, 3));
        recyclerPopularBrands.setAdapter(popularBrandAdapter);
        recyclerPopularBrands.setNestedScrollingEnabled(false);
    }

    private void setupFacilitiesRecyclerView() {
        if (recyclerFacilities == null) return;
        
        facilityAdapter = new FacilityAdapter(this, facilityList, (facility, position) -> {
            // Handle facility click
            Toast.makeText(this, "Clicked: " + facility.getTitle() + " (ID: " + facility.getId() + ")", Toast.LENGTH_SHORT).show();
            Log.d(TAG, "Facility clicked: " + facility.getTitle() + " - ID: " + facility.getId());
            
            // You can navigate to a filter screen or show restaurants with this facility
            // Intent intent = new Intent(this, FacilityRestaurantsActivity.class);
            // intent.putExtra("facility_id", facility.getId());
            // intent.putExtra("facility_name", facility.getTitle());
            // startActivity(intent);
        });
        
        // Use LinearLayoutManager with HORIZONTAL orientation for horizontal scroll
        LinearLayoutManager layoutManager = new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false);
        recyclerFacilities.setLayoutManager(layoutManager);
        recyclerFacilities.setAdapter(facilityAdapter);
        recyclerFacilities.setNestedScrollingEnabled(false);
    }
    
    private void fetchFacilities() {
        if (shimmerFacilities == null || recyclerFacilities == null) {
            Log.e(TAG, "Facility views are null");
            return;
        }
        
        // Show shimmer
        shimmerFacilities.setVisibility(View.VISIBLE);
        shimmerFacilities.startShimmer();
        recyclerFacilities.setVisibility(View.GONE);
        if (txtNoFacilities != null) {
            txtNoFacilities.setVisibility(View.GONE);
        }
        
        UserService userService = APIClient.getInterface();
        userService.getFacilityList().enqueue(new Callback<JsonObject>() {
            @Override
            public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                // Hide shimmer
                shimmerFacilities.stopShimmer();
                shimmerFacilities.setVisibility(View.GONE);
                recyclerFacilities.setVisibility(View.VISIBLE);
                
                if (response.isSuccessful() && response.body() != null) {
                    try {
                        FacilityResponse facilityResponse = new Gson().fromJson(
                                response.body().toString(),
                                FacilityResponse.class
                        );
                        
                        if (facilityResponse != null && "true".equalsIgnoreCase(facilityResponse.getResult())) {
                            if (facilityResponse.getFacilities() != null && !facilityResponse.getFacilities().isEmpty()) {
                                facilityList.clear();
                                facilityList.addAll(facilityResponse.getFacilities());
                                facilityAdapter.notifyDataSetChanged();
                                
                                Log.d(TAG, "Facilities loaded: " + facilityList.size());
                                
                                if (txtNoFacilities != null) {
                                    txtNoFacilities.setVisibility(View.GONE);
                                }
                            } else {
                                Log.e(TAG, "No facilities found");
                                if (txtNoFacilities != null) {
                                    txtNoFacilities.setVisibility(View.VISIBLE);
                                }
                            }
                        } else {
                            Log.e(TAG, "Facility API result is not true");
                            if (txtNoFacilities != null) {
                                txtNoFacilities.setVisibility(View.VISIBLE);
                            }
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Error parsing facilities: " + e.getMessage());
                        e.printStackTrace();
                        if (txtNoFacilities != null) {
                            txtNoFacilities.setVisibility(View.VISIBLE);
                        }
                    }
                } else {
                    Log.e(TAG, "Facility API response not successful");
                    if (txtNoFacilities != null) {
                        txtNoFacilities.setVisibility(View.VISIBLE);
                    }
                }
            }

            @Override
            public void onFailure(Call<JsonObject> call, Throwable t) {
                // Hide shimmer
                shimmerFacilities.stopShimmer();
                shimmerFacilities.setVisibility(View.GONE);
                recyclerFacilities.setVisibility(View.VISIBLE);
                
                Log.e(TAG, "Facility API failed: " + t.getMessage());
                Toast.makeText(DineInActivity.this, "Failed to load facilities", Toast.LENGTH_SHORT).show();
                
                if (txtNoFacilities != null) {
                    txtNoFacilities.setVisibility(View.VISIBLE);
                }
            }
        });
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

                                    // Populate popular brands with same data
                                    popularBrandList.clear();
                                    popularBrandList.addAll(home.getResultData().getRestuarantData());
                                    if (popularBrandAdapter != null) {
                                        popularBrandAdapter.notifyDataSetChanged();
                                    }
                                    if (txtNoPopularBrands != null) {
                                        txtNoPopularBrands.setVisibility(popularBrandList.isEmpty() ? View.VISIBLE : View.GONE);
                                    }
                                    
                                    Log.d(TAG, "Restaurants added to list: " + restaurantList.size());
                                    
                                    if (restaurantList.isEmpty() && txtNoRestaurants != null) {
                                        txtNoRestaurants.setVisibility(View.VISIBLE);
                                    } else if (txtNoRestaurants != null) {
                                        txtNoRestaurants.setVisibility(View.GONE);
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

    private void setupRestaurantCards() {
        if (cardRestaurant1 != null)
            cardRestaurant1.setOnClickListener(v -> openRestaurantDetail("Dutch coffee House"));
        if (cardRestaurant2 != null)
            cardRestaurant2.setOnClickListener(v -> openRestaurantDetail("Kohna"));
        if (cardRestaurant3 != null)
            cardRestaurant3.setOnClickListener(v -> openRestaurantDetail("Restaurant 3"));

        if (imgFav1 != null) {
            imgFav1.setOnClickListener(v -> {
                isFav1 = !isFav1;
                toggleFavIcon(imgFav1, isFav1);
            });
        }
        if (imgFav2 != null) {
            imgFav2.setOnClickListener(v -> {
                isFav2 = !isFav2;
                toggleFavIcon(imgFav2, isFav2);
            });
        }
        if (imgFav3 != null) {
            imgFav3.setOnClickListener(v -> {
                isFav3 = !isFav3;
                toggleFavIcon(imgFav3, isFav3);
            });
        }
    }

    private void toggleFavIcon(ImageView imgFav, boolean isFav) {
        if (isFav) {
            imgFav.setImageResource(R.drawable.ic_favorite);
            imgFav.setImageTintList(ColorStateList.valueOf(
                    getResources().getColor(R.color.red, getTheme())));
        } else {
            imgFav.setImageResource(R.drawable.ic_favorite_border);
            imgFav.setImageTintList(ColorStateList.valueOf(
                    getResources().getColor(R.color.gray, getTheme())));
        }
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
    
    private void setupSpotlightBannersRecyclerView() {
        if (recyclerSpotlightBanners == null) return;
        
        spotlightBannerAdapter = new BannerAdp(this, spotlightBannerList, this);
        
        LinearLayoutManager layoutManager = new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false);
        recyclerSpotlightBanners.setLayoutManager(layoutManager);
        recyclerSpotlightBanners.setAdapter(spotlightBannerAdapter);
        recyclerSpotlightBanners.setNestedScrollingEnabled(false);
    }
    
    private void fetchSpotlightBanners() {
        if (recyclerSpotlightBanners == null) {
            Log.e(TAG, "Spotlight banner RecyclerView is null");
            return;
        }
        
        Log.d(TAG, "Fetching spotlight banners from API...");
        
        UserService userService = APIClient.getInterface();
        userService.getHomeBanners().enqueue(new Callback<JsonObject>() {
            @Override
            public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                if (response.isSuccessful() && response.body() != null) {
                    try {
                        Log.d(TAG, "Spotlight Banner API Response: " + response.body().toString());
                        JsonObject responseObj = response.body();
                        
                        if (responseObj.has("Result") && 
                            responseObj.get("Result").getAsString().equalsIgnoreCase("true") &&
                            responseObj.has("BannerData")) {
                            
                            com.google.gson.JsonArray bannersArray = responseObj.getAsJsonArray("BannerData");
                            if (bannersArray != null && bannersArray.size() > 0) {
                                spotlightBannerList.clear();
                                
                                for (int i = 0; i < bannersArray.size(); i++) {
                                    JsonObject bannerObj = bannersArray.get(i).getAsJsonObject();
                                    BannerItem item = new Gson().fromJson(bannerObj, BannerItem.class);
                                    spotlightBannerList.add(item);
                                }
                                
                                spotlightBannerAdapter.notifyDataSetChanged();
                                recyclerSpotlightBanners.setVisibility(View.VISIBLE);
                                
                                Log.d(TAG, "Spotlight banners loaded: " + spotlightBannerList.size() + " banners");
                            } else {
                                Log.e(TAG, "No spotlight banners found in response");
                                recyclerSpotlightBanners.setVisibility(View.GONE);
                            }
                        } else {
                            Log.e(TAG, "Spotlight banner API result is not true or BannerData missing");
                            recyclerSpotlightBanners.setVisibility(View.GONE);
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Error parsing spotlight banners: " + e.getMessage());
                        e.printStackTrace();
                        recyclerSpotlightBanners.setVisibility(View.GONE);
                    }
                } else {
                    Log.e(TAG, "Spotlight banner API response not successful");
                    recyclerSpotlightBanners.setVisibility(View.GONE);
                }
            }

            @Override
            public void onFailure(Call<JsonObject> call, Throwable t) {
                Log.e(TAG, "Spotlight banner API failed: " + t.getMessage());
                recyclerSpotlightBanners.setVisibility(View.GONE);
            }
        });
    }
    
    @Override
    public void onBannerItem(BannerItem item, int position) {
        Log.d(TAG, "Banner clicked: " + item.getId() + ", is_clickable: " + item.getIsClickable());
        
        // Check if banner is clickable
        if (item.getIsClickable() != null && item.getIsClickable().equalsIgnoreCase("true")) {
            // Navigate to restaurant detail if restaurant_id is available
            if (item.getRestaurantId() != null && !item.getRestaurantId().isEmpty()) {
                Intent intent = new Intent(DineInActivity.this, DineInRestaurantDetailActivity.class);
                intent.putExtra("rest_id", item.getRestaurantId());
                
                if (item.getRestaurantName() != null && !item.getRestaurantName().isEmpty()) {
                    intent.putExtra("restaurant_name", item.getRestaurantName());
                }
                
                startActivity(intent);
                Log.d(TAG, "Navigating to restaurant: " + item.getRestaurantName() + " (ID: " + item.getRestaurantId() + ")");
            } else {
                Log.d(TAG, "Banner is clickable but no restaurant_id found");
                Toast.makeText(this, "Restaurant details not available", Toast.LENGTH_SHORT).show();
            }
        } else {
            Log.d(TAG, "Banner is not clickable");
        }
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

package com.cscodetech.foodzippy.activity;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.content.res.ColorStateList;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.VideoView;
import android.widget.Toast;
 
import androidx.cardview.widget.CardView;
import androidx.core.widget.NestedScrollView;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.adepter.BannerAdp;
import com.cscodetech.foodzippy.adepter.FacilityAdapter;
import com.cscodetech.foodzippy.adepter.PopularBrandAdapter;
import com.cscodetech.foodzippy.adepter.ServiceRestaurantAdapter;
import com.cscodetech.foodzippy.adapter.DineBookingAdapter;
import com.cscodetech.foodzippy.model.BannerItem;
import com.cscodetech.foodzippy.model.DineBookingItem;
import com.cscodetech.foodzippy.model.Facility;
import com.cscodetech.foodzippy.model.FacilityResponse;
import com.cscodetech.foodzippy.model.Home;
import com.cscodetech.foodzippy.model.RestuarantDataItem;
import com.cscodetech.foodzippy.model.ServicesBannerDatum;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.retrofit.UserService;
import com.cscodetech.foodzippy.utiles.BannerHelper;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.facebook.shimmer.ShimmerFrameLayout;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class DineInActivity extends BaseActivity implements BannerAdp.RecyclerTouchListener {

    private static final String TAG = "DineInActivity";
    private static final double MAX_NEARBY_DISTANCE_KM = 10.0;

    private String nextCursor = null;
    private boolean isLoadingMore = false;
    private boolean hasMoreData = true;
    private static final int PAGE_LIMIT = 7;
    
    VideoView videoBanner;
    ImageView imgBack, imgBanner, imgProfile;
    CardView cardRestaurant1, cardRestaurant2, cardRestaurant3;
    ImageView imgFav1, imgFav2, imgFav3;
    ImageView imgRestaurant1, imgRestaurant2, imgRestaurant3;
    TextView txtRestaurantName1, txtRestaurantName2, txtRestaurantName3;
    boolean isFav1 = false, isFav2 = false, isFav3 = false;
    
    private BannerHelper bannerHelper;
    private SessionManager sessionManager;
    private ServiceRestaurantAdapter restaurantAdapter;
    private List<RestuarantDataItem> restaurantList = new ArrayList<>();
    private List<RestuarantDataItem> allRestaurantList = new ArrayList<>();
    private List<RestuarantDataItem> nearbyRestaurantList = new ArrayList<>();
    private EditText edtSearchRestaurants;
    private View layoutSearchBar;
    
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

    // Dine booking preview
    private RecyclerView recyclerDineBookings;
    private TextView txtNoDineBookings;
    private TextView txtViewAllPastBookings;
    private DineBookingAdapter dineBookingAdapter;
    private final List<DineBookingItem> upcomingBookingList = new ArrayList<>();
    private final List<DineBookingItem> pastBookingList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dine_in);

        sessionManager = new SessionManager(this);

        videoBanner = findViewById(R.id.video_banner);
        imgBanner = findViewById(R.id.img_banner);
        imgBack = findViewById(R.id.img_back);
        imgProfile = findViewById(R.id.img_profile);
        cardRestaurant1 = findViewById(R.id.card_restaurant_1);
        cardRestaurant2 = findViewById(R.id.card_restaurant_2);
        cardRestaurant3 = findViewById(R.id.card_restaurant_3);
        imgFav1 = findViewById(R.id.img_fav_1);
        imgFav2 = findViewById(R.id.img_fav_2);
        imgFav3 = findViewById(R.id.img_fav_3);
        imgRestaurant1 = findViewById(R.id.img_restaurant_1);
        imgRestaurant2 = findViewById(R.id.img_restaurant_2);
        imgRestaurant3 = findViewById(R.id.img_restaurant_3);
        txtRestaurantName1 = findViewById(R.id.txt_restaurant_name_1);
        txtRestaurantName2 = findViewById(R.id.txt_restaurant_name_2);
        txtRestaurantName3 = findViewById(R.id.txt_restaurant_name_3);
        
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
        edtSearchRestaurants = findViewById(R.id.edt_search_restaurants);
        layoutSearchBar = findViewById(R.id.layout_search_bar);
        recyclerDineBookings = findViewById(R.id.recycler_dine_bookings);
        txtNoDineBookings = findViewById(R.id.txt_no_dine_bookings);
        txtViewAllPastBookings = findViewById(R.id.txt_view_all_past_bookings);

        // Hide walk-in cards until API data loads
        if (cardRestaurant1 != null) cardRestaurant1.setVisibility(View.GONE);
        if (cardRestaurant2 != null) cardRestaurant2.setVisibility(View.GONE);
        if (cardRestaurant3 != null) cardRestaurant3.setVisibility(View.GONE);

        // Initialize banner helper and fetch banner from API
        bannerHelper = new BannerHelper(this);
        fetchDineInBanner();

        // Back button
        imgBack.setOnClickListener(v -> finish());

        if (imgProfile != null) {
            imgProfile.setOnClickListener(v -> {
                Intent intent = new Intent(DineInActivity.this, ProfileActivity.class);
                startActivity(intent);
            });
        }

        // Restaurant card click listeners
        setupRestaurantCards();
        
        // Setup RecyclerView and fetch restaurant data
        setupRecyclerView();
        setupFacilitiesRecyclerView();
        setupSpotlightBannersRecyclerView();
        setupPopularBrandsRecyclerView();
        setupSearchBarNavigation();
        setupDineBookingsRecyclerView();
        fetchRestaurantData();
        fetchFacilities();
        fetchSpotlightBanners();
        fetchUserDineBookings();

        NestedScrollView nestedScrollView = findViewById(R.id.nested_scroll_dine_in);
        if (nestedScrollView != null) {
            nestedScrollView.setOnScrollChangeListener(
                (NestedScrollView.OnScrollChangeListener)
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
    }

    private void setupSearchBarNavigation() {
        View.OnClickListener openSearchScreen = v -> {
            Intent intent = new Intent(DineInActivity.this, DineInSearchActivity.class);
            intent.putExtra("restaurants_json", new Gson().toJson(
                    allRestaurantList,
                    new TypeToken<List<RestuarantDataItem>>() { }.getType()
            ));
            startActivity(intent);
        };

        if (layoutSearchBar != null) {
            layoutSearchBar.setOnClickListener(openSearchScreen);
        }
        if (edtSearchRestaurants != null) {
            edtSearchRestaurants.setOnClickListener(openSearchScreen);
        }
    }

    private void setupDineBookingsRecyclerView() {
        if (recyclerDineBookings == null) {
            return;
        }

        dineBookingAdapter = new DineBookingAdapter(this, upcomingBookingList, this::openDineBookingRestaurant);
        recyclerDineBookings.setLayoutManager(new LinearLayoutManager(this));
        recyclerDineBookings.setAdapter(dineBookingAdapter);
        recyclerDineBookings.setNestedScrollingEnabled(false);

        if (txtViewAllPastBookings != null) {
            txtViewAllPastBookings.setOnClickListener(v -> openPastBookingsScreen());
        }
    }

    private void fetchUserDineBookings() {
        if (recyclerDineBookings == null || txtNoDineBookings == null) {
            return;
        }

        String uid = getCurrentUserId();
        if (uid.isEmpty() || "0".equals(uid)) {
            upcomingBookingList.clear();
            pastBookingList.clear();
            if (dineBookingAdapter != null) {
                dineBookingAdapter.updateData(new ArrayList<>(upcomingBookingList));
            }
            txtNoDineBookings.setVisibility(View.VISIBLE);
            txtNoDineBookings.setText("Login to view your dine-in bookings");
            recyclerDineBookings.setVisibility(View.GONE);
            if (txtViewAllPastBookings != null) {
                txtViewAllPastBookings.setVisibility(View.GONE);
            }
            return;
        }

        txtNoDineBookings.setVisibility(View.VISIBLE);
        txtNoDineBookings.setText("Loading your bookings...");
        recyclerDineBookings.setVisibility(View.GONE);

        try {
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("uid", uid);

            RequestBody requestBody = RequestBody.create(
                    MediaType.parse("application/json; charset=utf-8"),
                    jsonObject.toString()
            );

            APIClient.getInterface().getUserDineBookingsRaw(requestBody).enqueue(new Callback<ResponseBody>() {
                @Override
                public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                    if (!response.isSuccessful() || response.body() == null) {
                        showDineBookingError("Failed to load bookings");
                        return;
                    }

                    try {
                        String payload = response.body().string();
                        String cleanedJson = extractJsonObject(payload);
                        if (cleanedJson.isEmpty()) {
                            showDineBookingError("Unable to parse booking response");
                            return;
                        }

                        JsonObject responseObj = JsonParser.parseString(cleanedJson).getAsJsonObject();
                        if (!isDineBookingSuccess(responseObj)) {
                            upcomingBookingList.clear();
                            pastBookingList.clear();
                            String message = getJsonString(responseObj, "ResponseMsg");
                            showDineBookingError(message.isEmpty() ? "No bookings found" : message);
                            return;
                        }

                        List<DineBookingItem> parsedUpcoming = parseBookingList(responseObj, "UpcomingBookings");
                        List<DineBookingItem> parsedPast = parseBookingList(responseObj, "PastBookings");

                        if (parsedUpcoming.isEmpty()) {
                            List<DineBookingItem> allBookings = parseBookingList(responseObj, "AllBookings");
                            for (DineBookingItem bookingItem : allBookings) {
                                if (bookingItem != null && bookingItem.isUpcoming()) {
                                    parsedUpcoming.add(bookingItem);
                                }
                            }
                        }

                        upcomingBookingList.clear();
                        upcomingBookingList.addAll(parsedUpcoming);

                        pastBookingList.clear();
                        pastBookingList.addAll(parsedPast);

                        updateDineBookingsUiState();
                    } catch (Exception e) {
                        Log.e(TAG, "Unable to parse dine bookings: " + e.getMessage(), e);
                        showDineBookingError("Unable to parse booking response");
                    }
                }

                @Override
                public void onFailure(Call<ResponseBody> call, Throwable t) {
                    Log.e(TAG, "Dine booking API failed: " + t.getMessage(), t);
                    showDineBookingError("Failed to load bookings");
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "Unable to create dine booking request: " + e.getMessage(), e);
            showDineBookingError("Failed to load bookings");
        }
    }

    private void updateDineBookingsUiState() {
        if (dineBookingAdapter != null) {
            dineBookingAdapter.updateData(new ArrayList<>(upcomingBookingList));
        }

        if (upcomingBookingList.isEmpty()) {
            recyclerDineBookings.setVisibility(View.GONE);
            txtNoDineBookings.setVisibility(View.VISIBLE);
            txtNoDineBookings.setText("No upcoming dine-in bookings");
        } else {
            recyclerDineBookings.setVisibility(View.VISIBLE);
            txtNoDineBookings.setVisibility(View.GONE);
        }

        if (txtViewAllPastBookings != null) {
            txtViewAllPastBookings.setVisibility(View.VISIBLE);
        }
    }

    private void showDineBookingError(String message) {
        if (recyclerDineBookings != null) {
            recyclerDineBookings.setVisibility(View.GONE);
        }
        if (txtNoDineBookings != null) {
            txtNoDineBookings.setVisibility(View.VISIBLE);
            txtNoDineBookings.setText(message);
        }
        if (txtViewAllPastBookings != null) {
            txtViewAllPastBookings.setVisibility(View.VISIBLE);
        }
    }

    private String extractJsonObject(String payload) {
        if (payload == null) {
            return "";
        }

        String trimmed = payload.trim();
        int firstBrace = trimmed.indexOf('{');
        int lastBrace = trimmed.lastIndexOf('}');

        if (firstBrace >= 0 && lastBrace > firstBrace) {
            return trimmed.substring(firstBrace, lastBrace + 1);
        }

        return "";
    }

    private List<DineBookingItem> parseBookingList(JsonObject root, String key) {
        List<DineBookingItem> parsed = new ArrayList<>();
        if (root == null || key == null || !root.has(key) || !root.get(key).isJsonArray()) {
            return parsed;
        }

        JsonArray bookings = root.getAsJsonArray(key);
        for (JsonElement element : bookings) {
            if (element != null && element.isJsonObject()) {
                parsed.add(DineBookingItem.fromJson(element.getAsJsonObject()));
            }
        }

        return parsed;
    }

    private boolean isDineBookingSuccess(JsonObject responseObject) {
        String responseCode = getJsonString(responseObject, "ResponseCode");
        String result = getJsonString(responseObject, "Result");
        return "200".equals(responseCode)
                || "1".equals(responseCode)
                || "true".equalsIgnoreCase(result);
    }

    private String getJsonString(JsonObject object, String key) {
        if (object == null || key == null || !object.has(key) || object.get(key).isJsonNull()) {
            return "";
        }
        try {
            return object.get(key).getAsString().trim();
        } catch (Exception ignored) {
            return "";
        }
    }

    private void openPastBookingsScreen() {
        Intent intent = new Intent(this, DineInPastBookingsActivity.class);
        intent.putExtra(
                DineInPastBookingsActivity.EXTRA_PAST_BOOKINGS_JSON,
                new Gson().toJson(pastBookingList, new TypeToken<List<DineBookingItem>>() {
                }.getType())
        );
        startActivity(intent);
    }

    private void openDineBookingRestaurant(DineBookingItem bookingItem) {
        if (bookingItem == null || bookingItem.getRestaurantId() == null || bookingItem.getRestaurantId().trim().isEmpty()) {
            Toast.makeText(this, "Restaurant details not available", Toast.LENGTH_SHORT).show();
            return;
        }

        Intent intent = new Intent(DineInActivity.this, DineInRestaurantDetailActivity.class);
        intent.putExtra("restaurant_name", bookingItem.getRestaurantName());
        intent.putExtra("rest_id", bookingItem.getRestaurantId());
        intent.putExtra("rest_img", bookingItem.getRestaurantImage());
        startActivity(intent);
    }

    private String getCurrentUserId() {
        try {
            if (sessionManager.getUserDetails(SessionManager.user) != null) {
                String userId = sessionManager.getUserDetails(SessionManager.user).getId();
                return userId != null ? userId.trim() : "";
            }
        } catch (Exception e) {
            Log.e(TAG, "Unable to read user id: " + e.getMessage());
        }
        return "";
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
            Log.d(TAG, "Facility clicked: " + facility.getTitle() + " - ID: " + facility.getId());
            Intent intent = new Intent(this, FacilityRestaurantsActivity.class);
            intent.putExtra(FacilityRestaurantsActivity.EXTRA_FACILITY_ID, facility.getId());
            intent.putExtra(FacilityRestaurantsActivity.EXTRA_FACILITY_NAME, facility.getTitle());
            startActivity(intent);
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
        nextCursor = null;
        hasMoreData = true;
        isLoadingMore = false;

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
                                    List<RestuarantDataItem> fetchedRestaurants = home.getResultData().getRestuarantData();
                                    List<RestuarantDataItem> nearbyRestaurants =
                                            getNearbyRestaurantsWithinKm(fetchedRestaurants, MAX_NEARBY_DISTANCE_KM);

                                    allRestaurantList.clear();
                                    allRestaurantList.addAll(fetchedRestaurants);

                                    restaurantList.clear();
                                    restaurantList.addAll(allRestaurantList);
                                    updatePaginationState(home);
                                    if (restaurantAdapter != null) {
                                        restaurantAdapter.updateData(new ArrayList<>(restaurantList));
                                    }

                                    nearbyRestaurantList.clear();
                                    nearbyRestaurantList.addAll(nearbyRestaurants);

                                    popularBrandList.clear();
                                    popularBrandList.addAll(nearbyRestaurantList);
                                    if (popularBrandAdapter != null) {
                                        popularBrandAdapter.updateData(new ArrayList<>(popularBrandList));
                                    }

                                    updateWalkInCardsState();

                                    if (txtNoRestaurants != null) {
                                        txtNoRestaurants.setVisibility(restaurantList.isEmpty() ? View.VISIBLE : View.GONE);
                                    }
                                    if (txtNoPopularBrands != null) {
                                        txtNoPopularBrands.setVisibility(popularBrandList.isEmpty() ? View.VISIBLE : View.GONE);
                                    }
                                    
                                    Log.d(TAG, "Restaurants to explore (all): " + restaurantList.size());
                                    Log.d(TAG, "Walk-in nearby (<= " + MAX_NEARBY_DISTANCE_KM + " km): " + nearbyRestaurantList.size());
                                } else {
                                    Log.e(TAG, "Restaurant data is null");
                                    allRestaurantList.clear();
                                    restaurantList.clear();
                                    nearbyRestaurantList.clear();
                                    popularBrandList.clear();
                                    if (restaurantAdapter != null) {
                                        restaurantAdapter.updateData(new ArrayList<>(restaurantList));
                                    }
                                    if (popularBrandAdapter != null) {
                                        popularBrandAdapter.updateData(new ArrayList<>(popularBrandList));
                                    }
                                    updateWalkInCardsState();
                                    if (txtNoRestaurants != null) {
                                        txtNoRestaurants.setVisibility(View.VISIBLE);
                                    }
                                    if (txtNoPopularBrands != null) {
                                        txtNoPopularBrands.setVisibility(View.VISIBLE);
                                    }
                                }
                            } else {
                                Log.e(TAG, "Result is not true or home is null");
                                allRestaurantList.clear();
                                restaurantList.clear();
                                nearbyRestaurantList.clear();
                                popularBrandList.clear();
                                if (restaurantAdapter != null) {
                                    restaurantAdapter.updateData(new ArrayList<>(restaurantList));
                                }
                                if (popularBrandAdapter != null) {
                                    popularBrandAdapter.updateData(new ArrayList<>(popularBrandList));
                                }
                                updateWalkInCardsState();
                                if (txtNoRestaurants != null) {
                                    txtNoRestaurants.setVisibility(View.VISIBLE);
                                }
                                if (txtNoPopularBrands != null) {
                                    txtNoPopularBrands.setVisibility(View.VISIBLE);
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

    private List<RestuarantDataItem> getNearbyRestaurantsWithinKm(List<RestuarantDataItem> source, double maxKm) {
        List<RestuarantDataItem> filtered = new ArrayList<>();
        if (source == null || source.isEmpty()) {
            return filtered;
        }

        for (RestuarantDataItem restaurant : source) {
            if (restaurant == null) {
                continue;
            }

            Double distanceKm = parseDistanceKm(restaurant.getRestDistance());
            if (distanceKm != null && distanceKm <= maxKm) {
                filtered.add(restaurant);
            }
        }

        return filtered;
    }

    private Double parseDistanceKm(String distanceText) {
        if (distanceText == null) {
            return null;
        }

        String normalized = distanceText.trim();
        if (normalized.isEmpty()) {
            return null;
        }

        // Keep only numeric part (supports values like "4.5", "4.5 km", "within 4km").
        String numeric = normalized.replaceAll("[^0-9.]", "");
        if (numeric.isEmpty()) {
            return null;
        }

        try {
            return Double.parseDouble(numeric);
        } catch (NumberFormatException e) {
            Log.w(TAG, "Unable to parse rest_distance: " + distanceText);
            return null;
        }
    }

    private void setupRestaurantCards() {
        if (cardRestaurant1 != null)
            cardRestaurant1.setOnClickListener(v -> openNearbyRestaurantDetail(0));
        if (cardRestaurant2 != null)
            cardRestaurant2.setOnClickListener(v -> openNearbyRestaurantDetail(1));
        if (cardRestaurant3 != null)
            cardRestaurant3.setOnClickListener(v -> openNearbyRestaurantDetail(2));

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

    private void openNearbyRestaurantDetail(int position) {
        if (position < 0 || position >= nearbyRestaurantList.size()) {
            Toast.makeText(this, "No nearby restaurant found", Toast.LENGTH_SHORT).show();
            return;
        }

        RestuarantDataItem restaurant = nearbyRestaurantList.get(position);
        Intent intent = new Intent(DineInActivity.this, DineInRestaurantDetailActivity.class);
        intent.putExtra("restaurant_name", restaurant.getRestTitle());
        intent.putExtra("rest_id", restaurant.getRestId());
        intent.putExtra("rest_img", restaurant.getRestImg());
        intent.putExtra("rest_rating", restaurant.getRestRating());
        intent.putExtra("rest_lats", restaurant.getRestLats());
        intent.putExtra("rest_longs", restaurant.getRestLongs());
        startActivity(intent);
    }

    private void updateWalkInCardsState() {
        updateSingleWalkInCardState(cardRestaurant1, imgRestaurant1, txtRestaurantName1, 0);
        updateSingleWalkInCardState(cardRestaurant2, imgRestaurant2, txtRestaurantName2, 1);
        updateSingleWalkInCardState(cardRestaurant3, imgRestaurant3, txtRestaurantName3, 2);
    }

    private void updateSingleWalkInCardState(CardView card, ImageView imageView, TextView nameView, int index) {
        if (card == null) {
            return;
        }

        boolean isAvailable = index < nearbyRestaurantList.size();
        if (!isAvailable) {
            card.setVisibility(View.GONE);
            return;
        }

        card.setVisibility(View.VISIBLE);
        card.setEnabled(true);

        RestuarantDataItem restaurant = nearbyRestaurantList.get(index);
        if (nameView != null) {
            String title = restaurant.getRestTitle();
            nameView.setText(title != null && !title.trim().isEmpty() ? title : "Restaurant");
        }

        if (imageView != null) {
            String imageUrl = restaurant.getRestImg();
            if (imageUrl != null && !imageUrl.trim().isEmpty()) {
                String fullUrl = imageUrl.startsWith("http") ? imageUrl : APIClient.baseUrl + "/" + imageUrl;
                Glide.with(this)
                        .load(fullUrl)
                        .diskCacheStrategy(DiskCacheStrategy.ALL)
                        .placeholder(R.drawable.restaurent_image)
                        .error(R.drawable.restaurent_image)
                        .into(imageView);
            } else {
                imageView.setImageResource(R.drawable.restaurent_image);
            }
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
            jsonObject.put("service_type", "Dine-In");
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
                                List<RestuarantDataItem> newItems = home.getResultData().getRestuarantData();
                                allRestaurantList.addAll(newItems);
                                restaurantList.addAll(newItems);
                                updatePaginationState(home);
                                if (restaurantAdapter != null) {
                                    restaurantAdapter.appendRestaurants(newItems);
                                }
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

    private void updatePaginationState(com.cscodetech.foodzippy.model.Home home) {
        if (home == null || home.getResultData() == null) { hasMoreData = false; nextCursor = null; return; }
        com.cscodetech.foodzippy.model.Pagination pag = home.getResultData().getPagination();
        if (pag == null) { hasMoreData = false; nextCursor = null; return; }
        hasMoreData = pag.isHasMore();
        nextCursor = pag.getNextCursor();
        Log.d(TAG, "Pagination — hasMore=" + hasMoreData + " cursor=" + nextCursor);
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
        fetchUserDineBookings();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (videoBanner != null && videoBanner.isPlaying()) {
            videoBanner.pause();
        }
    }
}

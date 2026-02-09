package com.cscodetech.eatggy.fragment;

import static com.cscodetech.eatggy.utiles.Utility.changeAddress;

import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.VideoView;

import androidx.annotation.NonNull;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cscodetech.eatggy.R;
import com.bumptech.glide.Glide;
import com.facebook.shimmer.ShimmerFrameLayout;
import com.cscodetech.eatggy.activity.CartActivity;
import com.cscodetech.eatggy.activity.DeliveryLocationActivity;
import com.cscodetech.eatggy.activity.HomeActivity;
import com.cscodetech.eatggy.activity.OffersActivity;
import com.cscodetech.eatggy.activity.ProfileActivity;
import com.cscodetech.eatggy.activity.RestaurantsActivity;
import com.cscodetech.eatggy.activity.RestorentListActivity;
import com.cscodetech.eatggy.adepter.BannerAdp;
import com.cscodetech.eatggy.adepter.CategoryAdp;
import com.cscodetech.eatggy.adepter.CuisineAdp;
import com.cscodetech.eatggy.adepter.PopularRestaurantsAdp;
import com.cscodetech.eatggy.adepter.RestaurantsAdp;
import com.cscodetech.eatggy.adepter.RestaurantWithProductsAdapter;
import com.cscodetech.eatggy.adepter.ZippyCafeAdapter;
import com.cscodetech.eatggy.databinding.FragmentHomeBinding;
import com.cscodetech.eatggy.model.BannerItem;
import com.cscodetech.eatggy.model.Home;
import com.cscodetech.eatggy.model.MenuitemDataItem;
import com.cscodetech.eatggy.model.MyAddress;
import com.cscodetech.eatggy.model.RestuarantDataItem;
import com.cscodetech.eatggy.model.ServicesBannerDatum;
import com.cscodetech.eatggy.model.User;
import com.cscodetech.eatggy.model.ZippyCafeItem;
import com.cscodetech.eatggy.retrofit.APIClient;
import com.cscodetech.eatggy.retrofit.GetResult;
import com.cscodetech.eatggy.utiles.BannerHelper;
import com.cscodetech.eatggy.utiles.CustPrograssbar;
import com.cscodetech.eatggy.utiles.MyHelper;
import com.cscodetech.eatggy.utiles.SessionManager;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import android.os.Handler;
import android.os.Looper;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;

public class HomeFragment extends Fragment implements CategoryAdp.RecyclerTouchListener, BannerAdp.RecyclerTouchListener, RestaurantsAdp.RecyclerTouchListener, GetResult.MyListener, PopularRestaurantsAdp.RecyclerTouchListener, RestaurantWithProductsAdapter.RecyclerTouchListener, CuisineAdp.CuisineClickListener {

    private static HomeFragment instance;
    
    private FragmentHomeBinding binding;
    SessionManager sessionManager;
    MyAddress myAddress;
    CustPrograssbar custPrograssbar;
    User user;
    RestaurantsAdp restaurantsAdp;
    RestaurantWithProductsAdapter restaurantWithProductsAdapter;
    PopularRestaurantsAdp popularRestaurantsAdp;
    CuisineAdp cuisineAdp;
    private VideoView videoBanner;
    private FrameLayout bannerContainer;
    private BannerHelper bannerHelper;
    private static final String TAG = "HomeFragment";
    
    // Home offers variables
    private RecyclerView recyclerHomeOffers;
    private com.cscodetech.eatggy.adepter.HomeOfferAdapter homeOfferAdapter;
    private List<com.cscodetech.eatggy.model.HomeOffer> homeOfferList = new ArrayList<>();
    
    // Banner slider variables
    private BannerAdp bannerAdp;
    private List<BannerItem> bannerList = new ArrayList<>();
    private Handler bannerHandler;
    private Runnable bannerRunnable;
    private int currentBannerPosition = 0;
    private static final int BANNER_SCROLL_DELAY = 3000; // 3 seconds
    
    // Search hint rotation
    private Handler hintHandler;
    private Runnable hintRunnable;
    private String[] searchHints = new String[]{"Biryani", "Pizza", "Burger", "Cake", "Samosa"};
    private int hintIndex = 0;
    private static final int HINT_UPDATE_DELAY = 3000; // 3 seconds
    
    public static HomeFragment getInstance() {
        return instance;
    }
    
    // Store original lists for tab filtering
    private List<RestuarantDataItem> allPopularRestaurants;
    private List<RestuarantDataItem> fastDeliveryRestaurants;
    private boolean isTopRatedSelected = true;
    
    // Cuisine selection
    private String selectedCatId = null;
    private Home currentHomeData = null;
    
    // Cart UI elements
    private LinearLayout lvl_viewcart;
    private TextView txt_item;
    private TextView txt_total;
    private TextView txt_viewcart;
    private MyHelper myHelper;
    
    // Veg/Non-Veg filter
    private boolean isVegFilterEnabled = false;
    private List<RestuarantDataItem> allRestaurants = new ArrayList<>();

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        instance = this;
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        custPrograssbar = new CustPrograssbar();
        sessionManager = new SessionManager(getActivity());
        user = sessionManager.getUserDetails("");
        myHelper = new MyHelper(getActivity());

        setupRecyclerViews();

        myAddress = sessionManager.getAddress();
        updateAddressUI();
        
        // Initialize banner helper (will fetch after home data loads)
        bannerHelper = new BannerHelper(getActivity());
        
        // Setup back to top button
        setupBackToTopButton();
        
        // Setup tabs
        setupTabs();
        
        // Setup cart view
        setupCartView();
        
        // Setup veg/non-veg toggle
        setupVegToggle();
        
        // Show offer popup on first launch
        showOfferPopupIfFirstTime();
        
        // Show cashback popup every time
        showCashbackPopup();
        
        // Setup window insets for banner to extend into status bar
        setupWindowInsets();
        
        getHome();

        binding.txtAddress.setOnClickListener(v -> startActivity(new Intent(getActivity(), DeliveryLocationActivity.class)));
        
        binding.imgProfile.setOnClickListener(v -> startActivity(new Intent(getActivity(), ProfileActivity.class)));

        // Removed old scroll listener that was causing ClassCastException with new adapter

        // Start rotating search hints
        startSearchHintRotation();

        // Setup ZippyCafe section
        setupZippyCafeSection();

        // Setup More on Foodzippy section click handlers
        setupMoreOnFoodzippySection();

        return binding.getRoot();
    }

    private void setupRecyclerViews() {
        // Setup banner container and video banner - initially hidden, will be shown when API data loads
        bannerContainer = binding.bannerContainer;
        videoBanner = binding.videoBanner;

        binding.recyclerRestorent.setLayoutManager(new LinearLayoutManager(getActivity(), LinearLayoutManager.VERTICAL, false));
        binding.recyclerRestorent.setItemAnimator(new DefaultItemAnimator());

        // Setup popular restaurants recycler with horizontal layout
        if (binding.recyclerPopular != null) {
            binding.recyclerPopular.setLayoutManager(new LinearLayoutManager(getActivity(), LinearLayoutManager.HORIZONTAL, false));
            binding.recyclerPopular.setItemAnimator(new DefaultItemAnimator());
        }

        // Setup cuisines recycler with horizontal layout
        if (binding.recyclerCuisines != null) {
            binding.recyclerCuisines.setLayoutManager(new LinearLayoutManager(getActivity(), LinearLayoutManager.HORIZONTAL, false));
            binding.recyclerCuisines.setItemAnimator(new DefaultItemAnimator());
        }
        
        // Setup banner slider with horizontal layout
        if (binding.recyclerBannerSlider != null) {
            binding.recyclerBannerSlider.setLayoutManager(new LinearLayoutManager(getActivity(), LinearLayoutManager.HORIZONTAL, false));
            binding.recyclerBannerSlider.setItemAnimator(new DefaultItemAnimator());
        }
        
        // Setup ZippyCafe recycler with horizontal layout
        if (binding.recyclerZippyCafe != null) {
            binding.recyclerZippyCafe.setLayoutManager(new LinearLayoutManager(getActivity(), LinearLayoutManager.HORIZONTAL, false));
            binding.recyclerZippyCafe.setItemAnimator(new DefaultItemAnimator());
        }
        
        // Setup home offers recycler with horizontal layout
        if (binding.recyclerHomeOffers != null) {
            binding.recyclerHomeOffers.setLayoutManager(new LinearLayoutManager(getActivity(), LinearLayoutManager.HORIZONTAL, false));
            binding.recyclerHomeOffers.setItemAnimator(new DefaultItemAnimator());
        }
    }
    
    private void fetchFoodDeliveryBanner() {
        Log.d(TAG, "Fetching Food Delivery banner...");
        bannerHelper.fetchBanner("Food Delivery", "Main", new BannerHelper.BannerLoadCallback() {
            @Override
            public void onBannerLoaded(ServicesBannerDatum banner) {
                if (getActivity() == null) {
                    Log.e(TAG, "Activity is null, cannot display banner");
                    return;
                }
                Log.d(TAG, "Food Delivery Banner loaded: " + banner.getImg());
                Log.d(TAG, "Banner type: " + banner.getType());
                Log.d(TAG, "Banner status: " + banner.getStatus());
                
                // Display the banner - supports mp4, gif, png, jpg
                BannerHelper.displayBanner(getActivity(), banner, 
                    binding.imgBanner, binding.videoBanner);
                
                // Show banner container with animation
                showBannerWithAnimation();
            }

            @Override
            public void onBannerFailed(String error) {
                if (getActivity() == null) {
                    Log.e(TAG, "Activity is null, cannot set fallback banner");
                    return;
                }
                Log.e(TAG, "Food Delivery Banner failed: " + error);
                // Show banner container anyway (will show default background)
                showBannerWithAnimation();
            }
        });
    }
    
    /**
     * Fetch banner slider from API
     */
    private void fetchBannerSlider() {
        Log.d(TAG, "Fetching banner slider...");
        
        Call<JsonObject> call = APIClient.getInterface().getHomeBanners();
        call.enqueue(new retrofit2.Callback<JsonObject>() {
            @Override
            public void onResponse(Call<JsonObject> call, retrofit2.Response<JsonObject> response) {
                if (getActivity() == null || binding == null) return;
                
                try {
                    if (response.body() != null) {
                        Log.d(TAG, "Banner Slider API Response: " + response.body().toString());
                        JsonObject responseObj = response.body();
                        
                        if (responseObj.has("Result") && 
                            responseObj.get("Result").getAsString().equalsIgnoreCase("true") &&
                            responseObj.has("BannerData")) {
                            
                            com.google.gson.JsonArray bannersArray = responseObj.getAsJsonArray("BannerData");
                            if (bannersArray != null && bannersArray.size() > 0) {
                                bannerList.clear();
                                
                                for (int i = 0; i < bannersArray.size(); i++) {
                                    JsonObject bannerObj = bannersArray.get(i).getAsJsonObject();
                                    BannerItem item = new Gson().fromJson(bannerObj, BannerItem.class);
                                    bannerList.add(item);
                                }
                                
                                // Setup adapter
                                bannerAdp = new BannerAdp(getActivity(), bannerList, HomeFragment.this);
                                binding.recyclerBannerSlider.setAdapter(bannerAdp);
                                binding.recyclerBannerSlider.setVisibility(View.VISIBLE);
                                
                                // Start auto-scroll
                                startBannerAutoScroll();
                                
                                Log.d(TAG, "Banner slider loaded: " + bannerList.size() + " banners");
                            }
                        }
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error parsing banner slider: " + e.getMessage());
                }
            }
            
            @Override
            public void onFailure(Call<JsonObject> call, Throwable t) {
                Log.e(TAG, "Banner slider API failed: " + t.getMessage());
            }
        });
    }
    
    /**
     * Start auto-scroll for banner slider
     */
    private void startBannerAutoScroll() {
        bannerHandler = new Handler(Looper.getMainLooper());
        bannerRunnable = new Runnable() {
            @Override
            public void run() {
                if (binding != null && binding.recyclerBannerSlider != null && bannerList != null && bannerList.size() > 0) {
                    currentBannerPosition++;
                    if (currentBannerPosition >= bannerList.size()) {
                        currentBannerPosition = 0;
                    }
                    binding.recyclerBannerSlider.smoothScrollToPosition(currentBannerPosition);
                    bannerHandler.postDelayed(this, BANNER_SCROLL_DELAY);
                }
            }
        };
        bannerHandler.postDelayed(bannerRunnable, BANNER_SCROLL_DELAY);
    }
    
    /**
     * Stop auto-scroll for banner slider
     */
    private void stopBannerAutoScroll() {
        if (bannerHandler != null && bannerRunnable != null) {
            bannerHandler.removeCallbacks(bannerRunnable);
        }
    }

    /**
     * Fetch home offers from API
     */
    private void fetchHomeOffers() {
        Log.d(TAG, "Fetching home offers...");
        
        Call<JsonObject> call = APIClient.getInterface().getHomeOffers();
        call.enqueue(new retrofit2.Callback<JsonObject>() {
            @Override
            public void onResponse(Call<JsonObject> call, retrofit2.Response<JsonObject> response) {
                if (getActivity() == null || binding == null) return;
                
                try {
                    if (response.body() != null) {
                        Log.d(TAG, "Home Offers API Response: " + response.body().toString());
                        JsonObject responseObj = response.body();
                        
                        if (responseObj.has("Result") && 
                            responseObj.get("Result").getAsString().equalsIgnoreCase("true") &&
                            responseObj.has("Offers")) {
                            
                            com.google.gson.JsonArray offersArray = responseObj.getAsJsonArray("Offers");
                            if (offersArray != null && offersArray.size() > 0) {
                                homeOfferList.clear();
                                
                                for (int i = 0; i < offersArray.size(); i++) {
                                    JsonObject offerObj = offersArray.get(i).getAsJsonObject();
                                    com.cscodetech.eatggy.model.HomeOffer item = new Gson().fromJson(offerObj, com.cscodetech.eatggy.model.HomeOffer.class);
                                    homeOfferList.add(item);
                                }
                                
                                // Setup adapter
                                homeOfferAdapter = new com.cscodetech.eatggy.adepter.HomeOfferAdapter(getActivity(), homeOfferList);
                                
                                // Set click listener for offers
                                homeOfferAdapter.setOnOfferClickListener(new com.cscodetech.eatggy.adepter.HomeOfferAdapter.OnOfferClickListener() {
                                    @Override
                                    public void onOfferClick(com.cscodetech.eatggy.model.HomeOffer offer, int position) {
                                        // Navigate to OfferRestaurantsActivity
                                        Intent intent = new Intent(getActivity(), com.cscodetech.eatggy.activity.OfferRestaurantsActivity.class);
                                        intent.putExtra("offer_id", String.valueOf(offer.getId()));
                                        intent.putExtra("offer_title", offer.getTitle());
                                        startActivity(intent);
                                    }
                                });
                                
                                binding.recyclerHomeOffers.setAdapter(homeOfferAdapter);
                                binding.recyclerHomeOffers.setVisibility(View.VISIBLE);
                                
                                Log.d(TAG, "Home offers loaded: " + homeOfferList.size() + " offers");
                            }
                        }
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error parsing home offers: " + e.getMessage());
                    e.printStackTrace();
                }
            }
            
            @Override
            public void onFailure(Call<JsonObject> call, Throwable t) {
                Log.e(TAG, "Home offers API failed: " + t.getMessage());
            }
        });
    }

    // Start rotating the search EditText hint every HINT_UPDATE_DELAY milliseconds
    private void startSearchHintRotation() {
        try {
            if (hintHandler == null) hintHandler = new Handler(Looper.getMainLooper());
            hintRunnable = new Runnable() {
                @Override
                public void run() {
                    if (binding != null && binding.searchBar != null) {
                        String hint = "Search for '" + searchHints[hintIndex] + "'";
                        binding.searchBar.setHint(hint);
                        hintIndex = (hintIndex + 1) % searchHints.length;
                        hintHandler.postDelayed(this, HINT_UPDATE_DELAY);
                    }
                }
            };
            hintHandler.post(hintRunnable);
        } catch (Exception e) {
            Log.e(TAG, "startSearchHintRotation error: " + e.getMessage());
        }
    }

    private void stopSearchHintRotation() {
        try {
            if (hintHandler != null && hintRunnable != null) {
                hintHandler.removeCallbacks(hintRunnable);
            }
        } catch (Exception e) {
            Log.e(TAG, "stopSearchHintRotation error: " + e.getMessage());
        } finally {
            hintHandler = null;
            hintRunnable = null;
        }
    }

    /**
     * Setup window insets to make banner extend behind status bar/notch
     * This prevents white gap at top by extending banner height instead of using padding
     */
    private void setupWindowInsets() {
        View bannerView = binding.bannerContainer;
        View overlayContent = binding.bannerOverlay;

        ViewCompat.setOnApplyWindowInsetsListener(bannerView, (v, insets) -> {
            int statusBarHeight = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top;

            if (statusBarHeight > 0) {
                // ✅ INCREASE banner height by statusBarHeight (fills behind notch - NO white gap)
                ViewGroup.LayoutParams bannerParams = bannerView.getLayoutParams();
                int originalHeight = dpToPx(350); // 350dp from XML
                bannerParams.height = originalHeight + statusBarHeight;
                bannerView.setLayoutParams(bannerParams);

                // ✅ Push overlay content down by statusBarHeight (prevents overlap with status bar)
                overlayContent.setPadding(
                        overlayContent.getPaddingLeft(),
                        statusBarHeight + dpToPx(16), // Status bar height + 16dp base padding
                        overlayContent.getPaddingRight(),
                        overlayContent.getPaddingBottom()
                );

                Log.d(TAG, "Window insets applied - Status bar height: " + statusBarHeight + "px, Banner height: " + (originalHeight + statusBarHeight) + "px");
            }

            return WindowInsetsCompat.CONSUMED;
        });

        // ✅ Request insets to be dispatched immediately
        ViewCompat.requestApplyInsets(bannerView);
    }

    /**
     * Convert dp to pixels
     */
    private int dpToPx(int dp) {
        return (int) (dp * getResources().getDisplayMetrics().density);
    }

    

    private void updateAddressUI() {
        if (myAddress != null) {
            if (myAddress.getType() != null) {
                binding.txtType.setVisibility(View.VISIBLE);
                binding.txtType.setText(myAddress.getType());
            } else {
                binding.txtType.setVisibility(View.GONE);
            }
            binding.txtAddress.setText(myAddress.getAddress());
        } else {
            binding.txtType.setVisibility(View.GONE);
            binding.txtAddress.setText("Select Address");
        }
    }

    private void getHome() {
        getHomeWithCategory(null);
    }
    
    private void getHomeWithCategory(String catId) {
        Log.d(TAG, "Starting getHome API call with catId: " + catId);
        
        // Show shimmer for restaurants and hide recyclerview
        if (binding.shimmerRestaurantsContainer != null) {
            binding.shimmerRestaurantsContainer.startShimmer();
            binding.shimmerRestaurantsContainer.setVisibility(View.VISIBLE);
        }
        if (binding.recyclerRestorent != null) {
            binding.recyclerRestorent.setVisibility(View.GONE);
        }
        
        JSONObject jsonObject = new JSONObject();
        try {
            // Handle guest users with null user/address
            String userId = (user != null && user.getId() != null) ? user.getId() : "0";
            String latitude = (myAddress != null && myAddress.getLatMap() != null) ? myAddress.getLatMap() : "0";
            String longitude = (myAddress != null && myAddress.getLongMap() != null) ? myAddress.getLongMap() : "0";
            
            jsonObject.put("uid", userId);
            jsonObject.put("lats", latitude);
            jsonObject.put("longs", longitude);
            jsonObject.put("service_type", "Food Delivery");
            jsonObject.put("delivery_type", "food");
            
            // Add catid if cuisine is selected
            if (catId != null && !catId.isEmpty()) {
                jsonObject.put("catid", catId);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        RequestBody bodyRequest = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
        Call<JsonObject> call = APIClient.getInterface().getHome(bodyRequest);
        GetResult getResult = new GetResult();
        getResult.setMyListener(this);
        // Use catId parameter directly to determine callNo
        getResult.callForLogin(call, (catId != null && !catId.isEmpty()) ? "2" : "1");
    }

    @Override
    public void callback(JsonObject result, String callNo) {
        try {
            Log.d(TAG, "Callback received for callNo: " + callNo);
            custPrograssbar.closePrograssBar();
            
            // Stop and hide shimmer
            if (binding.shimmerRestaurantsContainer != null) {
                binding.shimmerRestaurantsContainer.stopShimmer();
                binding.shimmerRestaurantsContainer.setVisibility(View.GONE);
            }
            if (binding.recyclerRestorent != null) {
                binding.recyclerRestorent.setVisibility(View.VISIBLE);
            }
            
            if (callNo.equalsIgnoreCase("1")) {
                Log.d(TAG, "Processing home API response");
                Home home = new Gson().fromJson(result.toString(), Home.class);
                if (home.getResult().equalsIgnoreCase("true")) {
                    currentHomeData = home;
                    
                    sessionManager.setIntData(SessionManager.istip, home.getResultData().getMainData().getIsTip());
                    sessionManager.setStringData(SessionManager.tips, home.getResultData().getMainData().getTip());
                    sessionManager.setIntData(SessionManager.istax, home.getResultData().getMainData().getIsTax());
                    sessionManager.setStringData(SessionManager.taxs, home.getResultData().getMainData().getTax());
                    sessionManager.setStringData(SessionManager.walletname, home.getResultData().getMainData().getWname());
                    sessionManager.setStringData(SessionManager.currency, home.getResultData().getMainData().getCurrency());

                    // Banner video is already set up in setupRecyclerViews()

                    // Store and filter popular restaurants
                    allPopularRestaurants = home.getResultData().getPopularRestuarant();
                    filterFastDeliveryRestaurants();

                    // Set Popular Restaurants Adapter with initial data (Top Rated)
                    if (allPopularRestaurants != null && !allPopularRestaurants.isEmpty()) {
                        popularRestaurantsAdp = new PopularRestaurantsAdp(getActivity(), allPopularRestaurants, this);
                        binding.recyclerPopular.setAdapter(popularRestaurantsAdp);
                    }

                    // Set Cuisines Adapter with click listener
                    try {
                        if (binding.recyclerCuisines != null && home.getResultData().getCatlist() != null) {
                            cuisineAdp = new CuisineAdp(getActivity(), home.getResultData().getCatlist(), this);
                            binding.recyclerCuisines.setAdapter(cuisineAdp);
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }

                    // Set All Restaurants Adapter with new design (horizontal products)
                    // Store original list for veg filter
                    allRestaurants = home.getResultData().getRestuarantData();
                    restaurantWithProductsAdapter = new RestaurantWithProductsAdapter(getActivity(), allRestaurants, this);
                    binding.recyclerRestorent.setAdapter(restaurantWithProductsAdapter);
                    
                    // Apply veg filter if enabled
                    if (isVegFilterEnabled) {
                        filterRestaurantsByVegType();
                    }

                    // Note section removed from UI
                    // if (home.getResultData().getMainData().getSnote().equalsIgnoreCase("1")) {
                    //     binding.lvlNote.setVisibility(View.VISIBLE);
                    //     binding.txtSnote.setText(home.getResultData().getMainData().getNote());
                    // } else {
                    //     binding.lvlNote.setVisibility(View.GONE);
                    // }

                    if (home.getResultData().getMainData().getIsDmode().equalsIgnoreCase("1")) {
                        HomeActivity.getInstance().isDevlopermode();
                    }
                    
                    // Fetch banner after home data loads (to avoid static listener conflict)
                    fetchFoodDeliveryBanner();
                    
                    // Fetch banner slider
                    fetchBannerSlider();
                    
                    // Fetch home offers
                    fetchHomeOffers();
                }
            } else if (callNo.equalsIgnoreCase("2")) {
                // Cuisine filtered API response - only update restaurants
                Log.d(TAG, "Processing cuisine filtered API response");
                Home home = new Gson().fromJson(result.toString(), Home.class);
                if (home.getResult().equalsIgnoreCase("true")) {
                    // Update only All Restaurants section
                    // Check if restaurant data is null or empty
                    if (home.getResultData() != null && home.getResultData().getRestuarantData() != null) {
                        // Store original list for veg filter
                        allRestaurants = home.getResultData().getRestuarantData();
                        restaurantWithProductsAdapter = new RestaurantWithProductsAdapter(getActivity(), allRestaurants, this);
                        binding.recyclerRestorent.setAdapter(restaurantWithProductsAdapter);
                        
                        // Apply veg filter if enabled
                        if (isVegFilterEnabled) {
                            filterRestaurantsByVegType();
                        }
                        
                        Log.d(TAG, "Restaurants updated: " + allRestaurants.size() + " items");
                    } else {
                        // No restaurants found for this category - show empty list
                        allRestaurants = new ArrayList<>();
                        restaurantWithProductsAdapter = new RestaurantWithProductsAdapter(getActivity(), allRestaurants, this);
                        binding.recyclerRestorent.setAdapter(restaurantWithProductsAdapter);
                        Log.d(TAG, "No restaurants found for selected category");
                    }
                } else {
                    // API returned false - no restaurants available for this category
                    Log.d(TAG, "API returned false - no restaurants for selected category");
                    allRestaurants = new ArrayList<>();
                    restaurantWithProductsAdapter = new RestaurantWithProductsAdapter(getActivity(), allRestaurants, this);
                    binding.recyclerRestorent.setAdapter(restaurantWithProductsAdapter);
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Error in callback: " + e.getMessage());
            e.printStackTrace();
            custPrograssbar.closePrograssBar();
            
            // Stop shimmer on error
            if (binding.shimmerRestaurantsContainer != null) {
                binding.shimmerRestaurantsContainer.stopShimmer();
                binding.shimmerRestaurantsContainer.setVisibility(View.GONE);
            }
            if (binding.recyclerRestorent != null) {
                binding.recyclerRestorent.setVisibility(View.VISIBLE);
            }
        }
    }
    
    // CuisineAdp.CuisineClickListener implementation
    @Override
    public void onCuisineSelected(String catId, String title, int position) {
        Log.d(TAG, "Cuisine selected: " + title + " (catId: " + catId + ")");
        selectedCatId = catId;
        
        // Hide banner slider, 99 Store section, and More on Foodzippy section
        if (binding.recyclerBannerSlider != null) {
            binding.recyclerBannerSlider.setVisibility(View.GONE);
        }
        if (binding.zippyCafeSection != null) {
            binding.zippyCafeSection.setVisibility(View.GONE);
        }
        if (binding.txtMoreOnFoodzippyTitle != null) {
            binding.txtMoreOnFoodzippyTitle.setVisibility(View.GONE);
        }
        if (binding.layoutMoreOnFoodzippy != null) {
            binding.layoutMoreOnFoodzippy.setVisibility(View.GONE);
        }
        
        getHomeWithCategory(catId);
    }
    
    @Override
    public void onCuisineDeselected() {
        Log.d(TAG, "Cuisine deselected, loading all restaurants");
        selectedCatId = null;
        
        // Show banner slider, 99 Store section, and More on Foodzippy section
        if (binding.recyclerBannerSlider != null) {
            binding.recyclerBannerSlider.setVisibility(View.VISIBLE);
        }
        if (binding.zippyCafeSection != null) {
            binding.zippyCafeSection.setVisibility(View.VISIBLE);
        }
        if (binding.txtMoreOnFoodzippyTitle != null) {
            binding.txtMoreOnFoodzippyTitle.setVisibility(View.VISIBLE);
        }
        if (binding.layoutMoreOnFoodzippy != null) {
            binding.layoutMoreOnFoodzippy.setVisibility(View.VISIBLE);
        }
        
        getHomeWithCategory(null);
    }

    @Override
    public void onCategoryItem(String cid, String title, String image) {
        startActivity(new Intent(getActivity(), RestorentListActivity.class).putExtra("cid", cid).putExtra("title", title).putExtra("image", image));
    }

    @Override
    public void onBannerItem(BannerItem item, int position) {
        if (!item.getRid().equalsIgnoreCase("0")) {
            startActivity(new Intent(getActivity(), RestaurantsActivity.class).putExtra("rid", item.getRid()));
        }
    }

    @Override
    public void onRestaurantsItem(String rid, int position) {
        startActivity(new Intent(getActivity(), RestaurantsActivity.class).putExtra("rid", rid));
    }

    @Override
    public void onPopularRestaurantsItem(String rid, int position) {
        startActivity(new Intent(getActivity(), RestaurantsActivity.class).putExtra("rid", rid));
    }

    // RestaurantWithProductsAdapter interface methods
    @Override
    public void onRestaurantClick(String rid, int position) {
        startActivity(new Intent(getActivity(), RestaurantsActivity.class).putExtra("rid", rid));
    }

    @Override
    public void onViewItemsClick(String rid, int position) {
        startActivity(new Intent(getActivity(), RestaurantsActivity.class).putExtra("rid", rid));
    }

    @Override
    public void onCartUpdated() {
        // Update cart view when items are added/removed
        update();
    }

    @Override
    public void onResume() {
        super.onResume();
        // Resume video playback when fragment becomes visible
        if (videoBanner != null && !videoBanner.isPlaying()) {
            videoBanner.start();
        }
        
        // Resume banner auto-scroll
        if (bannerHandler != null && bannerRunnable != null && bannerList != null && bannerList.size() > 0) {
            bannerHandler.postDelayed(bannerRunnable, BANNER_SCROLL_DELAY);
        }
        
        if (changeAddress && custPrograssbar != null && sessionManager != null) {
            changeAddress = false;
            myAddress = sessionManager.getAddress();
            updateAddressUI();
            getHome();
        }
        
        // Update cart view when returning to fragment
        update();
    }

    private void setupBackToTopButton() {
        // Initially hide the button
        binding.fabBackToTop.setVisibility(View.GONE);
        
        // Add scroll listener to NestedScrollView
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            binding.nestedScrollView.setOnScrollChangeListener((View.OnScrollChangeListener) (v, scrollX, scrollY, oldScrollX, oldScrollY) -> {
                // Show button when scrolled more than 500 pixels
                if (scrollY > 500) {
                    binding.fabBackToTop.setVisibility(View.VISIBLE);
                } else {
                    binding.fabBackToTop.setVisibility(View.GONE);
                }
            });
        }
        
        // Handle click to scroll to top
        binding.fabBackToTop.setOnClickListener(v -> {
            binding.nestedScrollView.smoothScrollTo(0, 0);
        });
    }
    
    /**
     * Adjust Back to Top button margin from bottom
     */
    private void adjustBackToTopMargin(int marginDp) {
        if (binding.fabBackToTop != null) {
            android.widget.FrameLayout.LayoutParams params = 
                (android.widget.FrameLayout.LayoutParams) binding.fabBackToTop.getLayoutParams();
            
            // Convert dp to pixels
            float scale = getResources().getDisplayMetrics().density;
            int marginPx = (int) (marginDp * scale + 0.5f);
            
            params.bottomMargin = marginPx;
            binding.fabBackToTop.setLayoutParams(params);
        }
    }
    
    /**
     * Adjust RecyclerView bottom padding dynamically
     */
    private void adjustRecyclerViewPadding(int paddingDp) {
        if (binding.recyclerRestorent != null) {
            // Convert dp to pixels
            float scale = getResources().getDisplayMetrics().density;
            int paddingPx = (int) (paddingDp * scale + 0.5f);
            
            binding.recyclerRestorent.setPadding(
                binding.recyclerRestorent.getPaddingLeft(),
                binding.recyclerRestorent.getPaddingTop(),
                binding.recyclerRestorent.getPaddingRight(),
                paddingPx
            );
        }
    }
    
    private void setupTabs() {
        // Top Rated tab click
        binding.tabTopRated.setOnClickListener(v -> {
            if (!isTopRatedSelected) {
                isTopRatedSelected = true;
                
                // Animate tab selection
                animateTabSelection(binding.tabTopRated, binding.tabFoodIn10Mins);
                
                // Update tab UI
                binding.tabTopRated.setBackgroundResource(R.drawable.tab_selected_grey_bg);
                binding.tabTopRated.setTextColor(Color.parseColor("#E23744"));
                
                binding.tabFoodIn10Mins.setBackgroundColor(Color.TRANSPARENT);
                binding.tabFoodIn10Mins.setTextColor(Color.parseColor("#666666"));
                
                // Show all popular restaurants with fade animation
                if (allPopularRestaurants != null && popularRestaurantsAdp != null) {
                    animateRestaurantListChange(() -> popularRestaurantsAdp.updateList(allPopularRestaurants));
                }
            }
        });
        
        // Food in 10 mins tab click
        binding.tabFoodIn10Mins.setOnClickListener(v -> {
            if (isTopRatedSelected) {
                isTopRatedSelected = false;
                
                // Animate tab selection
                animateTabSelection(binding.tabFoodIn10Mins, binding.tabTopRated);
                
                // Update tab UI
                binding.tabFoodIn10Mins.setBackgroundResource(R.drawable.tab_selected_grey_bg);
                binding.tabFoodIn10Mins.setTextColor(Color.parseColor("#E23744"));
                
                binding.tabTopRated.setBackgroundColor(Color.TRANSPARENT);
                binding.tabTopRated.setTextColor(Color.parseColor("#666666"));
                
                // Show only restaurants with delivery time <= 10 mins with fade animation
                if (fastDeliveryRestaurants != null && popularRestaurantsAdp != null) {
                    animateRestaurantListChange(() -> popularRestaurantsAdp.updateList(fastDeliveryRestaurants));
                }
            }
        });
    }
    
    /**
     * Animate tab selection with scale and fade effect
     */
    private void animateTabSelection(TextView selectedTab, TextView deselectedTab) {
        // Scale up selected tab
        selectedTab.animate()
            .scaleX(1.05f)
            .scaleY(1.05f)
            .setDuration(200)
            .withEndAction(() -> {
                selectedTab.animate()
                    .scaleX(1.0f)
                    .scaleY(1.0f)
                    .setDuration(100)
                    .start();
            })
            .start();
        
        // Fade effect on deselected tab
        deselectedTab.animate()
            .alpha(0.7f)
            .setDuration(150)
            .withEndAction(() -> {
                deselectedTab.animate()
                    .alpha(1.0f)
                    .setDuration(150)
                    .start();
            })
            .start();
    }
    
    /**
     * Animate restaurant list change with fade effect
     */
    private void animateRestaurantListChange(Runnable updateAction) {
        if (binding.recyclerPopular != null) {
            // Fade out
            binding.recyclerPopular.animate()
                .alpha(0.0f)
                .setDuration(150)
                .withEndAction(() -> {
                    // Update list
                    updateAction.run();
                    
                    // Fade in
                    binding.recyclerPopular.animate()
                        .alpha(1.0f)
                        .setDuration(200)
                        .start();
                })
                .start();
        } else {
            // No animation, just update
            updateAction.run();
        }
    }
    
    private void filterFastDeliveryRestaurants() {
        fastDeliveryRestaurants = new ArrayList<>();
        if (allPopularRestaurants != null) {
            for (RestuarantDataItem restaurant : allPopularRestaurants) {
                try {
                    String deliveryTime = restaurant.getRestDeliverytime();
                    if (deliveryTime != null && !deliveryTime.isEmpty()) {
                        // Parse delivery time (assuming format like "10 mins" or "10")
                        String timeStr = deliveryTime.replaceAll("[^0-9]", "");
                        if (!timeStr.isEmpty()) {
                            int time = Integer.parseInt(timeStr);
                            if (time <= 10) {
                                fastDeliveryRestaurants.add(restaurant);
                            }
                        }
                    }
                } catch (NumberFormatException e) {
                    Log.e(TAG, "Error parsing delivery time: " + e.getMessage());
                }
            }
        }
    }
    private void showBannerWithAnimation() {
        if (bannerContainer != null && getActivity() != null) {
            bannerContainer.setVisibility(View.VISIBLE);
            try {
                Animation slideDown = AnimationUtils.loadAnimation(getActivity(), R.anim.slide_down);
                bannerContainer.startAnimation(slideDown);
            } catch (Exception e) {
                Log.e(TAG, "Animation error: " + e.getMessage());
            }
        }
    }
    @Override
    public void onPause() {
        super.onPause();
        // Pause video when fragment is not visible
        if (videoBanner != null && videoBanner.isPlaying()) {
            videoBanner.pause();
        }
        
        // Pause banner auto-scroll
        stopBannerAutoScroll();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        instance = null;
        // Stop banner auto-scroll
        stopBannerAutoScroll();
        // Stop search hint rotation to avoid handler leaks
        stopSearchHintRotation();
        // Stop and release video resources
        if (videoBanner != null) {
            videoBanner.stopPlayback();
            videoBanner = null;
        }
        binding = null;
    }
    
    private void setupCartView() {
        lvl_viewcart = binding.lvlViewcart;
        txt_item = binding.txtItem;
        txt_total = binding.txtTotal;
        txt_viewcart = binding.txtViewcart;
        
        // Handle View Cart click
        if (txt_viewcart != null) {
            txt_viewcart.setOnClickListener(v -> {
                startActivity(new Intent(getActivity(), CartActivity.class));
            });
        }
        
        // Don't call update() here - let onResume handle it
    }
    
    private void setupVegToggle() {
        if (binding.switchVeg != null) {
            binding.switchVeg.setOnCheckedChangeListener((buttonView, isChecked) -> {
                isVegFilterEnabled = isChecked;
                filterRestaurantsByVegType();
            });
        }
    }
    
    private void filterRestaurantsByVegType() {
        if (allRestaurants == null || allRestaurants.isEmpty()) {
            return;
        }
        
        List<RestuarantDataItem> filteredList;
        
        if (isVegFilterEnabled) {
            // Show only veg restaurants (rest_is_veg == 1)
            filteredList = new ArrayList<>();
            for (RestuarantDataItem restaurant : allRestaurants) {
                if (restaurant.getRestIsVeg() == 1) {
                    filteredList.add(restaurant);
                }
            }
        } else {
            // Show all restaurants
            filteredList = new ArrayList<>(allRestaurants);
        }
        
        // Update the adapter with filtered list
        if (restaurantWithProductsAdapter != null) {
            restaurantWithProductsAdapter.updateList(filteredList);
        }
    }
    
    public void update() {
        // Ensure myHelper is initialized
        if (myHelper == null && getActivity() != null) {
            myHelper = new MyHelper(getActivity());
        }
        
        // Check if all required views are available
        if (myHelper == null || lvl_viewcart == null || txt_item == null || txt_total == null) {
            return;
        }
        
        try {
            List<MenuitemDataItem> itemList = myHelper.getCData();
            if (itemList == null || itemList.size() == 0) {
                lvl_viewcart.setVisibility(View.GONE);
            } else {
                lvl_viewcart.setVisibility(View.VISIBLE);
                double total = 0;
                double aprice;
                for (MenuitemDataItem item : itemList) {
                    aprice = 0;
                    if (item.getAddonPrice() != null) {
                        String[] separated = item.getAddonPrice().split(",");
                        for (String price : separated) {
                            try {
                                aprice += Double.parseDouble(price);
                            } catch (NumberFormatException e) {
                                e.printStackTrace();
                            }
                        }
                    }
                    double temptotal = aprice + item.getPrice();
                    total += (temptotal * item.getQty());
                }
                txt_total.setText(sessionManager.getStringData(SessionManager.currency) + total);
                txt_item.setText(itemList.size() + " " + getString(R.string.item) + " ");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    private void showOfferPopupIfFirstTime() {
        try {
            // Check if popup has been shown before
            android.content.SharedPreferences prefs = getActivity().getSharedPreferences("AppPrefs", android.content.Context.MODE_PRIVATE);
            boolean hasShownPopup = prefs.getBoolean("has_shown_offer_popup", false);
            
            if (!hasShownPopup) {
                // Create bottom sheet dialog
                com.google.android.material.bottomsheet.BottomSheetDialog bottomSheetDialog = 
                    new com.google.android.material.bottomsheet.BottomSheetDialog(getActivity());
                
                View view = LayoutInflater.from(getActivity()).inflate(R.layout.dialog_offer_popup, null);
                bottomSheetDialog.setContentView(view);
                
                // Setup close button
                android.widget.ImageView btnClose = view.findViewById(R.id.btn_close);
                btnClose.setOnClickListener(v -> bottomSheetDialog.dismiss());
                
                // Setup shop now button
                androidx.cardview.widget.CardView btnShopNow = view.findViewById(R.id.btn_shop_now);
                btnShopNow.setOnClickListener(v -> bottomSheetDialog.dismiss());
                
                // Start countdown timer
                android.widget.TextView txtTimer = view.findViewById(R.id.txt_timer);
                new android.os.CountDownTimer(11 * 60 * 60 * 1000 + 43 * 60 * 1000 + 52 * 1000, 1000) {
                    public void onTick(long millisUntilFinished) {
                        long hours = (millisUntilFinished / (1000 * 60 * 60)) % 24;
                        long minutes = (millisUntilFinished / (1000 * 60)) % 60;
                        long seconds = (millisUntilFinished / 1000) % 60;
                        txtTimer.setText(String.format("Offer expires in %02d:%02d:%02d", hours, minutes, seconds));
                    }
                    
                    public void onFinish() {
                        txtTimer.setText("Offer expired");
                    }
                }.start();
                
                bottomSheetDialog.show();
                
                // Mark popup as shown
                prefs.edit().putBoolean("has_shown_offer_popup", true).apply();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    /**
     * Show ZippyCafe cashback popup every time home screen opens
     */
    private void showCashbackPopup() {
        try {
            // Create bottom sheet dialog
            com.google.android.material.bottomsheet.BottomSheetDialog bottomSheetDialog = 
                new com.google.android.material.bottomsheet.BottomSheetDialog(getActivity());
            
            View view = LayoutInflater.from(getActivity()).inflate(R.layout.bottom_sheet_cashback, null);
            bottomSheetDialog.setContentView(view);
            
            // Load animated GIF using Glide
            android.widget.ImageView imgCashbackBanner = view.findViewById(R.id.img_cashback_banner);
            Glide.with(getActivity())
                .asGif()
                .load(R.drawable.cashback_banner_2)
                .into(imgCashbackBanner);
            
            // Setup close button
            android.widget.ImageView imgClose = view.findViewById(R.id.img_close);
            imgClose.setOnClickListener(v -> bottomSheetDialog.dismiss());
            
            bottomSheetDialog.show();
        } catch (Exception e) {
            e.printStackTrace();
            Log.e(TAG, "Error showing cashback popup: " + e.getMessage());
        }
    }
    
    /**
     * Setup ZippyCafe 99 Store section with sample data
     * Similar to Swiggy's 99 Store UI
     */
    private void setupZippyCafeSection() {
        if (binding == null || binding.recyclerZippyCafe == null) return;
        
        // Create sample data for ZippyCafe items
        List<ZippyCafeItem> zippyCafeItems = new ArrayList<>();
        
        // Sample items (similar to Swiggy 99 Store)
        zippyCafeItems.add(new ZippyCafeItem(
            "1", "Masala dosa", "food_mixed_vegetables.jpg", "199", "89", "3.9", "162", "The Madras Kitchen", "1", "1"
        ));
        zippyCafeItems.add(new ZippyCafeItem(
            "2", "Muradabadi Chicken Biryani", "food_mixed_vegetables.jpg", "120", "39", "4.4", "298", "Pratap Chicken", "2", "0"
        ));
        zippyCafeItems.add(new ZippyCafeItem(
            "3", "Cheesy Vegetable Grilled Sandwich", "food_mixed_vegetables.jpg", "120", "89", "4.2", "7", "Bean There Cafe", "3", "1"
        ));
        zippyCafeItems.add(new ZippyCafeItem(
            "4", "Paneer Butter Masala", "food_mixed_vegetables.jpg", "180", "99", "4.5", "120", "Punjab Kitchen", "4", "1"
        ));
        zippyCafeItems.add(new ZippyCafeItem(
            "5", "Chicken Momos", "food_mixed_vegetables.jpg", "150", "79", "4.1", "85", "Momo Express", "5", "0"
        ));
        
        // Setup adapter
        ZippyCafeAdapter adapter = new ZippyCafeAdapter(getActivity(), zippyCafeItems, new ZippyCafeAdapter.ZippyCafeClickListener() {
            @Override
            public void onZippyCafeItemClick(ZippyCafeItem item, int position) {
                // Navigate to restaurant when card is clicked
                if (item.getRestaurantId() != null && !item.getRestaurantId().isEmpty()) {
                    Intent intent = new Intent(getActivity(), RestaurantsActivity.class);
                    intent.putExtra("rid", item.getRestaurantId());
                    intent.putExtra("title", item.getRestaurantName());
                    startActivity(intent);
                }
            }

            @Override
            public void onZippyCafeAddClick(ZippyCafeItem item, int position) {
                // Add to cart functionality
                // TODO: Implement add to cart logic
                android.widget.Toast.makeText(getActivity(), item.getFoodName() + " added to cart", android.widget.Toast.LENGTH_SHORT).show();
            }
        });
        
        binding.recyclerZippyCafe.setAdapter(adapter);
        
        // Setup See All click
        if (binding.txtZippySeeAll != null) {
            binding.txtZippySeeAll.setOnClickListener(v -> {
                // Navigate to full ZippyCafe list
                android.widget.Toast.makeText(getActivity(), "See All ZippyCafe items", android.widget.Toast.LENGTH_SHORT).show();
            });
        }
    }
    
    /**
     * Setup More on Foodzippy section click handlers
     * Navigates to respective bottom navigation tabs
     */
    private void setupMoreOnFoodzippySection() {
        if (binding == null) return;
        
        // Flash card - Navigate to Flash tab
        if (binding.cardFlash != null) {
            binding.cardFlash.setOnClickListener(v -> {
                if (getActivity() instanceof HomeActivity) {
                    HomeActivity homeActivity = (HomeActivity) getActivity();
                    homeActivity.findViewById(R.id.bottom_navigation);
                    com.google.android.material.bottomnavigation.BottomNavigationView bottomNav = 
                        homeActivity.findViewById(R.id.bottom_navigation);
                    if (bottomNav != null) {
                        bottomNav.setSelectedItemId(R.id.menu_flash);
                    }
                }
            });
        }
        
        // High Protein card - Navigate to High Protein tab
        if (binding.cardHighProtein != null) {
            binding.cardHighProtein.setOnClickListener(v -> {
                if (getActivity() instanceof HomeActivity) {
                    HomeActivity homeActivity = (HomeActivity) getActivity();
                    com.google.android.material.bottomnavigation.BottomNavigationView bottomNav = 
                        homeActivity.findViewById(R.id.bottom_navigation);
                    if (bottomNav != null) {
                        bottomNav.setSelectedItemId(R.id.menu_high_protein);
                    }
                }
            });
        }
        
        // Reorder card - Navigate to Reorder tab
        if (binding.cardReorder != null) {
            binding.cardReorder.setOnClickListener(v -> {
                if (getActivity() instanceof HomeActivity) {
                    HomeActivity homeActivity = (HomeActivity) getActivity();
                    com.google.android.material.bottomnavigation.BottomNavigationView bottomNav = 
                        homeActivity.findViewById(R.id.bottom_navigation);
                    if (bottomNav != null) {
                        bottomNav.setSelectedItemId(R.id.menu_reorder);
                    }
                }
            });
        }
    }
}

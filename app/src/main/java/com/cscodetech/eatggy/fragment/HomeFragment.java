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
import android.widget.VideoView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cscodetech.eatggy.R;
import com.facebook.shimmer.ShimmerFrameLayout;
import com.cscodetech.eatggy.activity.DeliveryLocationActivity;
import com.cscodetech.eatggy.activity.HomeActivity;
import com.cscodetech.eatggy.activity.OffersActivity;
import com.cscodetech.eatggy.activity.RestaurantsActivity;
import com.cscodetech.eatggy.activity.RestorentListActivity;
import com.cscodetech.eatggy.adepter.BannerAdp;
import com.cscodetech.eatggy.adepter.CategoryAdp;
import com.cscodetech.eatggy.adepter.CuisineAdp;
import com.cscodetech.eatggy.adepter.PopularRestaurantsAdp;
import com.cscodetech.eatggy.adepter.RestaurantsAdp;
import com.cscodetech.eatggy.adepter.RestaurantWithProductsAdapter;
import com.cscodetech.eatggy.databinding.FragmentHomeBinding;
import com.cscodetech.eatggy.model.BannerItem;
import com.cscodetech.eatggy.model.Home;
import com.cscodetech.eatggy.model.MyAddress;
import com.cscodetech.eatggy.model.RestuarantDataItem;
import com.cscodetech.eatggy.model.ServicesBannerDatum;
import com.cscodetech.eatggy.model.User;
import com.cscodetech.eatggy.retrofit.APIClient;
import com.cscodetech.eatggy.retrofit.GetResult;
import com.cscodetech.eatggy.utiles.BannerHelper;
import com.cscodetech.eatggy.utiles.CustPrograssbar;
import com.cscodetech.eatggy.utiles.SessionManager;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;

public class HomeFragment extends Fragment implements CategoryAdp.RecyclerTouchListener, BannerAdp.RecyclerTouchListener, RestaurantsAdp.RecyclerTouchListener, GetResult.MyListener, PopularRestaurantsAdp.RecyclerTouchListener, RestaurantWithProductsAdapter.RecyclerTouchListener, CuisineAdp.CuisineClickListener {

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
    private BannerHelper bannerHelper;
    private static final String TAG = "HomeFragment";
    
    // Store original lists for tab filtering
    private List<RestuarantDataItem> allPopularRestaurants;
    private List<RestuarantDataItem> fastDeliveryRestaurants;
    private boolean isTopRatedSelected = true;
    
    // Cuisine selection
    private String selectedCatId = null;
    private Home currentHomeData = null;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        custPrograssbar = new CustPrograssbar();
        sessionManager = new SessionManager(getActivity());
        user = sessionManager.getUserDetails("");

        if (user != null && user.getName() != null)
            binding.txtTitleCategory.setText(user.getName() + ", " + getResources().getString(R.string.what_s_on_your_mind));
        else
            binding.txtTitleCategory.setText(getResources().getString(R.string.what_s_on_your_mind));

        setupRecyclerViews();

        myAddress = sessionManager.getAddress();
        updateAddressUI();
        
        // Initialize banner helper (will fetch after home data loads)
        bannerHelper = new BannerHelper(getActivity());
        
        // Setup back to top button
        setupBackToTopButton();
        
        // Setup tabs
        setupTabs();
        
        getHome();

        binding.txtAddress.setOnClickListener(v -> startActivity(new Intent(getActivity(), DeliveryLocationActivity.class)));

        // Removed old scroll listener that was causing ClassCastException with new adapter

        return binding.getRoot();
    }

    private void setupRecyclerViews() {
        // Setup video banner - initially hidden, will be shown when API data loads
        videoBanner = binding.videoBanner;

        binding.recyclerCategory.setLayoutManager(new LinearLayoutManager(getActivity(), LinearLayoutManager.HORIZONTAL, false));
        binding.recyclerCategory.setItemAnimator(new DefaultItemAnimator());

        binding.recyclerRestorent.setLayoutManager(new LinearLayoutManager(getActivity(), LinearLayoutManager.VERTICAL, false));
        binding.recyclerRestorent.setItemAnimator(new DefaultItemAnimator());

        binding.recyclerPopular.setLayoutManager(new LinearLayoutManager(getActivity(), LinearLayoutManager.HORIZONTAL, false));
        binding.recyclerPopular.setItemAnimator(new DefaultItemAnimator());

        // Setup cuisines recycler with grid layout
        if (binding.recyclerCuisines != null) {
            binding.recyclerCuisines.setLayoutManager(new GridLayoutManager(getActivity(), 4));
            binding.recyclerCuisines.setItemAnimator(new DefaultItemAnimator());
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
                
                // Display the banner - supports mp4, gif, png
                BannerHelper.displayBanner(getActivity(), banner, 
                    binding.imgBanner, binding.videoBanner);
            }

            @Override
            public void onBannerFailed(String error) {
                if (getActivity() == null) {
                    Log.e(TAG, "Activity is null, cannot set fallback banner");
                    return;
                }
                Log.e(TAG, "Food Delivery Banner failed: " + error);
                // No fallback video available - raw animation files not included
                // Uri videoUri = Uri.parse("android.resource://" + getActivity().getPackageName() + "/" + R.raw.banner_video);
                // videoBanner.setVideoURI(videoUri);
                // videoBanner.setOnPreparedListener(mp -> {
                //     mp.setLooping(true);
                //     mp.setVolume(0f, 0f);
                //     mp.start();
                // });
                // videoBanner.start();
            }
        });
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
        getResult.callForLogin(call, selectedCatId != null ? "2" : "1");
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
                    popularRestaurantsAdp = new PopularRestaurantsAdp(getActivity(), allPopularRestaurants, this);
                    binding.recyclerPopular.setAdapter(popularRestaurantsAdp);

                    // Set Category Adapter (What's on your mind)
                    CategoryAdp categoryAdp = new CategoryAdp(getActivity(), home.getResultData().getCatlist(), this);
                    binding.recyclerCategory.setAdapter(categoryAdp);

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
                    restaurantWithProductsAdapter = new RestaurantWithProductsAdapter(getActivity(), home.getResultData().getRestuarantData(), this);
                    binding.recyclerRestorent.setAdapter(restaurantWithProductsAdapter);

                    if (home.getResultData().getMainData().getSnote().equalsIgnoreCase("1")) {
                        binding.lvlNote.setVisibility(View.VISIBLE);
                        binding.txtSnote.setText(home.getResultData().getMainData().getNote());
                    } else {
                        binding.lvlNote.setVisibility(View.GONE);
                    }

                    if (home.getResultData().getMainData().getIsDmode().equalsIgnoreCase("1")) {
                        HomeActivity.getInstance().isDevlopermode();
                    }
                    
                    // Fetch banner after home data loads (to avoid static listener conflict)
                    fetchFoodDeliveryBanner();
                }
            } else if (callNo.equalsIgnoreCase("2")) {
                // Cuisine filtered API response - only update restaurants
                Log.d(TAG, "Processing cuisine filtered API response");
                Home home = new Gson().fromJson(result.toString(), Home.class);
                if (home.getResult().equalsIgnoreCase("true")) {
                    // Update only All Restaurants section
                    restaurantWithProductsAdapter = new RestaurantWithProductsAdapter(getActivity(), home.getResultData().getRestuarantData(), this);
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
        getHomeWithCategory(catId);
    }
    
    @Override
    public void onCuisineDeselected() {
        Log.d(TAG, "Cuisine deselected, loading all restaurants");
        selectedCatId = null;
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
    public void onResume() {
        super.onResume();
        // Resume video playback when fragment becomes visible
        if (videoBanner != null && !videoBanner.isPlaying()) {
            videoBanner.start();
        }
        
        if (changeAddress && custPrograssbar != null && sessionManager != null) {
            changeAddress = false;
            myAddress = sessionManager.getAddress();
            updateAddressUI();
            getHome();
        }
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
    
    private void setupTabs() {
        // Top Rated tab click
        binding.tabTopRated.setOnClickListener(v -> {
            if (!isTopRatedSelected) {
                isTopRatedSelected = true;
                
                // Update tab UI
                binding.tabTopRated.setBackgroundResource(R.drawable.tab_selected_bg);
                binding.tabTopRated.setTextColor(Color.parseColor("#333333"));
                
                binding.tabFoodIn10Mins.setBackgroundColor(Color.TRANSPARENT);
                binding.tabFoodIn10Mins.setTextColor(Color.parseColor("#666666"));
                
                // Show all popular restaurants
                if (allPopularRestaurants != null && popularRestaurantsAdp != null) {
                    popularRestaurantsAdp.updateList(allPopularRestaurants);
                }
            }
        });
        
        // Food in 10 mins tab click
        binding.tabFoodIn10Mins.setOnClickListener(v -> {
            if (isTopRatedSelected) {
                isTopRatedSelected = false;
                
                // Update tab UI
                binding.tabFoodIn10Mins.setBackgroundResource(R.drawable.tab_selected_bg);
                binding.tabFoodIn10Mins.setTextColor(Color.parseColor("#333333"));
                
                binding.tabTopRated.setBackgroundColor(Color.TRANSPARENT);
                binding.tabTopRated.setTextColor(Color.parseColor("#666666"));
                
                // Show only restaurants with delivery time <= 10 mins
                if (fastDeliveryRestaurants != null && popularRestaurantsAdp != null) {
                    popularRestaurantsAdp.updateList(fastDeliveryRestaurants);
                }
            }
        });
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

    @Override
    public void onPause() {
        super.onPause();
        // Pause video when fragment is not visible
        if (videoBanner != null && videoBanner.isPlaying()) {
            videoBanner.pause();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        // Stop and release video resources
        if (videoBanner != null) {
            videoBanner.stopPlayback();
            videoBanner = null;
        }
        binding = null;
    }
}

package com.cscodetech.eatggy.fragment;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.VideoView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cscodetech.eatggy.R;
import com.facebook.shimmer.ShimmerFrameLayout;
import com.cscodetech.eatggy.activity.RestaurantsActivity;
import com.cscodetech.eatggy.adepter.RestaurantWithProductsAdapter;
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

public class FlashFragment extends Fragment implements RestaurantWithProductsAdapter.RecyclerTouchListener, GetResult.MyListener {

    private static final String TAG = "FlashFragment";
    
    private RecyclerView recyclerFlashRestaurants;
    private TextView txtNoRestaurants;
    private ImageView imgBanner;
    private VideoView videoFlashHeader;
    private ProgressBar loader;
    private ShimmerFrameLayout shimmerFlashContainer;
    
    private SessionManager sessionManager;
    private CustPrograssbar custPrograssbar;
    private User user;
    private MyAddress myAddress;
    private RestaurantWithProductsAdapter restaurantWithProductsAdapter;
    private List<RestuarantDataItem> flashRestaurants;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_flash, container, false);
        
        // Initialize session and user
        sessionManager = new SessionManager(getActivity());
        custPrograssbar = new CustPrograssbar();
        user = sessionManager.getUserDetails("");
        myAddress = sessionManager.getAddress();
        
        // Initialize views
        imgBanner = view.findViewById(R.id.img_flash_banner);
        videoFlashHeader = view.findViewById(R.id.video_flash_header);
        loader = view.findViewById(R.id.flash_banner_loader);
        recyclerFlashRestaurants = view.findViewById(R.id.recycler_flash_restaurants);
        txtNoRestaurants = view.findViewById(R.id.txt_no_flash_restaurants);
        shimmerFlashContainer = view.findViewById(R.id.shimmer_flash_container);
        
        // Setup RecyclerView
        if (recyclerFlashRestaurants != null) {
            recyclerFlashRestaurants.setLayoutManager(new LinearLayoutManager(getActivity(), LinearLayoutManager.VERTICAL, false));
        }
        
        // Completely clear all views to prevent cross-contamination
        if (getContext() != null) {
            com.bumptech.glide.Glide.with(getContext()).clear(imgBanner);
        }
        imgBanner.setImageDrawable(null);
        imgBanner.setImageBitmap(null);
        
        videoFlashHeader.suspend();
        videoFlashHeader.stopPlayback();
        videoFlashHeader.setVideoURI(null);
        
        // Force hide everything first
        videoFlashHeader.setVisibility(View.GONE);
        imgBanner.setVisibility(View.GONE);
        loader.setVisibility(View.VISIBLE);
        
        // Load banner from API
        loadFlashBanner(imgBanner, videoFlashHeader, loader);
        
        // Fetch restaurants
        getHomeData();
        
        return view;
    }
    
    private void getHomeData() {
        Log.d(TAG, "Starting getHome API call for Flash restaurants");
        
        // Show shimmer and hide RecyclerView
        if (shimmerFlashContainer != null) {
            shimmerFlashContainer.startShimmer();
            shimmerFlashContainer.setVisibility(View.VISIBLE);
        }
        if (recyclerFlashRestaurants != null) {
            recyclerFlashRestaurants.setVisibility(View.GONE);
        }
        if (txtNoRestaurants != null) {
            txtNoRestaurants.setVisibility(View.GONE);
        }
        
        JSONObject jsonObject = new JSONObject();
        try {
            String userId = (user != null && user.getId() != null) ? user.getId() : "0";
            String latitude = (myAddress != null && myAddress.getLatMap() != null) ? myAddress.getLatMap() : "0";
            String longitude = (myAddress != null && myAddress.getLongMap() != null) ? myAddress.getLongMap() : "0";
            
            jsonObject.put("uid", userId);
            jsonObject.put("lats", latitude);
            jsonObject.put("longs", longitude);
            jsonObject.put("service_type", "Food Delivery");
            jsonObject.put("delivery_type", "flash");
        } catch (Exception e) {
            e.printStackTrace();
        }
        RequestBody bodyRequest = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
        Call<JsonObject> call = APIClient.getInterface().getHome(bodyRequest);
        GetResult getResult = new GetResult();
        getResult.setMyListener(this);
        getResult.callForLogin(call, "1");
    }

    @Override
    public void callback(JsonObject result, String callNo) {
        try {
            Log.d(TAG, "Callback received for callNo: " + callNo);
            
            // Stop and hide shimmer
            if (shimmerFlashContainer != null) {
                shimmerFlashContainer.stopShimmer();
                shimmerFlashContainer.setVisibility(View.GONE);
            }
            
            if (callNo.equalsIgnoreCase("1")) {
                Log.d(TAG, "Processing home API response for Flash restaurants");
                Home home = new Gson().fromJson(result.toString(), Home.class);
                if (home.getResult().equalsIgnoreCase("true")) {
                    // Filter restaurants with delivery type "flash"
                    filterFlashRestaurants(home);
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Error in callback: " + e.getMessage());
            e.printStackTrace();
            
            // Stop and hide shimmer on error
            if (shimmerFlashContainer != null) {
                shimmerFlashContainer.stopShimmer();
                shimmerFlashContainer.setVisibility(View.GONE);
            }
        }
    }
    
    private void filterFlashRestaurants(Home home) {
        flashRestaurants = new ArrayList<>();
        
        // API now returns filtered restaurants based on delivery_type="flash"
        // So we directly use all restaurants from the response
        List<RestuarantDataItem> allRestaurants = home.getResultData().getRestuarantData();
        List<RestuarantDataItem> popularRestaurants = home.getResultData().getPopularRestuarant();
        
        // Add all restaurants from the response (API already filtered by delivery_type)
        if (allRestaurants != null && !allRestaurants.isEmpty()) {
            flashRestaurants.addAll(allRestaurants);
            Log.d(TAG, "Added " + allRestaurants.size() + " restaurants from RestuarantData");
        }
        
        // Also add popular restaurants if not already in list
        if (popularRestaurants != null && !popularRestaurants.isEmpty()) {
            for (RestuarantDataItem restaurant : popularRestaurants) {
                if (!isRestaurantInList(restaurant, flashRestaurants)) {
                    flashRestaurants.add(restaurant);
                }
            }
            Log.d(TAG, "Added popular restaurants, total now: " + flashRestaurants.size());
        }
        
        Log.d(TAG, "Total flash restaurants found: " + flashRestaurants.size());
        
        // Update UI
        if (getActivity() != null) {
            if (flashRestaurants.size() > 0) {
                if (recyclerFlashRestaurants != null) {
                    recyclerFlashRestaurants.setVisibility(View.VISIBLE);
                }
                if (txtNoRestaurants != null) {
                    txtNoRestaurants.setVisibility(View.GONE);
                }
                restaurantWithProductsAdapter = new RestaurantWithProductsAdapter(getActivity(), flashRestaurants, this);
                if (recyclerFlashRestaurants != null) {
                    recyclerFlashRestaurants.setAdapter(restaurantWithProductsAdapter);
                }
            } else {
                if (recyclerFlashRestaurants != null) {
                    recyclerFlashRestaurants.setVisibility(View.GONE);
                }
                if (txtNoRestaurants != null) {
                    txtNoRestaurants.setVisibility(View.VISIBLE);
                }
            }
        }
    }
    
    private boolean isRestaurantInList(RestuarantDataItem restaurant, List<RestuarantDataItem> list) {
        for (RestuarantDataItem item : list) {
            if (item.getRestId() != null && item.getRestId().equals(restaurant.getRestId())) {
                return true;
            }
        }
        return false;
    }

    // RestaurantWithProductsAdapter interface methods
    @Override
    public void onRestaurantClick(String rid, int position) {
        Log.d(TAG, "Restaurant clicked with rid: " + rid);
        startActivity(new Intent(getActivity(), RestaurantsActivity.class).putExtra("rid", rid));
    }

    @Override
    public void onViewItemsClick(String rid, int position) {
        Log.d(TAG, "View Items clicked with rid: " + rid);
        startActivity(new Intent(getActivity(), RestaurantsActivity.class).putExtra("rid", rid));
    }
    
    private void loadFlashBanner(ImageView imgBanner, VideoView videoView, ProgressBar loader) {
        if (getContext() == null || getActivity() == null || imgBanner == null || videoView == null || loader == null) {
            Log.e(TAG, "Cannot load banner - views or context is null");
            return;
        }
        
        SharedPreferences prefs = getContext().getSharedPreferences("FlashBannerCache", Context.MODE_PRIVATE);
        
        BannerHelper bannerHelper = new BannerHelper(getContext());
        bannerHelper.fetchBanner("Food Delivery", "Flash", new BannerHelper.BannerLoadCallback() {
            @Override
            public void onBannerLoaded(ServicesBannerDatum banner) {
                if (getContext() != null && getActivity() != null && imgBanner != null && videoView != null && loader != null && !isDetached()) {
                    Log.d(TAG, "Banner loaded from API: " + banner.getImg());
                    loader.setVisibility(View.GONE);
                    
                    String bannerUrl = banner.getImg();
                    if (bannerUrl != null && !bannerUrl.isEmpty()) {
                        SharedPreferences.Editor editor = prefs.edit();
                        editor.putString("flash_banner_url", bannerUrl);
                        editor.putLong("flash_banner_timestamp", System.currentTimeMillis());
                        editor.apply();
                    }
                    
                    BannerHelper.displayBanner(getContext(), banner, imgBanner, videoView);
                }
            }

            @Override
            public void onBannerFailed(String error) {
                Log.e(TAG, "Banner API failed: " + error);
                if (getActivity() != null && getContext() != null && !isDetached()) {
                    String cachedBannerUrl = prefs.getString("flash_banner_url", null);
                    if (cachedBannerUrl != null && !cachedBannerUrl.isEmpty()) {
                        Log.d(TAG, "Loading from cache after API failure: " + cachedBannerUrl);
                        loader.setVisibility(View.GONE);
                        loadBannerFromUrl(cachedBannerUrl, imgBanner, videoView);
                    } else {
                        loader.setVisibility(View.GONE);
                    }
                }
            }
        });
    }
    
    private void loadBannerFromUrl(String bannerUrl, ImageView imgBanner, VideoView videoView) {
        if (getContext() == null) return;
        
        com.bumptech.glide.Glide.with(getContext()).clear(imgBanner);
        imgBanner.setImageDrawable(null);
        videoView.stopPlayback();
        videoView.setVideoURI(null);
        
        String fullUrl = bannerUrl.startsWith("http") ? bannerUrl : APIClient.baseUrl + "/" + bannerUrl;
        String extension = getFileExtension(fullUrl).toLowerCase();
        
        if (extension.equals("mp4") || extension.equals("webm") || extension.equals("3gp") || extension.equals("avi")) {
            imgBanner.setVisibility(View.GONE);
            videoView.setVisibility(View.VISIBLE);
            Uri videoUri = Uri.parse(fullUrl);
            videoView.setVideoURI(videoUri);
            videoView.setOnPreparedListener(mp -> {
                mp.setLooping(true);
                videoView.start();
            });
        } else {
            videoView.setVisibility(View.GONE);
            imgBanner.setVisibility(View.VISIBLE);
            com.bumptech.glide.Glide.with(getContext())
                .load(fullUrl)
                .into(imgBanner);
        }
    }
    
    private String getFileExtension(String url) {
        if (url == null || url.isEmpty()) return "";
        int queryIndex = url.indexOf('?');
        if (queryIndex > 0) url = url.substring(0, queryIndex);
        int dotIndex = url.lastIndexOf('.');
        if (dotIndex > 0 && dotIndex < url.length() - 1) {
            return url.substring(dotIndex + 1);
        }
        return "";
    }
}


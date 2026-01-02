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
import com.cscodetech.eatggy.activity.RestaurantsActivity;
import com.cscodetech.eatggy.adepter.RestaurantsAdp;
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

public class HighProteinFragment extends Fragment implements RestaurantsAdp.RecyclerTouchListener, GetResult.MyListener {

    private static final String TAG = "HighProteinFragment";
    
    private RecyclerView recyclerHighProteinRestaurants;
    private TextView txtNoRestaurants;
    private ImageView imgBanner;
    private VideoView videoHighProteinHeader;
    private ProgressBar loader;
    
    private SessionManager sessionManager;
    private CustPrograssbar custPrograssbar;
    private User user;
    private MyAddress myAddress;
    private RestaurantsAdp restaurantsAdp;
    private List<RestuarantDataItem> highProteinRestaurants;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_high_protein, container, false);
        
        // Initialize session and user
        sessionManager = new SessionManager(getActivity());
        custPrograssbar = new CustPrograssbar();
        user = sessionManager.getUserDetails("");
        myAddress = sessionManager.getAddress();
        
        // Initialize views
        imgBanner = view.findViewById(R.id.img_hp_banner);
        videoHighProteinHeader = view.findViewById(R.id.video_high_protein_header);
        loader = view.findViewById(R.id.hp_banner_loader);
        recyclerHighProteinRestaurants = view.findViewById(R.id.recycler_high_protein_restaurants);
        txtNoRestaurants = view.findViewById(R.id.txt_no_high_protein_restaurants);
        
        // Setup RecyclerView
        if (recyclerHighProteinRestaurants != null) {
            recyclerHighProteinRestaurants.setLayoutManager(new LinearLayoutManager(getActivity(), LinearLayoutManager.VERTICAL, false));
        }
        
        // Completely clear all views to prevent cross-contamination
        if (getContext() != null) {
            com.bumptech.glide.Glide.with(getContext()).clear(imgBanner);
        }
        imgBanner.setImageDrawable(null);
        imgBanner.setImageBitmap(null);
        
        videoHighProteinHeader.suspend();
        videoHighProteinHeader.stopPlayback();
        videoHighProteinHeader.setVideoURI(null);
        
        // Force hide everything first
        videoHighProteinHeader.setVisibility(View.GONE);
        imgBanner.setVisibility(View.GONE);
        loader.setVisibility(View.VISIBLE);
        
        // Load banner from API
        loadHighProteinBanner(imgBanner, videoHighProteinHeader, loader);
        
        // Fetch restaurants
        getHomeData();
        
        return view;
    }
    
    private void getHomeData() {
        Log.d(TAG, "Starting getHome API call for High Protein restaurants");
        custPrograssbar.prograssCreate(getActivity());
        JSONObject jsonObject = new JSONObject();
        try {
            String userId = (user != null && user.getId() != null) ? user.getId() : "0";
            String latitude = (myAddress != null && myAddress.getLatMap() != null) ? myAddress.getLatMap() : "0";
            String longitude = (myAddress != null && myAddress.getLongMap() != null) ? myAddress.getLongMap() : "0";
            
            jsonObject.put("uid", userId);
            jsonObject.put("lats", latitude);
            jsonObject.put("longs", longitude);
            jsonObject.put("service_type", "Food Delivery");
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
            custPrograssbar.closePrograssBar();
            if (callNo.equalsIgnoreCase("1")) {
                Log.d(TAG, "Processing home API response for High Protein restaurants");
                Home home = new Gson().fromJson(result.toString(), Home.class);
                if (home.getResult().equalsIgnoreCase("true")) {
                    // Filter restaurants with delivery type "high-protein"
                    filterHighProteinRestaurants(home);
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Error in callback: " + e.getMessage());
            e.printStackTrace();
            custPrograssbar.closePrograssBar();
        }
    }
    
    private void filterHighProteinRestaurants(Home home) {
        highProteinRestaurants = new ArrayList<>();
        
        // Check all restaurants for high-protein delivery type
        List<RestuarantDataItem> allRestaurants = home.getResultData().getRestuarantData();
        List<RestuarantDataItem> popularRestaurants = home.getResultData().getPopularRestuarant();
        
        if (allRestaurants != null) {
            for (RestuarantDataItem restaurant : allRestaurants) {
                if (restaurant.hasDeliveryType("high-protein")) {
                    highProteinRestaurants.add(restaurant);
                    Log.d(TAG, "Found high-protein restaurant: " + restaurant.getRestTitle());
                }
            }
        }
        
        if (popularRestaurants != null) {
            for (RestuarantDataItem restaurant : popularRestaurants) {
                if (restaurant.hasDeliveryType("high-protein") && !isRestaurantInList(restaurant, highProteinRestaurants)) {
                    highProteinRestaurants.add(restaurant);
                    Log.d(TAG, "Found high-protein restaurant (popular): " + restaurant.getRestTitle());
                }
            }
        }
        
        Log.d(TAG, "Total high-protein restaurants found: " + highProteinRestaurants.size());
        
        // Update UI
        if (getActivity() != null) {
            if (highProteinRestaurants.size() > 0) {
                if (recyclerHighProteinRestaurants != null) {
                    recyclerHighProteinRestaurants.setVisibility(View.VISIBLE);
                }
                if (txtNoRestaurants != null) {
                    txtNoRestaurants.setVisibility(View.GONE);
                }
                restaurantsAdp = new RestaurantsAdp(getActivity(), highProteinRestaurants, this);
                if (recyclerHighProteinRestaurants != null) {
                    recyclerHighProteinRestaurants.setAdapter(restaurantsAdp);
                }
            } else {
                if (recyclerHighProteinRestaurants != null) {
                    recyclerHighProteinRestaurants.setVisibility(View.GONE);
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

    @Override
    public void onRestaurantsItem(String rid, int position) {
        Log.d(TAG, "Restaurant clicked with rid: " + rid);
        startActivity(new Intent(getActivity(), RestaurantsActivity.class).putExtra("rid", rid));
    }
    
    private void loadHighProteinBanner(ImageView imgBanner, VideoView videoView, ProgressBar loader) {
        SharedPreferences prefs = getContext().getSharedPreferences("HighProteinBannerCache", Context.MODE_PRIVATE);
        
        BannerHelper bannerHelper = new BannerHelper(getContext());
        bannerHelper.fetchBanner("Food Delivery", "High Protein", new BannerHelper.BannerLoadCallback() {
            @Override
            public void onBannerLoaded(ServicesBannerDatum banner) {
                if (getContext() != null && getActivity() != null) {
                    Log.d(TAG, "Banner loaded from API: " + banner.getImg());
                    loader.setVisibility(View.GONE);
                    
                    String bannerUrl = banner.getImg();
                    if (bannerUrl != null && !bannerUrl.isEmpty()) {
                        SharedPreferences.Editor editor = prefs.edit();
                        editor.putString("high_protein_banner_url", bannerUrl);
                        editor.putLong("high_protein_banner_timestamp", System.currentTimeMillis());
                        editor.apply();
                    }
                    
                    BannerHelper.displayBanner(getContext(), banner, imgBanner, videoView);
                }
            }

            @Override
            public void onBannerFailed(String error) {
                Log.e(TAG, "Banner API failed: " + error);
                if (getActivity() != null && getContext() != null) {
                    String cachedBannerUrl = prefs.getString("high_protein_banner_url", null);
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


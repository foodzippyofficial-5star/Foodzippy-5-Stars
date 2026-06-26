package com.cscodetech.foodzippy.fragment;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.VideoView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cscodetech.foodzippy.R;
import com.facebook.shimmer.ShimmerFrameLayout;
import com.cscodetech.foodzippy.activity.CartActivity;
import com.cscodetech.foodzippy.activity.RestaurantsActivity;
import com.cscodetech.foodzippy.adepter.BannerAdp;
import com.cscodetech.foodzippy.adepter.CuisineAdp;
import com.cscodetech.foodzippy.adepter.RestaurantWithProductsAdapter;
import com.cscodetech.foodzippy.adepter.FlashRestaurantAdapter;
import com.cscodetech.foodzippy.adepter.RestaurantsAdp;
import com.cscodetech.foodzippy.adepter.PopularBrandsAdapter;
import com.cscodetech.foodzippy.model.BannerItem;
import com.cscodetech.foodzippy.model.Home;
import com.cscodetech.foodzippy.model.MenuitemDataItem;
import com.cscodetech.foodzippy.model.MyAddress;
import com.cscodetech.foodzippy.model.RestuarantDataItem;
import com.cscodetech.foodzippy.model.ServicesBannerDatum;
import com.cscodetech.foodzippy.model.User;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.retrofit.GetResult;
import com.cscodetech.foodzippy.utiles.BannerHelper;
import com.cscodetech.foodzippy.utiles.CustPrograssbar;
import com.cscodetech.foodzippy.utiles.MyHelper;
import com.cscodetech.foodzippy.utiles.SessionManager;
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

public class FlashFragment extends Fragment implements GetResult.MyListener, CuisineAdp.CuisineClickListener {

    private static FlashFragment instance;
    private static final String TAG = "FlashFragment";
    
    private RecyclerView recyclerFlashRestaurants;
    private RecyclerView recyclerCuisines;
    private RecyclerView recyclerPopularRestaurants;
    private RecyclerView recyclerBannerSlider;
    private TextView txtNoRestaurants;
    private CuisineAdp cuisineAdp;
    private String selectedCatId = null;
    private ImageView imgBanner;
    private VideoView videoFlashHeader;
    private ProgressBar loader;
    private ShimmerFrameLayout shimmerFlashContainer;
    
    private SessionManager sessionManager;
    private CustPrograssbar custPrograssbar;
    private User user;
    private MyAddress myAddress;
    private FlashRestaurantAdapter flashRestaurantAdapter;
    private List<RestuarantDataItem> flashRestaurants;

    // Cursor pagination
    private String nextCursor = null;
    private boolean isLoadingMore = false;
    private boolean hasMoreData = true;
    private static final int PAGE_LIMIT = 7;
    
    // Cart UI elements
    private LinearLayout lvl_viewcart;
    private TextView txt_item;
    private TextView txt_total;
    private TextView txt_viewcart;
    private MyHelper myHelper;
    
    // Banner slider variables
    private BannerAdp bannerAdp;
    private List<BannerItem> bannerList = new ArrayList<>();
    private Handler bannerHandler;
    private Runnable bannerRunnable;
    private int currentBannerPosition = 0;
    private static final int BANNER_SCROLL_DELAY = 3000; // 3 seconds
    
    public static FlashFragment getInstance() {
        return instance;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        instance = this;
        View view = inflater.inflate(R.layout.fragment_flash, container, false);
        
        // Initialize session and user
        sessionManager = new SessionManager(getActivity());
        custPrograssbar = new CustPrograssbar();
        user = sessionManager.getUserDetails("");
        myAddress = sessionManager.getAddress();
        myHelper = new MyHelper(getActivity());
        
        // Initialize views
        imgBanner = view.findViewById(R.id.img_flash_banner);
        videoFlashHeader = view.findViewById(R.id.video_flash_header);
        loader = view.findViewById(R.id.flash_banner_loader);
        recyclerFlashRestaurants = view.findViewById(R.id.recycler_flash_restaurants);
        recyclerCuisines = view.findViewById(R.id.recycler_cuisines);
        recyclerPopularRestaurants = view.findViewById(R.id.recycler_popular_restaurants);
        recyclerBannerSlider = view.findViewById(R.id.recycler_banner_slider);
        txtNoRestaurants = view.findViewById(R.id.txt_no_flash_restaurants);
        shimmerFlashContainer = view.findViewById(R.id.shimmer_flash_container);

        View popupOverlay = view.findViewById(R.id.flash_popup_overlay);
        ImageView popupImage = view.findViewById(R.id.img_flash_popup);
        if (popupOverlay != null && popupImage != null) {
            popupOverlay.setVisibility(View.VISIBLE);
            Animation popupAnim = AnimationUtils.loadAnimation(getContext(), R.anim.popup_zoom_in);
            popupImage.startAnimation(popupAnim);
            popupOverlay.setOnClickListener(v -> popupOverlay.setVisibility(View.GONE));
            popupImage.setOnClickListener(v -> popupOverlay.setVisibility(View.GONE));
        }
        
        // Setup RecyclerViews
        if (recyclerFlashRestaurants != null) {
            recyclerFlashRestaurants.setLayoutManager(new LinearLayoutManager(getActivity(), LinearLayoutManager.VERTICAL, false));
        }

        // NestedScrollView scroll listener for pagination
        androidx.core.widget.NestedScrollView nestedScrollFlash = view.findViewById(R.id.nested_scroll_flash);
        if (nestedScrollFlash != null) {
            nestedScrollFlash.setOnScrollChangeListener(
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
        
        // Setup popular restaurants recycler with horizontal layout
        if (recyclerPopularRestaurants != null) {
            recyclerPopularRestaurants.setLayoutManager(new LinearLayoutManager(getActivity(), LinearLayoutManager.HORIZONTAL, false));
            recyclerPopularRestaurants.setItemAnimator(new DefaultItemAnimator());
        }
        
        // Setup cuisines recycler with horizontal layout
        if (recyclerCuisines != null) {
            recyclerCuisines.setLayoutManager(new LinearLayoutManager(getActivity(), LinearLayoutManager.HORIZONTAL, false));
            recyclerCuisines.setItemAnimator(new DefaultItemAnimator());
        }
        
        // Setup banner slider recycler with horizontal layout
        if (recyclerBannerSlider != null) {
            recyclerBannerSlider.setLayoutManager(new LinearLayoutManager(getActivity(), LinearLayoutManager.HORIZONTAL, false));
            recyclerBannerSlider.setItemAnimator(new DefaultItemAnimator());
        }
        
        // Setup cart view
        setupCartView(view);
        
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
        
        // Fetch banner slider
        fetchBannerSlider();
        
        // Fetch restaurants
        getHomeData();
        
        return view;
    }
    
    private void getHomeData() {
        nextCursor = null;
        hasMoreData = true;
        isLoadingMore = false;
        Log.d(TAG, "Starting getHome API call for Flash restaurants");

        if (shimmerFlashContainer != null) {
            shimmerFlashContainer.startShimmer();
            shimmerFlashContainer.setVisibility(View.VISIBLE);
        }
        if (recyclerFlashRestaurants != null) recyclerFlashRestaurants.setVisibility(View.GONE);
        if (txtNoRestaurants != null) txtNoRestaurants.setVisibility(View.GONE);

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
            jsonObject.put("limit", PAGE_LIMIT);
        } catch (Exception e) {
            e.printStackTrace();
        }
        RequestBody bodyRequest = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
        Call<JsonObject> call = APIClient.getInterface().getHome(bodyRequest);
        GetResult getResult = new GetResult();
        getResult.setMyListener(this);
        getResult.callForLogin(call, "1");
    }

    private void loadMoreRestaurants() {
        if (isLoadingMore || !hasMoreData || nextCursor == null || nextCursor.isEmpty()) return;
        isLoadingMore = true;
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
            jsonObject.put("limit", PAGE_LIMIT);
            jsonObject.put("cursor", nextCursor);
            if (selectedCatId != null && !selectedCatId.isEmpty()) {
                jsonObject.put("catid", selectedCatId);
            }
        } catch (Exception e) {
            isLoadingMore = false;
            return;
        }
        RequestBody bodyRequest = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
        Call<JsonObject> call = APIClient.getInterface().getHome(bodyRequest);
        GetResult getResult = new GetResult();
        getResult.setMyListener(this);
        getResult.callForLogin(call, "2");
    }

    private void updatePaginationState(Home home) {
        if (home == null || home.getResultData() == null) { hasMoreData = false; nextCursor = null; return; }
        com.cscodetech.foodzippy.model.Pagination pag = home.getResultData().getPagination();
        if (pag == null) { hasMoreData = false; nextCursor = null; return; }
        hasMoreData = pag.isHasMore();
        nextCursor = pag.getNextCursor();
        Log.d(TAG, "Pagination hasMore=" + hasMoreData + " cursor=" + nextCursor);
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
                    updatePaginationState(home);
                    try {
                        if (recyclerPopularRestaurants != null && home.getResultData().getPopularRestuarant() != null) {
                            List<RestuarantDataItem> popularRestaurants = home.getResultData().getPopularRestuarant();
                            PopularBrandsAdapter popularAdapter = new PopularBrandsAdapter(getActivity(), popularRestaurants, new PopularBrandsAdapter.OnBrandClickListener() {
                                @Override
                                public void onBrandClick(String restaurantId, int position) {
                                    startActivity(new Intent(getActivity(), RestaurantsActivity.class).putExtra("rid", restaurantId));
                                }
                            });
                            recyclerPopularRestaurants.setAdapter(popularAdapter);
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                    try {
                        if (recyclerCuisines != null && home.getResultData().getCatlist() != null) {
                            cuisineAdp = new CuisineAdp(getActivity(), home.getResultData().getCatlist(), this);
                            recyclerCuisines.setAdapter(cuisineAdp);
                            if (selectedCatId != null && !selectedCatId.isEmpty()) {
                                cuisineAdp.setSelectedById(selectedCatId);
                            }
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                    filterFlashRestaurants(home);
                }
            } else if (callNo.equalsIgnoreCase("2")) {
                // Load more (cursor pagination)
                isLoadingMore = false;
                if (result == null) { hasMoreData = false; return; }
                Home home = new Gson().fromJson(result.toString(), Home.class);
                if (home != null && "true".equalsIgnoreCase(home.getResult())
                        && home.getResultData() != null
                        && home.getResultData().getRestuarantData() != null
                        && !home.getResultData().getRestuarantData().isEmpty()) {
                    List<RestuarantDataItem> more = home.getResultData().getRestuarantData();
                    flashRestaurants.addAll(more);
                    updatePaginationState(home);
                    if (flashRestaurantAdapter != null) {
                        flashRestaurantAdapter.appendRestaurants(more);
                    }
                    Log.d(TAG, "Flash: loaded " + more.size() + " more. hasMore=" + hasMoreData);
                } else {
                    hasMoreData = false;
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Error in callback: " + e.getMessage());
            e.printStackTrace();
            isLoadingMore = false;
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
                flashRestaurantAdapter = new FlashRestaurantAdapter(getActivity(), flashRestaurants, new FlashRestaurantAdapter.RecyclerTouchListener() {
                    @Override
                    public void onRestaurantClick(String rid, int position) {
                        Log.d(TAG, "Restaurant clicked with rid: " + rid);
                        startActivity(new Intent(getActivity(), RestaurantsActivity.class).putExtra("rid", rid).putExtra("is_flash", true));
                    }

                    @Override
                    public void onViewItemsClick(String rid, int position) {
                        Log.d(TAG, "View items clicked with rid: " + rid);
                        startActivity(new Intent(getActivity(), RestaurantsActivity.class).putExtra("rid", rid).putExtra("is_flash", true));
                    }

                    @Override
                    public void onCartUpdated() {
                        update();
                    }
                });
                if (recyclerFlashRestaurants != null) {
                    recyclerFlashRestaurants.setAdapter(flashRestaurantAdapter);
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
    
    private void setupCartView(View view) {
        lvl_viewcart = view.findViewById(R.id.lvl_viewcart);
        txt_item = view.findViewById(R.id.txt_item);
        txt_total = view.findViewById(R.id.txt_total);
        txt_viewcart = view.findViewById(R.id.txt_viewcart);
        
        // Handle View Cart click
        if (txt_viewcart != null) {
            txt_viewcart.setOnClickListener(v -> {
                startActivity(new Intent(getActivity(), CartActivity.class));
            });
        }
        
        // Don't call update() here - let onResume handle it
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
    
    @Override
    public void onResume() {
        super.onResume();
        // Update cart view when returning to fragment
        update();
    }
    
    // CuisineAdp.CuisineClickListener implementation
    @Override
    public void onCuisineSelected(String catId, String title, int position) {
        Log.d(TAG, "Cuisine selected: " + title + " (catId: " + catId + ")");
        selectedCatId = catId;
        nextCursor = null;
        hasMoreData = true;
        isLoadingMore = false;
        getHomeDataWithCategory(catId);
    }

    @Override
    public void onCuisineDeselected() {
        Log.d(TAG, "Cuisine deselected, loading all restaurants");
        selectedCatId = null;
        nextCursor = null;
        hasMoreData = true;
        isLoadingMore = false;
        getHomeDataWithCategory(null);
    }
    
    private void getHomeDataWithCategory(String catId) {
        Log.d(TAG, "Starting getHome API call for Flash restaurants with catId: " + catId);
        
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
            // Handle guest users with null user/address
            String userId = (user != null && user.getId() != null) ? user.getId() : "0";
            String latitude = (myAddress != null && myAddress.getLatMap() != null) ? myAddress.getLatMap() : "0";
            String longitude = (myAddress != null && myAddress.getLongMap() != null) ? myAddress.getLongMap() : "0";
            
            jsonObject.put("uid", userId);
            jsonObject.put("lats", latitude);
            jsonObject.put("longs", longitude);
            jsonObject.put("service_type", "Food Delivery");
            jsonObject.put("delivery_type", "flash");
            jsonObject.put("limit", PAGE_LIMIT);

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
        getResult.callForLogin(call, "1");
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
                if (getActivity() == null || recyclerBannerSlider == null) return;
                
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
                                
                                // Setup adapter with click listener
                                bannerAdp = new BannerAdp(getActivity(), bannerList, new BannerAdp.RecyclerTouchListener() {
                                    @Override
                                    public void onBannerItem(BannerItem item, int position) {
                                        // Handle banner click if needed
                                        Log.d(TAG, "Banner clicked: " + position);
                                    }
                                });
                                recyclerBannerSlider.setAdapter(bannerAdp);
                                recyclerBannerSlider.setVisibility(View.VISIBLE);
                                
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
                if (recyclerBannerSlider != null && bannerList != null && bannerList.size() > 0) {
                    currentBannerPosition++;
                    if (currentBannerPosition >= bannerList.size()) {
                        currentBannerPosition = 0;
                    }
                    recyclerBannerSlider.smoothScrollToPosition(currentBannerPosition);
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
    
    @Override
    public void onDestroyView() {
        super.onDestroyView();
        stopBannerAutoScroll();
        instance = null;
    }
}

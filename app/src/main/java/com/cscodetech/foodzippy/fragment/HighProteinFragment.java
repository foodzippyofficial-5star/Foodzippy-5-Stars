package com.cscodetech.foodzippy.fragment;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.VideoView;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cscodetech.foodzippy.R;
import com.facebook.shimmer.ShimmerFrameLayout;
import com.cscodetech.foodzippy.activity.CartActivity;
import com.cscodetech.foodzippy.activity.RestaurantsActivity;
import com.cscodetech.foodzippy.adepter.RestaurantWithProductsAdapter;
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

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;

public class HighProteinFragment extends Fragment implements RestaurantWithProductsAdapter.RecyclerTouchListener, GetResult.MyListener {

    private static HighProteinFragment instance;
    private static final String TAG = "HighProteinFragment";
    
    private RecyclerView recyclerHighProteinRestaurants;
    private TextView txtNoRestaurants;
    private ImageView imgBanner;
    private VideoView videoHighProteinHeader;
    private ProgressBar loader;
    private ShimmerFrameLayout shimmerHighProteinContainer;
    
    private SessionManager sessionManager;
    private CustPrograssbar custPrograssbar;
    private User user;
    private MyAddress myAddress;
    private RestaurantWithProductsAdapter restaurantWithProductsAdapter;
    private List<RestuarantDataItem> highProteinRestaurants;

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
    
    public static HighProteinFragment getInstance() {
        return instance;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        instance = this;
        View view = inflater.inflate(R.layout.fragment_high_protein, container, false);
        
        // Initialize session and user
        sessionManager = new SessionManager(getActivity());
        custPrograssbar = new CustPrograssbar();
        user = sessionManager.getUserDetails("");
        myAddress = sessionManager.getAddress();
        myHelper = new MyHelper(getActivity());
        
        // Initialize views
        imgBanner = view.findViewById(R.id.img_hp_banner);
        videoHighProteinHeader = view.findViewById(R.id.video_high_protein_header);
        loader = view.findViewById(R.id.hp_banner_loader);
        recyclerHighProteinRestaurants = view.findViewById(R.id.recycler_high_protein_restaurants);
        txtNoRestaurants = view.findViewById(R.id.txt_no_high_protein_restaurants);
        shimmerHighProteinContainer = view.findViewById(R.id.shimmer_high_protein_container);
        
        // Apply window insets to extend banner into status bar area
        FrameLayout bannerContainer = view.findViewById(R.id.img_hp_banner).getParent() instanceof FrameLayout 
            ? (FrameLayout) view.findViewById(R.id.img_hp_banner).getParent() 
            : null;
        
        if (bannerContainer != null) {
            ViewCompat.setOnApplyWindowInsetsListener(bannerContainer, (v, windowInsets) -> {
                Insets insets = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
                
                // Extend banner height to include status bar height
                ViewGroup.LayoutParams params = v.getLayoutParams();
                if (params != null) {
                    int baseHeight = (int) (220 * getResources().getDisplayMetrics().density);
                    params.height = baseHeight + insets.top;
                    v.setLayoutParams(params);
                }
                
                // Don't consume insets - let other views handle them
                return windowInsets;
            });
        }
        
        // Setup RecyclerView
        if (recyclerHighProteinRestaurants != null) {
            recyclerHighProteinRestaurants.setLayoutManager(new LinearLayoutManager(getActivity(), LinearLayoutManager.VERTICAL, false));
        }

        // NestedScrollView scroll listener for pagination
        androidx.core.widget.NestedScrollView nestedScrollHP = view.findViewById(R.id.nested_scroll_high_protein);
        if (nestedScrollHP != null) {
            nestedScrollHP.setOnScrollChangeListener(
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

        // Setup cart view
        setupCartView(view);
        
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
        nextCursor = null;
        hasMoreData = true;
        isLoadingMore = false;
        Log.d(TAG, "Starting getHome API call for High Protein restaurants");

        if (shimmerHighProteinContainer != null) {
            shimmerHighProteinContainer.startShimmer();
            shimmerHighProteinContainer.setVisibility(View.VISIBLE);
        }
        if (recyclerHighProteinRestaurants != null) recyclerHighProteinRestaurants.setVisibility(View.GONE);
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
            jsonObject.put("delivery_type", "high-protein");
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
            jsonObject.put("delivery_type", "high-protein");
            jsonObject.put("limit", PAGE_LIMIT);
            jsonObject.put("cursor", nextCursor);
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
            if (shimmerHighProteinContainer != null) {
                shimmerHighProteinContainer.stopShimmer();
                shimmerHighProteinContainer.setVisibility(View.GONE);
            }
            
            if (callNo.equalsIgnoreCase("1")) {
                Log.d(TAG, "Processing home API response for High Protein restaurants");
                Home home = new Gson().fromJson(result.toString(), Home.class);
                if (home.getResult().equalsIgnoreCase("true")) {
                    updatePaginationState(home);
                    filterHighProteinRestaurants(home);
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
                    highProteinRestaurants.addAll(more);
                    updatePaginationState(home);
                    if (restaurantWithProductsAdapter != null) {
                        restaurantWithProductsAdapter.appendRestaurants(more);
                    }
                    Log.d(TAG, "HighProtein: loaded " + more.size() + " more. hasMore=" + hasMoreData);
                } else {
                    hasMoreData = false;
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Error in callback: " + e.getMessage());
            e.printStackTrace();
            isLoadingMore = false;
            if (shimmerHighProteinContainer != null) {
                shimmerHighProteinContainer.stopShimmer();
                shimmerHighProteinContainer.setVisibility(View.GONE);
            }
        }
    }
    
    private void filterHighProteinRestaurants(Home home) {
        highProteinRestaurants = new ArrayList<>();
        
        // API now returns filtered restaurants based on delivery_type="high-protein"
        // So we directly use all restaurants from the response
        List<RestuarantDataItem> allRestaurants = home.getResultData().getRestuarantData();
        List<RestuarantDataItem> popularRestaurants = home.getResultData().getPopularRestuarant();
        
        // Add all restaurants from the response (API already filtered by delivery_type)
        if (allRestaurants != null && !allRestaurants.isEmpty()) {
            highProteinRestaurants.addAll(allRestaurants);
            Log.d(TAG, "Added " + allRestaurants.size() + " restaurants from RestuarantData");
        }
        
        // Also add popular restaurants if not already in list
        if (popularRestaurants != null && !popularRestaurants.isEmpty()) {
            for (RestuarantDataItem restaurant : popularRestaurants) {
                if (!isRestaurantInList(restaurant, highProteinRestaurants)) {
                    highProteinRestaurants.add(restaurant);
                }
            }
            Log.d(TAG, "Added popular restaurants, total now: " + highProteinRestaurants.size());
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
                restaurantWithProductsAdapter = new RestaurantWithProductsAdapter(getActivity(), highProteinRestaurants, this);
                if (recyclerHighProteinRestaurants != null) {
                    recyclerHighProteinRestaurants.setAdapter(restaurantWithProductsAdapter);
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

    // RestaurantWithProductsAdapter interface methods
    @Override
    public void onRestaurantClick(String rid, int position, int isPreorder) {
        Log.d(TAG, "Restaurant clicked with rid: " + rid);
        startActivity(new Intent(getActivity(), RestaurantsActivity.class)
                .putExtra("rid", rid)
                .putExtra("is_preorder", isPreorder));
    }

    @Override
    public void onViewItemsClick(String rid, int position) {
        Log.d(TAG, "View Items clicked with rid: " + rid);
        startActivity(new Intent(getActivity(), RestaurantsActivity.class).putExtra("rid", rid));
    }

    @Override
    public void onCartUpdated() {
        // Update cart view when items are added/removed
        update();
    }
    
    private void loadHighProteinBanner(ImageView imgBanner, VideoView videoView, ProgressBar loader) {
        if (getContext() == null || getActivity() == null || imgBanner == null || videoView == null || loader == null) {
            Log.e(TAG, "Cannot load banner - views or context is null");
            return;
        }
        
        SharedPreferences prefs = getContext().getSharedPreferences("HighProteinBannerCache", Context.MODE_PRIVATE);
        
        BannerHelper bannerHelper = new BannerHelper(getContext());
        bannerHelper.fetchBanner("Food Delivery", "High Protein", new BannerHelper.BannerLoadCallback() {
            @Override
            public void onBannerLoaded(ServicesBannerDatum banner) {
                if (getContext() != null && getActivity() != null && imgBanner != null && videoView != null && loader != null && !isDetached()) {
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
                if (getActivity() != null && getContext() != null && !isDetached()) {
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
    
    @Override
    public void onDestroyView() {
        super.onDestroyView();
        instance = null;
    }
}

package com.cscodetech.foodzippy.activity;

import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.adepter.PromoBannerAdapter;
import com.cscodetech.foodzippy.model.PromoBanner;
import com.cscodetech.foodzippy.adapter.MySubscriptionAdapter;
import com.cscodetech.foodzippy.model.User;
import com.cscodetech.foodzippy.model.subscription.ActiveSubscription;
import com.cscodetech.foodzippy.model.subscription.MySubscriptionResponse;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MySubscriptionsActivity extends AppCompatActivity implements MySubscriptionAdapter.OnSubscriptionClickListener {

    private static final String TAG = "MySubscriptionsActivity";
    private static final long AUTO_SCROLL_DELAY = 4000; // 4 seconds
    private static final String SUBSCRIPTION_PAGE_TYPE = "page2";

    private RecyclerView recyclerSubscriptions;
    private LinearLayout layoutLoading, layoutEmpty;
    private ImageView imgBack;
    private ViewPager2 viewpagerBanners;
    private LinearLayout headerLayout;

    private SessionManager sessionManager;
    private User user;
    private List<ActiveSubscription> subscriptionList = new ArrayList<>();
    private MySubscriptionAdapter adapter;
    
    // Banner slider variables
    private PromoBannerAdapter bannerAdapter;
    private List<PromoBanner> bannerList = new ArrayList<>();
    private Handler bannerHandler = new Handler(Looper.getMainLooper());
    private Runnable bannerAutoScrollRunnable;
    private int currentBannerBackgroundColor = Color.parseColor("#FF9800"); // Default orange

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // Enable edge-to-edge layout
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE |
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
        );
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        
        setContentView(R.layout.activity_my_subscriptions);

        sessionManager = new SessionManager(this);
        user = sessionManager.getUserDetails("");

        initViews();
        setupBannerSlider();
        loadBannerData();
        setupRecyclerView();
        loadSubscriptions();
    }

    private void initViews() {
        recyclerSubscriptions = findViewById(R.id.recycler_subscriptions);
        layoutLoading = findViewById(R.id.layout_loading);
        layoutEmpty = findViewById(R.id.layout_empty);
        imgBack = findViewById(R.id.img_back);
        viewpagerBanners = findViewById(R.id.viewpager_banners);
        headerLayout = findViewById(R.id.header_layout);

        imgBack.setOnClickListener(v -> finish());

        findViewById(R.id.btn_browse_plans).setOnClickListener(v -> {
            // Navigate to subscription plans
            finish();
        });
    }

    private void setupRecyclerView() {
        adapter = new MySubscriptionAdapter(this, subscriptionList, this);
        recyclerSubscriptions.setLayoutManager(new LinearLayoutManager(this));
        recyclerSubscriptions.setAdapter(adapter);
    }

    private void loadSubscriptions() {
        if (user == null || user.getId() == null) {
            showEmptyState();
            return;
        }

        showLoading();

        try {
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("user_id", user.getId());

            RequestBody requestBody = RequestBody.create(
                    MediaType.parse("application/json"),
                    jsonObject.toString()
            );

            APIClient.getInterface().getUserSubscriptions(requestBody).enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    hideLoading();
                    
                    if (response.isSuccessful() && response.body() != null) {
                        try {
                            Log.d(TAG, "Response: " + response.body().toString());
                            
                            MySubscriptionResponse subscriptionResponse = new Gson().fromJson(
                                    response.body().toString(),
                                    MySubscriptionResponse.class
                            );

                            if (subscriptionResponse != null && 
                                "1".equals(subscriptionResponse.getResponseCode()) &&
                                subscriptionResponse.getActiveOrders() != null &&
                                !subscriptionResponse.getActiveOrders().isEmpty()) {
                                
                                subscriptionList.clear();
                                subscriptionList.addAll(subscriptionResponse.getActiveOrders());
                                adapter.notifyDataSetChanged();
                                showContent();
                            } else {
                                showEmptyState();
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Parse error: " + e.getMessage());
                            e.printStackTrace();
                            showEmptyState();
                        }
                    } else {
                        showEmptyState();
                    }
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    hideLoading();
                    Log.e(TAG, "API Error: " + t.getMessage());
                    showEmptyState();
                    Toast.makeText(MySubscriptionsActivity.this, 
                            "Failed to load subscriptions", Toast.LENGTH_SHORT).show();
                }
            });
        } catch (Exception e) {
            hideLoading();
            Log.e(TAG, "Error: " + e.getMessage());
            showEmptyState();
        }
    }

    private void showLoading() {
        layoutLoading.setVisibility(View.VISIBLE);
        layoutEmpty.setVisibility(View.GONE);
        recyclerSubscriptions.setVisibility(View.GONE);
    }

    private void hideLoading() {
        layoutLoading.setVisibility(View.GONE);
    }

    private void showEmptyState() {
        layoutEmpty.setVisibility(View.VISIBLE);
        recyclerSubscriptions.setVisibility(View.GONE);
    }

    private void showContent() {
        layoutEmpty.setVisibility(View.GONE);
        recyclerSubscriptions.setVisibility(View.VISIBLE);
    }

    @Override
    public void onSubscriptionClick(ActiveSubscription subscription) {
        Intent intent = new Intent(this, SubscriptionScheduleActivity.class);
        intent.putExtra("subscription", subscription);
        startActivity(intent);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadSubscriptions();
        startBannerAutoScroll();
    }
    
    @Override
    protected void onPause() {
        super.onPause();
        stopBannerAutoScroll();
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopBannerAutoScroll();
    }
    
    /**
     * Setup Amazon-style banner slider with ViewPager2
     */
    private void setupBannerSlider() {
        if (viewpagerBanners == null) return;
        
        bannerAdapter = new PromoBannerAdapter(bannerList);
        viewpagerBanners.setAdapter(bannerAdapter);
        
        // Set off-screen page limit for better adjacent card visibility
        viewpagerBanners.setOffscreenPageLimit(2);
        
        // Reduce drag sensitivity
        try {
            RecyclerView recyclerView = (RecyclerView) viewpagerBanners.getChildAt(0);
            recyclerView.setOverScrollMode(RecyclerView.OVER_SCROLL_NEVER);
        } catch (Exception e) {
            Log.e(TAG, "Error setting banner recycler view: " + e.getMessage());
        }
        
        // Amazon-style Page Transformer
        viewpagerBanners.setPageTransformer(new ViewPager2.PageTransformer() {
            @Override
            public void transformPage(@NonNull View page, float position) {
                float absPosition = Math.abs(position);
                
                if (absPosition >= 1) {
                    page.setAlpha(0.5f);
                    page.setScaleY(0.85f);
                } else {
                    float scale = 0.85f + (1f - absPosition) * 0.15f;
                    page.setScaleY(scale);
                    page.setAlpha(0.5f + (1f - absPosition) * 0.5f);
                }
            }
        });
        
        // Page change listener for gradient background animation
        viewpagerBanners.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                super.onPageSelected(position);
                if (position >= 0 && position < bannerList.size()) {
                    PromoBanner selectedBanner = bannerList.get(position);
                    animateFullScreenGradient(selectedBanner.getBackgroundColor());
                }
                resetBannerAutoScrollTimer();
            }
        });
        
        // Banner click listener
        bannerAdapter.setOnBannerClickListener((banner, position) -> {
            Toast.makeText(this, "Clicked: " + banner.getTitle(), Toast.LENGTH_SHORT).show();
        });
    }
    
    /**
     * Load subscription banners from API for page_type=page2
     */
    private void loadBannerData() {
        try {
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("page_type", SUBSCRIPTION_PAGE_TYPE);

            RequestBody requestBody = RequestBody.create(
                    MediaType.parse("application/json"),
                    jsonObject.toString()
            );

            APIClient.getInterface().getSubscriptionBanners(requestBody).enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    if (!response.isSuccessful() || response.body() == null) {
                        Log.e(TAG, "Banner API failed with code: " + response.code());
                        handleBannerLoadFailed();
                        return;
                    }

                    try {
                        String raw = response.body().toString();
                        Log.d(TAG, "Subscription banner response: " + raw);
                        JSONObject responseObj = new JSONObject(raw);
                        String result = responseObj.optString("Result", responseObj.optString("result"));
                        String responseCode = responseObj.optString("ResponseCode", responseObj.optString("response_code"));

                        if (!("true".equalsIgnoreCase(result) || "200".equals(responseCode))) {
                            handleBannerLoadFailed();
                            return;
                        }

                        JSONArray bannerArray = responseObj.optJSONArray("banners");
                        if (bannerArray == null) {
                            String bannersString = responseObj.optString("banners", "");
                            if (!bannersString.isEmpty()) {
                                bannerArray = new JSONArray(bannersString);
                            }
                        }

                        bannerList.clear();

                        if (bannerArray != null) {
                            for (int i = 0; i < bannerArray.length(); i++) {
                                JSONObject bannerObj = bannerArray.optJSONObject(i);
                                if (bannerObj == null) continue;

                                String pageType = bannerObj.optString("page_type", "");
                                if (!pageType.isEmpty() && !SUBSCRIPTION_PAGE_TYPE.equalsIgnoreCase(pageType)) {
                                    continue;
                                }

                                PromoBanner banner = new PromoBanner();
                                banner.setId(bannerObj.optString("id"));
                                banner.setTitle(bannerObj.optString("title"));
                                banner.setSubtitle(bannerObj.optString("subtitle"));
                                banner.setBannerImg(bannerObj.optString("banner_img"));
                                banner.setBannerType(bannerObj.optString("banner_type"));
                                banner.setTypeId(bannerObj.optString("type_id"));
                                banner.setExternalLink(bannerObj.optString("external_link"));
                                banner.setBackgroundColor(bannerObj.optString("bg_color", "#FF9800"));
                                banner.setRestaurantName(bannerObj.optString("restaurant_name"));
                                bannerList.add(banner);
                            }
                        }

                        bannerAdapter.notifyDataSetChanged();

                        if (!bannerList.isEmpty()) {
                            String bgColor = bannerList.get(0).getBackgroundColor();
                            try {
                                currentBannerBackgroundColor = Color.parseColor(bgColor);
                            } catch (Exception colorException) {
                                currentBannerBackgroundColor = Color.parseColor("#FF9800");
                            }
                            setFullScreenGradientFromTop(currentBannerBackgroundColor);
                            startBannerAutoScroll();
                        } else {
                            handleBannerLoadFailed();
                        }

                    } catch (Exception e) {
                        Log.e(TAG, "Error parsing subscription banners: " + e.getMessage());
                        handleBannerLoadFailed();
                    }
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    Log.e(TAG, "Subscription banner API error: " + t.getMessage());
                    handleBannerLoadFailed();
                }
            });

        } catch (Exception e) {
            Log.e(TAG, "Error building banner request: " + e.getMessage());
            handleBannerLoadFailed();
        }
    }

    private void handleBannerLoadFailed() {
        bannerList.clear();
        if (bannerAdapter != null) {
            bannerAdapter.notifyDataSetChanged();
        }
        stopBannerAutoScroll();
    }
    
    /**
     * Animate full-screen gradient (Amazon style - from status bar to white)
     */
    private void animateFullScreenGradient(String targetColorHex) {
        try {
            int targetColor;
            if (targetColorHex != null && !targetColorHex.isEmpty()) {
                targetColor = Color.parseColor(targetColorHex);
            } else {
                targetColor = Color.parseColor("#FF9800");
            }
            
            ValueAnimator colorAnimator = ValueAnimator.ofObject(
                    new ArgbEvaluator(), 
                    currentBannerBackgroundColor, 
                    targetColor
            );
            colorAnimator.setDuration(400);
            colorAnimator.addUpdateListener(animator -> {
                int animatedColor = (int) animator.getAnimatedValue();
                setFullScreenGradientFromTop(animatedColor);
            });
            colorAnimator.start();
            
            currentBannerBackgroundColor = targetColor;
        } catch (Exception e) {
            Log.e(TAG, "Error animating gradient: " + e.getMessage());
        }
    }
    
    /**
     * Set full-screen gradient from top (Amazon style)
     */
    private void setFullScreenGradientFromTop(int topColor) {
        try {
            if (headerLayout == null) return;
            
            int transparentColor = adjustAlpha(topColor, 0.0f);
            
            GradientDrawable gradient = new GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[]{topColor, transparentColor, Color.WHITE}
            );
            gradient.setCornerRadius(0f);
            
            headerLayout.setBackground(gradient);
        } catch (Exception e) {
            Log.e(TAG, "Error setting gradient: " + e.getMessage());
        }
    }
    
    /**
     * Adjust color alpha (transparency) for gradient effect
     */
    private int adjustAlpha(int color, float factor) {
        int alpha = Math.round(Color.alpha(color) * factor);
        int red = Color.red(color);
        int green = Color.green(color);
        int blue = Color.blue(color);
        return Color.argb(alpha, red, green, blue);
    }
    
    /**
     * Start banner auto-scroll
     */
    private void startBannerAutoScroll() {
        if (viewpagerBanners == null) return;
        stopBannerAutoScroll();
        
        bannerAutoScrollRunnable = new Runnable() {
            @Override
            public void run() {
                if (bannerList.size() > 0) {
                    int currentItem = viewpagerBanners.getCurrentItem();
                    int nextItem = (currentItem + 1) % bannerList.size();
                    viewpagerBanners.setCurrentItem(nextItem, true);
                }
                bannerHandler.postDelayed(this, AUTO_SCROLL_DELAY);
            }
        };
        
        bannerHandler.postDelayed(bannerAutoScrollRunnable, AUTO_SCROLL_DELAY);
    }
    
    /**
     * Stop banner auto-scroll
     */
    private void stopBannerAutoScroll() {
        if (bannerAutoScrollRunnable != null) {
            bannerHandler.removeCallbacks(bannerAutoScrollRunnable);
        }
    }
    
    /**
     * Reset banner auto-scroll timer (called when user manually scrolls)
     */
    private void resetBannerAutoScrollTimer() {
        stopBannerAutoScroll();
        startBannerAutoScroll();
    }
}

package com.cscodetech.eatggy.activity;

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

import com.cscodetech.eatggy.R;
import com.cscodetech.eatggy.adepter.PromoBannerAdapter;
import com.cscodetech.eatggy.model.PromoBanner;
import com.cscodetech.eatggy.adapter.MySubscriptionAdapter;
import com.cscodetech.eatggy.model.User;
import com.cscodetech.eatggy.model.subscription.ActiveSubscription;
import com.cscodetech.eatggy.model.subscription.MySubscriptionResponse;
import com.cscodetech.eatggy.retrofit.APIClient;
import com.cscodetech.eatggy.utiles.SessionManager;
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

public class MySubscriptionsActivity extends AppCompatActivity implements MySubscriptionAdapter.OnSubscriptionClickListener {

    private static final String TAG = "MySubscriptionsActivity";
    private static final long AUTO_SCROLL_DELAY = 4000; // 4 seconds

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
     * Load banner data (dummy data - replace with API call)
     */
    private void loadBannerData() {
        bannerList.clear();
        
        // TODO: Replace with actual API call
        bannerList.add(new PromoBanner(
                R.drawable.home_banner, 
                "All Under ₹299", 
                "Fashion, Home & more", 
                "#f41c1c"
        ));
        
        bannerList.add(new PromoBanner(
                R.drawable.food_delivery, 
                "Ultra Healthy Meals", 
                "Nutritious & Delicious", 
                "#302121"
        ));
        
        bannerList.add(new PromoBanner(
                R.drawable.delicious_food, 
                "Premium Subscriptions", 
                "Save up to 40%", 
                "#60fc70"
        ));
        
        bannerList.add(new PromoBanner(
                R.drawable.buffet, 
                "Daily Fresh Meals", 
                "Delivered to your door", 
                "#ffffff"
        ));
        
        bannerAdapter.notifyDataSetChanged();
        
        // Set initial full-screen gradient
        if (!bannerList.isEmpty()) {
            try {
                currentBannerBackgroundColor = Color.parseColor(bannerList.get(0).getBackgroundColor());
                setFullScreenGradientFromTop(currentBannerBackgroundColor);
            } catch (Exception e) {
                Log.e(TAG, "Error setting initial gradient: " + e.getMessage());
            }
        }
        
        // Start auto-scroll
        startBannerAutoScroll();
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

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
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.CompositePageTransformer;
import androidx.viewpager2.widget.MarginPageTransformer;
import androidx.viewpager2.widget.ViewPager2;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.adepter.MealCarouselAdapter;
import com.cscodetech.foodzippy.adepter.PromoBannerAdapter;
import com.cscodetech.foodzippy.adepter.ServiceRestaurantAdapter;
import com.cscodetech.foodzippy.databinding.ActivitySubscriptionBinding;
import com.cscodetech.foodzippy.model.Home;
import com.cscodetech.foodzippy.model.MealCard;
import com.cscodetech.foodzippy.model.PromoBanner;
import com.cscodetech.foodzippy.model.RestuarantDataItem;
import com.cscodetech.foodzippy.model.ServicesBannerDatum;
import com.cscodetech.foodzippy.model.subscription.ActiveSubscription;
import com.cscodetech.foodzippy.model.subscription.DailyMeal;
import com.cscodetech.foodzippy.model.subscription.MySubscriptionResponse;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.retrofit.UserService;
import com.cscodetech.foodzippy.utiles.BannerHelper;
import com.cscodetech.foodzippy.utiles.SessionManager;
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

public class SubscriptionActivity extends AppCompatActivity {

    private static final String TAG = "SubscriptionActivity";
    private static final long AUTO_SCROLL_DELAY = 4000; // 4 seconds
    private static final String SUBSCRIPTION_PAGE_TYPE = "page2";
    
    private ActivitySubscriptionBinding binding;
    private TextView selectedMealTab;
    private TextView selectedFoodTab;
    private BannerHelper bannerHelper;
    private SessionManager sessionManager;
    private ServiceRestaurantAdapter restaurantAdapter;
    private List<RestuarantDataItem> restaurantList = new ArrayList<>();
    private List<RestuarantDataItem> restaurantFullList = new ArrayList<>();
    private ActiveSubscription currentSubscription;

    private String nextCursor = null;
    private boolean isLoadingMore = false;
    private boolean hasMoreData = true;
    private static final int PAGE_LIMIT = 7;
    
    // Carousel variables
    private MealCarouselAdapter mealCarouselAdapter;
    private List<MealCard> mealCardList = new ArrayList<>();
    private Handler carouselHandler = new Handler(Looper.getMainLooper());
    private Runnable carouselRunnable;
    private int currentBackgroundColor = Color.parseColor("#FFFACD"); // Default yellow
    private LinearLayout headerLayout;
    
    // Banner slider variables
    private PromoBannerAdapter bannerAdapter;
    private List<PromoBanner> bannerList = new ArrayList<>();
    private Handler bannerHandler = new Handler(Looper.getMainLooper());
    private Runnable bannerAutoScrollRunnable;
    private int currentBannerBackgroundColor = Color.parseColor("#FF9800"); // Default orange
    private boolean isScrolled = false; // Track if user has scrolled

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // Enable edge-to-edge layout (draw behind status bar)
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE |
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
        );
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        
        binding = ActivitySubscriptionBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        sessionManager = new SessionManager(this);
        
        // Get header layout reference
        headerLayout = binding.defaultHeader;

        // Back button
        binding.imgBack.setOnClickListener(v -> finish());
        binding.imgBackOverlay.setOnClickListener(v -> finish());
        
        // Profile button - opens profile screen
        binding.imgProfile.setOnClickListener(v -> {
            startActivity(new Intent(SubscriptionActivity.this, ProfileActivity.class));
        });
        
        // Initialize banner helper and fetch banner
        bannerHelper = new BannerHelper(this);
        fetchSubscriptionBanner();
        
        // Setup Amazon-style banner slider
        setupBannerSlider();
        loadBannerData();

        // Setup meal carousel - DISABLED (removed from layout)
        // setupMealCarousel();
        // loadMealCards();

        // Subscription card click - opens detail screen with subscription data
        binding.cardSubscription.setOnClickListener(v -> {
            if (currentSubscription != null) {
                Intent intent = new Intent(SubscriptionActivity.this, SubscriptionScheduleActivity.class);
                intent.putExtra("subscription", currentSubscription);
                intent.putExtra("order_id", currentSubscription.getOrderId());
                startActivity(intent);
            }
        });

        // Setup meal tabs (Breakfast, Lunch, Dinner in subscription card)
        try {
            setupMealTabs();
        } catch (Exception e) {
            Log.e(TAG, "Error setting up meal tabs: " + e.getMessage());
        }
        
        // Setup RecyclerView and fetch data
        setupRecyclerView();
        fetchRestaurantData();
        setupSearch();
        
        // Fetch user's subscriptions
        fetchUserSubscriptions();
        
        // Setup scroll listener to change background to white on scroll
        setupScrollListener();
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        // Refresh subscriptions when returning to screen
        fetchUserSubscriptions();
        // Resume carousel auto-scroll
        //startAutoScroll();
        // Resume banner auto-scroll
        startBannerAutoScroll();
    }
    
    @Override
    protected void onPause() {
        super.onPause();
        // Stop carousel auto-scroll
        //stopAutoScroll();
        // Stop banner auto-scroll
        stopBannerAutoScroll();
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Clean up
        //stopAutoScroll();
        stopBannerAutoScroll();
    }
    
    /**
     * Setup Amazon-style banner slider with ViewPager2
     */
    private void setupBannerSlider() {
        bannerAdapter = new PromoBannerAdapter(bannerList);
        binding.viewpagerBanners.setAdapter(bannerAdapter);
        
        // Set off-screen page limit for better adjacent card visibility
        binding.viewpagerBanners.setOffscreenPageLimit(2);
        
        // Reduce drag sensitivity
        try {
            RecyclerView recyclerView = (RecyclerView) binding.viewpagerBanners.getChildAt(0);
            recyclerView.setOverScrollMode(RecyclerView.OVER_SCROLL_NEVER);
        } catch (Exception e) {
            Log.e(TAG, "Error setting banner recycler view: " + e.getMessage());
        }
        
        // Amazon-style Page Transformer (better side card visibility)
        binding.viewpagerBanners.setPageTransformer(new ViewPager2.PageTransformer() {
            @Override
            public void transformPage(@NonNull View page, float position) {
                float absPosition = Math.abs(position);
                
                if (absPosition >= 1) {
                    // Cards far off screen
                    page.setAlpha(0.3f);
                    page.setScaleY(0.88f);
                } else {
                    // Center and adjacent cards (Amazon style)
                    // Center card = 1.0 scale, side cards = 0.92 scale (more visible than before)
                    float scale = 0.92f + (1f - absPosition) * 0.08f;
                    page.setScaleY(scale);
                    
                    // Alpha: center = 1.0, side cards = 0.7 (clearly visible)
                    float alpha = 0.7f + (1f - absPosition) * 0.3f;
                    page.setAlpha(alpha);
                }
            }
        });
        
        // Page change listener for gradient background animation
        binding.viewpagerBanners.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                super.onPageSelected(position);
                
                // Update full-screen gradient only if user hasn't scrolled
                if (!isScrolled && position >= 0 && position < bannerList.size()) {
                    PromoBanner selectedBanner = bannerList.get(position);
                    animateFullScreenGradient(selectedBanner.getBackgroundColor());
                }
                
                // Reset auto-scroll timer
                resetBannerAutoScrollTimer();
            }
        });
        
        // Banner click listener
        bannerAdapter.setOnBannerClickListener((banner, position) -> {
            handleBannerClick(banner);
        });
    }
    
    /**
     * Load banner data from API
     */
    private void loadBannerData() {
        bannerList.clear();

        JSONObject jsonObject = new JSONObject();
        try {
            jsonObject.put("page_type", SUBSCRIPTION_PAGE_TYPE);
        } catch (Exception e) {
            Log.e(TAG, "Banner request create error: " + e.getMessage());
        }

        RequestBody requestBody = RequestBody.create(
                MediaType.parse("application/json"),
                jsonObject.toString()
        );

        Call<JsonObject> call = APIClient.getInterface().getSubscriptionBanners(requestBody);
        call.enqueue(new Callback<JsonObject>() {
            @Override
            public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                if (response.isSuccessful() && response.body() != null) {
                    try {
                        JsonObject jsonResponse = response.body();
                        Log.d(TAG, "Banners Response: " + jsonResponse.toString());
                        
                        String responseCode = jsonResponse.get("ResponseCode").getAsString();
                        String result = jsonResponse.get("Result").getAsString();
                        
                        if (responseCode.equals("200") && result.equals("true")) {
                            // Parse banners array
                            Gson gson = new Gson();
                            PromoBanner[] bannersArray = gson.fromJson(
                                jsonResponse.getAsJsonArray("banners").toString(),
                                PromoBanner[].class
                            );
                            
                            if (bannersArray != null && bannersArray.length > 0) {
                                for (PromoBanner banner : bannersArray) {
                                    bannerList.add(banner);
                                }
                                
                                bannerAdapter.notifyDataSetChanged();
                                
                                // Set initial full-screen gradient from first banner
                                if (!bannerList.isEmpty()) {
                                    try {
                                        currentBannerBackgroundColor = Color.parseColor(
                                            bannerList.get(0).getBackgroundColor()
                                        );
                                        setFullScreenGradientFromTop(currentBannerBackgroundColor);
                                    } catch (Exception e) {
                                        Log.e(TAG, "Error parsing color: " + e.getMessage());
                                    }
                                }
                                
                                // Start auto-scroll
                                startBannerAutoScroll();
                            } else {
                                Log.w(TAG, "No banners found");
                                clearBannerData();
                            }
                        } else {
                            Log.w(TAG, "API returned error");
                            clearBannerData();
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Error parsing banners: " + e.getMessage(), e);
                        clearBannerData();
                    }
                } else {
                    Log.e(TAG, "Response unsuccessful");
                    clearBannerData();
                }
            }
            
            @Override
            public void onFailure(Call<JsonObject> call, Throwable t) {
                Log.e(TAG, "Failed to load banners: " + t.getMessage(), t);
                clearBannerData();
            }
        });
    }
    
    /**
     * Load dummy banners as fallback
     */
    private void clearBannerData() {
        bannerList.clear();

        bannerAdapter.notifyDataSetChanged();
        stopBannerAutoScroll();
    }
    
    /**
     * Handle banner click - Navigate to restaurant or external link
     */
    private void handleBannerClick(PromoBanner banner) {
        if (banner.getBannerType() == null) {
            Toast.makeText(this, "Clicked: " + banner.getTitle(), Toast.LENGTH_SHORT).show();
            return;
        }
        
        if (banner.getBannerType().equalsIgnoreCase("Restaurant")) {
            // Navigate to restaurant detail
            if (banner.getTypeId() != null && !banner.getTypeId().isEmpty()) {
                Intent intent = new Intent(this, RestaurantsActivity.class);
                intent.putExtra("rid", banner.getTypeId());
                startActivity(intent);
            } else {
                Toast.makeText(this, "Restaurant ID not found", Toast.LENGTH_SHORT).show();
            }
        } else if (banner.getBannerType().equalsIgnoreCase("External")) {
            // Open external link
            if (banner.getExternalLink() != null && !banner.getExternalLink().isEmpty()) {
                try {
                    Intent intent = new Intent(Intent.ACTION_VIEW);
                    intent.setData(android.net.Uri.parse(banner.getExternalLink()));
                    startActivity(intent);
                } catch (Exception e) {
                    Toast.makeText(this, "Cannot open link", Toast.LENGTH_SHORT).show();
                    Log.e(TAG, "Error opening external link: " + e.getMessage());
                }
            } else {
                Toast.makeText(this, "External link not found", Toast.LENGTH_SHORT).show();
            }
        } else {
            Toast.makeText(this, "Clicked: " + banner.getTitle(), Toast.LENGTH_SHORT).show();
        }
    }
    
    private void animateFullScreenGradient(String targetColorHex) {
        try {
            int targetColor;
            if (targetColorHex != null && !targetColorHex.isEmpty()) {
                targetColor = Color.parseColor(targetColorHex);
            } else {
                targetColor = Color.parseColor("#FF9800"); // Default orange
            }
            
            ValueAnimator colorAnimation = ValueAnimator.ofObject(
                    new ArgbEvaluator(),
                    currentBannerBackgroundColor,
                    targetColor
            );
            colorAnimation.setDuration(600); // Smooth 600ms transition
            colorAnimation.addUpdateListener(animator -> {
                int color = (int) animator.getAnimatedValue();
                setFullScreenGradientFromTop(color);
            });
            colorAnimation.start();
            
            currentBannerBackgroundColor = targetColor;
        } catch (Exception e) {
            Log.e(TAG, "Error animating gradient: " + e.getMessage());
        }
    }
    
    /**
     * Set full-screen gradient from top (Amazon style)
     * Gradient extends only to half of banner slider, rest is white
     */
    private void setFullScreenGradientFromTop(int topColor) {
        try {
            // Create multi-color gradient: strong color at top -> fade to white at half slider
            GradientDrawable gradientDrawable = new GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[]{
                            topColor,                    // Strong color at top (status bar area)
                            adjustAlpha(topColor, 0.9f), // Slightly faded (header area)
                            adjustAlpha(topColor, 0.5f), // Faded (top of slider)
                            adjustAlpha(topColor, 0.2f), // Very light (half slider)
                            Color.WHITE,                 // Pure white (half slider onwards)
                            Color.WHITE                  // Pure white at bottom
                    }
            );
            // Set gradient on root layout (fixed, won't scroll)
            binding.rootLayout.setBackground(gradientDrawable);
            // Make scrollable content transparent so gradient shows through
            binding.scrollableContent.setBackgroundColor(Color.TRANSPARENT);
        } catch (Exception e) {
            Log.e(TAG, "Error setting full-screen gradient: " + e.getMessage());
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
        stopBannerAutoScroll(); // Stop any existing auto-scroll
        
        bannerAutoScrollRunnable = new Runnable() {
            @Override
            public void run() {
                if (binding.viewpagerBanners != null && bannerList.size() > 0) {
                    int currentItem = binding.viewpagerBanners.getCurrentItem();
                    int nextItem = (currentItem + 1) % bannerList.size();
                    binding.viewpagerBanners.setCurrentItem(nextItem, true);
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
            bannerAutoScrollRunnable = null;
        }
    }
    
    /**
     * Reset banner auto-scroll timer (called when user manually scrolls)
     */
    private void resetBannerAutoScrollTimer() {
        stopBannerAutoScroll();
        startBannerAutoScroll();
    }
    
    private void animateBackgroundColor(String targetColorHex) {
        try {
            int targetColor;
            if (targetColorHex != null && !targetColorHex.isEmpty()) {
                targetColor = Color.parseColor(targetColorHex);
            } else {
                targetColor = Color.parseColor("#FFFACD"); // Default
            }
            
            ValueAnimator colorAnimation = ValueAnimator.ofObject(
                    new ArgbEvaluator(),
                    currentBackgroundColor,
                    targetColor
            );
            colorAnimation.setDuration(600); // Smooth 600ms transition
            colorAnimation.addUpdateListener(animator -> {
                int color = (int) animator.getAnimatedValue();
                setGradientBackground(color);
                setHeaderBackground(color);
            });
            colorAnimation.start();
            
            currentBackgroundColor = targetColor;
            
        } catch (Exception e) {
            Log.e(TAG, "Error animating background: " + e.getMessage());
        }
    }
    
    /**
     * Set gradient background from color (top) to white (bottom)
     */
    private void setGradientBackground(int topColor) {
        try {
            GradientDrawable gradientDrawable = new GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[]{topColor, Color.WHITE}
            );
            binding.rootLayout.setBackground(gradientDrawable);
        } catch (Exception e) {
            Log.e(TAG, "Error setting gradient background: " + e.getMessage());
        }
    }
    
    /**
     * Set header background color to match meal card
     */
    private void setHeaderBackground(int backgroundColor) {
        try {
            if (headerLayout != null) {
                headerLayout.setBackgroundColor(backgroundColor);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error setting header background: " + e.getMessage());
        }
    }
    
    private int dpToPx(int dp) {
        float density = getResources().getDisplayMetrics().density;
        return Math.round(dp * density);
    }
    
    private void fetchUserSubscriptions() {
        try {
            String userId = "0";
            if (sessionManager.getUserDetails(SessionManager.user) != null) {
                String tempId = sessionManager.getUserDetails(SessionManager.user).getId();
                userId = (tempId != null && !tempId.isEmpty()) ? tempId : "0";
            }
            
            if ("0".equals(userId)) {
                // User not logged in, hide subscription section
                binding.mySubscriptionsSection.setVisibility(View.GONE);
                return;
            }
            
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("user_id", userId);
            
            RequestBody requestBody = RequestBody.create(
                    MediaType.parse("application/json; charset=utf-8"),
                    jsonObject.toString()
            );
            
            UserService userService = APIClient.getInterface();
            userService.getUserSubscriptions(requestBody).enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    if (response.isSuccessful() && response.body() != null) {
                        try {
                            MySubscriptionResponse subscriptionResponse = new Gson().fromJson(
                                    response.body().toString(),
                                    MySubscriptionResponse.class
                            );
                            
                            if (subscriptionResponse != null && 
                                "true".equalsIgnoreCase(subscriptionResponse.getResult()) && 
                                subscriptionResponse.getActiveOrders() != null &&
                                !subscriptionResponse.getActiveOrders().isEmpty()) {
                                
                                // Show the first active subscription
                                currentSubscription = subscriptionResponse.getActiveOrders().get(0);
                                displaySubscription(currentSubscription);
                                binding.mySubscriptionsSection.setVisibility(View.VISIBLE);
                            } else {
                                // No active subscriptions
                                binding.mySubscriptionsSection.setVisibility(View.GONE);
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Parse error: " + e.getMessage());
                            binding.mySubscriptionsSection.setVisibility(View.GONE);
                        }
                    } else {
                        binding.mySubscriptionsSection.setVisibility(View.GONE);
                    }
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    Log.e(TAG, "Subscription API failed: " + t.getMessage());
                    binding.mySubscriptionsSection.setVisibility(View.GONE);
                }
            });
            
        } catch (Exception e) {
            Log.e(TAG, "Error fetching subscriptions: " + e.getMessage());
            binding.mySubscriptionsSection.setVisibility(View.GONE);
        }
    }
    
    private void displaySubscription(ActiveSubscription subscription) {
        // Plan title
        binding.txtPlanTitle.setText(subscription.getPlanTitle() != null ? 
                subscription.getPlanTitle() : "Subscription Plan");
        
        // Restaurant name
        if (subscription.getRestaurant() != null && subscription.getRestaurant().getName() != null) {
            binding.txtRestaurantName.setText(subscription.getRestaurant().getName());
        } else {
            binding.txtRestaurantName.setVisibility(View.GONE);
        }
        
        // Status badge
        String status = subscription.getStatus();
        if (status != null) {
            binding.txtSubscriptionStatus.setText(capitalizeFirst(status));
            if ("active".equalsIgnoreCase(status)) {
                binding.txtSubscriptionStatus.setBackgroundResource(R.drawable.badge_bg_green);
            } else if ("expired".equalsIgnoreCase(status)) {
                binding.txtSubscriptionStatus.setBackgroundResource(R.drawable.badge_holiday);
            } else {
                binding.txtSubscriptionStatus.setBackgroundResource(R.drawable.badge_scheduled);
            }
        }
        
        // Dates
        binding.txtStartDate.setText(subscription.getStartDateFormatted() != null ? 
                subscription.getStartDateFormatted() : subscription.getStartDate());
        binding.txtEndDate.setText(subscription.getEndDateFormatted() != null ? 
                subscription.getEndDateFormatted() : subscription.getEndDate());
        
        // Days remaining
        binding.txtDaysRemaining.setText(subscription.getDaysRemaining() + " days");
        
        // Completed deliveries
        if (subscription.getStatistics() != null) {
            binding.txtCompletedDeliveries.setText(
                    subscription.getStatistics().getCompletedDeliveries() + " deliveries");
        } else {
            binding.txtCompletedDeliveries.setText("0 deliveries");
        }
        
        // Display Today's Meals
        displayTodayMeals(subscription);
    }
    
    private void displayTodayMeals(ActiveSubscription subscription) {
        // Hide all meal sections initially
        binding.layoutBreakfast.setVisibility(View.GONE);
        binding.layoutLunch.setVisibility(View.GONE);
        binding.layoutDinner.setVisibility(View.GONE);
        binding.txtNoMealsToday.setVisibility(View.GONE);
        
        List<DailyMeal> todayMeals = subscription.getTodayMeals();
        
        if (todayMeals != null && !todayMeals.isEmpty()) {
            for (DailyMeal meal : todayMeals) {
                String mealType = meal.getMealType();
                if (mealType == null) continue;
                
                switch (mealType.toLowerCase()) {
                    case "breakfast":
                        binding.layoutBreakfast.setVisibility(View.VISIBLE);
                        binding.txtBreakfastItem.setText(meal.getItemTitle() != null ? meal.getItemTitle() : "--");
                        binding.txtBreakfastStatus.setText(getStatusText(meal.getStatus(), meal.isHoliday()));
                        binding.txtBreakfastStatus.setTextColor(getStatusColor(meal.getStatus(), meal.isHoliday()));
                        break;
                        
                    case "lunch":
                        binding.layoutLunch.setVisibility(View.VISIBLE);
                        binding.txtLunchItem.setText(meal.getItemTitle() != null ? meal.getItemTitle() : "--");
                        binding.txtLunchStatus.setText(getStatusText(meal.getStatus(), meal.isHoliday()));
                        binding.txtLunchStatus.setTextColor(getStatusColor(meal.getStatus(), meal.isHoliday()));
                        break;
                        
                    case "dinner":
                        binding.layoutDinner.setVisibility(View.VISIBLE);
                        binding.txtDinnerItem.setText(meal.getItemTitle() != null ? meal.getItemTitle() : "--");
                        binding.txtDinnerStatus.setText(getStatusText(meal.getStatus(), meal.isHoliday()));
                        binding.txtDinnerStatus.setTextColor(getStatusColor(meal.getStatus(), meal.isHoliday()));
                        break;
                }
            }
        } else {
            // No meals today
            binding.txtNoMealsToday.setVisibility(View.VISIBLE);
        }
    }
    
    private String getStatusText(String status, boolean isHoliday) {
        if (isHoliday) return "Holiday";
        if (status == null) return "Scheduled";
        switch (status.toLowerCase()) {
            case "delivered": return "Delivered";
            case "skipped": return "Skipped";
            case "holiday": return "Holiday";
            default: return "Scheduled";
        }
    }
    
    private int getStatusColor(String status, boolean isHoliday) {
        if (isHoliday) return getResources().getColor(R.color.orange);
        if (status == null) return getResources().getColor(R.color.green);
        switch (status.toLowerCase()) {
            case "delivered": return getResources().getColor(R.color.green);
            case "skipped": return getResources().getColor(R.color.gray);
            case "holiday": return getResources().getColor(R.color.orange);
            default: return getResources().getColor(R.color.green);
        }
    }
    
    private void setupSkipButton(TextView skipButton, DailyMeal meal, ActiveSubscription subscription) {
        // Hide skip button if meal is already delivered/skipped/holiday or is past
        if (meal.isHoliday() || meal.isPast() || 
            "delivered".equalsIgnoreCase(meal.getStatus()) ||
            "skipped".equalsIgnoreCase(meal.getStatus())) {
            skipButton.setVisibility(View.GONE);
        } else {
            skipButton.setVisibility(View.VISIBLE);
            skipButton.setOnClickListener(v -> {
                showSkipConfirmDialog(meal, subscription);
            });
        }
    }
    
    private void setupAddonButton(TextView addonButton, DailyMeal meal, ActiveSubscription subscription) {
        // Show addon button only if meal is not delivered, skipped, or past
        if (meal.isPast() || 
            "delivered".equalsIgnoreCase(meal.getStatus()) ||
            "skipped".equalsIgnoreCase(meal.getStatus()) ||
            meal.isHoliday()) {
            addonButton.setVisibility(View.GONE);
        } else {
            addonButton.setVisibility(View.VISIBLE);
            addonButton.setOnClickListener(v -> {
                openAddonSelection(meal, subscription);
            });
        }
    }
    
    private void openAddonSelection(DailyMeal meal, ActiveSubscription subscription) {
        // Open addon selection screen or bottom sheet
        Toast.makeText(this, "Add-on for " + capitalizeFirst(meal.getMealType()), Toast.LENGTH_SHORT).show();
        
        // TODO: Navigate to addon selection activity or show bottom sheet
        // Intent intent = new Intent(this, MealAddonActivity.class);
        // intent.putExtra("meal", meal);
        // intent.putExtra("subscription", subscription);
        // intent.putExtra("order_id", subscription.getOrderId());
        // startActivity(intent);
    }
    
    private void showSkipConfirmDialog(DailyMeal meal, ActiveSubscription subscription) {
        new android.app.AlertDialog.Builder(this)
                .setTitle("Skip " + capitalizeFirst(meal.getMealType()))
                .setMessage("Are you sure you want to skip this meal? This action cannot be undone.")
                .setPositiveButton("Skip", (dialog, which) -> {
                    skipMeal(meal, subscription);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
    
    private void skipMeal(DailyMeal meal, ActiveSubscription subscription) {
        try {
            String userId = "0";
            if (sessionManager.getUserDetails(SessionManager.user) != null) {
                String tempId = sessionManager.getUserDetails(SessionManager.user).getId();
                userId = (tempId != null && !tempId.isEmpty()) ? tempId : "0";
            }
            
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("user_id", userId);
            jsonObject.put("order_id", subscription.getOrderId());
            jsonObject.put("meal_id", meal.getMealId() != null ? meal.getMealId() : meal.getId());
            jsonObject.put("meal_type", meal.getMealType());
            
            RequestBody requestBody = RequestBody.create(
                    MediaType.parse("application/json; charset=utf-8"),
                    jsonObject.toString()
            );
            
            // Call skip meal API - for now just show toast and refresh
            Toast.makeText(this, capitalizeFirst(meal.getMealType()) + " skipped successfully", Toast.LENGTH_SHORT).show();
            fetchUserSubscriptions();
            
        } catch (Exception e) {
            Log.e(TAG, "Error skipping meal: " + e.getMessage());
            Toast.makeText(this, "Failed to skip meal", Toast.LENGTH_SHORT).show();
        }
    }
    
    private String capitalizeFirst(String str) {
        if (str == null || str.isEmpty()) return str;
        return str.substring(0, 1).toUpperCase() + str.substring(1).toLowerCase();
    }
    
    private void setupSearch() {
        binding.edtSearch.setFocusable(false);
        binding.edtSearch.setClickable(true);
        binding.edtSearch.setOnClickListener(v -> {
            startActivity(new Intent(SubscriptionActivity.this, SearchSubscriptionActivity.class));
        });
    }

    private void filterRestaurants(String query) {
        restaurantList.clear();
        if (query.trim().isEmpty()) {
            restaurantList.addAll(restaurantFullList);
        } else {
            String lower = query.toLowerCase().trim();
            for (RestuarantDataItem item : restaurantFullList) {
                if (item.getRestTitle() != null && item.getRestTitle().toLowerCase().contains(lower)) {
                    restaurantList.add(item);
                }
            }
        }
        restaurantAdapter.notifyDataSetChanged();
        binding.txtNoRestaurants.setVisibility(restaurantList.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void setupRecyclerView() {
        restaurantAdapter = new ServiceRestaurantAdapter(this, restaurantList, restaurant -> {
            // Navigate to SubscriptionPlansActivity to show all plans for this restaurant
            Intent intent = new Intent(SubscriptionActivity.this, SubscriptionPlansActivity.class);
            intent.putExtra("rest_id", restaurant.getRestId());
            intent.putExtra("rest_title", restaurant.getRestTitle());
            intent.putExtra("rest_img", restaurant.getRestImg());
            intent.putExtra("rest_address", restaurant.getRestFullAddress());
            startActivity(intent);
        });
        
        binding.recyclerRestaurants.setLayoutManager(new LinearLayoutManager(this));
        binding.recyclerRestaurants.setAdapter(restaurantAdapter);
        binding.recyclerRestaurants.setNestedScrollingEnabled(false);
    }
    
    private void fetchRestaurantData() {
        nextCursor = null;
        hasMoreData = true;
        isLoadingMore = false;

        // Show shimmer loading
        binding.shimmerViewContainer.setVisibility(View.VISIBLE);
        binding.shimmerViewContainer.startShimmer();
        binding.recyclerRestaurants.setVisibility(View.GONE);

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
            jsonObject.put("service_type", "Subscription");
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
                    binding.shimmerViewContainer.stopShimmer();
                    binding.shimmerViewContainer.setVisibility(View.GONE);
                    binding.recyclerRestaurants.setVisibility(View.VISIBLE);

                    if (response.isSuccessful() && response.body() != null) {
                        try {
                            Home home = new Gson().fromJson(
                                    response.body().toString(),
                                    Home.class
                            );

                            if (home != null && "true".equalsIgnoreCase(home.getResult())) {
                                if (home.getResultData() != null &&
                                    home.getResultData().getRestuarantData() != null) {

                                    restaurantList.clear();
                                    restaurantList.addAll(home.getResultData().getRestuarantData());
                                    restaurantFullList.clear();
                                    restaurantFullList.addAll(restaurantList);
                                    updatePaginationState(home);
                                    restaurantAdapter.notifyDataSetChanged();

                                    binding.txtNoRestaurants.setVisibility(restaurantList.isEmpty() ? View.VISIBLE : View.GONE);
                                }
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Parse error: " + e.getMessage());
                        }
                    }
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    // Hide shimmer
                    binding.shimmerViewContainer.stopShimmer();
                    binding.shimmerViewContainer.setVisibility(View.GONE);
                    binding.recyclerRestaurants.setVisibility(View.VISIBLE);
                    isLoadingMore = false;

                    Log.e(TAG, "API failed: " + t.getMessage());
                    Toast.makeText(SubscriptionActivity.this, "Failed to load restaurants", Toast.LENGTH_SHORT).show();
                }
            });

        } catch (Exception e) {
            Log.e(TAG, "Error creating request: " + e.getMessage());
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
            jsonObject.put("service_type", "Subscription");
            jsonObject.put("limit", PAGE_LIMIT);
            jsonObject.put("cursor", nextCursor);

            RequestBody requestBody = RequestBody.create(
                    MediaType.parse("application/json; charset=utf-8"),
                    jsonObject.toString()
            );

            UserService userService = APIClient.getInterface();
            userService.getHome(requestBody).enqueue(new Callback<JsonObject>() {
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
                                restaurantList.addAll(newItems);
                                restaurantFullList.addAll(newItems);
                                updatePaginationState(home);
                                restaurantAdapter.appendRestaurants(newItems);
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

    private void updatePaginationState(Home home) {
        if (home == null || home.getResultData() == null) { hasMoreData = false; nextCursor = null; return; }
        com.cscodetech.foodzippy.model.Pagination pag = home.getResultData().getPagination();
        if (pag == null) { hasMoreData = false; nextCursor = null; return; }
        hasMoreData = pag.isHasMore();
        nextCursor = pag.getNextCursor();
        Log.d(TAG, "Pagination — hasMore=" + hasMoreData + " cursor=" + nextCursor);
    }
    
    private void fetchSubscriptionBanner() {
        bannerHelper.fetchBanner("Subcription", new BannerHelper.BannerLoadCallback() {
            @Override
            public void onBannerLoaded(ServicesBannerDatum banner) {
                Log.d(TAG, "Banner loaded: " + banner.getImg());
                // Hide default header and show banner
                binding.defaultHeader.setVisibility(View.GONE);
                binding.imgBackOverlay.setVisibility(View.VISIBLE);
                
                // Display the banner - supports mp4, gif, png
                BannerHelper.displayBanner(SubscriptionActivity.this, banner, 
                    binding.imgBanner, binding.videoBanner);
            }

            @Override
            public void onBannerFailed(String error) {
                Log.e(TAG, "Banner failed: " + error);
                // Keep default header visible
                binding.defaultHeader.setVisibility(View.VISIBLE);
            }
        });
    }

    private void setupMealTabs() {
        try {
            View.OnClickListener mealTabListener = v -> {
                if (selectedMealTab != null) {
                    selectedMealTab.setBackgroundColor(getResources().getColor(android.R.color.transparent));
                    selectedMealTab.setTextColor(getResources().getColor(android.R.color.black));
                }
                selectedMealTab = (TextView) v;
                selectedMealTab.setBackgroundColor(getResources().getColor(android.R.color.white));
                selectedMealTab.setTextColor(getResources().getColor(android.R.color.black));
            };

            if (binding.tabBreakfast != null) {
                binding.tabBreakfast.setOnClickListener(mealTabListener);
            }
            if (binding.tabLunch != null) {
                binding.tabLunch.setOnClickListener(mealTabListener);
            }
            if (binding.tabDinner != null) {
                binding.tabDinner.setOnClickListener(mealTabListener);
            }

            // Set Breakfast as default
            if (binding.tabBreakfast != null) {
                binding.tabBreakfast.performClick();
            }
        } catch (Exception e) {
            Log.e(TAG, "Error in setupMealTabs: " + e.getMessage());
        }
    }
    
    /**
     * Setup scroll listener to fade gradient to white when user scrolls
     */
    private void setupScrollListener() {
        binding.nestedScrollView.setOnScrollChangeListener((androidx.core.widget.NestedScrollView.OnScrollChangeListener) (v, scrollX, scrollY, oldScrollX, oldScrollY) -> {
            // Calculate scroll percentage (0-1 range)
            float scrollThreshold = 200f; // Pixels to complete fade
            float scrollPercent = Math.min(scrollY / scrollThreshold, 1f);

            if (scrollY <= 5) {
                isScrolled = false;
                setFullScreenGradientFromTop(currentBannerBackgroundColor);
            } else {
                isScrolled = true;
                setGradientWithScrollFade(currentBannerBackgroundColor, scrollPercent);
            }

            // Trigger pagination when near bottom
            if (scrollY > oldScrollY) {
                int totalContentHeight = v.getChildAt(0).getMeasuredHeight();
                int visibleHeight = v.getMeasuredHeight();
                if (scrollY >= totalContentHeight - visibleHeight - 300) {
                    loadMoreRestaurants();
                }
            }
        });
    }
    
    /**
     * Set gradient with fade to white based on scroll position
     */
    private void setGradientWithScrollFade(int topColor, float fadePercent) {
        try {
            // Interpolate between original gradient and white
            int fadedTopColor = interpolateToWhite(topColor, fadePercent);
            int fadedMidColor1 = interpolateToWhite(adjustAlpha(topColor, 0.9f), fadePercent);
            int fadedMidColor2 = interpolateToWhite(adjustAlpha(topColor, 0.5f), fadePercent);
            int fadedMidColor3 = interpolateToWhite(adjustAlpha(topColor, 0.2f), fadePercent);
            
            GradientDrawable gradientDrawable = new GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[]{
                            fadedTopColor,
                            fadedMidColor1,
                            fadedMidColor2,
                            fadedMidColor3,
                            Color.WHITE,
                            Color.WHITE
                    }
            );
            binding.rootLayout.setBackground(gradientDrawable);
            binding.scrollableContent.setBackgroundColor(Color.TRANSPARENT);
        } catch (Exception e) {
            Log.e(TAG, "Error setting faded gradient: " + e.getMessage());
        }
    }
    
    /**
     * Interpolate color to white based on fade percentage
     */
    private int interpolateToWhite(int color, float fadePercent) {
        int r = Color.red(color);
        int g = Color.green(color);
        int b = Color.blue(color);
        int a = Color.alpha(color);
        
        // Interpolate each channel to 255 (white)
        int newR = (int) (r + (255 - r) * fadePercent);
        int newG = (int) (g + (255 - g) * fadePercent);
        int newB = (int) (b + (255 - b) * fadePercent);
        
        return Color.argb(a, newR, newG, newB);
    }


}

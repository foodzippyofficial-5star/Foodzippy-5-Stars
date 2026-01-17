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

import com.cscodetech.eatggy.R;
import com.cscodetech.eatggy.adepter.MealCarouselAdapter;
import com.cscodetech.eatggy.adepter.PromoBannerAdapter;
import com.cscodetech.eatggy.adepter.ServiceRestaurantAdapter;
import com.cscodetech.eatggy.databinding.ActivitySubscriptionBinding;
import com.cscodetech.eatggy.model.Home;
import com.cscodetech.eatggy.model.MealCard;
import com.cscodetech.eatggy.model.PromoBanner;
import com.cscodetech.eatggy.model.RestuarantDataItem;
import com.cscodetech.eatggy.model.ServicesBannerDatum;
import com.cscodetech.eatggy.model.subscription.ActiveSubscription;
import com.cscodetech.eatggy.model.subscription.DailyMeal;
import com.cscodetech.eatggy.model.subscription.MySubscriptionResponse;
import com.cscodetech.eatggy.retrofit.APIClient;
import com.cscodetech.eatggy.retrofit.UserService;
import com.cscodetech.eatggy.utiles.BannerHelper;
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

public class SubscriptionActivity extends AppCompatActivity {

    private static final String TAG = "SubscriptionActivity";
    private static final long AUTO_SCROLL_DELAY = 4000; // 4 seconds
    
    private ActivitySubscriptionBinding binding;
    private TextView selectedMealTab;
    private TextView selectedFoodTab;
    private BannerHelper bannerHelper;
    private SessionManager sessionManager;
    private ServiceRestaurantAdapter restaurantAdapter;
    private List<RestuarantDataItem> restaurantList = new ArrayList<>();
    private ActiveSubscription currentSubscription;
    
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
            Toast.makeText(this, "Clicked: " + banner.getTitle(), Toast.LENGTH_SHORT).show();
        });
    }
    
    /**
     * Load banner data (dummy data - replace with API call)
     */
    private void loadBannerData() {
        bannerList.clear();
        
        // TODO: Replace with actual API call
        // For now using dummy data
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
        
        // Set initial full-screen gradient (Amazon style - from top to white)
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
     * Setup dots indicator for banner slider
     */
    /*private void setupBannerDotsIndicator(int count) {
        binding.bannerDotsIndicator.removeAllViews();
        
        for (int i = 0; i < count; i++) {
            View dot = new View(this);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    dpToPx(8), dpToPx(8)
            );
            params.setMargins(dpToPx(4), 0, dpToPx(4), 0);
            dot.setLayoutParams(params);
            dot.setBackgroundResource(R.drawable.dot_inactive);
            binding.bannerDotsIndicator.addView(dot);
        }
        
        // Highlight first dot
        if (count > 0) {
            binding.bannerDotsIndicator.getChildAt(0).setBackgroundResource(R.drawable.dot_active);
        }
    }*/
    
    /**
     * Update banner dots indicator
     */
    /*private void updateBannerDotsIndicator(int position) {
        int childCount = binding.bannerDotsIndicator.getChildCount();
        for (int i = 0; i < childCount; i++) {
            View dot = binding.bannerDotsIndicator.getChildAt(i);
            if (i == position) {
                dot.setBackgroundResource(R.drawable.dot_active);
            } else {
                dot.setBackgroundResource(R.drawable.dot_inactive);
            }
        }
    }*/
    
    /**
     * Animate full-screen gradient (Amazon style - from status bar to white)
     */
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
    
    /**
     * Setup meal carousel with ViewPager2
     */
    /*private void setupMealCarousel() {
        mealCarouselAdapter = new MealCarouselAdapter(this, mealCardList);
        binding.viewpagerMeals.setAdapter(mealCarouselAdapter);
        
        // Set off-screen page limit for smoother scrolling
        binding.viewpagerMeals.setOffscreenPageLimit(3);
        
        // Reduce drag sensitivity for smoother feel
        try {
            RecyclerView recyclerView = (RecyclerView) binding.viewpagerMeals.getChildAt(0);
            recyclerView.setOverScrollMode(RecyclerView.OVER_SCROLL_NEVER);
        } catch (Exception e) {
            Log.e(TAG, "Error setting recycler view: " + e.getMessage());
        }
        
        // Add page transformer for center-focused carousel with side previews
        CompositePageTransformer compositePageTransformer = new CompositePageTransformer();
        compositePageTransformer.addTransformer(new MarginPageTransformer(dpToPx(16)));
        compositePageTransformer.addTransformer((page, position) -> {
            float absPosition = Math.abs(position);
            
            // Center card (position 0) is fully visible
            // Side cards (position ±1) are scaled down and partially visible
            if (absPosition >= 1) {
                // Cards beyond immediate neighbors
                page.setAlpha(0f);
            } else {
                // Smooth scale transition: center=1.0, sides=0.85
                float scale = 1f - (absPosition * 0.15f);
                page.setScaleY(scale);
                page.setScaleX(scale);
                
                // Smooth alpha transition: center=1.0, sides=0.6
                float alpha = 1f - (absPosition * 0.4f);
                page.setAlpha(alpha);
                
                // Add subtle elevation/shadow effect for center card
                page.setTranslationZ(1f - absPosition);
            }
        });
        binding.viewpagerMeals.setPageTransformer(compositePageTransformer);
        
        // Page change listener for background color animation and dots indicator
        binding.viewpagerMeals.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                super.onPageSelected(position);
                
                // Update background color
                if (position >= 0 && position < mealCardList.size()) {
                    MealCard selectedCard = mealCardList.get(position);
                    animateBackgroundColor(selectedCard.getBackgroundColor());
                }
                
                // Update dots indicator
                updateDotsIndicator(position);
                
                // Reset auto-scroll timer
                resetAutoScrollTimer();
            }
        });
        
        // Card click listener
        mealCarouselAdapter.setOnCardClickListener((mealCard, position) -> {
            // Navigate to subscription detail activity
            startActivity(new Intent(SubscriptionActivity.this, SubscriptionDetailActivity.class));
        });
    }*/
    
    /*
     * Load meal cards (from API or static data)
     * 
     * TO INTEGRATE WITH API:
     * 1. Call the API endpoint that returns MealCardsResponse
     * 2. Parse the response and populate mealCardList
     * 3. Call mealCarouselAdapter.notifyDataSetChanged()
     * 4. Setup dots indicator and start auto-scroll
     * 
     * Example API integration:
     * 
     * JSONObject jsonObject = new JSONObject();
     * jsonObject.put("service_type", "Subscription");
     * 
     * RequestBody requestBody = RequestBody.create(
     *     MediaType.parse("application/json; charset=utf-8"),
     *     jsonObject.toString()
     * );
     * 
     * UserService userService = APIClient.getInterface();
     * userService.getMealCards(requestBody).enqueue(new Callback<JsonObject>() {
     *     @Override
     *     public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
     *         if (response.isSuccessful() && response.body() != null) {
     *             MealCardsResponse mealCardsResponse = new Gson().fromJson(
     *                 response.body().toString(), 
     *                 MealCardsResponse.class
     *             );
     *             
     *             if (mealCardsResponse != null && 
     *                 "true".equalsIgnoreCase(mealCardsResponse.getResult()) &&
     *                 mealCardsResponse.getMealCards() != null) {
     *                 
     *                 mealCardList.clear();
     *                 mealCardList.addAll(mealCardsResponse.getMealCards());
     *                 mealCarouselAdapter.notifyDataSetChanged();
     *                 setupDotsIndicator(mealCardList.size());
     *                 
     *                 if (!mealCardList.isEmpty()) {
     *                     currentBackgroundColor = Color.parseColor(mealCardList.get(0).getBackgroundColor());
     *                     binding.rootLayout.setBackgroundColor(currentBackgroundColor);
     *                 }
     *                 
     *                 startAutoScroll();
     *             }
     *         }
     *     }
     *     
     *     @Override
     *     public void onFailure(Call<JsonObject> call, Throwable t) {
     *         Log.e(TAG, "Failed to load meal cards: " + t.getMessage());
     *         // Fallback to static data or show error
     *     }
     * });
     */
    /*private void loadMealCards() {
        // TODO: Replace with actual API call (see documentation above)
        // For now, using static data as example
        mealCardList.clear();
        
        MealCard card1 = new MealCard();
        card1.setId("1");
        card1.setMealName("Meal 1");
        card1.setDescription("Chole kulche, Rauntha, Mini Thai");
        card1.setBackgroundColor("#FFC107");
        card1.setImageUrl(""); // Will use default drawable
        card1.setMealType("Breakfast");
        mealCardList.add(card1);
        
        MealCard card2 = new MealCard();
        card2.setId("2");
        card2.setMealName("Meal 2");
        card2.setDescription("Delicious lunch options");
        card2.setBackgroundColor("#1CA672");
        card2.setImageUrl("");
        card2.setMealType("Lunch");
        mealCardList.add(card2);
        
        MealCard card3 = new MealCard();
        card3.setId("3");
        card3.setMealName("Meal 3");
        card3.setDescription("Amazing dinner specials");
        card3.setBackgroundColor("#FF5722");
        card3.setImageUrl("");
        card3.setMealType("Dinner");
        mealCardList.add(card3);
        
        MealCard card4 = new MealCard();
        card4.setId("4");
        card4.setMealName("Meal 4");
        card4.setDescription("Special combo meals");
        card4.setBackgroundColor("#9C27B0");
        card4.setImageUrl("");
        card4.setMealType("All Day");
        mealCardList.add(card4);
        
        mealCarouselAdapter.notifyDataSetChanged();
        
        // Setup dots indicator
        setupDotsIndicator(mealCardList.size());
        
        // Set initial background gradient
        if (!mealCardList.isEmpty()) {
            try {
                currentBackgroundColor = Color.parseColor(mealCardList.get(0).getBackgroundColor());
                setGradientBackground(currentBackgroundColor);
                setHeaderBackground(currentBackgroundColor);
            } catch (Exception e) {
                Log.e(TAG, "Error setting initial background: " + e.getMessage());
            }
        }
        
        // Start auto-scroll
        startAutoScroll();
    }*/
    
    /**
     * Animate background color change
     */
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
    
    /**
     * Start auto-scroll for carousel
     */
    /*private void startAutoScroll() {
        if (carouselRunnable == null) {
            carouselRunnable = new Runnable() {
                @Override
                public void run() {
                    if (mealCardList.size() > 0) {
                        //int currentItem = binding.viewpagerMeals.getCurrentItem();
                        //int nextItem = (currentItem + 1) % mealCardList.size(); // Loop back to start
                        //binding.viewpagerMeals.setCurrentItem(nextItem, true);
                    }
                    carouselHandler.postDelayed(this, AUTO_SCROLL_DELAY);
                }
            };
        }
        carouselHandler.postDelayed(carouselRunnable, AUTO_SCROLL_DELAY);
    }*/
    
    /**
     * Stop auto-scroll
     */
    /*private void stopAutoScroll() {
        if (carouselRunnable != null) {
            carouselHandler.removeCallbacks(carouselRunnable);
        }
    }
    
    /**
     * Reset auto-scroll timer (when user manually scrolls)
     */
    /*private void resetAutoScrollTimer() {
        stopAutoScroll();
        startAutoScroll();
    }*/
    
    /**
     * Convert dp to pixels
     */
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
                        setupSkipButton(binding.btnSkipBreakfast, meal, subscription);
                        break;
                        
                    case "lunch":
                        binding.layoutLunch.setVisibility(View.VISIBLE);
                        binding.txtLunchItem.setText(meal.getItemTitle() != null ? meal.getItemTitle() : "--");
                        binding.txtLunchStatus.setText(getStatusText(meal.getStatus(), meal.isHoliday()));
                        binding.txtLunchStatus.setTextColor(getStatusColor(meal.getStatus(), meal.isHoliday()));
                        setupSkipButton(binding.btnSkipLunch, meal, subscription);
                        break;
                        
                    case "dinner":
                        binding.layoutDinner.setVisibility(View.VISIBLE);
                        binding.txtDinnerItem.setText(meal.getItemTitle() != null ? meal.getItemTitle() : "--");
                        binding.txtDinnerStatus.setText(getStatusText(meal.getStatus(), meal.isHoliday()));
                        binding.txtDinnerStatus.setTextColor(getStatusColor(meal.getStatus(), meal.isHoliday()));
                        setupSkipButton(binding.btnSkipDinner, meal, subscription);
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
                                    restaurantAdapter.notifyDataSetChanged();
                                    
                                    if (restaurantList.isEmpty()) {
                                        binding.txtNoRestaurants.setVisibility(View.VISIBLE);
                                    } else {
                                        binding.txtNoRestaurants.setVisibility(View.GONE);
                                    }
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
                    
                    Log.e(TAG, "API failed: " + t.getMessage());
                    Toast.makeText(SubscriptionActivity.this, "Failed to load restaurants", Toast.LENGTH_SHORT).show();
                }
            });
            
        } catch (Exception e) {
            Log.e(TAG, "Error creating request: " + e.getMessage());
        }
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
                // At the very top - show full gradient and allow banner color changes
                isScrolled = false;
                setFullScreenGradientFromTop(currentBannerBackgroundColor);
            } else {
                // User has scrolled - fade gradient to white and prevent banner color changes
                isScrolled = true;
                setGradientWithScrollFade(currentBannerBackgroundColor, scrollPercent);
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

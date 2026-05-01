package com.cscodetech.foodzippy.activity;

import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.widget.NestedScrollView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.PagerSnapHelper;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.adapter.DailyMealAdapter;
import com.cscodetech.foodzippy.adepter.PromoBannerAdapter;
import com.cscodetech.foodzippy.model.PromoBanner;
import com.cscodetech.foodzippy.model.User;
import com.cscodetech.foodzippy.model.subscription.ActiveSubscription;
import com.cscodetech.foodzippy.model.subscription.DailyMeal;
import com.cscodetech.foodzippy.model.subscription.MySubscriptionResponse;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.facebook.shimmer.ShimmerFrameLayout;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

import com.cscodetech.foodzippy.model.MyHolidaysModel.MyHolidaysModel;
import com.cscodetech.foodzippy.model.MyHolidaysModel.HolidayRequest;

public class SubscriptionScheduleActivity extends AppCompatActivity implements DailyMealAdapter.OnSkipMealListener {

    private static final String TAG = "SubscriptionSchedule";
    private static final long AUTO_SCROLL_DELAY = 3500;
    private static final String SUBSCRIPTION_SCHEDULE_PAGE_TYPE = "page1";
    private static final int HEADER_REVEAL_SCROLL_PX = 60;
    private static final int HEADER_FULL_ALPHA_SCROLL_PX = 200;

    // Banner slider components
    private RecyclerView recyclerBanners;
    private LinearLayout headerLayout;
    private View rootLayout;
    private PromoBannerAdapter bannerAdapter;
    private List<PromoBanner> bannerList = new ArrayList<>();
    private Handler bannerHandler;
    private Runnable bannerRunnable;
    private int currentBannerPosition = 0;
    private LinearLayoutManager bannerLayoutManager;

    private ImageView imgBack, imgRestaurant;
    private TextView txtHeaderTitle, txtOrderId, txtPlanTitle, txtRestaurantName, txtPlanDays;
    private TextView txtDaysRemaining, txtCompleted, txtUpcoming, txtHolidays;
    private TextView txtStartDate, txtEndDate;
    private TextView txtTodayDate, txtTodayStatus;
    private CardView cardTodayMeal, cardTomorrowMeal;
    private View progressLoading;
    private ShimmerFrameLayout shimmerLayout;
    private NestedScrollView nestedScrollContent;
    
    // Today's meal sections
    private LinearLayout layoutTodayBreakfast, layoutTodayLunch, layoutTodayDinner;
    private TextView txtTodayBreakfastItem, txtTodayBreakfastStatus;
    private TextView txtTodayLunchItem, txtTodayLunchStatus;
    private TextView txtTodayDinnerItem, txtTodayDinnerStatus;
    private TextView btnAddOnTodayBreakfast, btnAddOnTodayLunch, btnAddOnTodayDinner;
    private TextView txtNoMealsSchedule;
    
    // Tomorrow's meal sections
    private LinearLayout layoutTomorrowBreakfast, layoutTomorrowLunch, layoutTomorrowDinner;
    private TextView txtTomorrowBreakfastItem, txtTomorrowBreakfastStatus;
    private TextView txtTomorrowLunchItem, txtTomorrowLunchStatus;
    private TextView txtTomorrowDinnerItem, txtTomorrowDinnerStatus;
    private TextView btnAddOnTomorrowBreakfast, btnAddOnTomorrowLunch, btnAddOnTomorrowDinner;
    private TextView txtNoMealsTomorrow, txtTomorrowDate;
    
    // Date Tabs & Schedule sections
    private LinearLayout layoutDateTabs;
    private TextView txtSelectedDate, txtSelectedDateStatus;
    private LinearLayout layoutScheduleBreakfast, layoutScheduleLunch, layoutScheduleDinner;
    private ImageView imgScheduleBreakfast, imgScheduleLunch, imgScheduleDinner;
    private TextView txtScheduleBreakfastItem, txtScheduleBreakfastPrice, txtScheduleBreakfastStatus;
    private TextView txtScheduleLunchItem, txtScheduleLunchPrice, txtScheduleLunchStatus;
    private TextView txtScheduleDinnerItem, txtScheduleDinnerPrice, txtScheduleDinnerStatus;
    private TextView btnSkipSelectedDate;
    private TextView txtNoMealsForDate;
    
    // Date tabs data
    private View selectedDateTabView;
    private String selectedDate;
    private Map<String, List<DailyMeal>> dateMealsMap = new HashMap<>();
    private List<String> uniqueDates = new ArrayList<>();
    
    // Holiday requests data - stores holiday status by date
    private Map<String, HolidayRequest> holidayRequestsByDate = new HashMap<>();

    private SessionManager sessionManager;
    private User user;
    private ActiveSubscription subscription;
    private String orderId;
    private List<DailyMeal> dailyMealList = new ArrayList<>();
    private DailyMealAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // Enable edge-to-edge layout
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE |
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
        );
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        
        setContentView(R.layout.activity_subscription_schedule);

        sessionManager = new SessionManager(this);
        user = sessionManager.getUserDetails("");

        // Get order ID from intent
        orderId = getIntent().getStringExtra("order_id");
        subscription = (ActiveSubscription) getIntent().getSerializableExtra("subscription");

        initViews();
        
        // Setup banner slider safely
        try {
            setupBannerSlider();
            loadBannerData();
        } catch (Exception e) {
            Log.e(TAG, "Error setting up banners: " + e.getMessage(), e);
        }
        
        // Fetch fresh data from API
        fetchSubscriptionDetails();
    }

    private void initViews() {
        rootLayout = findViewById(R.id.root_layout);
        recyclerBanners = findViewById(R.id.recycler_banners);
        headerLayout = findViewById(R.id.header_layout);
        imgBack = findViewById(R.id.img_back);
        imgRestaurant = findViewById(R.id.img_restaurant);
        txtHeaderTitle = findViewById(R.id.txt_header_title);
        txtOrderId = findViewById(R.id.txt_order_id);
        txtPlanTitle = findViewById(R.id.txt_plan_title);
        txtRestaurantName = findViewById(R.id.txt_restaurant_name);
        txtPlanDays = findViewById(R.id.txt_plan_days);
        txtDaysRemaining = findViewById(R.id.txt_days_remaining);
        txtCompleted = findViewById(R.id.txt_completed);
        txtUpcoming = findViewById(R.id.txt_upcoming);
        txtHolidays = findViewById(R.id.txt_holidays);
        txtStartDate = findViewById(R.id.txt_start_date);
        txtEndDate = findViewById(R.id.txt_end_date);
        cardTodayMeal = findViewById(R.id.card_today_meal);
        cardTomorrowMeal = findViewById(R.id.card_tomorrow_meal);
        txtTodayDate = findViewById(R.id.txt_today_date);
        txtTodayStatus = findViewById(R.id.txt_today_status);
        shimmerLayout = findViewById(R.id.shimmer_layout);
        nestedScrollContent = findViewById(R.id.nested_scroll_content);
        
        // Setup scroll listener for background transition
        setupScrollListener();
        
        // Today's meal sections
        layoutTodayBreakfast = findViewById(R.id.layout_today_breakfast);
        layoutTodayLunch = findViewById(R.id.layout_today_lunch);
        layoutTodayDinner = findViewById(R.id.layout_today_dinner);
        txtTodayBreakfastItem = findViewById(R.id.txt_today_breakfast_item);
        txtTodayBreakfastStatus = findViewById(R.id.txt_today_breakfast_status);
        txtTodayLunchItem = findViewById(R.id.txt_today_lunch_item);
        txtTodayLunchStatus = findViewById(R.id.txt_today_lunch_status);
        txtTodayDinnerItem = findViewById(R.id.txt_today_dinner_item);
        txtTodayDinnerStatus = findViewById(R.id.txt_today_dinner_status);
        btnAddOnTodayBreakfast = findViewById(R.id.btn_addon_today_breakfast);
        btnAddOnTodayLunch = findViewById(R.id.btn_addon_today_lunch);
        btnAddOnTodayDinner = findViewById(R.id.btn_addon_today_dinner);
        txtNoMealsSchedule = findViewById(R.id.txt_no_meals_schedule);
        
        // Tomorrow's meal sections
        layoutTomorrowBreakfast = findViewById(R.id.layout_tomorrow_breakfast);
        layoutTomorrowLunch = findViewById(R.id.layout_tomorrow_lunch);
        layoutTomorrowDinner = findViewById(R.id.layout_tomorrow_dinner);
        txtTomorrowBreakfastItem = findViewById(R.id.txt_tomorrow_breakfast_item);
        txtTomorrowBreakfastStatus = findViewById(R.id.txt_tomorrow_breakfast_status);
        txtTomorrowLunchItem = findViewById(R.id.txt_tomorrow_lunch_item);
        txtTomorrowLunchStatus = findViewById(R.id.txt_tomorrow_lunch_status);
        txtTomorrowDinnerItem = findViewById(R.id.txt_tomorrow_dinner_item);
        txtTomorrowDinnerStatus = findViewById(R.id.txt_tomorrow_dinner_status);
        btnAddOnTomorrowBreakfast = findViewById(R.id.btn_addon_tomorrow_breakfast);
        btnAddOnTomorrowLunch = findViewById(R.id.btn_addon_tomorrow_lunch);
        btnAddOnTomorrowDinner = findViewById(R.id.btn_addon_tomorrow_dinner);
        txtNoMealsTomorrow = findViewById(R.id.txt_no_meals_tomorrow);
        txtTomorrowDate = findViewById(R.id.txt_tomorrow_date);
        
        // Date tabs and schedule sections
        layoutDateTabs = findViewById(R.id.layout_date_tabs);
        txtSelectedDate = findViewById(R.id.txt_selected_date);
        txtSelectedDateStatus = findViewById(R.id.txt_selected_date_status);
        layoutScheduleBreakfast = findViewById(R.id.layout_schedule_breakfast);
        layoutScheduleLunch = findViewById(R.id.layout_schedule_lunch);
        layoutScheduleDinner = findViewById(R.id.layout_schedule_dinner);
        imgScheduleBreakfast = findViewById(R.id.img_schedule_breakfast);
        imgScheduleLunch = findViewById(R.id.img_schedule_lunch);
        imgScheduleDinner = findViewById(R.id.img_schedule_dinner);
        txtScheduleBreakfastItem = findViewById(R.id.txt_schedule_breakfast_item);
        txtScheduleBreakfastPrice = findViewById(R.id.txt_schedule_breakfast_price);
        txtScheduleBreakfastStatus = findViewById(R.id.txt_schedule_breakfast_status);
        txtScheduleLunchItem = findViewById(R.id.txt_schedule_lunch_item);
        txtScheduleLunchPrice = findViewById(R.id.txt_schedule_lunch_price);
        txtScheduleLunchStatus = findViewById(R.id.txt_schedule_lunch_status);
        txtScheduleDinnerItem = findViewById(R.id.txt_schedule_dinner_item);
        txtScheduleDinnerPrice = findViewById(R.id.txt_schedule_dinner_price);
        txtScheduleDinnerStatus = findViewById(R.id.txt_schedule_dinner_status);
        btnSkipSelectedDate = findViewById(R.id.btn_skip_selected_date);
        txtNoMealsForDate = findViewById(R.id.txt_no_meals_for_date);

        imgBack.setOnClickListener(v -> finish());
    }
    
    private void setupScrollListener() {
        if (nestedScrollContent == null || rootLayout == null) return;

        updateHeaderByScroll(0);
        
        nestedScrollContent.setOnScrollChangeListener((View.OnScrollChangeListener) (v, scrollX, scrollY, oldScrollX, oldScrollY) -> {
            updateHeaderByScroll(scrollY);
        });
    }

    private void updateHeaderByScroll(int scrollY) {
        if (headerLayout == null || txtHeaderTitle == null || txtOrderId == null) {
            return;
        }

        if (scrollY <= HEADER_REVEAL_SCROLL_PX) {
            headerLayout.setBackgroundColor(Color.TRANSPARENT);
            txtHeaderTitle.setAlpha(0f);
            txtOrderId.setAlpha(0f);
            txtHeaderTitle.setVisibility(View.INVISIBLE);
            txtOrderId.setVisibility(View.INVISIBLE);
            return;
        }

        float progress = (float) (scrollY - HEADER_REVEAL_SCROLL_PX)
                / (HEADER_FULL_ALPHA_SCROLL_PX - HEADER_REVEAL_SCROLL_PX);
        progress = Math.max(0f, Math.min(progress, 1f));

        int headerAlpha = (int) (progress * 235);
        headerLayout.setBackgroundColor(Color.argb(headerAlpha, 255, 255, 255));

        txtHeaderTitle.setVisibility(View.VISIBLE);
        txtOrderId.setVisibility(View.VISIBLE);
        txtHeaderTitle.setAlpha(progress);
        txtOrderId.setAlpha(progress);
    }
    
    private void fetchSubscriptionDetails() {
        // Show shimmer and hide content
        showLoading(true);
        
        try {
            String userId = "0";
            if (user != null && user.getId() != null) {
                userId = user.getId();
            }
            
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("user_id", userId);
            
            // If we have order_id, add it to get specific subscription
            if (orderId != null && !orderId.isEmpty()) {
                jsonObject.put("order_id", orderId);
            } else if (subscription != null && subscription.getOrderId() != null) {
                jsonObject.put("order_id", subscription.getOrderId());
            }
            
            Log.d(TAG, "Fetching subscription with request: " + jsonObject.toString());
            
            RequestBody requestBody = RequestBody.create(
                    MediaType.parse("application/json; charset=utf-8"),
                    jsonObject.toString()
            );
            
            APIClient.getInterface().getUserSubscriptions(requestBody).enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    showLoading(false);
                    
                    if (response.isSuccessful() && response.body() != null) {
                        try {
                            Log.d(TAG, "API Response: " + response.body().toString());
                            
                            MySubscriptionResponse subscriptionResponse = new Gson().fromJson(
                                    response.body().toString(),
                                    MySubscriptionResponse.class
                            );
                            
                            if (subscriptionResponse != null && 
                                "true".equalsIgnoreCase(subscriptionResponse.getResult()) &&
                                subscriptionResponse.getActiveOrders() != null &&
                                !subscriptionResponse.getActiveOrders().isEmpty()) {
                                
                                // Find matching subscription by order_id or use first one
                                ActiveSubscription foundSubscription = null;
                                String targetOrderId = orderId != null ? orderId : 
                                        (subscription != null ? subscription.getOrderId() : null);
                                
                                for (ActiveSubscription sub : subscriptionResponse.getActiveOrders()) {
                                    if (targetOrderId != null && targetOrderId.equals(sub.getOrderId())) {
                                        foundSubscription = sub;
                                        break;
                                    }
                                }
                                
                                // If not found by ID, use first one
                                if (foundSubscription == null) {
                                    foundSubscription = subscriptionResponse.getActiveOrders().get(0);
                                }
                                
                                subscription = foundSubscription;
                                
                                // Log daily schedule count
                                if (subscription.getDailySchedule() != null) {
                                    Log.d(TAG, "Daily schedule items from API: " + subscription.getDailySchedule().size());
                                }
                                
                                populateData();
                            } else {
                                // Fallback to passed subscription if API fails
                                if (subscription != null) {
                                    populateData();
                                } else {
                                    Toast.makeText(SubscriptionScheduleActivity.this, 
                                            "Failed to load subscription details", Toast.LENGTH_SHORT).show();
                                    finish();
                                }
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Parse error: " + e.getMessage());
                            e.printStackTrace();
                            if (subscription != null) {
                                populateData();
                            }
                        }
                    } else {
                        if (subscription != null) {
                            populateData();
                        }
                    }
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    showLoading(false);
                    
                    Log.e(TAG, "API failed: " + t.getMessage());
                    // Fallback to passed subscription
                    if (subscription != null) {
                        populateData();
                    } else {
                        Toast.makeText(SubscriptionScheduleActivity.this, 
                                "Network error", Toast.LENGTH_SHORT).show();
                        finish();
                    }
                }
            });
        } catch (Exception e) {
            showLoading(false);
            
            Log.e(TAG, "Error: " + e.getMessage());
            if (subscription != null) {
                populateData();
            }
        }
    }

    private void populateData() {
        if (subscription == null) {
            Toast.makeText(this, "No subscription data", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        
        // Header
        txtHeaderTitle.setText(subscription.getPlanTitle());
        txtOrderId.setText("#" + subscription.getOrderId());

        // Plan info
        txtPlanTitle.setText(subscription.getPlanTitle());
        txtPlanDays.setText(subscription.getPlanDays() + " Days Plan");

        // Restaurant info
        if (subscription.getRestaurant() != null) {
            txtRestaurantName.setText(subscription.getRestaurant().getName());
            
            String imageUrl = subscription.getRestaurant().getImage();
            if (imageUrl != null && !imageUrl.isEmpty()) {
                if (!imageUrl.startsWith("http")) {
                    // Add leading slash if missing
                    if (!imageUrl.startsWith("/")) {
                        imageUrl = "/" + imageUrl;
                    }
                    imageUrl = APIClient.baseUrl + imageUrl;
                }
                Glide.with(this)
                        .load(imageUrl)
                        .placeholder(R.drawable.placeholder)
                        .error(R.drawable.placeholder)
                        .into(imgRestaurant);
            }
        }

        // Stats
        txtDaysRemaining.setText(String.valueOf(subscription.getDaysRemaining()));
        
        if (subscription.getStatistics() != null) {
            txtCompleted.setText(String.valueOf(subscription.getStatistics().getCompletedDeliveries()));
            txtUpcoming.setText(String.valueOf(subscription.getStatistics().getUpcomingDeliveries()));
            txtHolidays.setText(String.valueOf(subscription.getStatistics().getHolidayDeliveries()));
        }

        // Dates
        txtStartDate.setText(subscription.getStartDateFormatted() != null ? 
                subscription.getStartDateFormatted() : subscription.getStartDate());
        txtEndDate.setText(subscription.getEndDateFormatted() != null ? 
                subscription.getEndDateFormatted() : subscription.getEndDate());

        // Populate dailyMealList first (needed for tomorrow meals display)
        if (subscription.getDailySchedule() != null && !subscription.getDailySchedule().isEmpty()) {
            dailyMealList.clear();
            dailyMealList.addAll(subscription.getDailySchedule());
            Log.d(TAG, "Total schedule items loaded: " + dailyMealList.size());
        }

        // Display Today's Meals
        displayTodayMeals();
        
        // Display Tomorrow's Meals (requires dailyMealList to be populated)
        displayTomorrowMeals();

        // Process daily schedule for date tabs
        if (!dailyMealList.isEmpty()) {
            // Process meals by date
            processMealsByDate();
            
            // Setup date tabs
            setupDateTabs();
            
            // Fetch holiday requests to check status
            fetchHolidayRequests();
        } else {
            Log.d(TAG, "No daily schedule data available");
            txtNoMealsForDate.setVisibility(View.VISIBLE);
        }
    }
    
    private void fetchHolidayRequests() {
        try {
            String userId = "0";
            if (user != null && user.getId() != null) {
                userId = user.getId();
            }
            
            String subOrderId = orderId;
            if ((subOrderId == null || subOrderId.isEmpty()) && subscription != null) {
                subOrderId = subscription.getOrderId();
            }
            
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("user_id", userId);
            jsonObject.put("order_id", subOrderId);
            
            Log.d(TAG, "Fetching holiday requests: " + jsonObject.toString());
            
            RequestBody requestBody = RequestBody.create(
                    MediaType.parse("application/json; charset=utf-8"),
                    jsonObject.toString()
            );
            
            APIClient.getInterface().getHolidayRequests(requestBody).enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    if (response.isSuccessful() && response.body() != null) {
                        try {
                            Log.d(TAG, "Holiday requests response: " + response.body().toString());
                            
                            MyHolidaysModel holidaysModel = new Gson().fromJson(
                                    response.body().toString(),
                                    MyHolidaysModel.class
                            );
                            
                            if (holidaysModel != null && holidaysModel.getHolidayRequests() != null) {
                                // Merge server entries without overwriting locally-added optimistic entries
                                for (HolidayRequest request : holidaysModel.getHolidayRequests()) {
                                    String requestDate = request.getRequestedDate();
                                    if (requestDate != null && !requestDate.isEmpty()) {
                                        // Preserve optimistic pending entries — don't overwrite them
                                        if (!holidayRequestsByDate.containsKey(requestDate)) {
                                            holidayRequestsByDate.put(requestDate, request);
                                        }
                                        Log.d(TAG, "Holiday request for date " + requestDate + " - status: " + request.getStatus());
                                    }
                                }
                                
                                // Refresh current date view to update skip button
                                if (selectedDate != null) {
                                    loadMealsForDate(selectedDate);
                                }
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Error parsing holiday requests: " + e.getMessage());
                        }
                    }
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    Log.e(TAG, "Failed to fetch holiday requests: " + t.getMessage());
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "Error fetching holiday requests: " + e.getMessage());
        }
    }
    
    private void processMealsByDate() {
        dateMealsMap.clear();
        uniqueDates.clear();
        
        for (DailyMeal meal : dailyMealList) {
            String date = meal.getDeliveryDate();
            if (date == null || date.isEmpty()) continue;
            
            if (!dateMealsMap.containsKey(date)) {
                dateMealsMap.put(date, new ArrayList<>());
                uniqueDates.add(date);
            }
            dateMealsMap.get(date).add(meal);
        }
        
        Log.d(TAG, "Processed meals for " + uniqueDates.size() + " unique dates");
    }
    
    private void setupDateTabs() {
        layoutDateTabs.removeAllViews();
        
        if (uniqueDates.isEmpty()) {
            txtNoMealsForDate.setVisibility(View.VISIBLE);
            return;
        }
        
        SimpleDateFormat inputFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        SimpleDateFormat dayFormat = new SimpleDateFormat("dd", Locale.getDefault());
        SimpleDateFormat monthFormat = new SimpleDateFormat("MMM", Locale.getDefault());
        SimpleDateFormat dayNameFormat = new SimpleDateFormat("EEE", Locale.getDefault());
        
        String todayDate = inputFormat.format(new Date());
        int todayIndex = -1;
        
        for (int i = 0; i < uniqueDates.size(); i++) {
            final String date = uniqueDates.get(i);
            
            // Create date tab view
            LinearLayout dateTab = new LinearLayout(this);
            dateTab.setOrientation(LinearLayout.VERTICAL);
            dateTab.setGravity(Gravity.CENTER);
            dateTab.setPadding(32, 20, 32, 20);
            
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            params.setMargins(8, 0, 8, 0);
            dateTab.setLayoutParams(params);
            
            // Day name (Mon, Tue, etc)
            TextView txtDayName = new TextView(this);
            txtDayName.setTextSize(11);
            txtDayName.setTextColor(Color.parseColor("#666666"));
            
            // Day number (01, 02, etc)
            TextView txtDayNum = new TextView(this);
            txtDayNum.setTextSize(18);
            txtDayNum.setTextColor(Color.parseColor("#333333"));
            txtDayNum.setTypeface(null, android.graphics.Typeface.BOLD);
            
            // Month (Dec, Jan, etc)
            TextView txtMonth = new TextView(this);
            txtMonth.setTextSize(10);
            txtMonth.setTextColor(Color.parseColor("#888888"));
            
            try {
                Date parsedDate = inputFormat.parse(date);
                if (parsedDate != null) {
                    txtDayName.setText(dayNameFormat.format(parsedDate));
                    txtDayNum.setText(dayFormat.format(parsedDate));
                    txtMonth.setText(monthFormat.format(parsedDate));
                }
            } catch (ParseException e) {
                txtDayName.setText("Day");
                txtDayNum.setText(String.valueOf(i + 1));
                txtMonth.setText("");
            }
            
            dateTab.addView(txtDayName);
            dateTab.addView(txtDayNum);
            dateTab.addView(txtMonth);

            // Tag date for background restoration logic
            dateTab.setTag(date);

            // Check if today
            boolean isToday = date.equals(todayDate);
            if (isToday) {
                todayIndex = i;
                // Green capsule for today (always visible)
                GradientDrawable todayBg = new GradientDrawable();
                todayBg.setShape(GradientDrawable.RECTANGLE);
                todayBg.setCornerRadius(100);
                todayBg.setColor(Color.parseColor("#098430"));
                dateTab.setBackground(todayBg);
                txtDayName.setTextColor(Color.WHITE);
                txtDayNum.setTextColor(Color.WHITE);
                txtMonth.setTextColor(Color.WHITE);
            } else {
                // Always show unselected capsule background
                dateTab.setBackgroundResource(R.drawable.day_unselected_bg);
            }

            // Set click listener
            final int index = i;
            dateTab.setOnClickListener(v -> selectDate(dateTab, date, index));

            layoutDateTabs.addView(dateTab);

            // Select first date (today will be auto-selected below if present)
            if (i == 0) {
                selectDate(dateTab, date, i);
            }
        }
        
        // If today is in the list, scroll to it and select it
        if (todayIndex >= 0) {
            final int finalTodayIndex = todayIndex;
            layoutDateTabs.post(() -> {
                View todayTab = layoutDateTabs.getChildAt(finalTodayIndex);
                if (todayTab != null) {
                    selectDate((LinearLayout) todayTab, uniqueDates.get(finalTodayIndex), finalTodayIndex);
                }
            });
        }
    }
    
    private void selectDate(LinearLayout dateTab, String date, int index) {
        String todayStr = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());

        // Deselect previous — restore green if today, else normal unselected
        if (selectedDateTabView != null) {
            String prevDate = (String) selectedDateTabView.getTag();
            boolean prevIsToday = todayStr.equals(prevDate);
            if (prevIsToday) {
                GradientDrawable todayBg = new GradientDrawable();
                todayBg.setShape(GradientDrawable.RECTANGLE);
                todayBg.setCornerRadius(100);
                todayBg.setColor(Color.parseColor("#098430"));
                selectedDateTabView.setBackground(todayBg);
            } else {
                selectedDateTabView.setBackgroundResource(R.drawable.day_unselected_bg);
            }
        }

        // Select new
        dateTab.setBackgroundResource(R.drawable.day_selected_bg);

        // Update text colors for selected tab
        for (int i = 0; i < dateTab.getChildCount(); i++) {
            View child = dateTab.getChildAt(i);
            if (child instanceof TextView) {
                ((TextView) child).setTextColor(Color.WHITE);
            }
        }

        // Reset previous tab text colors
        if (selectedDateTabView != null && selectedDateTabView != dateTab) {
            if (selectedDateTabView instanceof LinearLayout) {
                LinearLayout prevTab = (LinearLayout) selectedDateTabView;
                String prevDate = (String) prevTab.getTag();
                boolean prevIsToday = todayStr.equals(prevDate);
                for (int i = 0; i < prevTab.getChildCount(); i++) {
                    View child = prevTab.getChildAt(i);
                    if (child instanceof TextView) {
                        if (prevIsToday) {
                            // Today keeps white text on green background
                            ((TextView) child).setTextColor(Color.WHITE);
                        } else {
                            if (i == 1) { // Day number
                                ((TextView) child).setTextColor(Color.parseColor("#333333"));
                            } else {
                                ((TextView) child).setTextColor(Color.parseColor("#666666"));
                            }
                        }
                    }
                }
            }
        }
        
        selectedDateTabView = dateTab;
        selectedDate = date;
        
        // Load meals for selected date
        loadMealsForDate(date);
    }
    
    private void loadMealsForDate(String date) {
        // Hide all sections initially
        layoutScheduleBreakfast.setVisibility(View.GONE);
        layoutScheduleLunch.setVisibility(View.GONE);
        layoutScheduleDinner.setVisibility(View.GONE);
        txtNoMealsForDate.setVisibility(View.GONE);
        
        // Update selected date header
        SimpleDateFormat inputFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        SimpleDateFormat outputFormat = new SimpleDateFormat("EEEE, MMM dd", Locale.getDefault());
        String todayStr = inputFormat.format(new Date());
        
        try {
            Date parsedDate = inputFormat.parse(date);
            if (parsedDate != null) {
                if (date.equals(todayStr)) {
                    txtSelectedDate.setText("Today, " + new SimpleDateFormat("MMM dd", Locale.getDefault()).format(parsedDate));
                } else {
                    txtSelectedDate.setText(outputFormat.format(parsedDate));
                }
            }
        } catch (ParseException e) {
            txtSelectedDate.setText(date);
        }
        
        List<DailyMeal> mealsForDate = dateMealsMap.get(date);
        
        if (mealsForDate == null || mealsForDate.isEmpty()) {
            txtNoMealsForDate.setVisibility(View.VISIBLE);
            txtSelectedDateStatus.setVisibility(View.GONE);
            return;
        }
        
        // Determine overall status for the date
        boolean allDelivered = true;
        boolean hasHoliday = false;
        for (DailyMeal meal : mealsForDate) {
            if (!"delivered".equalsIgnoreCase(meal.getStatus())) {
                allDelivered = false;
            }
            if (meal.isHoliday() || "holiday".equalsIgnoreCase(meal.getStatus())) {
                hasHoliday = true;
            }
        }
        
        if (allDelivered) {
            txtSelectedDateStatus.setText("Delivered");
            txtSelectedDateStatus.setBackgroundResource(R.drawable.badge_bg_green);
        } else if (hasHoliday) {
            txtSelectedDateStatus.setText("Holiday");
            txtSelectedDateStatus.setBackgroundResource(R.drawable.badge_holiday);
        } else {
            txtSelectedDateStatus.setText("Scheduled");
            txtSelectedDateStatus.setBackgroundResource(R.drawable.badge_scheduled);
        }
        txtSelectedDateStatus.setVisibility(View.VISIBLE);
        
        // Display meals by type
        for (DailyMeal meal : mealsForDate) {
            String mealType = meal.getMealType();
            if (mealType == null) mealType = "lunch"; // Default
            
            switch (mealType.toLowerCase()) {
                case "breakfast":
                    layoutScheduleBreakfast.setVisibility(View.VISIBLE);
                    txtScheduleBreakfastItem.setText(meal.getItemTitle() != null ? meal.getItemTitle() : "--");
                    txtScheduleBreakfastPrice.setText(meal.getItemPrice() != null ? "₹" + meal.getItemPrice() : "");
                    txtScheduleBreakfastStatus.setText(getStatusText(meal.getStatus(), meal.isHoliday()));
                    txtScheduleBreakfastStatus.setTextColor(getStatusColor(meal.getStatus(), meal.isHoliday()));
                    loadMealImage(imgScheduleBreakfast, meal.getItemImg());
                    break;
                    
                case "lunch":
                    layoutScheduleLunch.setVisibility(View.VISIBLE);
                    txtScheduleLunchItem.setText(meal.getItemTitle() != null ? meal.getItemTitle() : "--");
                    txtScheduleLunchPrice.setText(meal.getItemPrice() != null ? "₹" + meal.getItemPrice() : "");
                    txtScheduleLunchStatus.setText(getStatusText(meal.getStatus(), meal.isHoliday()));
                    txtScheduleLunchStatus.setTextColor(getStatusColor(meal.getStatus(), meal.isHoliday()));
                    loadMealImage(imgScheduleLunch, meal.getItemImg());
                    break;
                    
                case "dinner":
                    layoutScheduleDinner.setVisibility(View.VISIBLE);
                    txtScheduleDinnerItem.setText(meal.getItemTitle() != null ? meal.getItemTitle() : "--");
                    txtScheduleDinnerPrice.setText(meal.getItemPrice() != null ? "₹" + meal.getItemPrice() : "");
                    txtScheduleDinnerStatus.setText(getStatusText(meal.getStatus(), meal.isHoliday()));
                    txtScheduleDinnerStatus.setTextColor(getStatusColor(meal.getStatus(), meal.isHoliday()));
                    loadMealImage(imgScheduleDinner, meal.getItemImg());
                    break;
            }
        }
        
        // Setup skip button for the selected date
        setupSkipButtonForDate(mealsForDate);
    }
    
    private void loadMealImage(ImageView imageView, String imgUrl) {
        if (imgUrl != null && !imgUrl.isEmpty()) {
            if (!imgUrl.startsWith("http")) {
                if (!imgUrl.startsWith("/")) {
                    imgUrl = "/" + imgUrl;
                }
                imgUrl = APIClient.baseUrl + imgUrl;
            }
            Glide.with(this)
                    .load(imgUrl)
                    .placeholder(R.drawable.hotel_menu)
                    .error(R.drawable.hotel_menu)
                    .into(imageView);
        } else {
            imageView.setImageResource(R.drawable.hotel_menu);
        }
    }
    
    private void setupSkipButtonForDate(List<DailyMeal> mealsForDate) {
        if (mealsForDate == null || mealsForDate.isEmpty()) {
            btnSkipSelectedDate.setVisibility(View.GONE);
            return;
        }
        
        // Get the date from first meal
        String mealDate = mealsForDate.get(0).getDeliveryDate();
        
        // Check if there's already a holiday request for this date
        HolidayRequest existingRequest = holidayRequestsByDate.get(mealDate);
        if (existingRequest != null) {
            String status = existingRequest.getStatus();
            if ("pending".equalsIgnoreCase(status)) {
                // Show as pending approval
                btnSkipSelectedDate.setVisibility(View.VISIBLE);
                btnSkipSelectedDate.setText("Pending Approval");
                btnSkipSelectedDate.setBackgroundResource(R.drawable.badge_scheduled);
                btnSkipSelectedDate.setTextColor(Color.parseColor("#FF9800"));
                btnSkipSelectedDate.setOnClickListener(v -> {
                    Toast.makeText(this, "Holiday request is pending approval", Toast.LENGTH_SHORT).show();
                });
                return;
            } else if ("approved".equalsIgnoreCase(status)) {
                // Show as approved
                btnSkipSelectedDate.setVisibility(View.VISIBLE);
                btnSkipSelectedDate.setText("Approved");
                btnSkipSelectedDate.setBackgroundResource(R.drawable.badge_bg_green);
                btnSkipSelectedDate.setTextColor(Color.WHITE);
                btnSkipSelectedDate.setOnClickListener(v -> {
                    Toast.makeText(this, "Holiday request has been approved", Toast.LENGTH_SHORT).show();
                });
                return;
            }
        }
        
        // Reset button appearance for skip (label shown as Holiday)
        btnSkipSelectedDate.setText("Holiday");
        btnSkipSelectedDate.setBackgroundResource(R.drawable.btn_outline_red);
        btnSkipSelectedDate.setTextColor(Color.parseColor("#E53935"));
        
        // Check if any meal can be skipped
        boolean canSkip = false;
        for (DailyMeal meal : mealsForDate) {
            if (!meal.isHoliday() && !meal.isPast() && 
                !"delivered".equalsIgnoreCase(meal.getStatus()) &&
                !"skipped".equalsIgnoreCase(meal.getStatus()) &&
                !"holiday".equalsIgnoreCase(meal.getStatus())) {
                canSkip = true;
                break;
            }
        }
        
        if (canSkip) {
            btnSkipSelectedDate.setVisibility(View.VISIBLE);
            btnSkipSelectedDate.setOnClickListener(v -> {
                showSkipDateDialog(mealsForDate);
            });
        } else {
            btnSkipSelectedDate.setVisibility(View.GONE);
        }
    }
    
    private void showSkipDateDialog(List<DailyMeal> mealsForDate) {
        if (mealsForDate == null || mealsForDate.isEmpty()) return;
        
        // Collect meals that can be skipped
        List<DailyMeal> skippableMeals = new ArrayList<>();
        for (DailyMeal meal : mealsForDate) {
            if (!meal.isHoliday() && !meal.isPast() && 
                !"delivered".equalsIgnoreCase(meal.getStatus()) &&
                !"skipped".equalsIgnoreCase(meal.getStatus()) &&
                !"holiday".equalsIgnoreCase(meal.getStatus())) {
                skippableMeals.add(meal);
            }
        }
        
        if (skippableMeals.isEmpty()) {
            Toast.makeText(this, "No meals available to skip for this date", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Build meal description
        StringBuilder mealTypes = new StringBuilder();
        for (int i = 0; i < skippableMeals.size(); i++) {
            if (i > 0) mealTypes.append(", ");
            mealTypes.append(skippableMeals.get(i).getMealType());
        }
        
        new AlertDialog.Builder(this)
            .setTitle("Holiday")
            .setMessage("Are you sure you want to mark " + mealTypes.toString() + " for this date as Holiday?")
            .setPositiveButton("Mark as Holiday", (dialog, which) -> {
                // One API call is enough — skipMealApi marks ALL meals for the date
                showSkipMealDialog(skippableMeals.get(0));
            })
            .setNegativeButton("Cancel", null)
            .show();
    }
    
    private void displayTodayMeals() {
        // Hide all meal sections initially
        layoutTodayBreakfast.setVisibility(View.GONE);
        layoutTodayLunch.setVisibility(View.GONE);
        layoutTodayDinner.setVisibility(View.GONE);
        txtNoMealsSchedule.setVisibility(View.GONE);
        
        List<DailyMeal> todayMeals = subscription.getTodayMeals();
        
        if (todayMeals != null && !todayMeals.isEmpty()) {
            cardTodayMeal.setVisibility(View.VISIBLE);
            
            for (DailyMeal meal : todayMeals) {
                String mealType = meal.getMealType();
                if (mealType == null) continue;
                
                switch (mealType.toLowerCase()) {
                    case "breakfast":
                        layoutTodayBreakfast.setVisibility(View.VISIBLE);
                        txtTodayBreakfastItem.setText(meal.getItemTitle() != null ? meal.getItemTitle() : "--");
                        txtTodayBreakfastStatus.setText(getStatusText(meal.getStatus(), meal.isHoliday()));
                        txtTodayBreakfastStatus.setTextColor(getStatusColor(meal.getStatus(), meal.isHoliday()));
                        setupTodayAddOnButton(btnAddOnTodayBreakfast);
                        break;
                        
                    case "lunch":
                        layoutTodayLunch.setVisibility(View.VISIBLE);
                        txtTodayLunchItem.setText(meal.getItemTitle() != null ? meal.getItemTitle() : "--");
                        txtTodayLunchStatus.setText(getStatusText(meal.getStatus(), meal.isHoliday()));
                        txtTodayLunchStatus.setTextColor(getStatusColor(meal.getStatus(), meal.isHoliday()));
                        setupTodayAddOnButton(btnAddOnTodayLunch);
                        break;
                        
                    case "dinner":
                        layoutTodayDinner.setVisibility(View.VISIBLE);
                        txtTodayDinnerItem.setText(meal.getItemTitle() != null ? meal.getItemTitle() : "--");
                        txtTodayDinnerStatus.setText(getStatusText(meal.getStatus(), meal.isHoliday()));
                        txtTodayDinnerStatus.setTextColor(getStatusColor(meal.getStatus(), meal.isHoliday()));
                        setupTodayAddOnButton(btnAddOnTodayDinner);
                        break;
                }
            }
        } else if (subscription.getTodayDelivery() != null) {
            // Fallback to single today_delivery
            cardTodayMeal.setVisibility(View.VISIBLE);
            DailyMeal today = subscription.getTodayDelivery();
            
            String mealType = today.getMealType();
            if (mealType != null) {
                switch (mealType.toLowerCase()) {
                    case "breakfast":
                        layoutTodayBreakfast.setVisibility(View.VISIBLE);
                        txtTodayBreakfastItem.setText(today.getItemTitle() != null ? today.getItemTitle() : "--");
                        txtTodayBreakfastStatus.setText(getStatusText(today.getStatus(), today.isHoliday()));
                        setupTodayAddOnButton(btnAddOnTodayBreakfast);
                        break;
                    case "lunch":
                        layoutTodayLunch.setVisibility(View.VISIBLE);
                        txtTodayLunchItem.setText(today.getItemTitle() != null ? today.getItemTitle() : "--");
                        txtTodayLunchStatus.setText(getStatusText(today.getStatus(), today.isHoliday()));
                        setupTodayAddOnButton(btnAddOnTodayLunch);
                        break;
                    case "dinner":
                        layoutTodayDinner.setVisibility(View.VISIBLE);
                        txtTodayDinnerItem.setText(today.getItemTitle() != null ? today.getItemTitle() : "--");
                        txtTodayDinnerStatus.setText(getStatusText(today.getStatus(), today.isHoliday()));
                        setupTodayAddOnButton(btnAddOnTodayDinner);
                        break;
                    default:
                        // Show as lunch by default if meal type not specified
                        layoutTodayLunch.setVisibility(View.VISIBLE);
                        txtTodayLunchItem.setText(today.getItemTitle() != null ? today.getItemTitle() : "--");
                        txtTodayLunchStatus.setText(getStatusText(today.getStatus(), today.isHoliday()));
                        setupTodayAddOnButton(btnAddOnTodayLunch);
                }
            } else {
                // Default to showing lunch section
                layoutTodayLunch.setVisibility(View.VISIBLE);
                txtTodayLunchItem.setText(today.getItemTitle() != null ? today.getItemTitle() : "--");
                txtTodayLunchStatus.setText(getStatusText(today.getStatus(), today.isHoliday()));
                setupTodayAddOnButton(btnAddOnTodayLunch);
            }
            
            if (today.getDateFormatted() != null) {
                txtTodayDate.setVisibility(View.VISIBLE);
                txtTodayDate.setText(today.getDayName() + ", " + today.getDateFormatted());
            }
        } else {
            // No meals today
            cardTodayMeal.setVisibility(View.VISIBLE);
            txtNoMealsSchedule.setVisibility(View.VISIBLE);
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
    
    private void displayTomorrowMeals() {
        // Hide all meal sections initially
        layoutTomorrowBreakfast.setVisibility(View.GONE);
        layoutTomorrowLunch.setVisibility(View.GONE);
        layoutTomorrowDinner.setVisibility(View.GONE);
        txtNoMealsTomorrow.setVisibility(View.GONE);
        
        // Calculate tomorrow's date
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        SimpleDateFormat displayFormat = new SimpleDateFormat("MMM dd", Locale.getDefault());
        
        java.util.Calendar calendar = java.util.Calendar.getInstance();
        calendar.add(java.util.Calendar.DAY_OF_YEAR, 1);
        String tomorrowDateStr = dateFormat.format(calendar.getTime());
        String tomorrowDisplay = displayFormat.format(calendar.getTime());
        
        // Update tomorrow date text
        if (txtTomorrowDate != null) {
            txtTomorrowDate.setText(tomorrowDisplay);
        }
        
        // Filter tomorrow's meals from daily schedule
        List<DailyMeal> tomorrowMeals = new ArrayList<>();
        if (dailyMealList != null) {
            for (DailyMeal meal : dailyMealList) {
                if (tomorrowDateStr.equals(meal.getDeliveryDate())) {
                    tomorrowMeals.add(meal);
                }
            }
        }
        
        if (tomorrowMeals != null && !tomorrowMeals.isEmpty()) {
            cardTomorrowMeal.setVisibility(View.VISIBLE);
            
            for (DailyMeal meal : tomorrowMeals) {
                String mealType = meal.getMealType();
                if (mealType == null) continue;
                
                switch (mealType.toLowerCase()) {
                    case "breakfast":
                        layoutTomorrowBreakfast.setVisibility(View.VISIBLE);
                        txtTomorrowBreakfastItem.setText(meal.getItemTitle() != null ? meal.getItemTitle() : "--");
                        txtTomorrowBreakfastStatus.setText(getStatusText(meal.getStatus(), meal.isHoliday()));
                        txtTomorrowBreakfastStatus.setTextColor(getStatusColor(meal.getStatus(), meal.isHoliday()));
                        setupTomorrowAddOnButton(btnAddOnTomorrowBreakfast);
                        break;
                        
                    case "lunch":
                        layoutTomorrowLunch.setVisibility(View.VISIBLE);
                        txtTomorrowLunchItem.setText(meal.getItemTitle() != null ? meal.getItemTitle() : "--");
                        txtTomorrowLunchStatus.setText(getStatusText(meal.getStatus(), meal.isHoliday()));
                        txtTomorrowLunchStatus.setTextColor(getStatusColor(meal.getStatus(), meal.isHoliday()));
                        setupTomorrowAddOnButton(btnAddOnTomorrowLunch);
                        break;
                        
                    case "dinner":
                        layoutTomorrowDinner.setVisibility(View.VISIBLE);
                        txtTomorrowDinnerItem.setText(meal.getItemTitle() != null ? meal.getItemTitle() : "--");
                        txtTomorrowDinnerStatus.setText(getStatusText(meal.getStatus(), meal.isHoliday()));
                        txtTomorrowDinnerStatus.setTextColor(getStatusColor(meal.getStatus(), meal.isHoliday()));
                        setupTomorrowAddOnButton(btnAddOnTomorrowDinner);
                        break;
                }
            }
        } else {
            // No meals tomorrow
            cardTomorrowMeal.setVisibility(View.VISIBLE);
            txtNoMealsTomorrow.setVisibility(View.VISIBLE);
        }
    }
    
    private void setupTodayAddOnButton(TextView addOnButton) {
        // Today's Add On button is always visible but disabled (grey)
        addOnButton.setVisibility(View.VISIBLE);
        addOnButton.setAlpha(0.5f);
        addOnButton.setTextColor(Color.parseColor("#999999"));
        addOnButton.setOnClickListener(null);
        addOnButton.setClickable(false);
    }

    private void setupTomorrowAddOnButton(TextView addOnButton) {
        // Tomorrow's Add On button is always visible and enabled (red)
        addOnButton.setVisibility(View.VISIBLE);
        addOnButton.setAlpha(1.0f);
        addOnButton.setTextColor(Color.parseColor("#E53935"));
        addOnButton.setClickable(true);
        addOnButton.setOnClickListener(v -> {
            android.content.Intent intent = new android.content.Intent(
                    SubscriptionScheduleActivity.this, RestaurantsActivity.class);
            if (subscription != null && subscription.getRestaurant() != null) {
                intent.putExtra("rid", subscription.getRestaurant().getId());
            }
            startActivity(intent);
        });
    }
    
    private void showSkipMealDialog(DailyMeal meal) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Holiday - " + capitalizeFirst(meal.getMealType()));
        builder.setMessage("Please provide a reason for marking this meal as Holiday");
        
        final EditText input = new EditText(this);
        input.setHint("Enter reason (e.g., Family function)");
        input.setPadding(50, 20, 50, 20);
        builder.setView(input);
        
        builder.setPositiveButton("Submit", (dialog, which) -> {
            String reason = input.getText().toString().trim();
            if (reason.isEmpty()) {
                Toast.makeText(this, "Please enter a reason", Toast.LENGTH_SHORT).show();
                return;
            }
            skipMealApi(meal, reason);
        });
        
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }
    
    private void skipMealApi(DailyMeal meal, String reason) {
        try {
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("order_id", subscription.getOrderId());
            jsonObject.put("user_id", user.getId());
            jsonObject.put("meal_id", meal.getMealId() != null ? meal.getMealId() : meal.getId());
            jsonObject.put("meal_type", meal.getMealType());
            jsonObject.put("requested_date", meal.getDeliveryDate());
            jsonObject.put("reason", reason);

            Log.d(TAG, "Skip meal body: " + jsonObject.toString());

            RequestBody requestBody = RequestBody.create(
                    MediaType.parse("application/json; charset=utf-8"),
                    jsonObject.toString()
            );

            // ---- OPTIMISTIC UI UPDATE (before API call) ----
            String mealDate = meal.getDeliveryDate();

            // Save previous state for rollback on failure
            final List<DailyMeal> mealsOnDate = dateMealsMap.get(mealDate);
            final Map<DailyMeal, String> prevStatus = new HashMap<>();
            final Map<DailyMeal, Boolean> prevHoliday = new HashMap<>();
            if (mealsOnDate != null) {
                for (DailyMeal m : mealsOnDate) {
                    prevStatus.put(m, m.getStatus());
                    prevHoliday.put(m, m.isHoliday());
                    m.setStatus("holiday");
                    m.setHoliday(true);
                }
            }
            final HolidayRequest prevRequest = holidayRequestsByDate.get(mealDate);
            HolidayRequest pendingRequest = new HolidayRequest();
            pendingRequest.setRequestedDate(mealDate);
            pendingRequest.setStatus("pending");
            holidayRequestsByDate.put(mealDate, pendingRequest);

            // Refresh UI immediately
            if (selectedDate != null) {
                loadMealsForDate(selectedDate);
            }
            // ---- END OPTIMISTIC UPDATE ----

            APIClient.getInterface().requestHoliday(requestBody).enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    if (response.isSuccessful() && response.body() != null) {
                        try {
                            String result = response.body().has("result") ?
                                    response.body().get("result").getAsString() : "";
                            String responseMsg = response.body().has("ResponseMsg") ?
                                    response.body().get("ResponseMsg").getAsString() : "";

                            if ("true".equalsIgnoreCase(result) || "1".equals(result)) {
                                String message = !responseMsg.isEmpty() ? responseMsg :
                                        capitalizeFirst(meal.getMealType()) + " marked as Holiday!";
                                Toast.makeText(SubscriptionScheduleActivity.this, message, Toast.LENGTH_SHORT).show();
                                // UI already updated — nothing more to do
                            } else {
                                // Rollback optimistic update
                                if (mealsOnDate != null) {
                                    for (DailyMeal m : mealsOnDate) {
                                        m.setStatus(prevStatus.get(m));
                                        m.setHoliday(prevHoliday.get(m));
                                    }
                                }
                                if (prevRequest != null) {
                                    holidayRequestsByDate.put(mealDate, prevRequest);
                                } else {
                                    holidayRequestsByDate.remove(mealDate);
                                }
                                if (selectedDate != null) {
                                    loadMealsForDate(selectedDate);
                                }
                                String msg = !responseMsg.isEmpty() ? responseMsg : "Failed to mark as Holiday";
                                Toast.makeText(SubscriptionScheduleActivity.this, msg, Toast.LENGTH_SHORT).show();
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Parse error: " + e.getMessage());
                        }
                    } else {
                        // Rollback optimistic update
                        if (mealsOnDate != null) {
                            for (DailyMeal m : mealsOnDate) {
                                m.setStatus(prevStatus.get(m));
                                m.setHoliday(prevHoliday.get(m));
                            }
                        }
                        if (prevRequest != null) {
                            holidayRequestsByDate.put(mealDate, prevRequest);
                        } else {
                            holidayRequestsByDate.remove(mealDate);
                        }
                        if (selectedDate != null) {
                            loadMealsForDate(selectedDate);
                        }
                        Toast.makeText(SubscriptionScheduleActivity.this,
                                "Failed to mark as Holiday", Toast.LENGTH_SHORT).show();
                    }
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    Log.e(TAG, "API Error: " + t.getMessage());
                    // Rollback optimistic update
                    if (mealsOnDate != null) {
                        for (DailyMeal m : mealsOnDate) {
                            m.setStatus(prevStatus.get(m));
                            m.setHoliday(prevHoliday.get(m));
                        }
                    }
                    if (prevRequest != null) {
                        holidayRequestsByDate.put(mealDate, prevRequest);
                    } else {
                        holidayRequestsByDate.remove(mealDate);
                    }
                    if (selectedDate != null) {
                        loadMealsForDate(selectedDate);
                    }
                    Toast.makeText(SubscriptionScheduleActivity.this,
                            "Network error. Please try again.", Toast.LENGTH_SHORT).show();
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "Error: " + e.getMessage());
            Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private String capitalizeFirst(String str) {
        if (str == null || str.isEmpty()) return str;
        return str.substring(0, 1).toUpperCase() + str.substring(1).toLowerCase();
    }

    @Override
    public void onSkipMeal(DailyMeal meal, int position) {
        // Create dialog with EditText for reason input
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Skip Meal");
        builder.setMessage("Please provide a reason for skipping the meal on " + meal.getDateFormatted());
        
        // Create EditText for reason input
        final EditText input = new EditText(this);
        input.setHint("Enter reason (e.g., Family function)");
        input.setPadding(50, 20, 50, 20);
        builder.setView(input);
        
        builder.setPositiveButton("Submit", (dialog, which) -> {
            String reason = input.getText().toString().trim();
            if (reason.isEmpty()) {
                Toast.makeText(this, "Please enter a reason", Toast.LENGTH_SHORT).show();
                return;
            }
            requestHolidayApi(meal, position, reason);
        });
        
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void requestHolidayApi(DailyMeal meal, int position, String reason) {
        try {
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("order_id", subscription.getOrderId());
            jsonObject.put("user_id", user.getId());
            jsonObject.put("requested_date", meal.getDeliveryDate()); // Format: 2025-12-29
            jsonObject.put("reason", reason);

            Log.d(TAG, "Request holiday body: " + jsonObject.toString());

            RequestBody requestBody = RequestBody.create(
                    MediaType.parse("application/json; charset=utf-8"),
                    jsonObject.toString()
            );

            APIClient.getInterface().requestHoliday(requestBody).enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    if (response.isSuccessful() && response.body() != null) {
                        try {
                            Log.d(TAG, "Request holiday response: " + response.body().toString());
                            
                            String result = response.body().has("result") ? 
                                    response.body().get("result").getAsString() : "";
                            String responseMsg = response.body().has("ResponseMsg") ? 
                                    response.body().get("ResponseMsg").getAsString() : "";
                            
                            if ("true".equalsIgnoreCase(result) || "1".equals(result)) {
                                // Update local data
                                meal.setHoliday(true);
                                meal.setStatus("holiday");
                                adapter.notifyItemChanged(position);
                                
                                String message = !responseMsg.isEmpty() ? responseMsg : "Holiday request submitted successfully!";
                                Toast.makeText(SubscriptionScheduleActivity.this, message, Toast.LENGTH_SHORT).show();
                            } else {
                                String msg = !responseMsg.isEmpty() ? responseMsg : "Failed to request holiday";
                                Toast.makeText(SubscriptionScheduleActivity.this, msg, Toast.LENGTH_SHORT).show();
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Parse error: " + e.getMessage());
                            Toast.makeText(SubscriptionScheduleActivity.this, 
                                    "Error processing response", Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        Toast.makeText(SubscriptionScheduleActivity.this, 
                                "Failed to request holiday", Toast.LENGTH_SHORT).show();
                    }
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    Log.e(TAG, "API Error: " + t.getMessage());
                    Toast.makeText(SubscriptionScheduleActivity.this, 
                            "Network error. Please try again.", Toast.LENGTH_SHORT).show();
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "Error: " + e.getMessage());
            Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
    
    private void showLoading(boolean show) {
        if (show) {
            shimmerLayout.setVisibility(View.VISIBLE);
            shimmerLayout.startShimmer();
            nestedScrollContent.setVisibility(View.GONE);
        } else {
            shimmerLayout.stopShimmer();
            shimmerLayout.setVisibility(View.GONE);
            nestedScrollContent.setVisibility(View.VISIBLE);
        }
    }

    // ==================== Banner Slider Methods ====================
    
    private void setupBannerSlider() {
        if (recyclerBanners == null) {
            Log.w(TAG, "recyclerBanners is null, skipping banner setup");
            return;
        }
        
        try {
            // Setup horizontal LinearLayoutManager
            bannerLayoutManager = new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false);
            recyclerBanners.setLayoutManager(bannerLayoutManager);

            // Peek effect: adjacent banners visible on left & right
            int peekPx = (int) (getResources().getDisplayMetrics().density * 40);
            recyclerBanners.setPadding(peekPx, 0, peekPx, 0);
            recyclerBanners.setClipToPadding(false);
            
            // Setup adapter
            bannerAdapter = new PromoBannerAdapter(bannerList);
            recyclerBanners.setAdapter(bannerAdapter);
            
            // Add scroll listener for gradient animation
            recyclerBanners.addOnScrollListener(new RecyclerView.OnScrollListener() {
                @Override
                public void onScrollStateChanged(RecyclerView recyclerView, int newState) {
                    super.onScrollStateChanged(recyclerView, newState);
                    if (newState == RecyclerView.SCROLL_STATE_IDLE) {
                        try {
                            // Find center item and animate gradient
                            int centerPosition = findCenterItemPosition();
                            if (centerPosition >= 0 && centerPosition < bannerList.size()) {
                                currentBannerPosition = centerPosition;
                                PromoBanner banner = bannerList.get(centerPosition);
                                if (banner != null && banner.getBackgroundColor() != null) {
                                    animateFullScreenGradient(banner.getBackgroundColor());
                                }
                            }
                            resetBannerAutoScrollTimer();
                        } catch (Exception e) {
                            Log.e(TAG, "Scroll error: " + e.getMessage());
                        }
                    }
                }
            });
            
            // Snap helper for center alignment
            new PagerSnapHelper().attachToRecyclerView(recyclerBanners);
        } catch (Exception e) {
            Log.e(TAG, "Error setting up banner slider: " + e.getMessage(), e);
        }
    }
    
    private int findCenterItemPosition() {
        if (recyclerBanners == null || recyclerBanners.getChildCount() == 0) {
            return 0;
        }
        
        int centerX = recyclerBanners.getWidth() / 2;
        View centerView = null;
        int minDistance = Integer.MAX_VALUE;
        
        for (int i = 0; i < recyclerBanners.getChildCount(); i++) {
            View child = recyclerBanners.getChildAt(i);
            if (child == null) continue;
            
            int childCenterX = (child.getLeft() + child.getRight()) / 2;
            int distance = Math.abs(centerX - childCenterX);
            
            if (distance < minDistance) {
                minDistance = distance;
                centerView = child;
            }
        }
        
        if (centerView != null) {
            int position = recyclerBanners.getChildAdapterPosition(centerView);
            return position >= 0 ? position : 0;
        }
        return 0;
    }
    
    private void loadBannerData() {
        try {
            bannerList.clear();

            JSONObject jsonObject = new JSONObject();
            jsonObject.put("page_type", SUBSCRIPTION_SCHEDULE_PAGE_TYPE);

            RequestBody requestBody = RequestBody.create(
                    MediaType.parse("application/json"),
                    jsonObject.toString()
            );

            APIClient.getInterface().getSubscriptionBanners(requestBody).enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    if (!response.isSuccessful() || response.body() == null) {
                        Log.e(TAG, "Subscription schedule banner API failed with code: " + response.code());
                        handleBannerLoadFailed();
                        return;
                    }

                    try {
                        JSONObject responseObj = new JSONObject(response.body().toString());
                        String result = responseObj.optString("Result", responseObj.optString("result"));
                        String responseCode = responseObj.optString("ResponseCode", responseObj.optString("response_code"));

                        if (!("true".equalsIgnoreCase(result) || "200".equals(responseCode))) {
                            handleBannerLoadFailed();
                            return;
                        }

                        JSONArray bannerArray = responseObj.optJSONArray("banners");
                        bannerList.clear();

                        if (bannerArray != null) {
                            for (int i = 0; i < bannerArray.length(); i++) {
                                JSONObject bannerObj = bannerArray.optJSONObject(i);
                                if (bannerObj == null) continue;

                                PromoBanner banner = new PromoBanner();
                                banner.setId(bannerObj.optString("id"));
                                banner.setTitle(bannerObj.optString("title"));
                                banner.setSubtitle(bannerObj.optString("subtitle"));
                                banner.setBannerImg(bannerObj.optString("banner_img"));
                                banner.setBannerType(bannerObj.optString("banner_type"));
                                banner.setTypeId(bannerObj.optString("type_id"));
                                banner.setExternalLink(bannerObj.optString("external_link"));
                                banner.setBackgroundColor(bannerObj.optString("bg_color", "#F5F5F5"));
                                banner.setRestaurantName(bannerObj.optString("restaurant_name"));
                                bannerList.add(banner);
                            }
                        }

                        if (bannerAdapter != null) {
                            bannerAdapter.notifyDataSetChanged();
                        }

                        if (!bannerList.isEmpty()) {
                            currentBannerPosition = 0;
                            setFullScreenGradient(bannerList.get(0).getBackgroundColor());
                            startBannerAutoScroll();
                        } else {
                            handleBannerLoadFailed();
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Error parsing schedule banners: " + e.getMessage(), e);
                        handleBannerLoadFailed();
                    }
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    Log.e(TAG, "Failed to load schedule banners: " + t.getMessage(), t);
                    handleBannerLoadFailed();
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "Error loading banner data: " + e.getMessage(), e);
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
    
    private void animateFullScreenGradient(String endColorHex) {
        if (rootLayout == null) return;
        
        try {
            int endColor = Color.parseColor(endColorHex);
            int currentColor = Color.parseColor("#F5F5F5"); // Default color
            
            // Safely get current background color
            if (rootLayout.getBackground() instanceof android.graphics.drawable.ColorDrawable) {
                currentColor = ((android.graphics.drawable.ColorDrawable) rootLayout.getBackground()).getColor();
            }
            
            ValueAnimator colorAnimation = ValueAnimator.ofObject(
                    new ArgbEvaluator(),
                    currentColor,
                    adjustAlpha(endColor, 0.3f)
            );
            
            colorAnimation.setDuration(600);
            colorAnimation.addUpdateListener(animator -> {
                int animatedColor = (int) animator.getAnimatedValue();
                rootLayout.setBackgroundColor(animatedColor);
            });
            
            colorAnimation.start();
        } catch (Exception e) {
            Log.e(TAG, "Gradient animation error: " + e.getMessage());
            setFullScreenGradient(endColorHex);
        }
    }
    
    private void setFullScreenGradient(String colorHex) {
        if (rootLayout == null) return;
        
        try {
            int baseColor = Color.parseColor(colorHex);
            int backgroundColor = adjustAlpha(baseColor, 0.3f);
            rootLayout.setBackgroundColor(backgroundColor);
        } catch (Exception e) {
            Log.e(TAG, "Gradient setup error: " + e.getMessage());
        }
    }
    
    private int adjustAlpha(int color, float factor) {
        int alpha = Math.round(255 * factor);
        int red = Color.red(color);
        int green = Color.green(color);
        int blue = Color.blue(color);
        return Color.argb(alpha, red, green, blue);
    }
    
    private void startBannerAutoScroll() {
        if (recyclerBanners == null || bannerAdapter == null || bannerList.isEmpty()) {
            Log.w(TAG, "Cannot start auto-scroll: recyclerBanners, adapter or list not ready");
            return;
        }
        
        if (bannerHandler == null) {
            bannerHandler = new Handler(Looper.getMainLooper());
        }
        
        stopBannerAutoScroll();
        
        bannerRunnable = new Runnable() {
            @Override
            public void run() {
                try {
                    if (recyclerBanners != null && bannerList.size() > 0 && bannerLayoutManager != null) {
                        currentBannerPosition = (currentBannerPosition + 1) % bannerList.size();
                        recyclerBanners.smoothScrollToPosition(currentBannerPosition);
                        if (bannerHandler != null) {
                            bannerHandler.postDelayed(this, AUTO_SCROLL_DELAY);
                        }
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Auto-scroll error: " + e.getMessage());
                }
            }
        };
        
        bannerHandler.postDelayed(bannerRunnable, AUTO_SCROLL_DELAY);
    }
    
    private void stopBannerAutoScroll() {
        if (bannerHandler != null && bannerRunnable != null) {
            bannerHandler.removeCallbacks(bannerRunnable);
        }
    }
    
    private void resetBannerAutoScrollTimer() {
        stopBannerAutoScroll();
        startBannerAutoScroll();
    }
    
    @Override
    protected void onResume() {
        super.onResume();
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
        if (bannerHandler != null) {
            bannerHandler.removeCallbacksAndMessages(null);
        }
    }
}

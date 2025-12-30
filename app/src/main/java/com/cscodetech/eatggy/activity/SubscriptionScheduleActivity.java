package com.cscodetech.eatggy.activity;

import android.app.AlertDialog;
import android.graphics.Color;
import android.os.Bundle;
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
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.cscodetech.eatggy.R;
import com.cscodetech.eatggy.adapter.DailyMealAdapter;
import com.cscodetech.eatggy.model.User;
import com.cscodetech.eatggy.model.subscription.ActiveSubscription;
import com.cscodetech.eatggy.model.subscription.DailyMeal;
import com.cscodetech.eatggy.model.subscription.MySubscriptionResponse;
import com.cscodetech.eatggy.retrofit.APIClient;
import com.cscodetech.eatggy.utiles.SessionManager;
import com.facebook.shimmer.ShimmerFrameLayout;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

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

import com.cscodetech.eatggy.model.MyHolidaysModel.MyHolidaysModel;
import com.cscodetech.eatggy.model.MyHolidaysModel.HolidayRequest;

public class SubscriptionScheduleActivity extends AppCompatActivity implements DailyMealAdapter.OnSkipMealListener {

    private static final String TAG = "SubscriptionSchedule";

    private ImageView imgBack, imgRestaurant;
    private TextView txtHeaderTitle, txtOrderId, txtPlanTitle, txtRestaurantName, txtPlanDays;
    private TextView txtDaysRemaining, txtCompleted, txtUpcoming, txtHolidays;
    private TextView txtStartDate, txtEndDate;
    private TextView txtTodayDate, txtTodayStatus;
    private CardView cardTodayMeal;
    private View progressLoading;
    private ShimmerFrameLayout shimmerLayout;
    private NestedScrollView nestedScrollContent;
    
    // Today's meal sections
    private LinearLayout layoutTodayBreakfast, layoutTodayLunch, layoutTodayDinner;
    private TextView txtTodayBreakfastItem, txtTodayBreakfastStatus;
    private TextView txtTodayLunchItem, txtTodayLunchStatus;
    private TextView txtTodayDinnerItem, txtTodayDinnerStatus;
    private TextView btnSkipTodayBreakfast, btnSkipTodayLunch, btnSkipTodayDinner;
    private TextView txtNoMealsSchedule;
    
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
        setContentView(R.layout.activity_subscription_schedule);

        sessionManager = new SessionManager(this);
        user = sessionManager.getUserDetails("");

        // Get order ID from intent
        orderId = getIntent().getStringExtra("order_id");
        subscription = (ActiveSubscription) getIntent().getSerializableExtra("subscription");

        initViews();
        
        // Fetch fresh data from API
        fetchSubscriptionDetails();
    }

    private void initViews() {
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
        txtTodayDate = findViewById(R.id.txt_today_date);
        txtTodayStatus = findViewById(R.id.txt_today_status);
        shimmerLayout = findViewById(R.id.shimmer_layout);
        nestedScrollContent = findViewById(R.id.nested_scroll_content);
        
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
        btnSkipTodayBreakfast = findViewById(R.id.btn_skip_today_breakfast);
        btnSkipTodayLunch = findViewById(R.id.btn_skip_today_lunch);
        btnSkipTodayDinner = findViewById(R.id.btn_skip_today_dinner);
        txtNoMealsSchedule = findViewById(R.id.txt_no_meals_schedule);
        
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

        // Display Today's Meals
        displayTodayMeals();

        // Process daily schedule for date tabs
        if (subscription.getDailySchedule() != null && !subscription.getDailySchedule().isEmpty()) {
            dailyMealList.clear();
            dailyMealList.addAll(subscription.getDailySchedule());
            Log.d(TAG, "Total schedule items loaded: " + dailyMealList.size());
            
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
                                // Store holiday requests by date for quick lookup
                                holidayRequestsByDate.clear();
                                for (HolidayRequest request : holidaysModel.getHolidayRequests()) {
                                    String requestDate = request.getRequestedDate();
                                    if (requestDate != null && !requestDate.isEmpty()) {
                                        holidayRequestsByDate.put(requestDate, request);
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
            
            // Check if today
            if (date.equals(todayDate)) {
                todayIndex = i;
            }
            
            // Set click listener
            final int index = i;
            dateTab.setOnClickListener(v -> selectDate(dateTab, date, index));
            
            layoutDateTabs.addView(dateTab);
            
            // Select first date or today's date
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
        // Deselect previous
        if (selectedDateTabView != null) {
            selectedDateTabView.setBackgroundResource(R.drawable.day_unselected_bg);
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
        
        // Reset previous tab colors
        if (selectedDateTabView != null && selectedDateTabView != dateTab) {
            if (selectedDateTabView instanceof LinearLayout) {
                LinearLayout prevTab = (LinearLayout) selectedDateTabView;
                for (int i = 0; i < prevTab.getChildCount(); i++) {
                    View child = prevTab.getChildAt(i);
                    if (child instanceof TextView) {
                        if (i == 1) { // Day number
                            ((TextView) child).setTextColor(Color.parseColor("#333333"));
                        } else {
                            ((TextView) child).setTextColor(Color.parseColor("#666666"));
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
                // For each skippable meal open reason dialog (Holiday)
                for (DailyMeal meal : skippableMeals) {
                    showSkipMealDialog(meal);
                }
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
                        setupSkipButton(btnSkipTodayBreakfast, meal);
                        break;
                        
                    case "lunch":
                        layoutTodayLunch.setVisibility(View.VISIBLE);
                        txtTodayLunchItem.setText(meal.getItemTitle() != null ? meal.getItemTitle() : "--");
                        txtTodayLunchStatus.setText(getStatusText(meal.getStatus(), meal.isHoliday()));
                        txtTodayLunchStatus.setTextColor(getStatusColor(meal.getStatus(), meal.isHoliday()));
                        setupSkipButton(btnSkipTodayLunch, meal);
                        break;
                        
                    case "dinner":
                        layoutTodayDinner.setVisibility(View.VISIBLE);
                        txtTodayDinnerItem.setText(meal.getItemTitle() != null ? meal.getItemTitle() : "--");
                        txtTodayDinnerStatus.setText(getStatusText(meal.getStatus(), meal.isHoliday()));
                        txtTodayDinnerStatus.setTextColor(getStatusColor(meal.getStatus(), meal.isHoliday()));
                        setupSkipButton(btnSkipTodayDinner, meal);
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
                        setupSkipButton(btnSkipTodayBreakfast, today);
                        break;
                    case "lunch":
                        layoutTodayLunch.setVisibility(View.VISIBLE);
                        txtTodayLunchItem.setText(today.getItemTitle() != null ? today.getItemTitle() : "--");
                        txtTodayLunchStatus.setText(getStatusText(today.getStatus(), today.isHoliday()));
                        setupSkipButton(btnSkipTodayLunch, today);
                        break;
                    case "dinner":
                        layoutTodayDinner.setVisibility(View.VISIBLE);
                        txtTodayDinnerItem.setText(today.getItemTitle() != null ? today.getItemTitle() : "--");
                        txtTodayDinnerStatus.setText(getStatusText(today.getStatus(), today.isHoliday()));
                        setupSkipButton(btnSkipTodayDinner, today);
                        break;
                    default:
                        // Show as lunch by default if meal type not specified
                        layoutTodayLunch.setVisibility(View.VISIBLE);
                        txtTodayLunchItem.setText(today.getItemTitle() != null ? today.getItemTitle() : "--");
                        txtTodayLunchStatus.setText(getStatusText(today.getStatus(), today.isHoliday()));
                        setupSkipButton(btnSkipTodayLunch, today);
                }
            } else {
                // Default to showing lunch section
                layoutTodayLunch.setVisibility(View.VISIBLE);
                txtTodayLunchItem.setText(today.getItemTitle() != null ? today.getItemTitle() : "--");
                txtTodayLunchStatus.setText(getStatusText(today.getStatus(), today.isHoliday()));
                setupSkipButton(btnSkipTodayLunch, today);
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
    
    private void setupSkipButton(TextView skipButton, DailyMeal meal) {
        // Hide skip button if meal is already delivered/skipped/holiday or is past
        if (meal.isHoliday() || meal.isPast() || 
            "delivered".equalsIgnoreCase(meal.getStatus()) ||
            "skipped".equalsIgnoreCase(meal.getStatus()) ||
            "holiday".equalsIgnoreCase(meal.getStatus())) {
            skipButton.setVisibility(View.GONE);
        } else {
            skipButton.setVisibility(View.VISIBLE);
            skipButton.setOnClickListener(v -> {
                showSkipMealDialog(meal);
            });
        }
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
                                        capitalizeFirst(meal.getMealType()) + " skipped successfully!";
                                Toast.makeText(SubscriptionScheduleActivity.this, message, Toast.LENGTH_SHORT).show();
                                // Refresh data
                                fetchSubscriptionDetails();
                            } else {
                                String msg = !responseMsg.isEmpty() ? responseMsg : "Failed to skip meal";
                                Toast.makeText(SubscriptionScheduleActivity.this, msg, Toast.LENGTH_SHORT).show();
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Parse error: " + e.getMessage());
                            Toast.makeText(SubscriptionScheduleActivity.this, 
                                    "Error processing response", Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        Toast.makeText(SubscriptionScheduleActivity.this, 
                                "Failed to skip meal", Toast.LENGTH_SHORT).show();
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
}

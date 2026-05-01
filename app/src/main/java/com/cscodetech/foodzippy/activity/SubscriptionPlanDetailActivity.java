package com.cscodetech.foodzippy.activity;

import android.graphics.Color;
import android.os.Bundle;
import android.content.Intent;
import android.text.TextUtils;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.adapter.PlanDayItemAdapter;
import com.cscodetech.foodzippy.model.MyAddress;
import com.cscodetech.foodzippy.model.subscription.PlanItem;
import com.cscodetech.foodzippy.model.subscription.SubscriptionPlan;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.utiles.SessionManager;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class SubscriptionPlanDetailActivity extends AppCompatActivity {

    private static final String TAG = "SubscriptionPlanDetail";
    private static final String AUTO_LOCATION_PLACEHOLDER = "Detecting your location...";
    private static final String EXTRA_PURCHASE_BLOCKED = "is_purchase_blocked";

    private ImageView imgBack, imgPlanBanner;
    private TextView txtDurationBadge, txtPlanTitle, txtPlanDescription;
    private TextView txtTotalPrice, txtPerDayPrice, txtTotalMeals, txtTotalDays;
    private TextView txtBottomPrice;
    private LinearLayout layoutDays;
    private RecyclerView recyclerBreakfast, recyclerLunch, recyclerDinner;
    private TextView txtNoBreakfast, txtNoLunch, txtNoDinner;
    private CardView btnBuySubscription;

    private SessionManager sessionManager;
    private String currency = "₹";

    private SubscriptionPlan plan;
    private String restaurantTitle = "";
    private String restaurantImg = "";
    private String restaurantId = "";
    private boolean isPurchaseBlocked = false;

    private int selectedDay = 1;
    private TextView selectedDayView = null;

    // Items grouped by day and meal type
    private Map<Integer, Map<String, List<PlanItem>>> dayMealItems = new HashMap<>();

    private PlanDayItemAdapter breakfastAdapter, lunchAdapter, dinnerAdapter;
    private List<PlanItem> breakfastList = new ArrayList<>();
    private List<PlanItem> lunchList = new ArrayList<>();
    private List<PlanItem> dinnerList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_subscription_plan_detail);

        sessionManager = new SessionManager(this);
        String cur = sessionManager.getStringData(SessionManager.currency);
        if (cur != null && !cur.isEmpty()) {
            currency = cur;
        }

        // Get data from intent
        if (getIntent() != null) {
            plan = (SubscriptionPlan) getIntent().getSerializableExtra("plan");
            restaurantTitle = getIntent().getStringExtra("rest_title");
            restaurantImg = getIntent().getStringExtra("rest_img");
            restaurantId = getIntent().getStringExtra("rest_id");
            isPurchaseBlocked = getIntent().getBooleanExtra(EXTRA_PURCHASE_BLOCKED, false);

            if (restaurantTitle == null) restaurantTitle = "";
            if (restaurantImg == null) restaurantImg = "";
            if (restaurantId == null) restaurantId = "";
        }

        if (plan == null) {
            finish();
            return;
        }

        initViews();
        setupRecyclerViews();
        processItems();
        populatePlanData();
        setupDaySelector();
        loadDayItems(1);
    }

    private void initViews() {
        imgBack = findViewById(R.id.img_back);
        imgPlanBanner = findViewById(R.id.img_plan_banner);
        txtDurationBadge = findViewById(R.id.txt_duration_badge);
        txtPlanTitle = findViewById(R.id.txt_plan_title);
        txtPlanDescription = findViewById(R.id.txt_plan_description);
        txtTotalPrice = findViewById(R.id.txt_total_price);
        txtPerDayPrice = findViewById(R.id.txt_per_day_price);
        txtTotalMeals = findViewById(R.id.txt_total_meals);
        txtTotalDays = findViewById(R.id.txt_total_days);
        txtBottomPrice = findViewById(R.id.txt_bottom_price);
        layoutDays = findViewById(R.id.layout_days);
        recyclerBreakfast = findViewById(R.id.recycler_breakfast);
        recyclerLunch = findViewById(R.id.recycler_lunch);
        recyclerDinner = findViewById(R.id.recycler_dinner);
        txtNoBreakfast = findViewById(R.id.txt_no_breakfast);
        txtNoLunch = findViewById(R.id.txt_no_lunch);
        txtNoDinner = findViewById(R.id.txt_no_dinner);
        btnBuySubscription = findViewById(R.id.btn_buy_subscription);

        imgBack.setOnClickListener(v -> finish());

        updateBuyButtonState();

        btnBuySubscription.setOnClickListener(v -> {
            if (isPurchaseBlocked) {
                Toast.makeText(this, "You already have an active subscription. Buying is disabled right now.", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!hasUsableSavedLocation()) {
                Toast.makeText(this, "Please select your location first", Toast.LENGTH_SHORT).show();
                startActivity(new Intent(this, DeliveryLocationActivity.class));
                return;
            }
            showPaymentDialog();
        });
    }

    private void updateBuyButtonState() {
        if (isPurchaseBlocked) {
            btnBuySubscription.setEnabled(false);
            btnBuySubscription.setClickable(false);
            btnBuySubscription.setAlpha(0.55f);
            btnBuySubscription.setCardBackgroundColor(Color.parseColor("#BDBDBD"));
        } else {
            btnBuySubscription.setEnabled(true);
            btnBuySubscription.setClickable(true);
            btnBuySubscription.setAlpha(1f);
            btnBuySubscription.setCardBackgroundColor(Color.parseColor("#0C831F"));
        }
    }

    private void setupRecyclerViews() {
        breakfastAdapter = new PlanDayItemAdapter(this, breakfastList);
        lunchAdapter = new PlanDayItemAdapter(this, lunchList);
        dinnerAdapter = new PlanDayItemAdapter(this, dinnerList);

        recyclerBreakfast.setLayoutManager(new LinearLayoutManager(this));
        recyclerBreakfast.setAdapter(breakfastAdapter);
        recyclerBreakfast.setNestedScrollingEnabled(false);

        recyclerLunch.setLayoutManager(new LinearLayoutManager(this));
        recyclerLunch.setAdapter(lunchAdapter);
        recyclerLunch.setNestedScrollingEnabled(false);

        recyclerDinner.setLayoutManager(new LinearLayoutManager(this));
        recyclerDinner.setAdapter(dinnerAdapter);
        recyclerDinner.setNestedScrollingEnabled(false);
    }

    private void processItems() {
        if (plan.getPlanItems() == null) return;

        for (PlanItem item : plan.getPlanItems()) {
            int dayNum = item.getDayNumberInt();
            String mealType = item.getMealType() != null ? item.getMealType().toLowerCase() : "other";

            if (!dayMealItems.containsKey(dayNum)) {
                dayMealItems.put(dayNum, new HashMap<>());
            }

            Map<String, List<PlanItem>> dayMeals = dayMealItems.get(dayNum);
            if (!dayMeals.containsKey(mealType)) {
                dayMeals.put(mealType, new ArrayList<>());
            }

            dayMeals.get(mealType).add(item);
        }

        Log.d(TAG, "Processed items for " + dayMealItems.size() + " days");
    }

    private void populatePlanData() {
        // Set banner image
        if (plan.getPlanItems() != null && !plan.getPlanItems().isEmpty()) {
            String imgUrl = plan.getPlanItems().get(0).getItemImg();
            if (imgUrl != null && !imgUrl.isEmpty()) {
                if (!imgUrl.startsWith("http")) {
                    imgUrl = APIClient.baseUrl + "/" + imgUrl;
                }
                Glide.with(this).load(imgUrl).into(imgPlanBanner);
            }
        } else if (!restaurantImg.isEmpty()) {
            String imgUrl = restaurantImg;
            if (!imgUrl.startsWith("http")) {
                imgUrl = APIClient.baseUrl + "/" + imgUrl;
            }
            Glide.with(this).load(imgUrl).into(imgPlanBanner);
        }

        txtDurationBadge.setText(plan.getPlanDays() + " Days Plan");
        txtPlanTitle.setText(plan.getPlanTitle());
        txtPlanDescription.setText(plan.getPlanDescription());
        txtTotalPrice.setText(currency + plan.getPlanTotalPrice());
        txtBottomPrice.setText(currency + plan.getPlanTotalPrice());

        if (plan.getPlanPerDayPrice() != null) {
            txtPerDayPrice.setText(currency + String.format(Locale.US, "%.1f", plan.getPlanPerDayPrice()) + "/day");
        }

        txtTotalDays.setText(plan.getPlanDays());

        int totalMeals = plan.getPlanItems() != null ? plan.getPlanItems().size() : 0;
        txtTotalMeals.setText(String.valueOf(totalMeals));
    }

    private void setupDaySelector() {
        layoutDays.removeAllViews();

        int totalDays = plan.getDaysCount();
        if (totalDays == 0) totalDays = 7;

        for (int i = 1; i <= totalDays; i++) {
            final int day = i;

            TextView dayView = new TextView(this);
            dayView.setText("Day " + day);
            dayView.setTextSize(14);
            dayView.setPadding(40, 24, 40, 24);
            dayView.setGravity(Gravity.CENTER);

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            params.setMargins(8, 0, 8, 0);
            dayView.setLayoutParams(params);

            if (day == 1) {
                dayView.setBackgroundResource(R.drawable.day_selected_bg);
                dayView.setTextColor(Color.WHITE);
                selectedDayView = dayView;
            } else {
                dayView.setBackgroundResource(R.drawable.day_unselected_bg);
                dayView.setTextColor(Color.parseColor("#333333"));
            }

            dayView.setOnClickListener(v -> selectDay(dayView, day));

            layoutDays.addView(dayView);
        }
    }

    private void selectDay(TextView dayView, int day) {
        // Deselect previous
        if (selectedDayView != null) {
            selectedDayView.setBackgroundResource(R.drawable.day_unselected_bg);
            selectedDayView.setTextColor(Color.parseColor("#333333"));
        }

        // Select new
        dayView.setBackgroundResource(R.drawable.day_selected_bg);
        dayView.setTextColor(Color.WHITE);
        selectedDayView = dayView;
        selectedDay = day;

        loadDayItems(day);
    }

    private void loadDayItems(int day) {
        breakfastList.clear();
        lunchList.clear();
        dinnerList.clear();

        if (dayMealItems.containsKey(day)) {
            Map<String, List<PlanItem>> dayMeals = dayMealItems.get(day);

            if (dayMeals.containsKey("breakfast")) {
                breakfastList.addAll(dayMeals.get("breakfast"));
            }
            if (dayMeals.containsKey("lunch")) {
                lunchList.addAll(dayMeals.get("lunch"));
            }
            if (dayMeals.containsKey("dinner")) {
                dinnerList.addAll(dayMeals.get("dinner"));
            }
        }

        breakfastAdapter.notifyDataSetChanged();
        lunchAdapter.notifyDataSetChanged();
        dinnerAdapter.notifyDataSetChanged();

        // Show/hide empty states
        txtNoBreakfast.setVisibility(breakfastList.isEmpty() ? View.VISIBLE : View.GONE);
        recyclerBreakfast.setVisibility(breakfastList.isEmpty() ? View.GONE : View.VISIBLE);

        txtNoLunch.setVisibility(lunchList.isEmpty() ? View.VISIBLE : View.GONE);
        recyclerLunch.setVisibility(lunchList.isEmpty() ? View.GONE : View.VISIBLE);

        txtNoDinner.setVisibility(dinnerList.isEmpty() ? View.VISIBLE : View.GONE);
        recyclerDinner.setVisibility(dinnerList.isEmpty() ? View.GONE : View.VISIBLE);

        Log.d(TAG, "Day " + day + " - Breakfast: " + breakfastList.size() + 
                ", Lunch: " + lunchList.size() + ", Dinner: " + dinnerList.size());
    }

    private void showPaymentDialog() {
        // Show date picker first to select subscription start date
        showStartDatePicker();
    }

    private boolean hasUsableSavedLocation() {
        MyAddress savedAddress = sessionManager.getAddress();
        if (savedAddress == null) {
            return false;
        }

        String addressText = savedAddress.getAddress() != null ? savedAddress.getAddress().trim() : "";
        if (TextUtils.isEmpty(addressText) || AUTO_LOCATION_PLACEHOLDER.equalsIgnoreCase(addressText)) {
            return false;
        }

        return !TextUtils.isEmpty(savedAddress.getLatMap()) && !TextUtils.isEmpty(savedAddress.getLongMap());
    }
    
    private void showStartDatePicker() {
        android.app.DatePickerDialog datePickerDialog = new android.app.DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    // Format date as yyyy-MM-dd
                    String selectedDate = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth);
                    
                    // Show payment dialog with selected start date
                    PaymentBottomSheetFragment paymentSheet = PaymentBottomSheetFragment.newInstance(
                            plan.getPlanTitle(),
                            plan.getTotalPriceValue(),
                            "subscription",
                            plan.getPlanId(),
                            restaurantId,
                            selectedDate
                    );
                    paymentSheet.show(getSupportFragmentManager(), "PaymentBottomSheet");
                },
                java.util.Calendar.getInstance().get(java.util.Calendar.YEAR),
                java.util.Calendar.getInstance().get(java.util.Calendar.MONTH),
                java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_MONTH)
        );
        
        // Set minimum date to today
        datePickerDialog.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
        
        // Set title
        datePickerDialog.setTitle("Select Subscription Start Date");
        datePickerDialog.show();
    }
}

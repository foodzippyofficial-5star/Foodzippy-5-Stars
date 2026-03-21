package com.cscodetech.foodzippy.activity;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.adapter.SubscriptionMealAdapter;
import com.cscodetech.foodzippy.model.Addondata;
import com.cscodetech.foodzippy.model.AddonItem;
import com.cscodetech.foodzippy.model.MenuitemDataItem;
import com.cscodetech.foodzippy.model.ProductDataItem;
import com.cscodetech.foodzippy.model.Restorent;
import com.cscodetech.foodzippy.model.RestuarantDataItem;
import com.cscodetech.foodzippy.model.SubscriptionMeal;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.utiles.CustPrograssbar;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.google.android.material.bottomsheet.BottomSheetDialog;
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

public class SubscriptionDetailActivity extends AppCompatActivity implements SubscriptionMealAdapter.OnItemAddedListener {

    private static final String TAG = "SubscriptionDetail";
    
    private RecyclerView recyclerMeals;
    private EditText edtSearch;
    private Spinner spinnerDay;
    private TextView tabBreakfast, tabLunch, tabDinner;
    private ImageView imgBack, imgRestaurant;
    private TextView txtRestaurantName;
    private CardView cardBreakfast, cardLunch, cardDinner;
    private GridLayout gridTimeSlots;
    private TextView txtSelectedTime, txtItemsCount, txtTotalAmount;
    private CardView btnCreateSubscription;
    private TextView txtBreakfast, txtLunch, txtDinner;
    
    private SubscriptionMealAdapter mealAdapter;
    private List<SubscriptionMeal> mealList;
    private String currentMealType = "Breakfast";
    private String selectedTimeSlot = "7:00 AM";
    private TextView selectedTimeSlotView = null;
    
    // Restaurant data from intent
    private String restaurantId = "";
    private String restaurantTitle = "";
    private String restaurantImg = "";
    
    // Session and progress
    private SessionManager sessionManager;
    private CustPrograssbar custPrograssbar;
    
    // Time slots for each meal type
    private String[] breakfastSlots = {"7:00 AM", "7:30 AM", "8:00 AM", "8:30 AM", "9:00 AM", "9:30 AM", "10:00 AM", "10:30 AM"};
    private String[] lunchSlots = {"1:00 PM", "1:30 PM", "2:00 PM", "2:30 PM", "3:00 PM", "3:30 PM"};
    private String[] dinnerSlots = {"7:00 PM", "7:30 PM", "8:00 PM", "8:30 PM", "9:00 PM", "9:30 PM"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_subscription_detail);

        // Initialize session and progress bar
        sessionManager = new SessionManager(this);
        custPrograssbar = new CustPrograssbar();
        
        // Get restaurant data from intent
        if (getIntent() != null) {
            restaurantId = getIntent().getStringExtra("rest_id");
            restaurantTitle = getIntent().getStringExtra("rest_title");
            restaurantImg = getIntent().getStringExtra("rest_img");
            
            if (restaurantId == null) restaurantId = "18"; // Default for testing
            if (restaurantTitle == null) restaurantTitle = "";
            if (restaurantImg == null) restaurantImg = "";
        }

        initViews();
        setupMealTypeCards();
        setupDaySpinner();
        setupRecyclerView();
        setupSearch();
        setupBottomBar();
        setupTimeSlots(breakfastSlots); // Default to breakfast slots
        
        // Fetch restaurant data from API
        fetchRestaurantData();
    }

    private void initViews() {
        imgBack = findViewById(R.id.img_back);
        recyclerMeals = findViewById(R.id.recycler_meals);
        edtSearch = findViewById(R.id.edt_search);
        spinnerDay = findViewById(R.id.spinner_day);
        tabBreakfast = findViewById(R.id.tab_breakfast);
        tabLunch = findViewById(R.id.tab_lunch);
        tabDinner = findViewById(R.id.tab_dinner);
        cardBreakfast = findViewById(R.id.card_breakfast);
        cardLunch = findViewById(R.id.card_lunch);
        cardDinner = findViewById(R.id.card_dinner);
        gridTimeSlots = findViewById(R.id.grid_time_slots);
        txtSelectedTime = findViewById(R.id.txt_selected_time);
        txtItemsCount = findViewById(R.id.txt_items_count);
        txtTotalAmount = findViewById(R.id.txt_total_amount);
        btnCreateSubscription = findViewById(R.id.btn_create_subscription);
        txtBreakfast = findViewById(R.id.txt_breakfast);
        txtLunch = findViewById(R.id.txt_lunch);
        txtDinner = findViewById(R.id.txt_dinner);
        
        // Restaurant info views (optional - add if in layout)
        imgRestaurant = findViewById(R.id.img_restaurant);
        txtRestaurantName = findViewById(R.id.txt_restaurant_name);
        // txtRestaurantAddress - not in layout currently

        imgBack.setOnClickListener(v -> finish());
        
        // Set restaurant info if passed via intent
        if (txtRestaurantName != null && !restaurantTitle.isEmpty()) {
            txtRestaurantName.setText(restaurantTitle);
        }
        if (imgRestaurant != null && !restaurantImg.isEmpty()) {
            Glide.with(this).load(restaurantImg).into(imgRestaurant);
        }
    }

    private void setupMealTypeCards() {
        // Set initial selected state (Breakfast)
        selectMealType("Breakfast");
        
        cardBreakfast.setOnClickListener(v -> {
            selectMealType("Breakfast");
            setupTimeSlots(breakfastSlots);
        });
        
        cardLunch.setOnClickListener(v -> {
            selectMealType("Lunch");
            setupTimeSlots(lunchSlots);
        });
        
        cardDinner.setOnClickListener(v -> {
            selectMealType("Dinner");
            setupTimeSlots(dinnerSlots);
        });
    }
    
    private void selectMealType(String mealType) {
        currentMealType = mealType;
        
        // Get all text views and time text views
        LinearLayout breakfastLayout = (LinearLayout) cardBreakfast.getChildAt(0);
        LinearLayout lunchLayout = (LinearLayout) cardLunch.getChildAt(0);
        LinearLayout dinnerLayout = (LinearLayout) cardDinner.getChildAt(0);
        
        // Reset all cards to white/unselected
        cardBreakfast.setCardBackgroundColor(Color.WHITE);
        cardLunch.setCardBackgroundColor(Color.WHITE);
        cardDinner.setCardBackgroundColor(Color.WHITE);
        
        // Reset all text colors to dark
        txtBreakfast.setTextColor(Color.parseColor("#333333"));
        txtLunch.setTextColor(Color.parseColor("#333333"));
        txtDinner.setTextColor(Color.parseColor("#333333"));
        
        // Reset time text colors
        TextView breakfastTime = (TextView) breakfastLayout.getChildAt(2);
        TextView lunchTime = (TextView) lunchLayout.getChildAt(2);
        TextView dinnerTime = (TextView) dinnerLayout.getChildAt(2);
        
        breakfastTime.setTextColor(Color.parseColor("#999999"));
        lunchTime.setTextColor(Color.parseColor("#999999"));
        dinnerTime.setTextColor(Color.parseColor("#999999"));
        
        // Set selected card with specific color
        switch (mealType) {
            case "Breakfast":
                cardBreakfast.setCardBackgroundColor(Color.parseColor("#1CA672"));
                txtBreakfast.setTextColor(Color.WHITE);
                breakfastTime.setTextColor(Color.parseColor("#CCFFFFFF"));
                break;
            case "Lunch":
                cardLunch.setCardBackgroundColor(Color.parseColor("#FF9800"));
                txtLunch.setTextColor(Color.WHITE);
                lunchTime.setTextColor(Color.parseColor("#CCFFFFFF"));
                break;
            case "Dinner":
                cardDinner.setCardBackgroundColor(Color.parseColor("#9C27B0"));
                txtDinner.setTextColor(Color.WHITE);
                dinnerTime.setTextColor(Color.parseColor("#CCFFFFFF"));
                break;
        }
    }
    
    private void setupTimeSlots(String[] slots) {
        gridTimeSlots.removeAllViews();
        selectedTimeSlotView = null;
        
        for (int i = 0; i < slots.length; i++) {
            final String timeSlot = slots[i];
            
            TextView slotView = new TextView(this);
            slotView.setText(timeSlot);
            slotView.setTextSize(12);
            slotView.setPadding(24, 16, 24, 16);
            slotView.setGravity(Gravity.CENTER);
            
            // Create background drawable
            GradientDrawable drawable = new GradientDrawable();
            drawable.setCornerRadius(16);
            drawable.setStroke(2, Color.parseColor("#E0E0E0"));
            
            if (i == 0) {
                // First slot is selected by default
                drawable.setColor(Color.parseColor("#1CA672"));
                slotView.setTextColor(Color.WHITE);
                selectedTimeSlot = timeSlot;
                txtSelectedTime.setText(timeSlot);
                selectedTimeSlotView = slotView;
            } else {
                drawable.setColor(Color.WHITE);
                slotView.setTextColor(Color.parseColor("#666666"));
            }
            
            slotView.setBackground(drawable);
            
            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.width = 0;
            params.height = GridLayout.LayoutParams.WRAP_CONTENT;
            params.columnSpec = GridLayout.spec(i % 4, 1f);
            params.rowSpec = GridLayout.spec(i / 4);
            params.setMargins(8, 8, 8, 8);
            slotView.setLayoutParams(params);
            
            slotView.setOnClickListener(v -> selectTimeSlot(slotView, timeSlot));
            
            gridTimeSlots.addView(slotView);
        }
    }
    
    private void selectTimeSlot(TextView view, String timeSlot) {
        // Deselect previous
        if (selectedTimeSlotView != null) {
            GradientDrawable prevDrawable = new GradientDrawable();
            prevDrawable.setCornerRadius(16);
            prevDrawable.setColor(Color.WHITE);
            prevDrawable.setStroke(2, Color.parseColor("#E0E0E0"));
            selectedTimeSlotView.setBackground(prevDrawable);
            selectedTimeSlotView.setTextColor(Color.parseColor("#666666"));
        }
        
        // Select new
        GradientDrawable drawable = new GradientDrawable();
        drawable.setCornerRadius(16);
        drawable.setColor(Color.parseColor("#1CA672"));
        drawable.setStroke(2, Color.parseColor("#1CA672"));
        view.setBackground(drawable);
        view.setTextColor(Color.WHITE);
        
        selectedTimeSlotView = view;
        selectedTimeSlot = timeSlot;
        txtSelectedTime.setText(timeSlot);
    }

    private void setupDaySpinner() {
        String[] durations = {"7 Days", "15 Days", "30 Days"};
        
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, durations);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerDay.setAdapter(adapter);

        spinnerDay.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                // Store selected subscription duration
                String selectedDuration = durations[position];
                Log.d(TAG, "Selected subscription duration: " + selectedDuration);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void setupRecyclerView() {
        mealList = new ArrayList<>();
        recyclerMeals.setLayoutManager(new LinearLayoutManager(this));
        recyclerMeals.setNestedScrollingEnabled(false);
    }

    private void setupSearch() {
        edtSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (mealAdapter != null) {
                    mealAdapter.filter(s.toString());
                }
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }
    
    private void setupBottomBar() {
        btnCreateSubscription.setOnClickListener(v -> {
            if (mealAdapter == null || mealAdapter.getTotalItems() == 0) {
                Toast.makeText(this, "Please add at least one item", Toast.LENGTH_SHORT).show();
                return;
            }
            
            // Create subscription
            String message = "Subscription Created!\n\n" +
                    "Meal Type: " + currentMealType + "\n" +
                    "Delivery Time: " + selectedTimeSlot + "\n" +
                    "Items: " + mealAdapter.getTotalItems() + "\n" +
                    "Total: ₹" + mealAdapter.getTotalPrice();
            
            Toast.makeText(this, message, Toast.LENGTH_LONG).show();
            
            // You can navigate to payment or confirmation screen here
            finish();
        });
    }
    
    @Override
    public void onItemCountChanged(int totalItems, int totalPrice) {
        txtItemsCount.setText(totalItems + " items added");
        txtTotalAmount.setText("₹" + totalPrice);
    }

    private void fetchRestaurantData() {
        custPrograssbar.prograssCreate(this);
        
        try {
            JSONObject jsonObject = new JSONObject();
            
            // Get user location with null safety
            String uid = "0";
            String lats = "26.9124";
            String longs = "75.7873";
            
            try {
                if (sessionManager.getUserDetails(SessionManager.user) != null) {
                    uid = sessionManager.getUserDetails(SessionManager.user).getId();
                    if (uid == null) uid = "0";
                }
                if (sessionManager.getAddress() != null) {
                    lats = sessionManager.getAddress().getLatMap() != null ? sessionManager.getAddress().getLatMap() : "26.9124";
                    longs = sessionManager.getAddress().getLongMap() != null ? sessionManager.getAddress().getLongMap() : "75.7873";
                }
            } catch (Exception e) {
                Log.e(TAG, "Error getting user data: " + e.getMessage());
            }
            
            // API parameters for subscription
            jsonObject.put("rid", restaurantId);
            jsonObject.put("lats", lats);
            jsonObject.put("longs", longs);
            jsonObject.put("fid", "0");
            jsonObject.put("uid", uid);
            jsonObject.put("sid", "1"); // sid=1 for subscription
            
            Log.d(TAG, "API Request: " + jsonObject.toString());
            
            RequestBody requestBody = RequestBody.create(
                    MediaType.parse("application/json; charset=utf-8"),
                    jsonObject.toString()
            );
            
            APIClient.getInterface().getRestorent(requestBody).enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    custPrograssbar.closePrograssBar();
                    
                    if (response.isSuccessful() && response.body() != null) {
                        try {
                            Log.d(TAG, "API Response: " + response.body().toString());
                            
                            Restorent restorent = new Gson().fromJson(
                                    response.body().toString(),
                                    Restorent.class
                            );
                            
                            if (restorent != null && "true".equalsIgnoreCase(restorent.getResult())) {
                                processRestaurantData(restorent);
                            } else {
                                Log.e(TAG, "API returned false result");
                                Toast.makeText(SubscriptionDetailActivity.this, 
                                        "No subscription items available", Toast.LENGTH_SHORT).show();
                                loadSampleData(); // Fallback to sample data
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Parse error: " + e.getMessage());
                            e.printStackTrace();
                            loadSampleData(); // Fallback to sample data
                        }
                    } else {
                        Log.e(TAG, "Response not successful");
                        loadSampleData(); // Fallback to sample data
                    }
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    custPrograssbar.closePrograssBar();
                    Log.e(TAG, "API failed: " + t.getMessage());
                    Toast.makeText(SubscriptionDetailActivity.this, 
                            "Failed to load menu items", Toast.LENGTH_SHORT).show();
                    loadSampleData(); // Fallback to sample data
                }
            });
            
        } catch (Exception e) {
            custPrograssbar.closePrograssBar();
            Log.e(TAG, "Error creating request: " + e.getMessage());
            loadSampleData(); // Fallback to sample data
        }
    }
    
    private void processRestaurantData(Restorent restorent) {
        mealList = new ArrayList<>();
        
        // Get restaurant info
        if (restorent.getResultData() != null && 
            restorent.getResultData().getRestuarantData() != null &&
            !restorent.getResultData().getRestuarantData().isEmpty()) {
            
            RestuarantDataItem restaurant = restorent.getResultData().getRestuarantData().get(0);
            
            // Update restaurant info UI
            if (txtRestaurantName != null) {
                txtRestaurantName.setText(restaurant.getRestTitle());
            }
            if (imgRestaurant != null && restaurant.getRestImg() != null) {
                Glide.with(this).load(restaurant.getRestImg()).into(imgRestaurant);
            }
        }
        
        // Get product/menu data - show ALL subscription items from API
        if (restorent.getResultData() != null && 
            restorent.getResultData().getProductData() != null) {
            
            List<ProductDataItem> productList = restorent.getResultData().getProductData();
            
            for (ProductDataItem category : productList) {
                if (category.getMenuitemData() != null) {
                    for (MenuitemDataItem item : category.getMenuitemData()) {
                        // Only show items with is_subscription = "1"
                        if (!"1".equals(item.getIsSubscription())) {
                            continue;
                        }
                        
                        // Get price as string (API returns string)
                        String priceStr = String.valueOf((int) item.getPrice());
                        
                        // Build full image URL
                        String imageUrl = "";
                        if (item.getItemImg() != null && !item.getItemImg().isEmpty()) {
                            imageUrl = APIClient.baseUrl + "/" + item.getItemImg();
                        }
                        
                        // Create meal item - category title as day label
                        SubscriptionMeal meal = new SubscriptionMeal(
                                item.getId(),
                                item.getTitle(),
                                item.getCdesc() != null ? item.getCdesc() : "",
                                priceStr,
                                imageUrl,
                                category.getTitle(), // Use category title instead of day
                                "All" // Show in all meal types
                        );
                        meal.setVeg(item.getIsVeg() == 1);
                        meal.setAddondata(item.getAddondata()); // Set addon data from API
                        
                        mealList.add(meal);
                        Log.d(TAG, "Added subscription item: " + item.getTitle() + " price: " + priceStr + " img: " + imageUrl);
                    }
                }
            }
        }
        
        // If no subscription items found, show message
        if (mealList.isEmpty()) {
            Log.d(TAG, "No subscription items from API");
            Toast.makeText(this, "No subscription items available", Toast.LENGTH_SHORT).show();
            return;
        }
        
        Log.d(TAG, "Loaded " + mealList.size() + " items from API");
        
        // Create adapter with API data - show all items
        mealAdapter = new SubscriptionMealAdapter(this, mealList, this);
        mealAdapter.setAddonClickListener(this::showAddonDialog);
        recyclerMeals.setAdapter(mealAdapter);
    }
    
    private String determineMealType(String categoryTitle, double price) {
        // Try to determine meal type from category title
        if (categoryTitle != null) {
            String lowerTitle = categoryTitle.toLowerCase();
            if (lowerTitle.contains("breakfast") || lowerTitle.contains("morning") || 
                lowerTitle.contains("nashta") || lowerTitle.contains("subah")) {
                return "Breakfast";
            } else if (lowerTitle.contains("lunch") || lowerTitle.contains("afternoon") || 
                       lowerTitle.contains("dopahar")) {
                return "Lunch";
            } else if (lowerTitle.contains("dinner") || lowerTitle.contains("evening") || 
                       lowerTitle.contains("night") || lowerTitle.contains("raat")) {
                return "Dinner";
            }
        }
        
        // Fallback: distribute based on price range
        if (price < 100) {
            return "Breakfast";
        } else if (price < 180) {
            return "Lunch";
        } else {
            return "Dinner";
        }
    }

    private void loadSampleData() {
        // Sample breakfast items
        mealList.add(new SubscriptionMeal("1", "Aloo Paratha", 
                "Stuffed potato flatbread served with pickle and curd.", 
                "120", "", "Day 4", "Breakfast"));
        
        mealList.add(new SubscriptionMeal("2", "Chole Bhature", 
                "Spicy chickpeas served with fluffy fried bread", 
                "140", "", "Day 3", "Breakfast"));
        
        mealList.add(new SubscriptionMeal("3", "Poha", 
                "Flattened rice with peanuts and spices", 
                "80", "", "Day 5", "Breakfast"));
        
        mealList.add(new SubscriptionMeal("8", "Fruit Salad", 
                "Fresh seasonal fruits mixed with yogurt and a hint of honey.", 
                "100", "", "Day 7", "Breakfast"));
        
        // Sample lunch items
        mealList.add(new SubscriptionMeal("4", "Paneer Butter Masala", 
                "Creamy cottage cheese curry with butter", 
                "180", "", "Day 4", "Lunch"));
        
        mealList.add(new SubscriptionMeal("5", "Dal Makhani", 
                "Creamy black lentils with butter and cream", 
                "150", "", "Day 5", "Lunch"));
        
        mealList.add(new SubscriptionMeal("6", "Rajma Chawal", 
                "Red kidney beans curry with steamed rice", 
                "130", "", "Day 2", "Lunch"));
        
        // Sample dinner items
        mealList.add(new SubscriptionMeal("7", "Vegetable Biryani", 
                "Aromatic rice with mixed vegetables", 
                "200", "", "Day 6", "Dinner"));
        
        mealList.add(new SubscriptionMeal("9", "Palak Paneer", 
                "Spinach curry with cottage cheese", 
                "170", "", "Day 1", "Dinner"));
        
        mealList.add(new SubscriptionMeal("10", "Butter Naan", 
                "Soft flatbread baked in tandoor", 
                "40", "", "Day 3", "Dinner"));

        // Create adapter after data is loaded
        mealAdapter = new SubscriptionMealAdapter(this, mealList, this);
        recyclerMeals.setAdapter(mealAdapter);
        
        // Filter to show breakfast by default
        mealAdapter.filterByMealType(currentMealType);
    }
    
    // Addon dialog variables
    private int addonQuantity = 1;
    private int addonTotalPrice = 0;
    private List<AddonItem> selectedAddonItems = new ArrayList<>();
    
    private void showAddonDialog(SubscriptionMeal meal) {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_subscription_addon, null);
        dialog.setContentView(view);
        
        // Initialize with previously selected addons if any
        addonQuantity = 1;
        selectedAddonItems.clear();
        if (meal.getSelectedAddons() != null && !meal.getSelectedAddons().isEmpty()) {
            selectedAddonItems.addAll(meal.getSelectedAddons());
        }
        
        int basePrice = 0;
        try {
            basePrice = Integer.parseInt(meal.getPrice());
        } catch (NumberFormatException e) {
            basePrice = 0;
        }
        final int finalBasePrice = basePrice;
        addonTotalPrice = basePrice;
        
        // Initialize views
        ImageView imgProduct = view.findViewById(R.id.img_product);
        TextView txtProductName = view.findViewById(R.id.txt_product_name);
        LinearLayout containerAddons = view.findViewById(R.id.container_addons);
        ImageView btnClose = view.findViewById(R.id.btn_close);
        ImageView btnMinus = view.findViewById(R.id.btn_minus);
        ImageView btnPlus = view.findViewById(R.id.btn_plus);
        TextView txtQuantity = view.findViewById(R.id.txt_quantity);
        TextView txtTotalPrice = view.findViewById(R.id.txt_total_price);
        CardView btnAddItem = view.findViewById(R.id.btn_add_item);
        
        // Set product info
        txtProductName.setText(meal.getName());
        if (meal.getImage() != null && !meal.getImage().isEmpty()) {
            Glide.with(this).load(meal.getImage()).into(imgProduct);
        }
        
        // Update price display
        Runnable updatePrice = () -> {
            int addonPrice = 0;
            for (AddonItem item : selectedAddonItems) {
                try {
                    addonPrice += Integer.parseInt(item.getPrice());
                } catch (NumberFormatException e) {
                    // ignore
                }
            }
            addonTotalPrice = (finalBasePrice + addonPrice) * addonQuantity;
            txtTotalPrice.setText("₹" + addonTotalPrice);
        };
        
        // Calculate initial price including any previously selected addons
        updatePrice.run();
        
        // Build addon categories from API data
        if (meal.getAddondata() != null) {
            for (Addondata category : meal.getAddondata()) {
                View categoryView = LayoutInflater.from(this).inflate(R.layout.item_addon_category, containerAddons, false);
                
                TextView txtCategoryTitle = categoryView.findViewById(R.id.txt_category_title);
                TextView txtCategoryHint = categoryView.findViewById(R.id.txt_category_hint);
                TextView txtSelectAll = categoryView.findViewById(R.id.txt_select_all);
                LinearLayout containerOptions = categoryView.findViewById(R.id.container_options);
                
                txtCategoryTitle.setText(category.getTitle());
                
                boolean isRadio = category.getAddonIsRadio() == 1;
                int limit = category.getAddonLimit();
                
                if (isRadio) {
                    txtCategoryHint.setText("Select any 1");
                } else {
                    txtCategoryHint.setText("Select upto " + limit);
                    txtSelectAll.setVisibility(View.VISIBLE);
                }
                
                // Create a radio group for single select
                RadioGroup radioGroup = null;
                final AddonItem[] lastSelectedRadio = {null};
                
                if (isRadio) {
                    radioGroup = new RadioGroup(this);
                    radioGroup.setOrientation(RadioGroup.VERTICAL);
                }
                
                // Add options
                if (category.getAddonItemData() != null) {
                    for (AddonItem addonItem : category.getAddonItemData()) {
                        View optionView = LayoutInflater.from(this).inflate(R.layout.item_addon_option, containerOptions, false);
                        
                        TextView txtOptionTitle = optionView.findViewById(R.id.txt_option_title);
                        TextView txtOptionPrice = optionView.findViewById(R.id.txt_option_price);
                        RadioButton radioOption = optionView.findViewById(R.id.radio_option);
                        CheckBox checkboxOption = optionView.findViewById(R.id.checkbox_option);
                        
                        txtOptionTitle.setText(addonItem.getTitle());
                        String price = addonItem.getPrice();
                        if (price != null && !price.equals("0")) {
                            txtOptionPrice.setText("+ ₹" + price);
                        } else {
                            txtOptionPrice.setVisibility(View.GONE);
                        }
                        
                        // Check if this addon was previously selected
                        boolean wasSelected = false;
                        for (AddonItem selected : selectedAddonItems) {
                            if (selected.getId() != null && selected.getId().equals(addonItem.getId())) {
                                wasSelected = true;
                                break;
                            }
                        }
                        
                        if (isRadio) {
                            radioOption.setVisibility(View.VISIBLE);
                            checkboxOption.setVisibility(View.GONE);
                            
                            // Set initial checked state
                            if (wasSelected) {
                                radioOption.setChecked(true);
                                lastSelectedRadio[0] = addonItem;
                            }
                            
                            radioOption.setOnCheckedChangeListener(null); // Remove listener temporarily
                            
                            // Click whole row to toggle
                            optionView.setOnClickListener(v -> {
                                // If already selected, unselect it
                                if (lastSelectedRadio[0] != null && lastSelectedRadio[0].getId().equals(addonItem.getId())) {
                                    radioOption.setChecked(false);
                                    selectedAddonItems.remove(addonItem);
                                    lastSelectedRadio[0] = null;
                                    updatePrice.run();
                                } else {
                                    // Remove other items from same category
                                    selectedAddonItems.removeIf(item -> {
                                        for (AddonItem catItem : category.getAddonItemData()) {
                                            if (catItem.getId().equals(item.getId())) {
                                                return true;
                                            }
                                        }
                                        return false;
                                    });
                                    
                                    // Uncheck all radio buttons in this category
                                    for (int i = 0; i < containerOptions.getChildCount(); i++) {
                                        View child = containerOptions.getChildAt(i);
                                        RadioButton rb = child.findViewById(R.id.radio_option);
                                        if (rb != null && rb != radioOption) {
                                            rb.setChecked(false);
                                        }
                                    }
                                    
                                    radioOption.setChecked(true);
                                    selectedAddonItems.add(addonItem);
                                    lastSelectedRadio[0] = addonItem;
                                    updatePrice.run();
                                }
                            });
                        } else {
                            radioOption.setVisibility(View.GONE);
                            checkboxOption.setVisibility(View.VISIBLE);
                            
                            // Set initial checked state
                            if (wasSelected) {
                                checkboxOption.setChecked(true);
                            }
                            
                            checkboxOption.setOnCheckedChangeListener((buttonView, isChecked) -> {
                                if (isChecked) {
                                    selectedAddonItems.add(addonItem);
                                } else {
                                    selectedAddonItems.remove(addonItem);
                                }
                                updatePrice.run();
                            });
                            
                            // Click whole row to toggle
                            optionView.setOnClickListener(v -> checkboxOption.setChecked(!checkboxOption.isChecked()));
                        }
                        
                        containerOptions.addView(optionView);
                    }
                }
                
                containerAddons.addView(categoryView);
            }
        }
        
        // Close button
        btnClose.setOnClickListener(v -> dialog.dismiss());
        
        // Quantity controls
        btnMinus.setOnClickListener(v -> {
            if (addonQuantity > 1) {
                addonQuantity--;
                txtQuantity.setText(String.valueOf(addonQuantity));
                updatePrice.run();
            }
        });
        
        btnPlus.setOnClickListener(v -> {
            addonQuantity++;
            txtQuantity.setText(String.valueOf(addonQuantity));
            updatePrice.run();
        });
        
        // Add item button
        btnAddItem.setOnClickListener(v -> {
            meal.setSelectedAddons(new ArrayList<>(selectedAddonItems));
            
            // Calculate total addon price
            int addonPrice = 0;
            for (AddonItem item : selectedAddonItems) {
                try {
                    addonPrice += Integer.parseInt(item.getPrice());
                } catch (NumberFormatException e) {
                    // ignore
                }
            }
            
            // Update adapter with addon price
            if (mealAdapter != null) {
                mealAdapter.updateAddonPrice(meal.getId(), addonPrice);
            }
            
            Toast.makeText(this, "Added " + meal.getName() + " with " + selectedAddonItems.size() + " add-ons", Toast.LENGTH_SHORT).show();
            dialog.dismiss();
        });
        
        dialog.show();
    }
}

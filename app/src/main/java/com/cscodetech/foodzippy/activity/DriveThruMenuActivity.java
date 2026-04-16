package com.cscodetech.foodzippy.activity;

import android.app.TimePickerDialog;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.adapter.MenuItemAdapter;
import com.cscodetech.foodzippy.model.MenuitemDataItem;
import com.cscodetech.foodzippy.model.MenuitemDatum;
import com.cscodetech.foodzippy.model.ProductDatum;
import com.cscodetech.foodzippy.model.RESTData;
import com.cscodetech.foodzippy.model.RestaurentDetailModel;
import com.cscodetech.foodzippy.model.RestuarantDatum;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.retrofit.UserService;
import com.cscodetech.foodzippy.utiles.MyHelper;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class DriveThruMenuActivity extends AppCompatActivity implements OnMapReadyCallback {

    private static final String TAG = "DriveThruMenuActivity";

    // Views
    private ImageView imgBack;
    private TextView txtRestaurantName, txtDeliveryTime, txtLocation, txtRating, txtRatingCount;
    private TextView txtCuisineType, txtDistance;
    private TextView chipPureVeg, chipRating, chipDiscount, chipBestSeller;
    private RecyclerView recyclerMenuItems;
    private LinearLayout layoutBottomCart, btnViewCart;
    private TextView txtItemsCount, txtCartTotal;
    private FrameLayout mapContainer;
    private EditText edtSearch;
    
    // Data
    private SessionManager sessionManager;
    private MenuItemAdapter menuItemAdapter;
    private List<MenuitemDatum> menuItemList = new ArrayList<>();
    private List<MenuitemDatum> allMenuItems = new ArrayList<>();
    private MyHelper myHelper;
    private GoogleMap mMap;
    
    // Restaurant data
    private String restaurantId = "";
    private String restaurantName = "Restaurant";
    private String restaurantMobile = "";
    private String restaurantAddress = "";
    private String restaurantRating = "4.0";
    private String restaurantDeliveryTime = "25-30 mins";
    private String restaurantCuisineType = "";
    private String restaurantDistanceStr = "";
    private double restaurantLatitude = 26.9124;
    private double restaurantLongitude = 75.7873;
    
    // Filter state
    private String currentFid = "0"; // "0" = all, "1" = veg only
    private boolean isPureVegSelected = false;
    private boolean isRatingSelected = false;
    private boolean isDiscountSelected = false;
    private boolean isBestSellerSelected = false;
    
    // Bottom sheet
    private BottomSheetDialog bottomSheetDialog;
    private String selectedPickupTime = "30 min";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_drive_thru_menu);

        sessionManager = new SessionManager(this);
        myHelper = new MyHelper(this);
        
        initViews();
        getIntentData();
        setupRecyclerView();
        setupFilterChips();
        setupBottomActions();
        setupMap();
        
        // Fetch restaurant data from API
        fetchRestaurantDetails();
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        updateCartCount();
    }

    private void initViews() {
        imgBack = findViewById(R.id.img_back);
        txtRestaurantName = findViewById(R.id.txt_restaurant_name);
        txtDeliveryTime = findViewById(R.id.txt_delivery_time);
        txtLocation = findViewById(R.id.txt_location);
        txtRating = findViewById(R.id.txt_rating);
        txtRatingCount = findViewById(R.id.txt_rating_count);
        txtCuisineType = findViewById(R.id.txt_cuisine_type);
        txtDistance = findViewById(R.id.txt_distance);
        
        chipPureVeg = findViewById(R.id.chip_pure_veg);
        chipRating = findViewById(R.id.chip_rating);
        chipDiscount = findViewById(R.id.chip_discount);
        chipBestSeller = findViewById(R.id.chip_best_seller);
        
        recyclerMenuItems = findViewById(R.id.recycler_menu_items);
        layoutBottomCart = findViewById(R.id.layout_bottom_cart);
        btnViewCart = findViewById(R.id.btn_view_cart);
        txtItemsCount = findViewById(R.id.txt_items_count);
        txtCartTotal = findViewById(R.id.txt_cart_total);
        mapContainer = findViewById(R.id.map_container);
        edtSearch = findViewById(R.id.edt_search);
        
        imgBack.setOnClickListener(v -> finish());
    }
    
    private void getIntentData() {
        Intent intent = getIntent();
        if (intent != null) {
            restaurantId = intent.getStringExtra("rest_id");
            if (restaurantId == null || restaurantId.isEmpty()) {
                restaurantId = "18"; // Default for testing
            }
            
            restaurantName = intent.getStringExtra("restaurant_name");
            if (restaurantName == null) {
                restaurantName = "Restaurant";
            }
            
            String latStr = intent.getStringExtra("rest_lats");
            String lngStr = intent.getStringExtra("rest_longs");
            
            if (latStr != null && !latStr.isEmpty()) {
                try {
                    restaurantLatitude = Double.parseDouble(latStr);
                } catch (NumberFormatException e) {
                    e.printStackTrace();
                }
            }
            
            if (lngStr != null && !lngStr.isEmpty()) {
                try {
                    restaurantLongitude = Double.parseDouble(lngStr);
                } catch (NumberFormatException e) {
                    e.printStackTrace();
                }
            }
        }
    }
    
    private void setupRecyclerView() {
        menuItemAdapter = new MenuItemAdapter(this, menuItemList, 
                menuItem -> showAddItemBottomSheet(menuItem));
        recyclerMenuItems.setLayoutManager(new GridLayoutManager(this, 2));
        recyclerMenuItems.setAdapter(menuItemAdapter);
    }
    
    private void setupFilterChips() {
        chipPureVeg.setOnClickListener(v -> {
            isPureVegSelected = !isPureVegSelected;
            updateChipStyle(chipPureVeg, isPureVegSelected);
            currentFid = isPureVegSelected ? "1" : "0";
            fetchRestaurantDetails();
        });
        
        chipRating.setOnClickListener(v -> {
            isRatingSelected = !isRatingSelected;
            updateChipStyle(chipRating, isRatingSelected);
            applyLocalFilters();
        });
        
        chipDiscount.setOnClickListener(v -> {
            isDiscountSelected = !isDiscountSelected;
            updateChipStyle(chipDiscount, isDiscountSelected);
            applyLocalFilters();
        });
        
        chipBestSeller.setOnClickListener(v -> {
            isBestSellerSelected = !isBestSellerSelected;
            updateChipStyle(chipBestSeller, isBestSellerSelected);
            applyLocalFilters();
        });
    }
    
    private void applyLocalFilters() {
        if (!isRatingSelected && !isDiscountSelected && !isBestSellerSelected) {
            menuItemList.clear();
            menuItemList.addAll(allMenuItems);
            menuItemAdapter.updateData(menuItemList);
        }
    }
    
    private void updateChipStyle(TextView chip, boolean isSelected) {
        if (isSelected) {
            chip.setBackgroundResource(R.drawable.rounded_red_bg);
            chip.setTextColor(Color.WHITE);
        } else {
            chip.setBackgroundResource(R.drawable.rounded_white_bg);
            chip.setTextColor(Color.BLACK);
        }
    }
    
    private void setupBottomActions() {
        btnViewCart.setOnClickListener(v -> {
            Intent intent = new Intent(this, CartActivity.class);
            intent.putExtra("order_type", "drivethru");
            intent.putExtra("restaurant_name", restaurantName);
            intent.putExtra("rest_id", restaurantId);
            startActivity(intent);
        });
    }
    
    private void setupMap() {
        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.map_container);
        if (mapFragment == null) {
            mapFragment = SupportMapFragment.newInstance();
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.map_container, mapFragment)
                    .commitNow();
        }
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }
    }
    
    @Override
    public void onMapReady(GoogleMap googleMap) {
        mMap = googleMap;
        updateMapLocation();
        
        mMap.getUiSettings().setZoomControlsEnabled(true);
        mMap.getUiSettings().setMapToolbarEnabled(true);
        
        mMap.setOnMarkerClickListener(marker -> {
            openGoogleMaps();
            return true;
        });
    }
    
    private void updateMapLocation() {
        if (mMap != null) {
            mMap.clear();
            LatLng restaurantLocation = new LatLng(restaurantLatitude, restaurantLongitude);
            mMap.addMarker(new MarkerOptions()
                    .position(restaurantLocation)
                    .title(restaurantName));
            mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(restaurantLocation, 15f));
        }
    }
    
    private void openGoogleMaps() {
        Uri gmmIntentUri = Uri.parse("geo:" + restaurantLatitude + "," + restaurantLongitude + 
                "?q=" + restaurantLatitude + "," + restaurantLongitude + "(" + restaurantName + ")");
        Intent mapIntent = new Intent(Intent.ACTION_VIEW, gmmIntentUri);
        mapIntent.setPackage("com.google.android.apps.maps");
        if (mapIntent.resolveActivity(getPackageManager()) != null) {
            startActivity(mapIntent);
        } else {
            Uri uri = Uri.parse("https://www.google.com/maps?q=" + restaurantLatitude + "," + restaurantLongitude);
            Intent browserIntent = new Intent(Intent.ACTION_VIEW, uri);
            startActivity(browserIntent);
        }
    }

    /**
     * Allow only future time selection for drive-thru pickup.
     */
    private boolean isFutureTimeSelected(int hourOfDay, int minuteOfDay) {
        Calendar now = Calendar.getInstance();
        int currentTotalMinutes = (now.get(Calendar.HOUR_OF_DAY) * 60) + now.get(Calendar.MINUTE);
        int selectedTotalMinutes = (hourOfDay * 60) + minuteOfDay;
        return selectedTotalMinutes > currentTotalMinutes;
    }
    
    /**
     * Show bottom sheet for adding item to cart with time selection
     */
    private void showAddItemBottomSheet(MenuitemDatum menuItem) {
        bottomSheetDialog = new BottomSheetDialog(this);
        View sheetView = LayoutInflater.from(this).inflate(R.layout.bottom_sheet_takeaway_item, null);
        bottomSheetDialog.setContentView(sheetView);
        
        // Get views
        TextView txtItemName = sheetView.findViewById(R.id.txt_item_name);
        TextView txtItemPrice = sheetView.findViewById(R.id.txt_item_price);
        TextView txtItemDescription = sheetView.findViewById(R.id.txt_item_description);
        ImageView imgClose = sheetView.findViewById(R.id.img_close);
        ImageView imgVegIndicator = sheetView.findViewById(R.id.img_veg_indicator);
        TextView txtVegStatus = sheetView.findViewById(R.id.txt_veg_status);
        
        TextView btnTime15 = sheetView.findViewById(R.id.btn_time_15);
        TextView btnTime30 = sheetView.findViewById(R.id.btn_time_30);
        TextView btnTime45 = sheetView.findViewById(R.id.btn_time_45);
        View btnCustomTime = sheetView.findViewById(R.id.btn_custom_time);
        TextView txtCustomTime = sheetView.findViewById(R.id.txt_custom_time);
        
        TextView btnDecrease = sheetView.findViewById(R.id.btn_decrease);
        TextView txtQuantity = sheetView.findViewById(R.id.txt_quantity);
        TextView btnIncrease = sheetView.findViewById(R.id.btn_increase);
        TextView btnAddItem = sheetView.findViewById(R.id.btn_add_item);
        TextView btnRemoveItem = sheetView.findViewById(R.id.btn_remove_item);
        
        // Set item data
        txtItemName.setText(menuItem.getTitle());
        double price = 0;
        try {
            price = Double.parseDouble(menuItem.getPrice());
        } catch (Exception e) {
            e.printStackTrace();
        }
        final double itemPrice = price;
        txtItemPrice.setText(sessionManager.getStringData(SessionManager.currency) + menuItem.getPrice());
        
        if (menuItem.getCdesc() != null && !menuItem.getCdesc().isEmpty()) {
            txtItemDescription.setVisibility(View.VISIBLE);
            txtItemDescription.setText(menuItem.getCdesc());
        } else {
            txtItemDescription.setVisibility(View.GONE);
        }
        
        // Veg/Non-veg indicator
        if (menuItem.getIsVeg() != null && menuItem.getIsVeg().equals("1")) {
            imgVegIndicator.setColorFilter(getResources().getColor(R.color.darkGreen));
            txtVegStatus.setText("Veg");
            txtVegStatus.setTextColor(getResources().getColor(R.color.darkGreen));
        } else {
            imgVegIndicator.setColorFilter(getResources().getColor(android.R.color.holo_red_dark));
            txtVegStatus.setText("Non-Veg");
            txtVegStatus.setTextColor(getResources().getColor(android.R.color.holo_red_dark));
        }
        
        // Check if item is already in cart
        int existingQty = myHelper.getCard(menuItem.getID());
        final int[] quantity = {existingQty > 0 ? existingQty : 1};
        txtQuantity.setText(String.valueOf(quantity[0]));
        
        if (existingQty > 0) {
            btnAddItem.setText("Update Cart | " + sessionManager.getStringData(SessionManager.currency) + (itemPrice * quantity[0]));
            btnRemoveItem.setVisibility(View.VISIBLE);
        } else {
            btnAddItem.setText("Add Item | " + sessionManager.getStringData(SessionManager.currency) + (itemPrice * quantity[0]));
            btnRemoveItem.setVisibility(View.GONE);
        }
        
        // Close button
        imgClose.setOnClickListener(v -> bottomSheetDialog.dismiss());
        
        // Time selection buttons
        View.OnClickListener timeClickListener = v -> {
            btnTime15.setBackgroundResource(R.drawable.rounded_white_bg);
            btnTime15.setTextColor(Color.BLACK);
            btnTime30.setBackgroundResource(R.drawable.rounded_white_bg);
            btnTime30.setTextColor(Color.BLACK);
            btnTime45.setBackgroundResource(R.drawable.rounded_white_bg);
            btnTime45.setTextColor(Color.BLACK);
            
            TextView selectedBtn = (TextView) v;
            selectedBtn.setBackgroundResource(R.drawable.rounded_red_bg);
            selectedBtn.setTextColor(Color.WHITE);
            selectedPickupTime = selectedBtn.getText().toString();
        };
        
        btnTime15.setOnClickListener(timeClickListener);
        btnTime30.setOnClickListener(timeClickListener);
        btnTime45.setOnClickListener(timeClickListener);
        
        // Custom time picker
        btnCustomTime.setOnClickListener(v -> {
            Calendar calendar = Calendar.getInstance();
            int hour = calendar.get(Calendar.HOUR_OF_DAY);
            int minute = calendar.get(Calendar.MINUTE);
            
            TimePickerDialog timePickerDialog = new TimePickerDialog(this,
                    (view, hourOfDay, minuteOfDay) -> {
                        if (!isFutureTimeSelected(hourOfDay, minuteOfDay)) {
                            Toast.makeText(
                                    this,
                                    "Please select a time after current time",
                                    Toast.LENGTH_SHORT
                            ).show();
                            return;
                        }

                        String time = String.format("%02d:%02d", hourOfDay, minuteOfDay);
                        selectedPickupTime = time;
                        txtCustomTime.setText("Pickup at: " + time);
                        
                        btnTime15.setBackgroundResource(R.drawable.rounded_white_bg);
                        btnTime15.setTextColor(Color.BLACK);
                        btnTime30.setBackgroundResource(R.drawable.rounded_white_bg);
                        btnTime30.setTextColor(Color.BLACK);
                        btnTime45.setBackgroundResource(R.drawable.rounded_white_bg);
                        btnTime45.setTextColor(Color.BLACK);
                    }, hour, minute, true);
            timePickerDialog.show();
        });
        
        // Quantity controls
        btnDecrease.setOnClickListener(v -> {
            if (quantity[0] > 1) {
                quantity[0]--;
                txtQuantity.setText(String.valueOf(quantity[0]));
                btnAddItem.setText((existingQty > 0 ? "Update Cart | " : "Add Item | ") + 
                        sessionManager.getStringData(SessionManager.currency) + (itemPrice * quantity[0]));
            }
        });
        
        btnIncrease.setOnClickListener(v -> {
            quantity[0]++;
            txtQuantity.setText(String.valueOf(quantity[0]));
            btnAddItem.setText((existingQty > 0 ? "Update Cart | " : "Add Item | ") + 
                    sessionManager.getStringData(SessionManager.currency) + (itemPrice * quantity[0]));
        });
        
        // Add/Update item button
        btnAddItem.setOnClickListener(v -> {
            addItemToCart(menuItem, quantity[0], itemPrice);
            bottomSheetDialog.dismiss();
        });
        
        // Remove item button
        btnRemoveItem.setOnClickListener(v -> {
            myHelper.deleteRData(menuItem.getID());
            Toast.makeText(this, menuItem.getTitle() + " removed from cart", Toast.LENGTH_SHORT).show();
            updateCartCount();
            bottomSheetDialog.dismiss();
        });
        
        bottomSheetDialog.show();
    }
    
    /**
     * Add item to cart using MyHelper database
     */
    private void addItemToCart(MenuitemDatum menuItem, int quantity, double price) {
        MenuitemDataItem dataItem = new MenuitemDataItem();
        dataItem.setRid(restaurantId);
        dataItem.setId(menuItem.getID());
        
        String title = menuItem.getTitle();
        if (title == null || title.isEmpty()) {
            title = "Item";
        }
        dataItem.setTitle(title);
        
        dataItem.setItemImg(menuItem.getItemImg() != null ? menuItem.getItemImg() : "");
        dataItem.setCdesc(menuItem.getCdesc() != null ? menuItem.getCdesc() : "");
        dataItem.setPrice(price);
        dataItem.setQty(quantity);
        dataItem.setIsCustomize(menuItem.getIsCustomize() != null && menuItem.getIsCustomize().equals("1") ? 1 : 0);
        dataItem.setIsQuantity("1");
        dataItem.setIsVeg(menuItem.getIsVeg() != null && menuItem.getIsVeg().equals("1") ? 1 : 0);
        dataItem.setAddonID("0");
        
        sessionManager.setStringData(SessionManager.restid, restaurantId);
        sessionManager.setStringData(SessionManager.storename, restaurantName);
        
        Log.d(TAG, "Adding item to cart: " + title + ", ID: " + menuItem.getID() + ", Price: " + price);
        
        boolean success = myHelper.insertData(dataItem);
        if (success) {
            Toast.makeText(this, title + " added to cart", Toast.LENGTH_SHORT).show();
        }
        
        updateCartCount();
    }
    
    /**
     * Update cart count and show/hide bottom bar
     */
    private void updateCartCount() {
        List<MenuitemDataItem> cartItems = myHelper.getCData();
        int cartCount = cartItems.size();
        
        if (cartCount > 0) {
            layoutBottomCart.setVisibility(View.VISIBLE);
            txtItemsCount.setText(cartCount + (cartCount == 1 ? " Item Added" : " Items Added"));
            
            double totalPrice = 0;
            for (MenuitemDataItem item : cartItems) {
                totalPrice += item.getPrice() * item.getQty();
            }
            txtCartTotal.setText(sessionManager.getStringData(SessionManager.currency) + String.format("%.2f", totalPrice));
        } else {
            layoutBottomCart.setVisibility(View.GONE);
        }
    }
    
    /**
     * Fetch restaurant details from API
     */
    private void fetchRestaurantDetails() {
        if (restaurantId == null || restaurantId.isEmpty()) {
            Log.e(TAG, "Restaurant ID is empty");
            Toast.makeText(this, "Restaurant ID not found", Toast.LENGTH_SHORT).show();
            return;
        }
        
        try {
            JSONObject jsonObject = new JSONObject();
            
            String uid = "0";
            String lats = String.valueOf(restaurantLatitude);
            String longs = String.valueOf(restaurantLongitude);
            
            try {
                if (sessionManager.getUserDetails(SessionManager.user) != null) {
                    uid = sessionManager.getUserDetails(SessionManager.user).getId();
                }
                if (sessionManager.getAddress() != null) {
                    lats = sessionManager.getAddress().getLatMap() != null ? 
                            sessionManager.getAddress().getLatMap() : String.valueOf(restaurantLatitude);
                    longs = sessionManager.getAddress().getLongMap() != null ? 
                            sessionManager.getAddress().getLongMap() : String.valueOf(restaurantLongitude);
                }
            } catch (Exception e) {
                Log.e(TAG, "Error getting user data: " + e.getMessage());
            }
            
            jsonObject.put("rid", restaurantId);
            jsonObject.put("lats", lats);
            jsonObject.put("longs", longs);
            jsonObject.put("fid", currentFid);
            jsonObject.put("uid", uid);
            
            Log.d(TAG, "API Request: " + jsonObject.toString());
            
            RequestBody requestBody = RequestBody.create(
                    MediaType.parse("application/json; charset=utf-8"),
                    jsonObject.toString()
            );
            
            UserService userService = APIClient.getInterface();
            userService.getRestorentRaw(requestBody).enqueue(new Callback<ResponseBody>() {
                @Override
                public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                    if (response.isSuccessful() && response.body() != null) {
                        try {
                            String responseString = response.body().string();
                            Log.d(TAG, "API Response Length: " + responseString.length());
                            
                            // Check if response is valid
                            if (responseString == null || responseString.isEmpty()) {
                                Log.e(TAG, "Empty response from server");
                                Toast.makeText(DriveThruMenuActivity.this, 
                                        "Empty response from server", Toast.LENGTH_SHORT).show();
                                return;
                            }
                            
                            // Strip any PHP warnings/errors that appear before JSON
                            String trimmedResponse = responseString.trim();
                            int jsonStartIndex = trimmedResponse.indexOf("{");
                            if (jsonStartIndex > 0) {
                                Log.w(TAG, "Found non-JSON content before JSON data, stripping it");
                                trimmedResponse = trimmedResponse.substring(jsonStartIndex);
                            }
                            
                            // Check if we found valid JSON
                            if (jsonStartIndex < 0 || !trimmedResponse.startsWith("{")) {
                                Log.e(TAG, "Invalid JSON response - no JSON object found");
                                Toast.makeText(DriveThruMenuActivity.this, 
                                        "Invalid response from server", Toast.LENGTH_SHORT).show();
                                return;
                            }
                            
                            Gson lenientGson = new GsonBuilder().setLenient().create();
                            RestaurentDetailModel detailModel = lenientGson.fromJson(
                                    trimmedResponse,
                                    RestaurentDetailModel.class
                            );
                            
                            if (detailModel != null && "true".equalsIgnoreCase(detailModel.getResult())) {
                                populateRestaurantData(detailModel);
                            } else {
                                Log.e(TAG, "API response result is not true");
                                Toast.makeText(DriveThruMenuActivity.this, 
                                        "Failed to load restaurant details", Toast.LENGTH_SHORT).show();
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Error parsing response: " + e.getMessage());
                            e.printStackTrace();
                            Toast.makeText(DriveThruMenuActivity.this, 
                                    "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        Log.e(TAG, "Response not successful");
                        Toast.makeText(DriveThruMenuActivity.this, 
                                "Failed to load data", Toast.LENGTH_SHORT).show();
                    }
                }

                @Override
                public void onFailure(Call<ResponseBody> call, Throwable t) {
                    Log.e(TAG, "API failed: " + t.getMessage());
                    Toast.makeText(DriveThruMenuActivity.this, 
                            "Network error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                }
            });
            
        } catch (Exception e) {
            Log.e(TAG, "Error creating request: " + e.getMessage());
        }
    }
    
    /**
     * Populate all UI elements with data from API
     */
    private void populateRestaurantData(RestaurentDetailModel detailModel) {
        RESTData restData = detailModel.getRESTData();
        if (restData == null) {
            Toast.makeText(this, "No data available", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Populate Restaurant Info
        if (restData.getRestuarantData() != null && !restData.getRestuarantData().isEmpty()) {
            RestuarantDatum restaurant = restData.getRestuarantData().get(0);
            
            restaurantName = restaurant.getRESTTitle() != null ? restaurant.getRESTTitle() : "Restaurant";
            restaurantMobile = restaurant.getRESTMobile();
            restaurantRating = restaurant.getRESTRating() != null ? restaurant.getRESTRating() : "4.0";
            restaurantDeliveryTime = restaurant.getRESTDeliverytime() != null ? restaurant.getRESTDeliverytime() : "25-30 mins";
            restaurantDistanceStr = restaurant.getRESTDistance() != null ? restaurant.getRESTDistance() : "";
            restaurantAddress = restaurant.getRESTFullAddress() != null ? restaurant.getRESTFullAddress() : "";
            restaurantCuisineType = restaurant.getRESTSdesc() != null ? restaurant.getRESTSdesc() : "";
            
            // Update UI
            txtRestaurantName.setText(restaurantName);
            txtRating.setText(restaurantRating);
            txtDeliveryTime.setText(restaurantDeliveryTime);
            txtCuisineType.setText(restaurantCuisineType);
            txtLocation.setText(restaurantAddress);
            txtDistance.setText("Drive-thru | " + restaurantDistanceStr);
            
            // Update location for map
            if (restaurant.getRESTLats() != null && restaurant.getRESTLongs() != null) {
                try {
                    restaurantLatitude = Double.parseDouble(restaurant.getRESTLats());
                    restaurantLongitude = Double.parseDouble(restaurant.getRESTLongs());
                    updateMapLocation();
                } catch (NumberFormatException e) {
                    e.printStackTrace();
                }
            }
            
            sessionManager.setStringData(SessionManager.restid, restaurantId);
            sessionManager.setStringData(SessionManager.storename, restaurantName);
        }
        
        // Populate Menu Items
        allMenuItems.clear();
        menuItemList.clear();
        
        if (restData.getMenuitemData() != null && !restData.getMenuitemData().isEmpty()) {
            allMenuItems.addAll(restData.getMenuitemData());
            Log.d(TAG, "Menu items from direct Menuitem_Data: " + allMenuItems.size());
        } else if (restData.getProductData() != null && !restData.getProductData().isEmpty()) {
            for (ProductDatum product : restData.getProductData()) {
                if (product.getMenuitemData() != null) {
                    allMenuItems.addAll(product.getMenuitemData());
                }
            }
            Log.d(TAG, "Menu items from Product_Data: " + allMenuItems.size());
        }
        
        if (!allMenuItems.isEmpty()) {
            menuItemList.addAll(allMenuItems);
            menuItemAdapter.updateData(menuItemList);
            recyclerMenuItems.setVisibility(View.VISIBLE);
        } else {
            recyclerMenuItems.setVisibility(View.GONE);
            Toast.makeText(this, "No menu items available", Toast.LENGTH_SHORT).show();
        }
        
        updateCartCount();
    }
}

package com.cscodetech.foodzippy.activity;

import android.app.TimePickerDialog;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;

import com.bumptech.glide.Glide;
import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.adapter.MenuItemAdapter;
import com.cscodetech.foodzippy.databinding.ActivityTakeawayDetailBinding;
import com.cscodetech.foodzippy.model.MenuitemDataItem;
import com.cscodetech.foodzippy.model.MenuitemDatum;
import com.cscodetech.foodzippy.model.ProductDatum;
import com.cscodetech.foodzippy.model.RESTData;
import com.cscodetech.foodzippy.model.RestResponse;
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
import java.util.Locale;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class TakeawayDetailActivity extends AppCompatActivity implements OnMapReadyCallback {

    private static final String TAG = "TakeawayDetailActivity";

    private ActivityTakeawayDetailBinding binding;
    private boolean isPureVegSelected = false;
    private boolean isRatingsSelected = false;
    private boolean isOffersSelected = false;
    private boolean isBestSellerSelected = false;
    
    private SessionManager sessionManager;
    private MenuItemAdapter menuItemAdapter;
    private List<MenuitemDatum> menuItemList = new ArrayList<>();
    private List<MenuitemDatum> allMenuItems = new ArrayList<>();
    
    // Restaurant data
    private String restaurantId = "";
    private String restaurantName = "";
    private String restaurantMobile = "";
    private String restaurantImage = "";
    private String restaurantAddress = "";
    private String restaurantRating = "4.0";
    private String restaurantDeliveryTime = "25-30 mins";
    private String restaurantCuisineType = "";
    private String restaurantDistance = "";
    private double restaurantLatitude = 26.9124;
    private double restaurantLongitude = 75.7873;
    private GoogleMap mMap;
    private int isFavorite = 0; // 0 = not favorite, 1 = favorite
    
    // Filter state - fid: "0" = non-veg, "1" = veg
    private String currentSearchQuery = "";
    
    // Database helper for cart
    private MyHelper myHelper;
    
    // Selected pickup time
    private String selectedPickupTime = "30 min";
    
    // Bottom sheet dialog
    private BottomSheetDialog bottomSheetDialog;
    private ActivityResultLauncher<Intent> voiceSearchLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityTakeawayDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        sessionManager = new SessionManager(this);
        myHelper = new MyHelper(this);
        
        getIntentData();
        setupUI();
        setupSearchAndVoice();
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

    private void setupUI() {
        // Setup back button
        binding.imgBack.setOnClickListener(v -> finish());

        // Setup favorite button
        binding.imgFavorite.setOnClickListener(v -> {
            toggleFavorite();
        });

        // Setup menu items grid with ADD button click handler
        menuItemAdapter = new MenuItemAdapter(this, menuItemList, 
                menuItem -> {
                    // Show bottom sheet when ADD is clicked
                    showAddItemBottomSheet(menuItem);
                });
        binding.recyclerMenuItems.setLayoutManager(new GridLayoutManager(this, 2));
        binding.recyclerMenuItems.setAdapter(menuItemAdapter);
    }

    private void setupFilterChips() {
        // Pure Veg toggle - this controls the fid parameter
        binding.chipPureVeg.setOnClickListener(v -> {
            isPureVegSelected = !isPureVegSelected;
            updateChipStyle(binding.chipPureVeg, isPureVegSelected);
            applyAllFilters();
        });

        binding.chipRatings.setOnClickListener(v -> {
            isRatingsSelected = !isRatingsSelected;
            updateChipStyle(binding.chipRatings, isRatingsSelected);
            applyAllFilters();
        });

        binding.chipOffers.setOnClickListener(v -> {
            isOffersSelected = !isOffersSelected;
            updateChipStyle(binding.chipOffers, isOffersSelected);
            applyAllFilters();
        });

        binding.chipBestSeller.setOnClickListener(v -> {
            isBestSellerSelected = !isBestSellerSelected;
            updateChipStyle(binding.chipBestSeller, isBestSellerSelected);
            applyAllFilters();
        });
    }

    private void setupSearchAndVoice() {
        voiceSearchLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                        ArrayList<String> matches = result.getData().getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
                        if (matches != null && !matches.isEmpty()) {
                            String spokenText = matches.get(0) != null ? matches.get(0).trim() : "";
                            binding.edtSearchMenu.setText(spokenText);
                            binding.edtSearchMenu.setSelection(binding.edtSearchMenu.getText().length());
                        }
                    }
                }
        );

        binding.edtSearchMenu.setOnEditorActionListener((v, actionId, event) ->
                actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE);

        binding.edtSearchMenu.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                // No-op
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentSearchQuery = s == null ? "" : s.toString().trim();
                applyAllFilters();
            }

            @Override
            public void afterTextChanged(Editable s) {
                // No-op
            }
        });

        binding.imgMicSearch.setOnClickListener(v -> startVoiceSearch());
    }

    private void startVoiceSearch() {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault());
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to search menu");

        if (intent.resolveActivity(getPackageManager()) == null) {
            Toast.makeText(this, "Voice search is not available on this device", Toast.LENGTH_SHORT).show();
            return;
        }

        voiceSearchLauncher.launch(intent);
    }

    private void applyAllFilters() {
        if (allMenuItems.isEmpty()) {
            menuItemList.clear();
            menuItemAdapter.updateData(menuItemList);
            updateMenuEmptyState();
            return;
        }

        List<MenuitemDatum> filteredItems = new ArrayList<>();
        final String query = currentSearchQuery.toLowerCase(Locale.getDefault());

        double restRatingValue = parseDoubleSafe(restaurantRating, 0d);
        boolean ratingGatePass = !isRatingsSelected || restRatingValue >= 4.0d;

        if (ratingGatePass) {
            for (MenuitemDatum item : allMenuItems) {
                if (item == null) {
                    continue;
                }

                if (isPureVegSelected && !"1".equals(item.getIsVeg())) {
                    continue;
                }

                if (!matchesSearchFilter(item, query)) {
                    continue;
                }

                if (isOffersSelected && !matchesOfferFilter(item)) {
                    continue;
                }

                if (isBestSellerSelected && !matchesBestSellerFilter(item)) {
                    continue;
                }

                filteredItems.add(item);
            }
        }

        menuItemList.clear();
        menuItemList.addAll(filteredItems);
        menuItemAdapter.updateData(menuItemList);
        updateMenuEmptyState();
    }

    private boolean matchesSearchFilter(MenuitemDatum item, String query) {
        if (query == null || query.isEmpty()) {
            return true;
        }

        String title = item.getTitle() == null ? "" : item.getTitle().toLowerCase(Locale.getDefault());
        String description = item.getCdesc() == null ? "" : item.getCdesc().toLowerCase(Locale.getDefault());
        return title.contains(query) || description.contains(query);
    }

    private boolean matchesOfferFilter(MenuitemDatum item) {
        String combined = ((item.getTitle() == null ? "" : item.getTitle()) + " "
                + (item.getCdesc() == null ? "" : item.getCdesc())).toLowerCase(Locale.getDefault());

        return combined.contains("off")
                || combined.contains("offer")
                || combined.contains("discount")
                || combined.contains("deal")
                || combined.contains("flat")
                || combined.contains("save")
                || combined.contains("%");
    }

    private boolean matchesBestSellerFilter(MenuitemDatum item) {
        String combined = ((item.getTitle() == null ? "" : item.getTitle()) + " "
                + (item.getCdesc() == null ? "" : item.getCdesc())).toLowerCase(Locale.getDefault());

        return combined.contains("best seller")
                || combined.contains("bestseller")
                || combined.contains("popular")
                || combined.contains("recommended")
                || combined.contains("signature")
                || combined.contains("must try");
    }

    private double parseDoubleSafe(String value, double fallback) {
        if (value == null || value.trim().isEmpty()) {
            return fallback;
        }
        try {
            return Double.parseDouble(value.trim());
        } catch (Exception ignored) {
            return fallback;
        }
    }

    private void updateMenuEmptyState() {
        boolean hasItems = menuItemList != null && !menuItemList.isEmpty();
        binding.recyclerMenuItems.setVisibility(hasItems ? View.VISIBLE : View.GONE);
        binding.txtNoMenuResults.setVisibility(hasItems ? View.GONE : View.VISIBLE);

        if (hasItems) {
            return;
        }

        if (currentSearchQuery != null && !currentSearchQuery.isEmpty()) {
            binding.txtNoMenuResults.setText("No items found for '" + currentSearchQuery + "'");
        } else if (isPureVegSelected || isRatingsSelected || isOffersSelected || isBestSellerSelected) {
            binding.txtNoMenuResults.setText("No items match selected filters");
        } else {
            binding.txtNoMenuResults.setText("No menu items available");
        }
    }

    private void setupBottomActions() {
        binding.btnViewCart.setOnClickListener(v -> {
            // Navigate to cart activity with Take Away flag
            Intent intent = new Intent(this, CartActivity.class);
            intent.putExtra("order_type", "takeaway");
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
            // Prevent parent scroll from intercepting map touch events so map can be panned/zoomed
            View mapView = mapFragment.getView();
            if (mapView != null) {
                mapView.setOnTouchListener((v, event) -> {
                    int action = event.getAction();
                    if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE) {
                        disallowParentIntercept(v, true);
                    } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                        disallowParentIntercept(v, false);
                    }
                    return false;
                });

                // Also attach the same handler to the map container (wrapper) so touches slightly
                // outside the map view still prevent the parent from intercepting.
                try {
                    View container = binding.mapContainer;
                    if (container != null) {
                        container.setOnTouchListener((v, event) -> {
                            int action = event.getAction();
                            if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE) {
                                disallowParentIntercept(v, true);
                            } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                                disallowParentIntercept(v, false);
                            }
                            return false;
                        });
                    }
                } catch (Exception ignored) {
                }
            }
        }
    }

    /**
     * Allow only future time selection for takeaway pickup.
     */
    private boolean isFutureTimeSelected(int hourOfDay, int minuteOfDay) {
        Calendar now = Calendar.getInstance();
        int currentTotalMinutes = (now.get(Calendar.HOUR_OF_DAY) * 60) + now.get(Calendar.MINUTE);
        int selectedTotalMinutes = (hourOfDay * 60) + minuteOfDay;
        return selectedTotalMinutes > currentTotalMinutes;
    }

    /**
     * Call requestDisallowInterceptTouchEvent on all ancestor parents so scrolling is handled
     * by the map (or child) instead of the parent scroll containers.
     */
    private void disallowParentIntercept(View v, boolean disallow) {
        try {
            android.view.ViewParent parent = v.getParent();
            while (parent != null) {
                parent.requestDisallowInterceptTouchEvent(disallow);
                parent = parent.getParent();
            }
        } catch (Exception ignored) {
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
                        
                        // Reset other buttons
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
        
        // Ensure title is not null
        String title = menuItem.getTitle();
        if (title == null || title.isEmpty()) {
            title = "Item";
        }
        
        Log.d(TAG, "=== Adding item to cart ===");
        Log.d(TAG, "Menu Item Title from API: " + menuItem.getTitle());
        Log.d(TAG, "Menu Item ID: " + menuItem.getID());
        Log.d(TAG, "Title being saved: " + title);
        
        dataItem.setTitle(title);
        
        dataItem.setItemImg(menuItem.getItemImg() != null ? menuItem.getItemImg() : "");
        dataItem.setCdesc(menuItem.getCdesc() != null ? menuItem.getCdesc() : "");
        dataItem.setPrice(price);
        dataItem.setQty(quantity);
        dataItem.setIsCustomize(menuItem.getIsCustomize() != null && menuItem.getIsCustomize().equals("1") ? 1 : 0);
        dataItem.setIsQuantity("1");
        dataItem.setIsVeg(menuItem.getIsVeg() != null && menuItem.getIsVeg().equals("1") ? 1 : 0);
        dataItem.setAddonID("0");
        
        // Store restaurant info
        sessionManager.setStringData(SessionManager.restid, restaurantId);
        sessionManager.setStringData(SessionManager.storename, restaurantName);
        
        Log.d(TAG, "MenuitemDataItem title before insert: " + dataItem.getTitle());
        
        boolean success = myHelper.insertData(dataItem);
        if (success) {
            Toast.makeText(this, title + " added to cart", Toast.LENGTH_SHORT).show();
            Log.d(TAG, "Item successfully added to cart");
        } else {
            Log.e(TAG, "Failed to add item to cart");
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
            binding.layoutBottomCart.setVisibility(View.VISIBLE);
            binding.txtItemsCount.setText(cartCount + (cartCount == 1 ? " Item Added" : " Items Added"));
            
            // Calculate total price
            double totalPrice = 0;
            for (MenuitemDataItem item : cartItems) {
                totalPrice += item.getPrice() * item.getQty();
            }
            binding.txtCartTotal.setText(sessionManager.getStringData(SessionManager.currency) + String.format("%.2f", totalPrice));
        } else {
            binding.layoutBottomCart.setVisibility(View.GONE);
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
            jsonObject.put("fid", "0");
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
                            Log.d(TAG, "API Response First 500 chars: " + responseString.substring(0, Math.min(500, responseString.length())));
                            
                            // Check if response is valid JSON
                            if (responseString == null || responseString.isEmpty()) {
                                Log.e(TAG, "Empty response from server");
                                Toast.makeText(TakeawayDetailActivity.this, 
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
                                Toast.makeText(TakeawayDetailActivity.this, 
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
                                Toast.makeText(TakeawayDetailActivity.this, 
                                        "Failed to load restaurant details", Toast.LENGTH_SHORT).show();
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Error parsing response: " + e.getMessage());
                            e.printStackTrace();
                            Toast.makeText(TakeawayDetailActivity.this, 
                                    "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        Log.e(TAG, "Response not successful");
                        Toast.makeText(TakeawayDetailActivity.this, 
                                "Failed to load data", Toast.LENGTH_SHORT).show();
                    }
                }

                @Override
                public void onFailure(Call<ResponseBody> call, Throwable t) {
                    Log.e(TAG, "API failed: " + t.getMessage());
                    Toast.makeText(TakeawayDetailActivity.this, 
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
            restaurantDistance = restaurant.getRESTDistance() != null ? restaurant.getRESTDistance() : "";
            restaurantAddress = restaurant.getRESTFullAddress() != null ? restaurant.getRESTFullAddress() : "";
            restaurantCuisineType = restaurant.getRESTSdesc() != null ? restaurant.getRESTSdesc() : "";
            
            // Get favorite status from API
            Long favoriteStatus = restaurant.getIsFavourite();
            isFavorite = (favoriteStatus != null && favoriteStatus == 1L) ? 1 : 0;
            updateFavoriteIcon();
            
            // Update UI with restaurant details
            binding.txtRestaurantName.setText(restaurantName);
            binding.txtRating.setText(restaurantRating);
            binding.txtDeliveryTime.setText(restaurantDeliveryTime);
            binding.txtCuisineType.setText(restaurantCuisineType);
            binding.txtDistance.setText(restaurantDistance);
            
            // Update pickup time text
            binding.txtPickupTime.setText("Order will be ready approximately " + restaurantDeliveryTime);
            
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
            
            // Store restaurant data in session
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
            applyAllFilters();
        } else {
            menuItemList.clear();
            menuItemAdapter.updateData(menuItemList);
            updateMenuEmptyState();
        }
        
        // Update cart count
        updateCartCount();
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
    
    /**
     * Toggle favorite status for restaurant
     */
    private void toggleFavorite() {
        // Call API to toggle favorite (icon will be updated after successful API call)
        callFavoriteAPI();
    }
    
    /**
     * Call API to add/remove restaurant from favorites
     */
    private void callFavoriteAPI() {
        try {
            JSONObject jsonObject = new JSONObject();
            
            String uid = "0";
            try {
                if (sessionManager.getUserDetails(SessionManager.user) != null) {
                    uid = sessionManager.getUserDetails(SessionManager.user).getId();
                }
            } catch (Exception e) {
                Log.e(TAG, "Error getting user ID: " + e.getMessage());
            }
            
            jsonObject.put("uid", uid);
            jsonObject.put("rid", restaurantId);
            
            Log.d(TAG, "Favorite API Request: " + jsonObject.toString());
            
            RequestBody bodyRequest = RequestBody.create(
                    MediaType.parse("application/json"),
                    jsonObject.toString()
            );
            
            Call<JsonObject> call = APIClient.getInterface().getRestorentFavrit(bodyRequest);
            call.enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    if (response.isSuccessful() && response.body() != null) {
                        try {
                            Gson gson = new Gson();
                            RestResponse restResponse = gson.fromJson(response.body(), RestResponse.class);
                            
                            if (restResponse != null && "true".equalsIgnoreCase(restResponse.getResult())) {
                                // Toggle the favorite status
                                if (isFavorite == 1) {
                                    isFavorite = 0;
                                    Toast.makeText(TakeawayDetailActivity.this, "Removed from favorites", Toast.LENGTH_SHORT).show();
                                } else {
                                    isFavorite = 1;
                                    Toast.makeText(TakeawayDetailActivity.this, "Added to favorites", Toast.LENGTH_SHORT).show();
                                }
                                updateFavoriteIcon();
                            } else {
                                String errorMsg = restResponse != null ? restResponse.getResponseMsg() : "Unknown error";
                                Log.e(TAG, "Favorite API failed: " + errorMsg);
                                Toast.makeText(TakeawayDetailActivity.this, "Failed to update favorite", Toast.LENGTH_SHORT).show();
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Error parsing favorite response: " + e.getMessage());
                            Toast.makeText(TakeawayDetailActivity.this, "Error updating favorite", Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        Log.e(TAG, "Favorite API response not successful");
                        Toast.makeText(TakeawayDetailActivity.this, "Failed to update favorite", Toast.LENGTH_SHORT).show();
                    }
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    Log.e(TAG, "Favorite API failed: " + t.getMessage());
                    Toast.makeText(TakeawayDetailActivity.this, "Network error", Toast.LENGTH_SHORT).show();
                }
            });
            
        } catch (Exception e) {
            Log.e(TAG, "Error creating favorite request: " + e.getMessage());
        }
    }
    
    /**
     * Update favorite icon based on current status
     */
    private void updateFavoriteIcon() {
        if (isFavorite == 0) {
            binding.imgFavorite.setImageResource(R.drawable.ic_favorite_profile);
        } else {
            binding.imgFavorite.setImageResource(R.drawable.ic_favorite);
        }
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        binding = null;
    }
}

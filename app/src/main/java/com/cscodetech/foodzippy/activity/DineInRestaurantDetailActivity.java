package com.cscodetech.foodzippy.activity;

import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.content.res.ColorStateList;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.adapter.GalleryPhotoAdapter;
import com.cscodetech.foodzippy.adapter.MenuItemAdapter;
import com.cscodetech.foodzippy.adapter.SpecialOfferAdapter;
import com.cscodetech.foodzippy.model.MenuitemDatum;
import com.cscodetech.foodzippy.model.OffersDatum;
import com.cscodetech.foodzippy.model.ProductDatum;
import com.cscodetech.foodzippy.model.RESTData;
import com.cscodetech.foodzippy.model.RestaurentDetailModel;
import com.cscodetech.foodzippy.model.RestuarantDatum;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.retrofit.UserService;
import com.cscodetech.foodzippy.utiles.GlobalLoader;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.journeyapps.barcodescanner.ScanContract;
import com.journeyapps.barcodescanner.ScanOptions;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class DineInRestaurantDetailActivity extends AppCompatActivity implements OnMapReadyCallback {

    private static final String TAG = "DineInRestaurantDetail";

    private ImageView imgBack, imgShare, imgFavorite, imgProfile;
    private TextView txtRestaurantName, txtRating, txtRatingCount;
    private TextView txtCuisineType, txtAddress, txtOpenStatus;
    private View btnDirection, btnCall, btnScanQr;
    private TextView btnBookTable, btnPayBill;
    
    
    // New views for API data
    private RecyclerView recyclerMenuImages;
    private RecyclerView recyclerGalleryPhotos;
    private RecyclerView recyclerMenuItems;
    private RecyclerView recyclerSpecialOffers;
    private TextView txtMenuTitle;
    private TextView txtPhotosTitle;
    private TextView txtMenuItemsTitle;
    private TextView txtSpecialOffersTitle;
    
    
    
    // New adapters
    private GalleryPhotoAdapter menuImagesAdapter;
    private GalleryPhotoAdapter galleryPhotoAdapter;
    private MenuItemAdapter menuItemAdapter;
    private SpecialOfferAdapter specialOfferAdapter;
    
    // Data lists
    private List<String> galleryPhotoList = new ArrayList<>();
    private List<String> menuImagesList = new ArrayList<>();
    private List<MenuitemDatum> menuItemList = new ArrayList<>();
    private List<OffersDatum> specialOffersList = new ArrayList<>();
    
    private GoogleMap mMap;
    private double restaurantLatitude = 26.8206;
    private double restaurantLongitude = 75.8095;
    private String restaurantName = "Restaurant";
    private String restaurantId = "";
    private String restaurantMobile = "";
    private int isFavorite = 0;
    
    private SessionManager sessionManager;

    // QR Code Scanner Launcher
    private final ActivityResultLauncher<ScanOptions> qrCodeLauncher = registerForActivityResult(
            new ScanContract(),
            result -> {
                if (result.getContents() != null) {
                    showQRResultDialog(result.getContents());
                } else {
                    Toast.makeText(this, "Scan cancelled", Toast.LENGTH_SHORT).show();
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dine_in_restaurant_detail);

        sessionManager = new SessionManager(this);
        
        getIntentData();
        initViews();
        setupClickListeners();
        setupMap();
        
        // Fetch restaurant details from API
        fetchRestaurantDetails();
    }
    
    private void getIntentData() {
        Intent intent = getIntent();
        if (intent != null) {
            restaurantName = getExtraAsString(intent, "restaurant_name");
            if (restaurantName == null) {
                restaurantName = "Restaurant";
            }
            
            restaurantId = getExtraAsString(intent, "rest_id");
            if (restaurantId == null) {
                restaurantId = "";
            }
            
            String latStr = getExtraAsString(intent, "rest_lats");
            String lngStr = getExtraAsString(intent, "rest_longs");
            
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

    private String getExtraAsString(Intent intent, String key) {
        if (intent == null || key == null) {
            return null;
        }

        try {
            String value = intent.getStringExtra(key);
            if (value != null) {
                return value;
            }
        } catch (ClassCastException ignored) {
            // Fallback to generic extras parsing below.
        }

        Bundle extras = intent.getExtras();
        if (extras == null || !extras.containsKey(key)) {
            return null;
        }

        Object rawValue = extras.get(key);
        return rawValue != null ? String.valueOf(rawValue) : null;
    }

    private void initViews() {
        imgBack = findViewById(R.id.img_back);
        imgShare = findViewById(R.id.img_share);
        imgFavorite = findViewById(R.id.img_favorite);
        imgProfile = findViewById(R.id.img_profile);
        
        txtRestaurantName = findViewById(R.id.txt_restaurant_name);
        txtRating = findViewById(R.id.txt_rating);
        txtRatingCount = findViewById(R.id.txt_rating_count);
        txtCuisineType = findViewById(R.id.txt_cuisine_type);
        txtAddress = findViewById(R.id.txt_address);
        txtOpenStatus = findViewById(R.id.txt_open_status);
        
        btnDirection = findViewById(R.id.btn_direction);
        btnCall = findViewById(R.id.btn_call);
        btnScanQr = findViewById(R.id.btn_scan_qr);
        btnBookTable = findViewById(R.id.btn_book_table);
        btnPayBill = findViewById(R.id.btn_pay_bill);
        
        // New views
        recyclerMenuImages = findViewById(R.id.recycler_menu_images);
        recyclerGalleryPhotos = findViewById(R.id.recycler_gallery_photos);
        recyclerMenuItems = findViewById(R.id.recycler_menu_items);
        recyclerSpecialOffers = findViewById(R.id.recycler_special_offers);
        txtMenuTitle = findViewById(R.id.txt_menu_title);
        txtPhotosTitle = findViewById(R.id.txt_photos_title);
        txtMenuItemsTitle = findViewById(R.id.txt_menu_items_title);
        txtSpecialOffersTitle = findViewById(R.id.txt_special_offers_title);
        
        // Setup RecyclerViews
        setupRecyclerViews();
    }
    
    private void setupRecyclerViews() {
        // Menu Images - Horizontal Grid
        if (recyclerMenuImages != null) {
            menuImagesAdapter = new GalleryPhotoAdapter(this, menuImagesList, 
                    (photoUrl, position) -> showImageViewer(menuImagesList, position));
            recyclerMenuImages.setLayoutManager(new GridLayoutManager(this, 3));
            recyclerMenuImages.setAdapter(menuImagesAdapter);
            recyclerMenuImages.setNestedScrollingEnabled(false);
        }
        
        // Gallery Photos - Horizontal Grid
        if (recyclerGalleryPhotos != null) {
            galleryPhotoAdapter = new GalleryPhotoAdapter(this, galleryPhotoList, 
                    (photoUrl, position) -> showImageViewer(galleryPhotoList, position));
            recyclerGalleryPhotos.setLayoutManager(new GridLayoutManager(this, 3));
            recyclerGalleryPhotos.setAdapter(galleryPhotoAdapter);
            recyclerGalleryPhotos.setNestedScrollingEnabled(false);
        }
        
        // Menu Items - Vertical List
        if (recyclerMenuItems != null) {
            menuItemAdapter = new MenuItemAdapter(this, menuItemList, 
                    menuItem -> Toast.makeText(this, menuItem.getTitle(), Toast.LENGTH_SHORT).show());
            recyclerMenuItems.setLayoutManager(new LinearLayoutManager(this));
            recyclerMenuItems.setAdapter(menuItemAdapter);
            recyclerMenuItems.setNestedScrollingEnabled(false);
        }
        
        // Special Offers - Vertical List
        if (recyclerSpecialOffers != null) {
            specialOfferAdapter = new SpecialOfferAdapter(this, specialOffersList,
                    offer -> Toast.makeText(this, offer.getTitle(), Toast.LENGTH_SHORT).show());
            recyclerSpecialOffers.setLayoutManager(new LinearLayoutManager(this));
            recyclerSpecialOffers.setAdapter(specialOfferAdapter);
            recyclerSpecialOffers.setNestedScrollingEnabled(false);
        }
    }
    
    /**
     * Fetch restaurant details from API
     * API: e_rest_data.php
     * Body: { "rid": "18", "lats": "26.9124", "longs": "75.7873", "fid": "0", "uid": "10" }
     */
    private void fetchRestaurantDetails() {
        if (restaurantId == null || restaurantId.isEmpty()) {
            Log.e(TAG, "Restaurant ID is empty");
            loadDefaultData();
            return;
        }
        
        // Show loader
        GlobalLoader.showLoader(this);
        
        try {
            JSONObject jsonObject = new JSONObject();
            
            String uid = "0";
            String lats = "26.9124";
            String longs = "75.7873";
            String fid = "0"; // 0 = non-veg, 1 = veg
            
            try {
                if (sessionManager.getUserDetails(SessionManager.user) != null) {
                    uid = sessionManager.getUserDetails(SessionManager.user).getId();
                }
                if (sessionManager.getAddress() != null) {
                    lats = sessionManager.getAddress().getLatMap() != null ? 
                            sessionManager.getAddress().getLatMap() : "26.9124";
                    longs = sessionManager.getAddress().getLongMap() != null ? 
                            sessionManager.getAddress().getLongMap() : "75.7873";
                }
            } catch (Exception e) {
                Log.e(TAG, "Error getting user data: " + e.getMessage());
            }
            
            jsonObject.put("rid", restaurantId);
            jsonObject.put("lats", lats);
            jsonObject.put("longs", longs);
            jsonObject.put("fid", fid);
            jsonObject.put("uid", uid);
            
            Log.d(TAG, "API Request: " + jsonObject.toString());
            
            RequestBody requestBody = RequestBody.create(
                    MediaType.parse("application/json; charset=utf-8"),
                    jsonObject.toString()
            );
            
            UserService userService = APIClient.getInterface();
            userService.getRestorent(requestBody).enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    // Hide loader
                    GlobalLoader.hideLoader();
                    
                    Log.d(TAG, "API Response: " + (response.body() != null ? response.body().toString() : "null"));
                    
                    if (response.isSuccessful() && response.body() != null) {
                        try {
                            RestaurentDetailModel detailModel = new Gson().fromJson(
                                    response.body().toString(),
                                    RestaurentDetailModel.class
                            );
                            
                            if (detailModel != null && "true".equalsIgnoreCase(detailModel.getResult())) {
                                populateRestaurantData(detailModel);
                            } else {
                                Log.e(TAG, "API response result is not true");
                                loadDefaultData();
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Error parsing response: " + e.getMessage());
                            e.printStackTrace();
                            loadDefaultData();
                        }
                    } else {
                        loadDefaultData();
                    }
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    // Hide loader
                    GlobalLoader.hideLoader();
                    
                    Log.e(TAG, "API failed: " + t.getMessage());
                    loadDefaultData();
                }
            });
            
        } catch (Exception e) {
            Log.e(TAG, "Error creating request: " + e.getMessage());
            loadDefaultData();
        }
    }
    
    /**
     * Populate all UI elements with data from API
     */
    private void populateRestaurantData(RestaurentDetailModel detailModel) {
        RESTData restData = detailModel.getRESTData();
        if (restData == null) {
            loadDefaultData();
            return;
        }
        
        // Populate Restaurant Info
        if (restData.getRestuarantData() != null && !restData.getRestuarantData().isEmpty()) {
            RestuarantDatum restaurant = restData.getRestuarantData().get(0);
            
            txtRestaurantName.setText(restaurant.getRESTTitle());
            txtRating.setText(restaurant.getRESTRating() != null ? restaurant.getRESTRating() : "4.0");
            txtRatingCount.setText("Ratings");
            txtCuisineType.setText(restaurant.getRESTDistance() + " • " + restaurant.getRESTSdesc());
            txtAddress.setText(restaurant.getRESTFullAddress() != null ? 
                    restaurant.getRESTFullAddress() : restaurant.getRESTLandmark());
            
            // Open status
            if (restaurant.getRESTIsOpen() != null && restaurant.getRESTIsOpen().equals("1")) {
                txtOpenStatus.setText("Open");
                txtOpenStatus.setTextColor(getResources().getColor(android.R.color.holo_green_dark));
            } else {
                txtOpenStatus.setText("Closed");
                txtOpenStatus.setTextColor(getResources().getColor(android.R.color.holo_red_dark));
            }
            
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
            
            // Store mobile number
            restaurantMobile = restaurant.getRESTMobile();
            
            // Update favorite status
            Long favStatus = restaurant.getIsFavourite();
            isFavorite = (favStatus != null) ? favStatus.intValue() : 0;
            updateFavoriteIcon();
        }
        
        // Populate Menu Images
        if (restData.getMenuImages() != null && !restData.getMenuImages().isEmpty()) {
            menuImagesList.clear();
            menuImagesList.addAll(restData.getMenuImages());
            if (menuImagesAdapter != null) {
                menuImagesAdapter.updateData(menuImagesList);
            }
            if (txtMenuTitle != null) {
                txtMenuTitle.setVisibility(View.VISIBLE);
            }
            if (recyclerMenuImages != null) {
                recyclerMenuImages.setVisibility(View.VISIBLE);
            }
            Log.d(TAG, "Menu images loaded: " + menuImagesList.size() + " | Sample: " + 
                (menuImagesList.size() > 0 ? menuImagesList.get(0) : "none"));
        } else {
            Log.d(TAG, "No Menu_Images data from API");
            if (txtMenuTitle != null) txtMenuTitle.setVisibility(View.GONE);
            if (recyclerMenuImages != null) recyclerMenuImages.setVisibility(View.GONE);
        }
        
        // Populate Gallery Photos
        if (restData.getGalleryData() != null && !restData.getGalleryData().isEmpty()) {
            galleryPhotoList.clear();
            galleryPhotoList.addAll(restData.getGalleryData());
            if (galleryPhotoAdapter != null) {
                galleryPhotoAdapter.updateData(galleryPhotoList);
            }
            if (txtPhotosTitle != null) {
                txtPhotosTitle.setVisibility(View.VISIBLE);
            }
            if (recyclerGalleryPhotos != null) {
                recyclerGalleryPhotos.setVisibility(View.VISIBLE);
            }
            Log.d(TAG, "Gallery photos loaded: " + galleryPhotoList.size());
        } else {
            Log.d(TAG, "No Gallery_Data from API");
            if (txtPhotosTitle != null) txtPhotosTitle.setVisibility(View.GONE);
            if (recyclerGalleryPhotos != null) recyclerGalleryPhotos.setVisibility(View.GONE);
        }
        
        // Populate Menu Items - first check direct Menuitem_Data, then Product_Data
        menuItemList.clear();
        if (restData.getMenuitemData() != null && !restData.getMenuitemData().isEmpty()) {
            // Direct Menuitem_Data in RestData
            menuItemList.addAll(restData.getMenuitemData());
            Log.d(TAG, "Menu items from direct Menuitem_Data: " + menuItemList.size());
        } else if (restData.getProductData() != null && !restData.getProductData().isEmpty()) {
            // Menuitem_Data nested inside Product_Data
            for (ProductDatum product : restData.getProductData()) {
                if (product.getMenuitemData() != null) {
                    menuItemList.addAll(product.getMenuitemData());
                }
            }
            Log.d(TAG, "Menu items from Product_Data: " + menuItemList.size());
        }
        
        if (!menuItemList.isEmpty()) {
            if (menuItemAdapter != null) {
                menuItemAdapter.updateData(menuItemList);
            }
            if (txtMenuItemsTitle != null) {
                txtMenuItemsTitle.setVisibility(View.VISIBLE);
            }
            if (recyclerMenuItems != null) {
                recyclerMenuItems.setVisibility(View.VISIBLE);
            }
        } else {
            Log.d(TAG, "No Menuitem_Data from API");
            if (txtMenuItemsTitle != null) txtMenuItemsTitle.setVisibility(View.GONE);
            if (recyclerMenuItems != null) recyclerMenuItems.setVisibility(View.GONE);
        }
        
        // Populate Special Offers
        if (restData.getOffersData() != null && !restData.getOffersData().isEmpty()) {
            specialOffersList.clear();
            specialOffersList.addAll(restData.getOffersData());
            if (specialOfferAdapter != null) {
                specialOfferAdapter.updateData(specialOffersList);
            }
            if (txtSpecialOffersTitle != null) {
                txtSpecialOffersTitle.setVisibility(View.VISIBLE);
            }
            if (recyclerSpecialOffers != null) {
                recyclerSpecialOffers.setVisibility(View.VISIBLE);
            }
            Log.d(TAG, "Special offers loaded: " + specialOffersList.size());
        } else {
            Log.d(TAG, "No Offers_Data from API");
            if (txtSpecialOffersTitle != null) txtSpecialOffersTitle.setVisibility(View.GONE);
            if (recyclerSpecialOffers != null) recyclerSpecialOffers.setVisibility(View.GONE);
        }
        
        // Setup default offers for "Offers for you" section
        // setupOffers();
    }
    
    private void loadDefaultData() {
        txtRestaurantName.setText(restaurantName);
        txtRating.setText("4.1");
        txtRatingCount.setText("6k Ratings");
        txtCuisineType.setText("4.1km • Tonk Road, Jaipur");
        txtAddress.setText("North Indian, Bakery | ₹700 for two");
        txtOpenStatus.setText("Open till 10:30 PM");
        
        // offers removed from layout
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
        
        LatLng restaurantLocation = new LatLng(restaurantLatitude, restaurantLongitude);
        mMap.addMarker(new MarkerOptions()
                .position(restaurantLocation)
                .title(restaurantName));
        
        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(restaurantLocation, 15f));
        
        mMap.getUiSettings().setZoomControlsEnabled(true);
        mMap.getUiSettings().setMapToolbarEnabled(true);
    }

    private void setupClickListeners() {
        imgBack.setOnClickListener(v -> finish());
        
        imgShare.setOnClickListener(v -> {
            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("text/plain");
            
            String shareText = "Check out " + txtRestaurantName.getText().toString() + "\n\n";
            shareText += "📍 Location: " + txtAddress.getText().toString() + "\n\n";
            shareText += "🗺️ Google Maps: https://www.google.com/maps?q=" + restaurantLatitude + "," + restaurantLongitude;
            
            shareIntent.putExtra(Intent.EXTRA_TEXT, shareText);
            startActivity(Intent.createChooser(shareIntent, "Share via"));
        });
        
        imgFavorite.setOnClickListener(v -> toggleFavorite());

        imgProfile.setOnClickListener(v -> {
            startActivity(new Intent(this, ProfileActivity.class));
        });
        
        btnDirection.setOnClickListener(v -> {
            Uri gmmIntentUri = Uri.parse("geo:" + restaurantLatitude + "," + restaurantLongitude + 
                    "?q=" + restaurantLatitude + "," + restaurantLongitude + "(" + restaurantName + ")");
            Intent mapIntent = new Intent(Intent.ACTION_VIEW, gmmIntentUri);
            mapIntent.setPackage("com.google.android.apps.maps");
            if (mapIntent.resolveActivity(getPackageManager()) != null) {
                startActivity(mapIntent);
            } else {
                Toast.makeText(this, "Google Maps not installed", Toast.LENGTH_SHORT).show();
            }
        });
        
        btnCall.setOnClickListener(v -> {
            String phoneNumber = restaurantMobile != null && !restaurantMobile.isEmpty() ? 
                    restaurantMobile : "+1234567890";
            Intent callIntent = new Intent(Intent.ACTION_DIAL);
            callIntent.setData(Uri.parse("tel:" + phoneNumber));
            startActivity(callIntent);
        });
        
        btnScanQr.setOnClickListener(v -> openQRScanner());
        
        btnBookTable.setOnClickListener(v -> {
            Intent intent = new Intent(this, BookTableActivity.class);
            intent.putExtra("restaurant_name", txtRestaurantName.getText().toString());
            intent.putExtra("rest_id", restaurantId);
            startActivity(intent);
        });
        
        btnPayBill.setOnClickListener(v -> {
            Toast.makeText(this, "Pay bill functionality coming soon", Toast.LENGTH_SHORT).show();
        });
    }

    

    private void openQRScanner() {
        ScanOptions options = new ScanOptions();
        options.setPrompt("Scan QR Code on your table");
        options.setBeepEnabled(true);
        options.setOrientationLocked(true);
        options.setCaptureActivity(com.journeyapps.barcodescanner.CaptureActivity.class);
        qrCodeLauncher.launch(options);
    }

    private void showQRResultDialog(String result) {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_qr_result, null);
        
        TextView txtQrResult = dialogView.findViewById(R.id.txt_qr_result);
        TextView btnOpen = dialogView.findViewById(R.id.btn_open);
        TextView btnCopy = dialogView.findViewById(R.id.btn_copy);
        ImageView btnClose = dialogView.findViewById(R.id.btn_close);
        
        txtQrResult.setText(result);
        
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setView(dialogView);
        AlertDialog dialog = builder.create();
        
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }
        
        btnOpen.setOnClickListener(v -> {
            try {
                Intent intent;
                if (result.startsWith("http://") || result.startsWith("https://")) {
                    intent = new Intent(Intent.ACTION_VIEW, Uri.parse(result));
                } else if (result.startsWith("tel:")) {
                    intent = new Intent(Intent.ACTION_DIAL, Uri.parse(result));
                } else if (result.startsWith("mailto:")) {
                    intent = new Intent(Intent.ACTION_SENDTO, Uri.parse(result));
                } else if (result.contains("@") && !result.contains(" ")) {
                    intent = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + result));
                } else {
                    intent = new Intent(Intent.ACTION_VIEW, Uri.parse(result));
                }
                startActivity(intent);
                dialog.dismiss();
            } catch (Exception e) {
                Toast.makeText(this, "Unable to open this content", Toast.LENGTH_SHORT).show();
            }
        });
        
        btnCopy.setOnClickListener(v -> {
            ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            ClipData clip = ClipData.newPlainText("QR Code Result", result);
            clipboard.setPrimaryClip(clip);
            Toast.makeText(this, "Copied to clipboard", Toast.LENGTH_SHORT).show();
            dialog.dismiss();
        });
        
        btnClose.setOnClickListener(v -> dialog.dismiss());
        
        dialog.show();
    }
    
    /**
     * Show fullscreen image viewer for gallery and menu images
     */
    private void showImageViewer(List<String> images, int position) {
        if (images == null || images.isEmpty()) {
            Toast.makeText(this, "No images available", Toast.LENGTH_SHORT).show();
            return;
        }
        
        Dialog dialog = new Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_image_viewer);
        
        Window window = dialog.getWindow();
        if (window != null) {
            window.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT);
        }
        
        ImageView imgFullView = dialog.findViewById(R.id.img_full_view);
        ImageView btnCloseViewer = dialog.findViewById(R.id.btn_close_viewer);
        TextView txtImageCounter = dialog.findViewById(R.id.txt_image_counter);
        
        final int[] currentPosition = {position};
        
        // Load initial image
        loadImageAtPosition(images, currentPosition[0], imgFullView, txtImageCounter);
        
        // Close button
        btnCloseViewer.setOnClickListener(v -> dialog.dismiss());
        
        // Swipe to change image (simple tap for now)
        imgFullView.setOnClickListener(v -> {
            currentPosition[0]++;
            if (currentPosition[0] >= images.size()) {
                currentPosition[0] = 0;
            }
            loadImageAtPosition(images, currentPosition[0], imgFullView, txtImageCounter);
        });
        
        dialog.show();
    }
    
    private void loadImageAtPosition(List<String> images, int position, ImageView imageView, TextView counter) {
        String imageUrl = images.get(position);
        if (!imageUrl.startsWith("http")) {
            imageUrl = APIClient.baseUrl + "/" + imageUrl;
        }
        
        Glide.with(this)
                .load(imageUrl)
                .placeholder(R.drawable.hotel_menu)
                .error(R.drawable.hotel_menu)
                .into(imageView);
        
        counter.setText((position + 1) + " / " + images.size());
    }
    
    /**
     * Toggle favorite status for this restaurant
     */
    private void toggleFavorite() {
        if (restaurantId == null || restaurantId.isEmpty()) {
            Toast.makeText(this, "Restaurant ID not available", Toast.LENGTH_SHORT).show();
            return;
        }
        
        try {
            String uid = "0";
            if (sessionManager.getUserDetails(SessionManager.user) != null) {
                uid = sessionManager.getUserDetails(SessionManager.user).getId();
            }
            
            if (uid.equals("0")) {
                Toast.makeText(this, "Please login to add favorites", Toast.LENGTH_SHORT).show();
                return;
            }
            
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("uid", uid);
            jsonObject.put("rid", restaurantId);
            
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
                            JsonObject result = response.body();
                            
                            String resultStatus = result.has("Result") ? result.get("Result").getAsString() : "false";
                            String message = result.has("ResponseMsg") ? result.get("ResponseMsg").getAsString() : "";
                            
                            if ("true".equalsIgnoreCase(resultStatus)) {
                                // Toggle the favorite status
                                isFavorite = (isFavorite == 1) ? 0 : 1;
                                updateFavoriteIcon();
                                
                                String toastMsg = (isFavorite == 1) ? 
                                        "Added to favorites" : "Removed from favorites";
                                Toast.makeText(DineInRestaurantDetailActivity.this, 
                                        toastMsg, Toast.LENGTH_SHORT).show();
                            } else {
                                Toast.makeText(DineInRestaurantDetailActivity.this, 
                                        message.isEmpty() ? "Failed to update favorite" : message, 
                                        Toast.LENGTH_SHORT).show();
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Error parsing favorite response: " + e.getMessage());
                            Toast.makeText(DineInRestaurantDetailActivity.this, 
                                    "Error updating favorite", Toast.LENGTH_SHORT).show();
                        }
                    }
                }
                
                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    Log.e(TAG, "Favorite API failed: " + t.getMessage());
                    Toast.makeText(DineInRestaurantDetailActivity.this, 
                            "Network error", Toast.LENGTH_SHORT).show();
                }
            });
            
        } catch (Exception e) {
            Log.e(TAG, "Error toggling favorite: " + e.getMessage());
            Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
    
    /**
     * Update favorite icon based on current status
     */
    private void updateFavoriteIcon() {
        if (imgFavorite != null) {
            if (isFavorite == 1) {
                imgFavorite.setImageResource(R.drawable.ic_favorite);
                imgFavorite.setImageTintList(ColorStateList.valueOf(
                        getResources().getColor(R.color.red, getTheme())));
            } else {
                imgFavorite.setImageResource(R.drawable.ic_favorite_border);
                imgFavorite.setImageTintList(ColorStateList.valueOf(
                        getResources().getColor(R.color.gray, getTheme())));
            }
        }
    }
}

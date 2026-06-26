package com.cscodetech.foodzippy.activity;

import static com.cscodetech.foodzippy.utiles.SessionManager.login;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.content.Context;
import android.content.Intent;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.graphics.Color;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.core.app.ActivityCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.databinding.ActivityHomeBinding;
import com.cscodetech.foodzippy.databinding.AddresssItem1Binding;
import com.cscodetech.foodzippy.fcm.FcmTokenHelper;
import com.cscodetech.foodzippy.fcm.FcmTokenSyncManager;
import com.cscodetech.foodzippy.fragment.AccountFragment;
import com.cscodetech.foodzippy.fragment.HomeFragment;
import com.cscodetech.foodzippy.model.Address;
import com.cscodetech.foodzippy.model.Home;
import com.cscodetech.foodzippy.model.MyAddress;
import com.cscodetech.foodzippy.model.User;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.retrofit.GetResult;
import com.cscodetech.foodzippy.utiles.CustPrograssbar;
import com.cscodetech.foodzippy.utiles.MyHelper;
import com.cscodetech.foodzippy.utiles.SessionManager; 
import com.cscodetech.foodzippy.utiles.Utility;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.tasks.Task;
import com.google.android.material.bottomnavigation.BottomNavigationItemView;
import com.google.android.material.bottomnavigation.BottomNavigationMenuView;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import org.json.JSONObject;
 
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class HomeActivity extends BaseActivity implements BottomNavigationView.OnNavigationItemSelectedListener, GetResult.MyListener {

    private static final int REQUEST_CODE_APP_PERMISSIONS = 101;
    private static final int REQUEST_CODE_AUTO_LOCATION = 102;
    private static final String AUTO_LOCATION_PLACEHOLDER = "Detecting your location...";
    private static final String KEY_LOCATION_SYNC_UID = "guest_home_location_sync_uid";

    private ActivityHomeBinding binding;
    SessionManager sessionManager;
    MyHelper myHelper;
    public static HomeActivity homeActivity;
    View cartBadge;
    CustPrograssbar custPrograssbar;
    User user;
    private String pendingAutoSaveUserId = "";

    public static HomeActivity getInstance() {
        return homeActivity;
    }

    @RequiresApi(api = Build.VERSION_CODES.M)
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // Configure edge-to-edge display (Swiggy-style)
        setupEdgeToEdgeDisplay();
        
        binding = ActivityHomeBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        custPrograssbar = new CustPrograssbar();
        homeActivity = this;

        cartBadge = LayoutInflater.from(this).inflate(R.layout.custom_cart_item_layout, binding.bottomNavigation, false);
        myHelper = new MyHelper(this);
        sessionManager = new SessionManager(this);
        user = sessionManager.getUserDetails("");
        binding.bottomNavigation.setOnNavigationItemSelectedListener(this);
        binding.bottomNavigation.post(() -> {
            tuneBottomNavigationLabels(binding.bottomNavigation);
            ensureFoodFragmentLoaded();
        });

        // Check if auto-detect location flag is set (from guest home)
        boolean autoDetectLocation = getIntent().getBooleanExtra("autoDetectLocation", false);
        
        if (autoDetectLocation) {
            // Auto-detect and set current location without showing map
            autoDetectCurrentLocation();
        } else {
            // Normal flow - check GPS and show location selector if needed
            LocationManager manager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
            if (!manager.isProviderEnabled(LocationManager.GPS_PROVIDER) && Utility.hasGPSDevice(this)) {
                if (sessionManager.getBooleanData(login)) {
                    getAddress();
                } else {
                    selectLocation(this, new ArrayList<>());
                }
            } else {
                if (!hasUsableSavedAddress()) {
                    autoDetectCurrentLocation();
                } else {
                    requestPermissions(new String[]{Manifest.permission.CALL_PHONE, Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION}, REQUEST_CODE_APP_PERMISSIONS);
                }
            }
        }

        // Always load Food tab after app startup so HomeFragment API runs on restart as well.
        binding.bottomNavigation.setSelectedItemId(R.id.menu_food);

        cartCounter();
        requestNotificationPermissionIfNeeded();
        syncFcmTokenFromHome();
        autoSaveCurrentLocationForDelivery();
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return;
        }

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED) {
            return;
        }

        ActivityCompat.requestPermissions(this,
                new String[]{Manifest.permission.POST_NOTIFICATIONS},
                202);
    }

    private void syncFcmTokenFromHome() {
        if (!sessionManager.getBooleanData(login)) {
            return;
        }

        FcmTokenHelper.getToken(this, new FcmTokenHelper.TokenCallback() {
            @Override
            public void onTokenSuccess(@NonNull String token) {
                FcmTokenSyncManager.syncTokenIfLoggedIn(getApplicationContext(), token);
            }

            @Override
            public void onTokenFailure(Exception exception) {
                Log.w("HomeActivity", "FCM token fetch failed on home", exception);
            }
        });
    }

    private void autoSaveCurrentLocationForDelivery() {
        if (!sessionManager.getBooleanData(login)) {
            return;
        }

        String userId = user != null && user.getId() != null ? user.getId().trim() : "";
        if (TextUtils.isEmpty(userId)) {
            return;
        }

        if (userId.equals(sessionManager.getStringData(KEY_LOCATION_SYNC_UID))) {
            return;
        }

        fetchAddressListBeforeAutoSave(userId);
    }

    private void fetchAddressListBeforeAutoSave(String userId) {
        try {
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("uid", userId);

            RequestBody bodyRequest = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
            APIClient.getInterface().addressList(bodyRequest).enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(@NonNull Call<JsonObject> call, @NonNull Response<JsonObject> response) {
                    if (!response.isSuccessful() || response.body() == null) {
                        queueOrRunAutoSaveWithCurrentLocation(userId);
                        return;
                    }

                    try {
                        Address addressResponse = new Gson().fromJson(response.body().toString(), Address.class);
                        List<MyAddress> addressList = addressResponse != null ? addressResponse.getAddressList() : null;

                        if (addressList != null && !addressList.isEmpty()) {
                            ensureSessionAddress(addressList.get(0));
                            markLocationSyncComplete(userId);
                            return;
                        }
                    } catch (Exception parseException) {
                        Log.w("HomeActivity", "Address list parse failed", parseException);
                    }

                    queueOrRunAutoSaveWithCurrentLocation(userId);
                }

                @Override
                public void onFailure(@NonNull Call<JsonObject> call, @NonNull Throwable throwable) {
                    Log.w("HomeActivity", "Address list fetch failed", throwable);
                    queueOrRunAutoSaveWithCurrentLocation(userId);
                }
            });
        } catch (Exception e) {
            Log.e("HomeActivity", "Unable to check address list before auto-save", e);
        }
    }

    private void ensureSessionAddress(MyAddress firstAddress) {
        if (firstAddress == null) {
            return;
        }

        MyAddress currentSessionAddress = sessionManager.getAddress();
        if (currentSessionAddress == null
                || TextUtils.isEmpty(currentSessionAddress.getAddress())
                || TextUtils.isEmpty(currentSessionAddress.getLatMap())
                || TextUtils.isEmpty(currentSessionAddress.getLongMap())) {
            sessionManager.setAddress(firstAddress);
        }
    }

    private void queueOrRunAutoSaveWithCurrentLocation(String userId) {
        if (TextUtils.isEmpty(userId)) {
            return;
        }

        if (hasLocationPermission()) {
            fetchCurrentLocationAndSave(userId);
        } else {
            pendingAutoSaveUserId = userId;
        }
    }

    private boolean hasLocationPermission() {
        return ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    private void fetchCurrentLocationAndSave(String userId) {
        if (TextUtils.isEmpty(userId) || !hasLocationPermission()) {
            return;
        }

        try {
            FusedLocationProviderClient fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
            fusedLocationClient.getLastLocation()
                    .addOnSuccessListener(this, location -> {
                        if (location == null) {
                            Log.w("HomeActivity", "Auto-save skipped: location unavailable");
                            return;
                        }
                        saveCurrentLocationToDeliveryAddress(userId, location);
                    })
                    .addOnFailureListener(e -> Log.w("HomeActivity", "Auto-save location fetch failed", e));
        } catch (Exception e) {
            Log.e("HomeActivity", "Unable to fetch current location for auto-save", e);
        }
    }

    private void saveCurrentLocationToDeliveryAddress(String userId, Location location) {
        String addressText = "Current Location";
        String apartmentText = "Auto Saved";

        try {
            Geocoder geocoder = new Geocoder(this, Locale.getDefault());
            List<android.location.Address> addresses = geocoder.getFromLocation(
                    location.getLatitude(),
                    location.getLongitude(),
                    1);

            if (addresses != null && !addresses.isEmpty()) {
                android.location.Address geocoderAddress = addresses.get(0);
                addressText = buildAddressText(geocoderAddress);
                apartmentText = firstNonEmpty(
                        geocoderAddress.getSubLocality(),
                        geocoderAddress.getLocality(),
                        geocoderAddress.getAdminArea(),
                        "Auto Saved");
            }
        } catch (Exception geocoderError) {
            Log.w("HomeActivity", "Reverse geocoding failed for auto-save", geocoderError);
        }

        postAutoSavedAddress(userId, location, addressText, apartmentText);
    }

    private void postAutoSavedAddress(String userId, Location location, String addressText, String apartmentText) {
        try {
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("uid", userId);
            jsonObject.put("address", addressText);
            jsonObject.put("houseno", "Current Location");
            jsonObject.put("apartment", apartmentText);
            jsonObject.put("type", "Home");
            jsonObject.put("lat_map", location.getLatitude());
            jsonObject.put("long_map", location.getLongitude());
            jsonObject.put("aid", "0");

            RequestBody bodyRequest = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
            APIClient.getInterface().addressAdd(bodyRequest).enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(@NonNull Call<JsonObject> call, @NonNull Response<JsonObject> response) {
                    if (!response.isSuccessful() || response.body() == null) {
                        Log.w("HomeActivity", "Auto-save address API failed with code: " + response.code());
                        return;
                    }

                    try {
                        Home saveResponse = new Gson().fromJson(response.body().toString(), Home.class);
                        if (saveResponse != null && "true".equalsIgnoreCase(saveResponse.getResult())) {
                            MyAddress savedAddress = new MyAddress();
                            savedAddress.setType("Current Location");
                            savedAddress.setHno("Current Location");
                            savedAddress.setLandmark(apartmentText);
                            savedAddress.setAddress(addressText);
                            savedAddress.setLatMap(String.valueOf(location.getLatitude()));
                            savedAddress.setLongMap(String.valueOf(location.getLongitude()));
                            sessionManager.setAddress(savedAddress);
                            markLocationSyncComplete(userId);
                            notifyAddressUpdated();
                        }
                    } catch (Exception parseException) {
                        Log.w("HomeActivity", "Auto-save response parse failed", parseException);
                    }
                }

                @Override
                public void onFailure(@NonNull Call<JsonObject> call, @NonNull Throwable throwable) {
                    Log.w("HomeActivity", "Auto-save address request failed", throwable);
                }
            });
        } catch (Exception e) {
            Log.e("HomeActivity", "Unable to post auto-saved location address", e);
        }
    }

    private void markLocationSyncComplete(String userId) {
        sessionManager.setStringData(KEY_LOCATION_SYNC_UID, userId);
    }

    private String buildAddressText(android.location.Address address) {
        if (address == null) {
            return "Current Location";
        }

        String line0 = address.getAddressLine(0);
        if (!TextUtils.isEmpty(line0)) {
            return line0.trim();
        }

        StringBuilder builder = new StringBuilder();
        appendAddressPart(builder, address.getSubLocality());
        appendAddressPart(builder, address.getLocality());
        appendAddressPart(builder, address.getAdminArea());
        return builder.length() > 0 ? builder.toString() : "Current Location";
    }

    private void appendAddressPart(StringBuilder builder, String part) {
        if (TextUtils.isEmpty(part)) {
            return;
        }

        if (builder.length() > 0) {
            builder.append(", ");
        }
        builder.append(part.trim());
    }

    private String firstNonEmpty(String... values) {
        if (values == null) {
            return "";
        }

        for (String value : values) {
            if (!TextUtils.isEmpty(value)) {
                return value.trim();
            }
        }

        return "";
    }

    /**
     * Configure edge-to-edge display with transparent status bar
     * Allows content to draw behind system UI (status bar + notch)
     */
    private void setupEdgeToEdgeDisplay() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // Android 11+ (API 30+): Modern edge-to-edge approach
            getWindow().setDecorFitsSystemWindows(false);
        } else {
            // Android 10 and below: Legacy approach
            WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        }
        
        // Make status bar fully transparent
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        
        // ✅ Disable status bar contrast enforcement (removes brown/grey overlay on Android 10+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            getWindow().setStatusBarContrastEnforced(false);
        }
        
        // Set status bar icons to WHITE (visible on dark/orange background)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            WindowInsetsControllerCompat windowInsetsController = 
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
            if (windowInsetsController != null) {
                windowInsetsController.setAppearanceLightStatusBars(false); // false = white icons
            }
        }
        
        // Handle camera cutout/notch areas (allow content in cutout area)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            WindowManager.LayoutParams layoutParams = getWindow().getAttributes();
            layoutParams.layoutInDisplayCutoutMode = 
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            getWindow().setAttributes(layoutParams);
        }
        
        // Additional flags for full immersive experience
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
    }

    public void isDevlopermode() {
        binding.lvlDmode.setVisibility(View.VISIBLE);
        binding.fragmentFrame.setVisibility(View.GONE);
        binding.bottomNavigation.setVisibility(View.GONE);
    }

    public void cartCounter() {
        
        int total = myHelper.getAllData().getCount();

        TextView txtItemt = cartBadge.findViewById(R.id.txt_itemt);

        if (total > 0) {
            txtItemt.setText(String.valueOf(total));
            cartBadge.setVisibility(View.VISIBLE);
        } else {
            cartBadge.setVisibility(View.GONE);
        }
    }

    public void callFragment(Fragment fragmentClass) {
        FragmentManager fragmentManager = getSupportFragmentManager();
        fragmentManager.beginTransaction().replace(R.id.fragment_frame, fragmentClass).addToBackStack("adds").commit();
    }

    BottomSheetDialog mBottomSheetDialog;

    public void selectLocation(Context context, List<MyAddress> list) {
        Activity activity = (Activity) context;
        mBottomSheetDialog = new BottomSheetDialog(activity);
        View sheetView = activity.getLayoutInflater().inflate(R.layout.cust_location_layout, null);
        Button button = sheetView.findViewById(R.id.btn_location);
        TextView txtTitle = sheetView.findViewById(R.id.txt_title);
        RecyclerView rvList = sheetView.findViewById(R.id.rv_list);

        if (sessionManager.getBooleanData(login)) {
            rvList.setLayoutManager(new LinearLayoutManager(this));
            rvList.setAdapter(new AdepterAddress(this, list));
        } else {
            rvList.setVisibility(View.GONE);
            txtTitle.setVisibility(View.GONE);
        }

        button.setOnClickListener(v -> {
            LocationManager manager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
            if (!manager.isProviderEnabled(LocationManager.GPS_PROVIDER) && Utility.hasGPSDevice(this)) {
                Utility.enableLoc(this);
                mBottomSheetDialog.cancel();
            }
        });

        mBottomSheetDialog.setContentView(sheetView);
        mBottomSheetDialog.setCancelable(false);
        mBottomSheetDialog.show();
    }

    private void getAddress() {
        custPrograssbar.prograssCreate(this);
        JSONObject jsonObject = new JSONObject();
        try {
            jsonObject.put("uid", user.getId());
        } catch (Exception e) {
            e.printStackTrace();
        }

        RequestBody bodyRequest = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
        Call<JsonObject> call = APIClient.getInterface().addressList(bodyRequest);
        GetResult getResult = new GetResult();
        getResult.setMyListener(this);
        getResult.callForLogin(call, "1");
    }

    @Override
    public boolean onNavigationItemSelected(MenuItem item) {
        int itemId = item.getItemId();
        if (itemId == R.id.menu_home) {
            // Navigate back to GuestHomeActivity
            startActivity(new Intent(this, GuestHomeActivity.class));
            finish();
            return true;
        } else if (itemId == R.id.menu_food) {
            callFragment(new HomeFragment());
            return true;
        } else if (itemId == R.id.menu_flash) {
            // Show Flash content inside the HomeActivity so the bottom tab remains visible
            callFragment(new com.cscodetech.foodzippy.fragment.FlashFragment());
            return true;
        } else if (itemId == R.id.menu_high_protein) {
            // High Protein - load fragment matching mock header
            callFragment(new com.cscodetech.foodzippy.fragment.HighProteinFragment());
            return true;
        } else if (itemId == R.id.menu_reorder) {
            callFragment(new com.cscodetech.foodzippy.fragment.ReorderFragment());
            return true;
        }
        return false;
    }


    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode == -1) {
            callFragment(new HomeFragment());
        }
    }

    @Override
    public void callback(JsonObject result, String callNo) {
        custPrograssbar.closePrograssBar();
        if (result == null) return;
        if ("1".equalsIgnoreCase(callNo)) {
            Address address = new Gson().fromJson(result.toString(), Address.class);
            if ("true".equalsIgnoreCase(address.getResult())) {
                selectLocation(this, address.getAddressList());
            }
        }
    }

    public class AdepterAddress extends RecyclerView.Adapter<AdepterAddress.BannerHolder> {
        private final Context context;
        private final List<MyAddress> listItems;

        public AdepterAddress(Context context, List<MyAddress> listItems) {
            this.context = context;
            this.listItems = listItems;
        }

        @NonNull
        @Override
        public BannerHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater inflater = LayoutInflater.from(context);
            AddresssItem1Binding binding = AddresssItem1Binding.inflate(inflater, parent, false);
            return new BannerHolder(binding);
        }

        @Override
        public void onBindViewHolder(@NonNull BannerHolder holder, int position) {
            MyAddress item = listItems.get(position);
            holder.binding.txtType.setText(item.getType());
            holder.binding.txtFulladdress.setText(item.getAddress());
            Glide.with(context).load(APIClient.baseUrl + "/" + item.getAddressImage()).into(holder.binding.imgBanner);

            holder.binding.lvlHome.setOnClickListener(v -> {
                sessionManager.setAddress(item);
                if (mBottomSheetDialog != null)
                    mBottomSheetDialog.cancel();
                binding.bottomNavigation.setSelectedItemId(R.id.menu_food);
            });
        }

        @Override
        public int getItemCount() {
            return listItems.size();
        }

        public class BannerHolder extends RecyclerView.ViewHolder {
            AddresssItem1Binding binding;

            public BannerHolder(@NonNull AddresssItem1Binding binding) {
                super(binding.getRoot());
                this.binding = binding;
            }
        }
    }

    @Override
    public void onBackPressed() {
        Fragment fragment = getSupportFragmentManager().findFragmentById(R.id.fragment_frame);
        if (!(fragment instanceof HomeFragment)) {
            // If not on HomeFragment, go back to HomeFragment
            binding.bottomNavigation.setSelectedItemId(R.id.menu_food);
        } else {
            // If on HomeFragment, navigate to GuestHomeActivity instead of closing app
            Intent intent = new Intent(this, GuestHomeActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
        }
    }
    
    /**
     * Hide bottom navigation with slide down animation
     */
    public void hideBottomNavigation() {
        if (binding.bottomNavigation.getVisibility() == View.VISIBLE) {
            binding.bottomNavigation.animate()
                .translationY(binding.bottomNavigation.getHeight())
                .setDuration(300)
                .start();
        }
    }
    
    /**
     * Show bottom navigation with slide up animation
     */
    public void showBottomNavigation() {
        if (binding.bottomNavigation.getTranslationY() != 0) {
            binding.bottomNavigation.animate()
                .translationY(0)
                .setDuration(300)
                .start();
        }
    }
    
    /**
     * Auto-detect current location and set it without showing map
     */
    private void autoDetectCurrentLocation() {
        // Create a default "Current Location" address with loading state
        MyAddress currentLocationAddress = new MyAddress();
        currentLocationAddress.setType("Current Location");
        currentLocationAddress.setAddress(AUTO_LOCATION_PLACEHOLDER);
        currentLocationAddress.setHno("");
        currentLocationAddress.setLandmark("");
        currentLocationAddress.setLatMap("26.9124"); // Default coordinates (Jaipur)
        currentLocationAddress.setLongMap("75.7873");
        
        // Save temporary loading state to session
        sessionManager.setAddress(currentLocationAddress);
        
        // Check if we have location permissions
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            // Permissions granted, get actual location
            fetchCurrentLocation();
        } else {
            // Request location permissions
            requestPermissions(new String[]{
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            }, REQUEST_CODE_AUTO_LOCATION);
        }
    }
    
    /**
     * Fetch current GPS location
     */
    private void fetchCurrentLocation() {
        try {
            FusedLocationProviderClient fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
            
            if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                Task<Location> locationTask = fusedLocationClient.getLastLocation();
                locationTask.addOnSuccessListener(this, location -> {
                    if (location != null) {
                        // Got location, now get address
                        double latitude = location.getLatitude();
                        double longitude = location.getLongitude();
                        
                        Log.d("HomeActivity", "Location detected: " + latitude + ", " + longitude);
                        
                        // Get address from coordinates
                        getAddressFromLocation(latitude, longitude);
                    } else {
                        // Location is null, use default
                        Log.d("HomeActivity", "Location is null, using default");
                        setDefaultLocation();
                    }
                });
                
                locationTask.addOnFailureListener(e -> {
                    Log.e("HomeActivity", "Failed to get location: " + e.getMessage());
                    setDefaultLocation();
                });
            } else {
                setDefaultLocation();
            }
        } catch (Exception e) {
            Log.e("HomeActivity", "Error fetching location: " + e.getMessage());
            setDefaultLocation();
        }
    }
    
    /**
     * Get address from latitude and longitude
     */
    private void getAddressFromLocation(double latitude, double longitude) {
        try {
            Geocoder geocoder = new Geocoder(this, Locale.getDefault());
            List<android.location.Address> addresses = geocoder.getFromLocation(latitude, longitude, 1);
            
            if (addresses != null && !addresses.isEmpty()) {
                android.location.Address address = addresses.get(0);
                
                // Create MyAddress object with real location data
                MyAddress currentLocationAddress = new MyAddress();
                currentLocationAddress.setType("Current Location");
                
                // Build address string
                StringBuilder addressString = new StringBuilder();
                if (address.getSubLocality() != null) {
                    addressString.append(address.getSubLocality());
                }
                if (address.getLocality() != null) {
                    if (addressString.length() > 0) addressString.append(", ");
                    addressString.append(address.getLocality());
                }
                if (address.getAdminArea() != null) {
                    if (addressString.length() > 0) addressString.append(", ");
                    addressString.append(address.getAdminArea());
                }
                if (address.getPostalCode() != null) {
                    if (addressString.length() > 0) addressString.append(" - ");
                    addressString.append(address.getPostalCode());
                }
                
                currentLocationAddress.setAddress(addressString.length() > 0 ? addressString.toString() : "Current Location");
                currentLocationAddress.setHno("");
                currentLocationAddress.setLandmark("");
                currentLocationAddress.setLatMap(String.valueOf(latitude));
                currentLocationAddress.setLongMap(String.valueOf(longitude));
                
                // Save to session
                sessionManager.setAddress(currentLocationAddress);
                notifyAddressUpdated();
                
                Log.d("HomeActivity", "Address set: " + addressString.toString());
            } else {
                // No address found, use coordinates
                setLocationWithCoordinates(latitude, longitude);
            }
        } catch (IOException e) {
            Log.e("HomeActivity", "Geocoder error: " + e.getMessage());
            setLocationWithCoordinates(latitude, longitude);
        }
    }
    
    /**
     * Set location with coordinates when address lookup fails
     */
    private void setLocationWithCoordinates(double latitude, double longitude) {
        MyAddress currentLocationAddress = new MyAddress();
        currentLocationAddress.setType("Current Location");
        currentLocationAddress.setAddress("Lat: " + String.format("%.4f", latitude) + ", Lng: " + String.format("%.4f", longitude));
        currentLocationAddress.setHno("");
        currentLocationAddress.setLandmark("");
        currentLocationAddress.setLatMap(String.valueOf(latitude));
        currentLocationAddress.setLongMap(String.valueOf(longitude));
        sessionManager.setAddress(currentLocationAddress);
        notifyAddressUpdated();
    }
    
    /**
     * Set default location when GPS fails
     */
    private void setDefaultLocation() {
        MyAddress defaultAddress = new MyAddress();
        defaultAddress.setType("Current Location");
        defaultAddress.setAddress("Jaipur, Rajasthan");
        defaultAddress.setHno("");
        defaultAddress.setLandmark("");
        defaultAddress.setLatMap("26.9124");
        defaultAddress.setLongMap("75.7873");
        sessionManager.setAddress(defaultAddress);
        notifyAddressUpdated();
        Log.d("HomeActivity", "Using default location: Jaipur");
    }

    private boolean hasUsableSavedAddress() {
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

    private void notifyAddressUpdated() {
        Utility.changeAddress = true;
        HomeFragment homeFragment = HomeFragment.getInstance();
        if (homeFragment != null && homeFragment.isAdded()) {
            runOnUiThread(homeFragment::refreshAddressFromSession);
        }
    }

    private void ensureFoodFragmentLoaded() {
        Fragment currentFragment = getSupportFragmentManager().findFragmentById(R.id.fragment_frame);
        if (currentFragment != null) {
            return;
        }

        getSupportFragmentManager().beginTransaction().replace(R.id.fragment_frame, new HomeFragment()).commitAllowingStateLoss();

        if (binding != null && binding.bottomNavigation != null) {
            binding.bottomNavigation.getMenu().findItem(R.id.menu_food).setChecked(true);
        }
    }

    private void tuneBottomNavigationLabels(@Nullable BottomNavigationView bottomNavigationView) {
        if (bottomNavigationView == null) {
            return;
        }

        View menuView = bottomNavigationView.getChildAt(0);
        if (!(menuView instanceof BottomNavigationMenuView)) {
            return;
        }

        BottomNavigationMenuView bottomMenuView = (BottomNavigationMenuView) menuView;
        for (int i = 0; i < bottomMenuView.getChildCount(); i++) {
            View child = bottomMenuView.getChildAt(i);
            if (!(child instanceof BottomNavigationItemView)) {
                continue;
            }

            BottomNavigationItemView itemView = (BottomNavigationItemView) child;
            applyTwoLineLabelStyleToItem(itemView);

            MenuItem menuItem = i < bottomNavigationView.getMenu().size()
                    ? bottomNavigationView.getMenu().getItem(i)
                    : null;
            if (menuItem != null && menuItem.getItemId() == R.id.menu_high_protein) {
                applySingleLineLabelStyleToItem(itemView);
            }
        }
    }

    private void applyTwoLineLabelStyleToItem(@NonNull View itemView) {
        List<TextView> labels = new ArrayList<>();
        collectLabelViews(itemView, labels);
        for (TextView label : labels) {
            applyTwoLineLabelStyle(label);
        }
    }

    private void applySingleLineLabelStyleToItem(@NonNull View itemView) {
        List<TextView> labels = new ArrayList<>();
        collectLabelViews(itemView, labels);
        for (TextView label : labels) {
            applySingleLineLabelStyle(label);
        }
    }

    private void collectLabelViews(@NonNull View view, @NonNull List<TextView> out) {
        if (view instanceof TextView) {
            out.add((TextView) view);
            return;
        }

        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                collectLabelViews(group.getChildAt(i), out);
            }
        }
    }

    private void applyTwoLineLabelStyle(@Nullable TextView labelView) {
        if (labelView == null) {
            return;
        }

        labelView.setSingleLine(false);
        labelView.setMaxLines(2);
        labelView.setEllipsize(null);
        labelView.setIncludeFontPadding(false);
        labelView.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
    }

    private void applySingleLineLabelStyle(@Nullable TextView labelView) {
        if (labelView == null) {
            return;
        }

        labelView.setSingleLine(true);
        labelView.setMaxLines(1);
        labelView.setEllipsize(TextUtils.TruncateAt.END);
        labelView.setIncludeFontPadding(false);
        labelView.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
    }
    
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == REQUEST_CODE_AUTO_LOCATION) {
            boolean fineGranted = ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
            boolean coarseGranted = ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;

            if (fineGranted || coarseGranted) {
                fetchCurrentLocation();
            } else if (!hasUsableSavedAddress()) {
                setDefaultLocation();
            }
        }

        if ((requestCode == REQUEST_CODE_APP_PERMISSIONS || requestCode == REQUEST_CODE_AUTO_LOCATION)
                && hasLocationPermission()
                && !TextUtils.isEmpty(pendingAutoSaveUserId)) {
            String userId = pendingAutoSaveUserId;
            pendingAutoSaveUserId = "";
            fetchCurrentLocationAndSave(userId);
        }
    }
}

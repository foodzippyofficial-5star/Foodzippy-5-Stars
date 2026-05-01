package com.cscodetech.foodzippy.activity;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.location.Geocoder;
import android.location.Location;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.MenuItem;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.fragment.app.Fragment;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.databinding.ActivityGuestHomeBinding;
import com.cscodetech.foodzippy.fcm.FcmTokenHelper;
import com.cscodetech.foodzippy.fcm.FcmTokenSyncManager;
import com.cscodetech.foodzippy.fragment.GuestHomeFragment;
import com.cscodetech.foodzippy.model.Address;
import com.cscodetech.foodzippy.model.Home;
import com.cscodetech.foodzippy.model.MyAddress;
import com.cscodetech.foodzippy.model.User;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import org.json.JSONObject;

import java.util.List;
import java.util.Locale;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class GuestHomeActivity extends AppCompatActivity {

    private static final String TAG = "GuestHomeActivity";
    private static final int REQUEST_CODE_LOCATION_AUTOSAVE = 203;
    private static final String KEY_LOCATION_SYNC_UID = "guest_home_location_sync_uid";

    private ActivityGuestHomeBinding binding;
    private SessionManager sessionManager;
    private String pendingAutoSaveUserId = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // ✅ Edge-to-edge (banner notch ke peeche jayega)
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);

        // ✅ Transparent status bar
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        
        // ✅ Disable status bar contrast enforcement (removes brown/grey overlay on Android 10+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            getWindow().setStatusBarContrastEnforced(false);
        }

        // ✅ Status bar icons WHITE
        new WindowInsetsControllerCompat(getWindow(), getWindow().getDecorView())
                .setAppearanceLightStatusBars(false);

        binding = ActivityGuestHomeBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        sessionManager = new SessionManager(this);

        // Set default selected tab first; listener is attached after initial state setup.
        binding.bottomNavigation.setSelectedItemId(R.id.nav_zippy);

        if (savedInstanceState == null) {
            loadFragment(new GuestHomeFragment());
        }

        // ✅ Setup bottom navigation
        binding.bottomNavigation.setOnItemSelectedListener(new BottomNavigationView.OnItemSelectedListener() {
            @Override
            public boolean onNavigationItemSelected(@NonNull MenuItem item) {
                Fragment fragment = null;
                int itemId = item.getItemId();

                if (itemId == R.id.nav_home) {
                    startActivity(new Intent(GuestHomeActivity.this, HomeActivity.class));
                    return true;
                } else if (itemId == R.id.nav_dine_in) {
                    startActivity(new Intent(GuestHomeActivity.this, DineInActivity.class));
                    return true;
                } else if (itemId == R.id.nav_zippy) {
                    Fragment current = getSupportFragmentManager().findFragmentById(R.id.fragment_container);
                    if (current instanceof GuestHomeFragment) {
                        return true;
                    }
                    fragment = new GuestHomeFragment();
                } else if (itemId == R.id.nav_takeaway) {
                    startActivity(new Intent(GuestHomeActivity.this, TakeawayActivity.class));
                    return true;
                }

                return loadFragment(fragment);
            }
        });

        requestNotificationPermissionIfNeeded();
        syncFcmTokenFromGuestHome();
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

    private void syncFcmTokenFromGuestHome() {
        if (!sessionManager.getBooleanData(SessionManager.login)) {
            return;
        }

        FcmTokenHelper.getToken(this, new FcmTokenHelper.TokenCallback() {
            @Override
            public void onTokenSuccess(@NonNull String token) {
                FcmTokenSyncManager.syncTokenIfLoggedIn(getApplicationContext(), token);
            }

            @Override
            public void onTokenFailure(Exception exception) {
                Log.w(TAG, "FCM token fetch failed on guest home", exception);
            }
        });
    }

    private void autoSaveCurrentLocationForDelivery() {
        if (!sessionManager.getBooleanData(SessionManager.login)) {
            return;
        }

        User loggedInUser = sessionManager.getUserDetails("");
        String userId = loggedInUser != null && loggedInUser.getId() != null
                ? loggedInUser.getId().trim()
                : "";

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

            RequestBody bodyRequest = RequestBody.create(
                    MediaType.parse("application/json"),
                    jsonObject.toString());

            APIClient.getInterface().addressList(bodyRequest).enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(@NonNull Call<JsonObject> call, @NonNull Response<JsonObject> response) {
                    if (!response.isSuccessful() || response.body() == null) {
                        requestLocationPermissionForAutoSave(userId);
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
                        Log.w(TAG, "Address list parse error", parseException);
                    }

                    requestLocationPermissionForAutoSave(userId);
                }

                @Override
                public void onFailure(@NonNull Call<JsonObject> call, @NonNull Throwable throwable) {
                    Log.w(TAG, "Address list fetch failed", throwable);
                    requestLocationPermissionForAutoSave(userId);
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "Unable to start delivery location auto-save", e);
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

    private void requestLocationPermissionForAutoSave(String userId) {
        if (hasLocationPermission()) {
            fetchCurrentLocationAndSave(userId);
            return;
        }

        pendingAutoSaveUserId = userId;
        ActivityCompat.requestPermissions(
                this,
                new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION},
                REQUEST_CODE_LOCATION_AUTOSAVE);
    }

    private boolean hasLocationPermission() {
        return ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    @SuppressLint("MissingPermission")
    private void fetchCurrentLocationAndSave(String userId) {
        if (TextUtils.isEmpty(userId) || !hasLocationPermission()) {
            return;
        }

        FusedLocationProviderClient locationClient = LocationServices.getFusedLocationProviderClient(this);
        locationClient.getLastLocation()
                .addOnSuccessListener(this, location -> {
                    if (location == null) {
                        Log.w(TAG, "Current location unavailable for auto-save");
                        return;
                    }
                    saveCurrentLocationToDeliveryAddress(userId, location);
                })
                .addOnFailureListener(e -> Log.w(TAG, "Failed to get current location for auto-save", e));
    }

    private void saveCurrentLocationToDeliveryAddress(String userId, Location location) {
        String addressText = "Current Location";
        String apartmentText = "Auto Saved";

        try {
            Geocoder geocoder = new Geocoder(this, Locale.getDefault());
            List<android.location.Address> geoAddresses = geocoder.getFromLocation(
                    location.getLatitude(),
                    location.getLongitude(),
                    1);

            if (geoAddresses != null && !geoAddresses.isEmpty()) {
                android.location.Address geoAddress = geoAddresses.get(0);
                addressText = buildAddressText(geoAddress);
                apartmentText = firstNonEmpty(
                        geoAddress.getSubLocality(),
                        geoAddress.getLocality(),
                        geoAddress.getAdminArea(),
                        "Auto Saved");
            }
        } catch (Exception geocoderError) {
            Log.w(TAG, "Reverse geocoding failed, using fallback location text", geocoderError);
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

            RequestBody bodyRequest = RequestBody.create(
                    MediaType.parse("application/json"),
                    jsonObject.toString());

            APIClient.getInterface().addressAdd(bodyRequest).enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(@NonNull Call<JsonObject> call, @NonNull Response<JsonObject> response) {
                    if (!response.isSuccessful() || response.body() == null) {
                        Log.w(TAG, "Auto-save address API failed with code: " + response.code());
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
                        }
                    } catch (Exception parseException) {
                        Log.w(TAG, "Auto-save response parse error", parseException);
                    }
                }

                @Override
                public void onFailure(@NonNull Call<JsonObject> call, @NonNull Throwable throwable) {
                    Log.w(TAG, "Auto-save address request failed", throwable);
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "Unable to post auto-saved location address", e);
        }
    }

    private void markLocationSyncComplete(String userId) {
        sessionManager.setStringData(KEY_LOCATION_SYNC_UID, userId);
    }

    private String buildAddressText(android.location.Address geoAddress) {
        if (geoAddress == null) {
            return "Current Location";
        }

        String line0 = geoAddress.getAddressLine(0);
        if (!TextUtils.isEmpty(line0)) {
            return line0.trim();
        }

        StringBuilder builder = new StringBuilder();
        appendPart(builder, geoAddress.getSubLocality());
        appendPart(builder, geoAddress.getLocality());
        appendPart(builder, geoAddress.getAdminArea());

        return builder.length() > 0 ? builder.toString() : "Current Location";
    }

    private void appendPart(StringBuilder builder, String value) {
        if (TextUtils.isEmpty(value)) {
            return;
        }

        if (builder.length() > 0) {
            builder.append(", ");
        }
        builder.append(value.trim());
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

    private boolean loadFragment(Fragment fragment) {
        if (fragment == null || isFinishing() || isDestroyed()) {
            return false;
        }

        try {
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragment_container, fragment)
                    .commitAllowingStateLoss();
            return true;
        } catch (Exception e) {
            Log.e(TAG, "Fragment load error: " + e.getMessage(), e);
            return false;
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // No-op: keep lifecycle stable and avoid redundant fragment transactions on resume.
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == REQUEST_CODE_LOCATION_AUTOSAVE) {
            String pendingUserId = pendingAutoSaveUserId;
            pendingAutoSaveUserId = "";

            if (hasLocationPermission() && !TextUtils.isEmpty(pendingUserId)) {
                fetchCurrentLocationAndSave(pendingUserId);
            }
        }
    }
}

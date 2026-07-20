package com.cscodetech.foodzippy.activity;


import com.cscodetech.foodzippy.databinding.ActivityMapBinding;
import static android.os.Build.VERSION.SDK_INT;
import static com.cscodetech.foodzippy.utiles.SessionManager.login;
import static com.cscodetech.foodzippy.utiles.Utility.newAddress;
import static com.google.android.gms.location.LocationServices.getFusedLocationProviderClient;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Criteria;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.AsyncTask;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.model.Home;
import com.cscodetech.foodzippy.model.MyAddress;
import com.cscodetech.foodzippy.model.User;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.retrofit.GetResult;
import com.cscodetech.foodzippy.utiles.CustPrograssbar;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.cscodetech.foodzippy.utiles.Utility;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationAvailability;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.tasks.Task;
import com.google.android.material.bottomsheet.BottomSheetDialog;

import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

import org.json.JSONArray;
import org.json.JSONException;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import pl.bclogic.pulsator4droid.library.PulsatorLayout;
import retrofit2.Call;

public class MapActivity extends BaseActivity implements OnMapReadyCallback, LocationListener, GetResult.MyListener {
    private ActivityMapBinding binding;
    private static final String TAG = "MapActivity";
    public static final String EXTRA_REQUIRE_SUGGESTION_SELECTION = "require_suggestion_selection";
    public static final String EXTRA_AUTO_OPEN_SEARCH = "auto_open_search";
    public static final String EXTRA_HIDE_SEARCH_BAR = "hide_search_bar";



    GoogleMap mMap;
    SessionManager sessionManager;
    CustPrograssbar custPrograssbar;
    User user;

    String userAddress = "";

    String userid = "0";
    String newuser = "user";
    String aid = "0";
    String atype = "Home";
    String hno = "";
    String landmark = "";
    String deepLinkAddress = "";


    double mLatitude = 0.0;
    double mLongitude = 0.0;

    double currentLatitude;
    double currentLongitude;
    FusedLocationProviderClient fusedLocationProviderClient;
    Bundle addressBundle;
    LocationCallback locationCallback;
    LocationRequest locationRequest;

    Marker marker;
    List<AsyncTask> filterTaskList = new ArrayList<>();
    private final OkHttpClient okHttpClient = new OkHttpClient();
    private boolean suppressAddressWatcher = false;
    private boolean requireSuggestionSelection = false;
    private boolean isSuggestionAddressSelected = false;
    private boolean isSuggestionPlaceLoading = false;
    private LatLng selectedSuggestionLatLng = null;
    boolean isZooming = false;

    private AutoCompleteTextView topSearchInput;
    private final List<PlaceSuggestion> topSearchPredictions = new ArrayList<>();
    private String topSearchPendingQuery = "";

    private SearchResultAdapter searchResultAdapter;
    private View searchOverlay;
    private TextView txtSearchLabel;
    private View cardSearchResults;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMapBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        custPrograssbar = new CustPrograssbar();
        sessionManager = new SessionManager(MapActivity.this);
        user = sessionManager.getUserDetails("");

        // no Places SDK needed — we call the REST API directly

        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager().findFragmentById(R.id.map);
        mapFragment.getMapAsync(this);
//        pulsator.start();
        custPrograssbar.prograssCreate(MapActivity.this);
        addressBundle = new Bundle();
        fusedLocationProviderClient = getFusedLocationProviderClient(this);
        getLocationRequest();
        showCurrentLocationOnMap();
        locationCallback = new LocationCallback() {
            @Override
            public void onLocationAvailability(LocationAvailability locationAvailability) {
            }

            @Override
            public void onLocationResult(LocationResult locationResult) {

                if (locationResult == null) {
                    return;
                }
                Log.e("lat", "-->" + locationResult.getLocations().get(0).getLatitude());
                Log.e("Lon", "-->" + locationResult.getLocations().get(0).getLongitude());
                //Location fetched, update listener can be removed
                fusedLocationProviderClient.removeLocationUpdates(locationCallback);
            }
        };


        Intent i = getIntent();
        if (i != null) {
            Bundle extras = i.getExtras();
            if (extras != null) {

                hno = getIntent().getStringExtra("hno");
                landmark = getIntent().getStringExtra("landmark");
                userid = getIntent().getStringExtra("userid");
                newuser = getIntent().getStringExtra("newuser");
                aid = getIntent().getStringExtra("aid");
                atype = getIntent().getStringExtra("atype");
                deepLinkAddress = getIntent().getStringExtra("deep_link_address");
                requireSuggestionSelection = getIntent().getBooleanExtra(EXTRA_REQUIRE_SUGGESTION_SELECTION, false);

                mLatitude = getIntent().getDoubleExtra("lat", 0);
                mLongitude = getIntent().getDoubleExtra("long", 0);

                if (hno == null) hno = "";
                if (landmark == null) landmark = "";
                if (userid == null) userid = "0";
                if (newuser == null) newuser = "user";
                if (aid == null) aid = "0";
                if (deepLinkAddress == null) deepLinkAddress = "";
                if (TextUtils.isEmpty(atype)) atype = "Home";

            }
        }
        if (savedInstanceState != null) {
            mLatitude = savedInstanceState.getDouble("latitude");
            mLongitude = savedInstanceState.getDouble("longitude");
            userAddress = savedInstanceState.getString("userAddress");
            currentLatitude = savedInstanceState.getDouble("currentLatitude");
            currentLongitude = savedInstanceState.getDouble("currentLongitude");
        }

        if (newAddress == 1) {
            requireSuggestionSelection = true;
        }

        configureAddressInputMode();
        configureTopSearchBar();

        binding.txtChange.setOnClickListener(v -> finish());

        binding.imgBack.setOnClickListener(v -> finish());

        binding.btnCurrentLocation.setOnClickListener(v -> showCurrentLocationOnMap());

        setupSearchOverlay();

        boolean autoOpenSearch = getIntent().getBooleanExtra(EXTRA_AUTO_OPEN_SEARCH, false);
        if (autoOpenSearch) {
            binding.getRoot().post(this::openSearchOverlay);
        }

        if (!TextUtils.isEmpty(deepLinkAddress)) {
            setAddressTextProgrammatically(deepLinkAddress);
            binding.btnLocation.setVisibility(View.VISIBLE);
        }

        binding.btnLocation.setOnClickListener(v -> {
            if (sessionManager.getBooleanData(login) && newAddress == 1) {
                if (!validateAddressSelectionBeforeSave()) {
                    return;
                }
                bottonAddressadd();
            } else {
                LatLng latLng = mMap.getCameraPosition().target;
                MyAddress myAddress = new MyAddress();
                myAddress.setLandmark(binding.txtSociety.getText().toString());
                myAddress.setAddress(binding.txtAddress.getText().toString());
                myAddress.setLatMap(String.valueOf(latLng.latitude));
                myAddress.setLongMap(String.valueOf(latLng.longitude));
                sessionManager.setAddress(myAddress);
                startActivity(new Intent(MapActivity.this, HomeActivity.class));
            }
        });
    }

    private void setupTopSearchBar() {
        topSearchInput = binding.searchLocationInput;
    }

    private void requestTopSearchSuggestions(String query) {
        if (TextUtils.isEmpty(query)) return;
        topSearchPendingQuery = query;

        String apiKey = getString(R.string.api_key);
        String encodedInput;
        try {
            encodedInput = java.net.URLEncoder.encode(query, "UTF-8");
        } catch (java.io.UnsupportedEncodingException e) {
            encodedInput = android.net.Uri.encode(query);
        }

        String url = "https://maps.googleapis.com/maps/api/place/autocomplete/json?input="
                + encodedInput + "&key=" + apiKey;

        Request request = new Request.Builder()
                .url(url)
                .get()
                .build();

        okHttpClient.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(@NonNull okhttp3.Call call, @NonNull IOException e) {
                Log.w(TAG, "Places autocomplete failed", e);
            }

            @Override
            public void onResponse(@NonNull okhttp3.Call call, @NonNull Response response) throws IOException {
                if (!TextUtils.equals(topSearchPendingQuery, query)) return;
                if (!response.isSuccessful()) {
                    String errorBody = response.body() != null ? response.body().string() : "";
                    Log.w(TAG, "Places autocomplete error " + response.code() + ": " + errorBody);
                    return;
                }
                // Parse on this background thread into a local list, then hand the finished
                // list to the UI thread. The shared list backing the adapter must only ever
                // be mutated on the main thread, otherwise the RecyclerView can crash with
                // "Inconsistency detected" or silently fail to render.
                final List<PlaceSuggestion> parsed = new ArrayList<>();
                try {
                    String body = response.body().string();
                    JSONObject json = new JSONObject(body);
                    String status = json.optString("status", "");
                    if (!"OK".equals(status) && !"ZERO_RESULTS".equals(status)) {
                        final String errMsg = json.optString("error_message", "");
                        Log.w(TAG, "Places autocomplete status " + status + ": " + errMsg);
                        runOnUiThread(() -> Toast.makeText(MapActivity.this,
                                "Location search error: " + status
                                        + (TextUtils.isEmpty(errMsg) ? "" : " – " + errMsg),
                                Toast.LENGTH_LONG).show());
                        return;
                    }
                    JSONArray predictions = json.optJSONArray("predictions");
                    if (predictions != null) {
                        for (int i = 0; i < predictions.length(); i++) {
                            JSONObject pred = predictions.getJSONObject(i);
                            String placeId = pred.optString("place_id");
                            String mainText = "";
                            String secondaryText = "";
                            JSONObject structured = pred.optJSONObject("structured_formatting");
                            if (structured != null) {
                                mainText = structured.optString("main_text", "");
                                secondaryText = structured.optString("secondary_text", "");
                            }
                            if (TextUtils.isEmpty(mainText)) {
                                mainText = pred.optString("description", "");
                            }
                            parsed.add(new PlaceSuggestion(placeId, mainText, secondaryText));
                        }
                    }
                } catch (JSONException e) {
                    Log.w(TAG, "Failed to parse autocomplete response", e);
                    return;
                }
                runOnUiThread(() -> {
                    // Ignore stale responses if the user has since typed something else.
                    if (!TextUtils.equals(topSearchPendingQuery, query)) return;
                    topSearchPredictions.clear();
                    topSearchPredictions.addAll(parsed);
                    updateSearchResultsRv();
                });
            }
        });
    }

    private void updateSearchResultsRv() {
        if (searchResultAdapter == null) return;
        searchResultAdapter.notifyDataSetChanged();
        boolean hasResults = !topSearchPredictions.isEmpty();
        if (txtSearchLabel != null) txtSearchLabel.setVisibility(hasResults ? View.VISIBLE : View.GONE);
        if (cardSearchResults != null) cardSearchResults.setVisibility(hasResults ? View.VISIBLE : View.GONE);
    }

    private void fetchSelectedPlaceAndMoveMap(String placeId) {
        if (TextUtils.isEmpty(placeId)) return;
        isSuggestionPlaceLoading = true;

        String apiKey = getString(R.string.api_key);
        String url = "https://maps.googleapis.com/maps/api/place/details/json?place_id="
                + placeId + "&fields=name,formatted_address,geometry&key=" + apiKey;

        Request request = new Request.Builder()
                .url(url)
                .get()
                .build();

        okHttpClient.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(@NonNull okhttp3.Call call, @NonNull IOException e) {
                runOnUiThread(() -> { isSuggestionPlaceLoading = false; clearSelectedSuggestion(); });
            }

            @Override
            public void onResponse(@NonNull okhttp3.Call call, @NonNull Response response) throws IOException {
                isSuggestionPlaceLoading = false;
                if (!response.isSuccessful()) {
                    String errorBody = response.body() != null ? response.body().string() : "";
                    Log.w(TAG, "Place details error " + response.code() + ": " + errorBody);
                    runOnUiThread(MapActivity.this::clearSelectedSuggestion);
                    return;
                }
                try {
                    JSONObject json = new JSONObject(response.body().string());
                    String status = json.optString("status", "");
                    if (!"OK".equals(status)) {
                        Log.w(TAG, "Place details status " + status + ": " + json.optString("error_message", ""));
                        runOnUiThread(MapActivity.this::clearSelectedSuggestion);
                        return;
                    }
                    JSONObject result = json.optJSONObject("result");
                    JSONObject geometry = result != null ? result.optJSONObject("geometry") : null;
                    JSONObject locationObj = geometry != null ? geometry.optJSONObject("location") : null;
                    double lat = locationObj != null ? locationObj.optDouble("lat", 0) : 0;
                    double lng = locationObj != null ? locationObj.optDouble("lng", 0) : 0;

                    String name = result != null ? result.optString("name", "") : "";
                    String address = result != null ? result.optString("formatted_address", "") : "";

                    LatLng latLng = (lat != 0 && lng != 0) ? new LatLng(lat, lng) : null;
                    runOnUiThread(() -> {
                        if (!TextUtils.isEmpty(name)) binding.txtSociety.setText(name);
                        setAddressTextProgrammatically(address);
                        if (latLng != null && mMap != null) {
                            selectedSuggestionLatLng = latLng;
                            isSuggestionAddressSelected = true;
                            mLatitude = latLng.latitude;
                            mLongitude = latLng.longitude;
                            mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(latLng, 16f));
                        } else {
                            clearSelectedSuggestion();
                        }
                        binding.btnLocation.setVisibility(View.VISIBLE);
                    });
                } catch (JSONException e) {
                    Log.w(TAG, "Failed to parse place details", e);
                    runOnUiThread(() -> clearSelectedSuggestion());
                }
            }
        });
    }

    private void setAddressTextProgrammatically(String addressText) {
        suppressAddressWatcher = true;
        binding.txtAddress.setText(addressText != null ? addressText : "");
        if (binding.txtAddress.getText() != null) {
            binding.txtAddress.setSelection(binding.txtAddress.getText().length());
        }
        suppressAddressWatcher = false;
    }

    private void clearSelectedSuggestion() {
        isSuggestionAddressSelected = false;
        selectedSuggestionLatLng = null;
    }

    private boolean validateAddressSelectionBeforeSave() {
        if (!requireSuggestionSelection) {
            return true;
        }

        if (isSuggestionPlaceLoading) {
            Toast.makeText(this, "Please wait while location details are loading", Toast.LENGTH_SHORT).show();
            return false;
        }

        if (!isSuggestionAddressSelected || selectedSuggestionLatLng == null) {
            Toast.makeText(this, "Please search and select a location from the search bar", Toast.LENGTH_SHORT).show();
            if (topSearchInput != null) {
                topSearchInput.requestFocus();
            }
            return false;
        }

        return true;
    }

    @Nullable
    private LatLng resolveLatLngForSave() {
        if (requireSuggestionSelection && isSuggestionAddressSelected && selectedSuggestionLatLng != null) {
            return selectedSuggestionLatLng;
        }

        if (mMap == null || mMap.getCameraPosition() == null) {
            return null;
        }

        return mMap.getCameraPosition().target;
    }

    private boolean isLatLngValid(LatLng latLng) {
        return latLng != null
                && latLng.latitude != 0.0
                && latLng.longitude != 0.0;
    }

    private void configureAddressInputMode() {
        binding.txtAddress.setEnabled(false);
        binding.txtAddress.setFocusable(false);
        binding.txtAddress.setFocusableInTouchMode(false);
        binding.txtAddress.setCursorVisible(false);
        binding.txtAddress.setLongClickable(false);
        binding.txtAddress.setTextIsSelectable(false);
    }

    private void configureTopSearchBar() {
        boolean hideSearchBar = getIntent().getBooleanExtra(EXTRA_HIDE_SEARCH_BAR, false);
        if (binding.topSearchBar != null) {
            binding.topSearchBar.setVisibility(hideSearchBar ? View.GONE : View.VISIBLE);
        }
        setupTopSearchBar();
    }

    private void getLocationRequest() {
        locationRequest = new LocationRequest();
        locationRequest.setInterval(10000);
        locationRequest.setFastestInterval(3000);
        locationRequest.setPriority(LocationRequest.PRIORITY_HIGH_ACCURACY);
    }

    @SuppressLint("MissingPermission")
    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mMap = googleMap;
        mMap.clear();
        mMap.setMapType(GoogleMap.MAP_TYPE_NORMAL);
        mMap.getUiSettings().setMapToolbarEnabled(false);
        if (mMap.isIndoorEnabled()) {
            mMap.setIndoorEnabled(false);
        }
        custPrograssbar.closePrograssBar();
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {

            return;
        }
        mMap.setOnCameraMoveListener(() -> mMap.clear());

        mMap.setOnMapClickListener(latLng -> {
            mMap.clear();
            mLatitude = latLng.latitude;
            mLongitude = latLng.longitude;
            Log.e("latlng", latLng + "");
            isZooming = true;
            Location location = null;
            onLocationChanged(location);
            getAddressByGeoCodingLatLng();

        });

        mMap.setOnMapLoadedCallback(new GoogleMap.OnMapLoadedCallback() {
            @Override
            public void onMapLoaded() {
                Log.e("TAG", mMap.getCameraPosition().target.toString());

            }
        });


        mMap.setOnCameraIdleListener(new GoogleMap.OnCameraIdleListener() {

            @SuppressLint("MissingPermission")
            @Override
            public void onCameraIdle() {

                LatLng latLng = mMap.getCameraPosition().target;
                Log.e("cc", "curr " + mMap.getCameraPosition().target);
                if (latLng != null && latLng.latitude != 0.0 && latLng.longitude != 0.0) {
                    mMap.clear();
                    GetAddressFromLatLng asyncTask = new GetAddressFromLatLng();
                    asyncTask.executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR, latLng.latitude, latLng.longitude);
                } else {
                    if (SDK_INT == Build.VERSION_CODES.R) {
                        LocationManager systemService = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
                        systemService.getCurrentLocation(LocationManager.NETWORK_PROVIDER, null, getMainExecutor(), (Consumer<Location>) (locationCallback -> {
                            Log.e("cc", "currLong: " + locationCallback.getLongitude());
                            LatLng latLng1 = new LatLng(locationCallback.getLatitude(), locationCallback.getLongitude());
                            GetAddressFromLatLng asyncTask = new GetAddressFromLatLng();
                            asyncTask.executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR, latLng1.latitude, latLng1.longitude);

                        }));
                    }

                }

            }


        });


        LocationManager locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);
        Criteria criteria = new Criteria();
        String provider = locationManager.getBestProvider(criteria, true);
        Location location = locationManager.getLastKnownLocation(provider);
        if (location != null && location.getLatitude() != 0.0 && location.getLongitude() != 0.0) {
            onLocationChanged(location);
        } else {
            LocationManager systemService = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
            if (SDK_INT == Build.VERSION_CODES.R) {
                systemService.getCurrentLocation(LocationManager.NETWORK_PROVIDER, null, getMainExecutor(), (Consumer<Location>) (locationCallback -> {
                    Log.e("cc", "currLong: " + locationCallback.getLongitude());
                    onLocationChanged(locationCallback);

                }));
                locationManager.requestLocationUpdates(provider, 20000, 0, this);
            } else {
                Task<Location> lastLocation = fusedLocationProviderClient.getLastLocation();
                lastLocation.addOnSuccessListener(this, location1 -> {
                    if (location1 != null) {
                        mMap.clear();

                        //Go to Current Location
                        mLatitude = location1.getLatitude();
                        mLongitude = location1.getLongitude();
                        onLocationChanged(location1);
                        filterTaskList.clear();
                        GetAddressFromLatLng asyncTask = new GetAddressFromLatLng();
                        filterTaskList.add(asyncTask);
                        asyncTask.executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR, mLatitude, mLongitude);

                    } else {
                        //Gps not enabled if loc is null
                        Utility.enableLoc(this);
                        Toast.makeText(this, "Location not Available", Toast.LENGTH_SHORT).show();

                    }
                });
            }
        }
    }

    @Override
    public void onLocationChanged(@NonNull Location location) {
        double latitude;
        double longitude;
        if (mLatitude != 0.0 && mLongitude != 0.0) {
            latitude = mLatitude;
            longitude = mLongitude;
        } else {
            latitude = location.getLatitude();
            longitude = location.getLongitude();
        }
        Log.e("test", "-->");
        LatLng sydney = new LatLng(latitude, longitude);
        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(sydney, 11));
        mMap.animateCamera(CameraUpdateFactory.zoomTo(14), 2000, null);
    }





    public void bottonAddressadd() {
        BottomSheetDialog mBottomSheetDialog = new BottomSheetDialog(this);
        View rootView = getLayoutInflater().inflate(R.layout.address_add, null);
        mBottomSheetDialog.setContentView(rootView);

        TextView txtSociety = rootView.findViewById(R.id.txt_society);
        TextView txtFullaadress = rootView.findViewById(R.id.txt_fullaadress);

        EditText edFlat = rootView.findViewById(R.id.ed_flat);
        EditText edAparment = rootView.findViewById(R.id.ed_aparment);
        TextView txtHome = rootView.findViewById(R.id.txt_home);
        TextView txtOffice = rootView.findViewById(R.id.txt_office);
        TextView txtAther = rootView.findViewById(R.id.txt_ather);
        TextView btnLocation = rootView.findViewById(R.id.btn_location);

        txtSociety.setText(this.binding.txtSociety.getText().toString());
        txtFullaadress.setText(this.binding.txtAddress.getText().toString());
        edFlat.setText(hno != null ? hno : "");
        edAparment.setText(landmark != null ? landmark : "");

        String selectedType = TextUtils.isEmpty(atype) ? "Home" : atype;
        if (selectedType.equalsIgnoreCase("Home")) {
            txtHome.performClick();
        } else if (selectedType.equalsIgnoreCase("Office")) {
            txtOffice.performClick();
        } else if (selectedType.equalsIgnoreCase("Other")) {
            txtAther.performClick();
        } else {
            txtHome.performClick();
        }

        txtHome.setOnClickListener(v -> {

            txtHome.setBackground(getResources().getDrawable(R.drawable.rounded_button));
            txtOffice.setBackground(getResources().getDrawable(R.drawable.box));
            txtAther.setBackground(getResources().getDrawable(R.drawable.box));
            txtAther.setTextColor(getResources().getColor(R.color.black));
            txtOffice.setTextColor(getResources().getColor(R.color.black));
            txtHome.setTextColor(getResources().getColor(R.color.white));
            atype = "Home";

        });
        txtOffice.setOnClickListener(v -> {
            txtOffice.setBackground(getResources().getDrawable(R.drawable.rounded_button));
            txtAther.setBackground(getResources().getDrawable(R.drawable.box));
            txtHome.setBackground(getResources().getDrawable(R.drawable.box));
            txtAther.setTextColor(getResources().getColor(R.color.black));
            txtHome.setTextColor(getResources().getColor(R.color.black));
            txtOffice.setTextColor(getResources().getColor(R.color.white));
            atype = "Office";
        });

        txtAther.setOnClickListener(v -> {
            txtAther.setBackground(getResources().getDrawable(R.drawable.rounded_button));
            txtHome.setBackground(getResources().getDrawable(R.drawable.box));
            txtOffice.setBackground(getResources().getDrawable(R.drawable.box));
            txtHome.setTextColor(getResources().getColor(R.color.black));
            txtOffice.setTextColor(getResources().getColor(R.color.black));
            txtAther.setTextColor(getResources().getColor(R.color.white));
            atype = "Other";
        });
        btnLocation.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (user == null || TextUtils.isEmpty(user.getId())) {
                    Toast.makeText(MapActivity.this, "Please login to save address", Toast.LENGTH_SHORT).show();
                    return;
                }

                if (TextUtils.isEmpty(edFlat.getText().toString())) {
                    edFlat.setError(getString(R.string.ehouse));
                    return;
                }

                if (TextUtils.isEmpty(edAparment.getText().toString())) {
                    edAparment.setError(getString(R.string.eapartment));
                    return;
                }

                LatLng latLng = resolveLatLngForSave();
                if (!isLatLngValid(latLng)) {
                    Toast.makeText(MapActivity.this, "Location not ready yet. Please try again.", Toast.LENGTH_SHORT).show();
                    return;
                }

                if (!Utility.internetChack()) {
                    Toast.makeText(MapActivity.this, "Please Check Your Internet Connection", Toast.LENGTH_SHORT).show();
                    return;
                }

                custPrograssbar.prograssCreate(MapActivity.this);
                JSONObject jsonObject = new JSONObject();
                try {

                    jsonObject.put("uid", user.getId());
                    jsonObject.put("address", txtFullaadress.getText().toString());
                    jsonObject.put("houseno", edFlat.getText().toString());
                    jsonObject.put("apartment", edAparment.getText().toString());
                    jsonObject.put("type", atype);
                    jsonObject.put("lat_map", latLng.latitude);
                    jsonObject.put("long_map", latLng.longitude);
                    jsonObject.put("aid", aid);

                } catch (Exception e) {
                    custPrograssbar.closePrograssBar();
                    Log.e(TAG, "Unable to build address payload", e);
                    Toast.makeText(MapActivity.this, "Unable to save address", Toast.LENGTH_SHORT).show();
                    return;
                }
                RequestBody bodyRequest = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
                Call<JsonObject> call = APIClient.getInterface().addressAdd(bodyRequest);
                GetResult getResult = new GetResult();
                getResult.setMyListener(MapActivity.this::callback);
                getResult.callForLogin(call, "1");

            }
        });

        mBottomSheetDialog.show();


    }


    @Override
    public void callback(JsonObject result, String callNo) {
        custPrograssbar.closePrograssBar();

        try {
            if (callNo.equalsIgnoreCase("1")) {
                if (result == null) {
                    Toast.makeText(this, "Unable to save address. Please check your internet.", Toast.LENGTH_SHORT).show();
                    return;
                }

                Gson gson = new Gson();
                Home home = gson.fromJson(result.toString(), Home.class);
                if (home != null && home.getResult() != null && home.getResult().equalsIgnoreCase("true")) {

                    finish();
                } else {
                    String message = (home != null && !TextUtils.isEmpty(home.getResponseMsg()))
                            ? home.getResponseMsg()
                            : "Unable to save address";
                    Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Address save callback failed", e);
            Toast.makeText(this, "Unable to save address", Toast.LENGTH_SHORT).show();
        }
    }

    private void showCurrentLocationOnMap() {

        if (checkAndRequestPermissions()) {
            @SuppressLint("MissingPermission")
            Task<Location> lastLocation = fusedLocationProviderClient.getLastLocation();
            lastLocation.addOnSuccessListener(this, location -> {
                if (location != null) {
                    mMap.clear();

                    //Go to Current Location
                    mLatitude = location.getLatitude();
                    mLongitude = location.getLongitude();


                    getAddressByGeoCodingLatLng();
                } else {
                    //Gps not enabled if loc is null
                    Utility.enableLoc(this);
                    Toast.makeText(this, "Location not Available", Toast.LENGTH_SHORT).show();

                }
            });
            lastLocation.addOnFailureListener(e -> {
                Log.e("eror-->", "" + e.toString());
                //If perm provided then gps not enabled
                Toast.makeText(this, "Location Not Availabe", Toast.LENGTH_SHORT).show();

            });

        }


    }

    private boolean checkAndRequestPermissions() {
        int locationPermission = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION);
        int coarsePermision = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION);
        List<String> listPermissionsNeeded = new ArrayList<>();

        if (locationPermission != PackageManager.PERMISSION_GRANTED) {
            listPermissionsNeeded.add(Manifest.permission.ACCESS_FINE_LOCATION);
        }
        if (coarsePermision != PackageManager.PERMISSION_GRANTED) {
            listPermissionsNeeded.add(Manifest.permission.ACCESS_COARSE_LOCATION);
        }

        if (!listPermissionsNeeded.isEmpty()) {
            ActivityCompat.requestPermissions(this, listPermissionsNeeded.toArray(new String[0]), 2);
            return false;
        }

        return true;

    }

    private void getAddressByGeoCodingLatLng() {

        //Get string address by geo coding from lat long
        if (mLatitude != 0 && mLongitude != 0) {

            if (Utility.popupWindow != null && Utility.popupWindow.isShowing()) {
                Utility.hideProgress();
            }

            Log.d("TAG", "getAddressByGeoCodingLatLng: START");
            //Cancel previous tasks and launch this one
            for (AsyncTask prevTask : filterTaskList) {
                prevTask.cancel(true);
            }

            filterTaskList.clear();
            GetAddressFromLatLng asyncTask = new GetAddressFromLatLng();
            filterTaskList.add(asyncTask);
            asyncTask.executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR, mLatitude, mLongitude);
        }
    }

    private class GetAddressFromLatLng extends AsyncTask<Double, Void, Bundle> {
        Double latitude;
        Double longitude;

        @Override
        protected void onPreExecute() {
            super.onPreExecute();
            Utility.showProgress(MapActivity.this);
        }

        @Override
        protected Bundle doInBackground(Double... doubles) {
            try {
                Utility.hideProgress();
                latitude = doubles[0];
                longitude = doubles[1];
                Geocoder geocoder;
                List<Address> addresses;
                geocoder = new Geocoder(MapActivity.this, Locale.getDefault());
                StringBuilder sb = new StringBuilder();

                //get location from lat long if address string is null
                addresses = geocoder.getFromLocation(latitude, longitude, 1);

                if (addresses != null && addresses.size() > 0) {

                    String address = addresses.get(0).getSubLocality();
                    if (address != null) {
                        addressBundle.putString("addressline2", address);

                    } else {
                        String address1 = addresses.get(0).getFeatureName();
                        addressBundle.putString("addressline2", address1);

                    }


                    String addline1 = addresses.get(0).getAddressLine(0);
                    if (addline1 != null)
                        sb.append(addline1).append(" ");


                    String city = addresses.get(0).getLocality();
                    if (city != null)
                        addressBundle.putString("city", city);
                    sb.append(city).append(" ");


                    String state = addresses.get(0).getAdminArea();
                    if (state != null)
                        addressBundle.putString("state", state);
                    sb.append(state).append(" ");


                    String country = addresses.get(0).getCountryName();
                    if (country != null)
                        addressBundle.putString("country", country);
                    sb.append(country).append(" ");

                    String postalCode = addresses.get(0).getPostalCode();
                    if (postalCode != null)
                        addressBundle.putString("postalcode", postalCode);
                    sb.append(postalCode).append(" ");

                    addressBundle.putString("fulladdress", sb.toString());

                    return addressBundle;
                } else {
                    return null;
                }
            } catch (IOException e) {
                e.printStackTrace();
                addressBundle.putBoolean("error", true);
                return addressBundle;

            }

        }


        @Override
        // setting address into different components
        protected void onPostExecute(Bundle userAddress) {
            super.onPostExecute(userAddress);

            if (userAddress == null) {
                Utility.hideProgress();
                return;
            }

            String address = userAddress.getString("fulladdress"); // If any additional address line present than only, check with max available address lines by getMaxAddressLineIndex()
            String knownName = userAddress.getString("addressline2");


            if (knownName != null) {
                binding.txtSociety.setText(knownName);
 
            }
            setAddressTextProgrammatically(address);

            binding.btnLocation.setVisibility(View.VISIBLE);


            Utility.hideProgress();

        }
    }

    @Override
    public void onBackPressed() {
        if (searchOverlay != null && searchOverlay.getVisibility() == View.VISIBLE) {
            closeSearchOverlay();
        } else {
            super.onBackPressed();
        }
    }

    private void setupSearchOverlay() {
        searchOverlay = binding.searchOverlay;
        txtSearchLabel = binding.txtSearchLabel;
        cardSearchResults = binding.cardSearchResults;

        RecyclerView rv = binding.rvSearchResults;
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.addItemDecoration(new DividerItemDecoration(this, DividerItemDecoration.VERTICAL));

        searchResultAdapter = new SearchResultAdapter();
        rv.setAdapter(searchResultAdapter);

        binding.topSearchBar.setOnClickListener(v -> openSearchOverlay());

        binding.btnBackSearch.setOnClickListener(v -> closeSearchOverlay());

        binding.btnClearSearch.setOnClickListener(v -> {
            binding.searchLocationInput.setText("");
            binding.btnClearSearch.setVisibility(View.GONE);
            topSearchPredictions.clear();
            updateSearchResultsRv();
        });

        binding.searchLocationInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                String query = s != null ? s.toString().trim() : "";
                binding.btnClearSearch.setVisibility(TextUtils.isEmpty(query) ? View.GONE : View.VISIBLE);
                if (TextUtils.isEmpty(query)) {
                    topSearchPredictions.clear();
                    updateSearchResultsRv();
                } else {
                    requestTopSearchSuggestions(query);
                }
            }
        });
    }

    private void openSearchOverlay() {
        if (searchOverlay == null) return;
        searchOverlay.setVisibility(View.VISIBLE);
        binding.searchLocationInput.requestFocus();
        android.view.inputmethod.InputMethodManager imm =
            (android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) imm.showSoftInput(binding.searchLocationInput, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT);
    }

    private void closeSearchOverlay() {
        if (searchOverlay == null) return;
        android.view.inputmethod.InputMethodManager imm =
            (android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(binding.searchLocationInput.getWindowToken(), 0);
        searchOverlay.setVisibility(View.GONE);
    }

    private static class PlaceSuggestion {
        final String placeId;
        final String primaryText;
        final String secondaryText;
        PlaceSuggestion(String placeId, String primaryText, String secondaryText) {
            this.placeId = placeId;
            this.primaryText = primaryText;
            this.secondaryText = secondaryText;
        }
    }

    private class SearchResultAdapter extends RecyclerView.Adapter<SearchResultAdapter.VH> {

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_location_suggestion, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            PlaceSuggestion prediction = topSearchPredictions.get(position);
            holder.txtName.setText(prediction.primaryText);
            holder.txtAddress.setText(prediction.secondaryText);
            holder.itemView.setOnClickListener(v -> {
                closeSearchOverlay();
                fetchSelectedPlaceAndMoveMap(prediction.placeId);
            });
        }

        @Override
        public int getItemCount() {
            return topSearchPredictions.size();
        }

        class VH extends RecyclerView.ViewHolder {
            TextView txtName, txtAddress;
            VH(@NonNull View itemView) {
                super(itemView);
                txtName = itemView.findViewById(R.id.txt_place_name);
                txtAddress = itemView.findViewById(R.id.txt_place_address);
            }
        }
    }
}
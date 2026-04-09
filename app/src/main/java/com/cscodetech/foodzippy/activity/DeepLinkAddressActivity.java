package com.cscodetech.foodzippy.activity;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.fragment.app.FragmentManager;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.model.Home;
import com.cscodetech.foodzippy.model.MyAddress;
import com.cscodetech.foodzippy.model.User;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.retrofit.GetResult;
import com.cscodetech.foodzippy.utiles.CustPrograssbar;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import org.json.JSONObject;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;

public class DeepLinkAddressActivity extends BaseActivity implements GetResult.MyListener {

    private EditText edAddress;
    private EditText edHouseNo;
    private EditText edApartment;
    private TextView txtHome;
    private TextView txtOffice;
    private TextView txtOther;
    private TextView txtCoordinates;
    private View mapPreviewContainer;
    private String selectedType = "Home";

    private SessionManager sessionManager;
    private CustPrograssbar custPrograssbar;
    private User user;

    private double latitude;
    private double longitude;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_deep_link_address);

        sessionManager = new SessionManager(this);
        custPrograssbar = new CustPrograssbar();
        user = sessionManager.getUserDetails("");

        edAddress = findViewById(R.id.ed_address);
        edHouseNo = findViewById(R.id.ed_house_no);
        edApartment = findViewById(R.id.ed_apartment);
        txtHome = findViewById(R.id.txt_home);
        txtOffice = findViewById(R.id.txt_office);
        txtOther = findViewById(R.id.txt_other);
        txtCoordinates = findViewById(R.id.txt_coordinates);
        mapPreviewContainer = findViewById(R.id.map_preview_container);

        findViewById(R.id.img_back).setOnClickListener(v -> finish());
        findViewById(R.id.btn_save_address).setOnClickListener(v -> saveAddressFromDeepLink());

        bindDeepLinkData();
        setupTypeSelection();
        initMapPreview();
    }

    private void initMapPreview() {
        if ((latitude == 0.0 && longitude == 0.0) || mapPreviewContainer == null) {
            if (mapPreviewContainer != null) {
                mapPreviewContainer.setVisibility(View.GONE);
            }
            return;
        }

        FragmentManager fragmentManager = getSupportFragmentManager();
        SupportMapFragment mapFragment = (SupportMapFragment) fragmentManager.findFragmentById(R.id.map_preview_container);
        if (mapFragment == null) {
            mapFragment = SupportMapFragment.newInstance();
            fragmentManager.beginTransaction()
                    .replace(R.id.map_preview_container, mapFragment)
                    .commitNowAllowingStateLoss();
        }

        mapFragment.getMapAsync(googleMap -> renderLocationOnMap(googleMap, latitude, longitude));
    }

    private void renderLocationOnMap(GoogleMap googleMap, double lat, double lng) {
        LatLng sharedLocation = new LatLng(lat, lng);
        googleMap.clear();
        googleMap.getUiSettings().setMapToolbarEnabled(false);
        googleMap.getUiSettings().setZoomControlsEnabled(false);
        googleMap.getUiSettings().setCompassEnabled(false);
        googleMap.addMarker(new MarkerOptions().position(sharedLocation).title("Shared Location"));
        googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(sharedLocation, 16f));
    }

    private void bindDeepLinkData() {
        Intent intent = getIntent();
        if (intent == null) {
            return;
        }

        latitude = intent.getDoubleExtra("lat", 0.0);
        longitude = intent.getDoubleExtra("long", 0.0);
        String deepLinkAddress = intent.getStringExtra("deep_link_address");

        if (!TextUtils.isEmpty(deepLinkAddress)) {
            edAddress.setText(deepLinkAddress.trim());
        }

        txtCoordinates.setText("Lat: " + latitude + "   Lng: " + longitude);
    }

    private void setupTypeSelection() {
        updateTypeSelection("Home");

        txtHome.setOnClickListener(v -> updateTypeSelection("Home"));
        txtOffice.setOnClickListener(v -> updateTypeSelection("Office"));
        txtOther.setOnClickListener(v -> updateTypeSelection("Other"));
    }

    private void updateTypeSelection(String type) {
        selectedType = type;

        txtHome.setBackgroundResource("Home".equalsIgnoreCase(type) ? R.drawable.rounded_button : R.drawable.box);
        txtOffice.setBackgroundResource("Office".equalsIgnoreCase(type) ? R.drawable.rounded_button : R.drawable.box);
        txtOther.setBackgroundResource("Other".equalsIgnoreCase(type) ? R.drawable.rounded_button : R.drawable.box);

        int selectedColor = getResources().getColor(R.color.white);
        int unselectedColor = getResources().getColor(R.color.black);

        txtHome.setTextColor("Home".equalsIgnoreCase(type) ? selectedColor : unselectedColor);
        txtOffice.setTextColor("Office".equalsIgnoreCase(type) ? selectedColor : unselectedColor);
        txtOther.setTextColor("Other".equalsIgnoreCase(type) ? selectedColor : unselectedColor);
    }

    private void saveAddressFromDeepLink() {
        if (user == null || TextUtils.isEmpty(user.getId())) {
            Toast.makeText(this, "Please login to save address", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, LoginActivity.class));
            return;
        }

        String addressText = edAddress.getText().toString().trim();
        String houseNo = edHouseNo.getText().toString().trim();
        String apartment = edApartment.getText().toString().trim();

        if (TextUtils.isEmpty(addressText)) {
            edAddress.setError("Address is required");
            return;
        }
        if (TextUtils.isEmpty(houseNo)) {
            edHouseNo.setError(getString(R.string.ehouse));
            return;
        }
        if (TextUtils.isEmpty(apartment)) {
            edApartment.setError(getString(R.string.eapartment));
            return;
        }
        if (latitude == 0.0 && longitude == 0.0) {
            Toast.makeText(this, "Invalid location from link", Toast.LENGTH_SHORT).show();
            return;
        }

        custPrograssbar.prograssCreate(this);

        try {
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("uid", user.getId());
            jsonObject.put("address", addressText);
            jsonObject.put("houseno", houseNo);
            jsonObject.put("apartment", apartment);
            jsonObject.put("type", selectedType);
            jsonObject.put("lat_map", latitude);
            jsonObject.put("long_map", longitude);
            jsonObject.put("aid", "0");

            RequestBody bodyRequest = RequestBody.create(
                    MediaType.parse("application/json"),
                    jsonObject.toString());
            Call<JsonObject> call = APIClient.getInterface().addressAdd(bodyRequest);
            GetResult getResult = new GetResult();
            getResult.setMyListener(this);
            getResult.callForLogin(call, "1");
        } catch (Exception e) {
            custPrograssbar.closePrograssBar();
            Log.e("DeepLinkAddress", "saveAddressFromDeepLink error", e);
            Toast.makeText(this, "Unable to save address", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void callback(JsonObject result, String callNo) {
        try {
            custPrograssbar.closePrograssBar();
            if ("1".equalsIgnoreCase(callNo)) {
                Home home = new Gson().fromJson(result.toString(), Home.class);
                if (home != null && "true".equalsIgnoreCase(home.getResult())) {
                    MyAddress savedAddress = new MyAddress();
                    savedAddress.setAddress(edAddress.getText().toString().trim());
                    savedAddress.setHno(edHouseNo.getText().toString().trim());
                    savedAddress.setLandmark(edApartment.getText().toString().trim());
                    savedAddress.setType(selectedType);
                    savedAddress.setLatMap(String.valueOf(latitude));
                    savedAddress.setLongMap(String.valueOf(longitude));
                    sessionManager.setAddress(savedAddress);

                    Toast.makeText(this, "Address saved successfully", Toast.LENGTH_SHORT).show();
                    startActivity(new Intent(this, DeliveryLocationActivity.class));
                    finish();
                } else {
                    String message = home != null ? home.getResponseMsg() : "Unable to save address";
                    Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
                }
            }
        } catch (Exception e) {
            Log.e("DeepLinkAddress", "callback error", e);
            Toast.makeText(this, "Something went wrong", Toast.LENGTH_SHORT).show();
        }
    }
}

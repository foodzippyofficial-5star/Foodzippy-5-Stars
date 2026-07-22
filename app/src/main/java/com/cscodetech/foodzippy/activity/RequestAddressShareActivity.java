package com.cscodetech.foodzippy.activity;

import android.annotation.SuppressLint;
import android.content.ClipData;
import android.content.Intent;
import android.location.Geocoder;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;
import androidx.fragment.app.FragmentManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cscodetech.foodzippy.R;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.libraries.places.api.Places;
import com.google.android.libraries.places.api.model.AutocompletePrediction;
import com.google.android.libraries.places.api.model.AutocompleteSessionToken;
import com.google.android.libraries.places.api.model.Place;
import com.google.android.libraries.places.api.net.FetchPlaceRequest;
import com.google.android.libraries.places.api.net.FindAutocompletePredictionsRequest;
import com.google.android.libraries.places.api.net.PlacesClient;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public class RequestAddressShareActivity extends BaseActivity {

    private static final String TAG = "RequestAddressShare";
    private static final String LOCATION_SHARE_BASE_URL = "https://foodzippy-java-2025.web.app/location";

    private TextView txtCoordinates;
    private EditText edtAddress;
    private EditText edtLat;
    private EditText edtLng;
    private Button btnShareCurrentLocation;
    private RecyclerView recyclerAddressSuggestions;

    private PlacesClient placesClient;
    private AutocompleteSessionToken autocompleteSessionToken;
    private final List<AutocompletePrediction> suggestionList = new ArrayList<>();
    private AddressSuggestionAdapter suggestionAdapter;
    private boolean isAddressSelectionInProgress = false;

    @Nullable
    private GoogleMap googleMap;
    private int lastCameraMoveReason = -1;
    private boolean isSyncingFieldsFromMap = false;

    @Nullable
    private Location currentLocation;

    private String requesterUserId = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_request_address_share);

        txtCoordinates = findViewById(R.id.txt_coordinates);
        edtAddress = findViewById(R.id.edt_address);
        edtLat = findViewById(R.id.edt_lat);
        edtLng = findViewById(R.id.edt_lng);
        btnShareCurrentLocation = findViewById(R.id.btn_share_current_location);
        recyclerAddressSuggestions = findViewById(R.id.recycler_address_suggestions);

        initPlacesClient();
        setupAddressSuggestionsList();
        setupAddressSearch();

        if (getIntent() != null) {
            requesterUserId = getIntent().getStringExtra("from_user_id");
            if (requesterUserId == null) {
                requesterUserId = "";
            }
        }

        findViewById(R.id.img_back).setOnClickListener(v -> finish());

        setupCoordinateEditors();

        btnShareCurrentLocation.setOnClickListener(v -> {
            shareEditedAddress();
        });

        fetchCurrentLocation();
    }

    private void initPlacesClient() {
        if (!Places.isInitialized()) {
            Places.initialize(getApplicationContext(), getString(R.string.api_key));
        }
        placesClient = Places.createClient(this);
        autocompleteSessionToken = AutocompleteSessionToken.newInstance();
    }

    private void setupAddressSuggestionsList() {
        if (recyclerAddressSuggestions == null) return;

        recyclerAddressSuggestions.setLayoutManager(new LinearLayoutManager(this));
        suggestionAdapter = new AddressSuggestionAdapter(suggestionList, prediction -> {
            isAddressSelectionInProgress = true;
            edtAddress.setText(prediction.getFullText(null).toString());
            edtAddress.setSelection(edtAddress.getText().length());
            isAddressSelectionInProgress = false;
            clearAddressSuggestions();
            fetchSelectedPlaceDetails(prediction.getPlaceId());
        });
        recyclerAddressSuggestions.setAdapter(suggestionAdapter);
    }

    private void setupAddressSearch() {
        if (edtAddress == null) return;

        edtAddress.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                // No-op
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (isAddressSelectionInProgress) {
                    return;
                }

                String query = s != null ? s.toString().trim() : "";
                if (query.length() < 2) {
                    clearAddressSuggestions();
                    return;
                }
                fetchAddressPredictions(query);
            }

            @Override
            public void afterTextChanged(Editable s) {
                // No-op
            }
        });
    }

    private void fetchAddressPredictions(String query) {
        if (placesClient == null || autocompleteSessionToken == null) return;

        FindAutocompletePredictionsRequest request = FindAutocompletePredictionsRequest.builder()
                .setSessionToken(autocompleteSessionToken)
                .setQuery(query)
                .build();

        placesClient.findAutocompletePredictions(request)
                .addOnSuccessListener(response -> {
                    suggestionList.clear();
                    suggestionList.addAll(response.getAutocompletePredictions());
                    suggestionAdapter.notifyDataSetChanged();
                    recyclerAddressSuggestions.setVisibility(suggestionList.isEmpty() ? View.GONE : View.VISIBLE);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Autocomplete prediction failed", e);
                    clearAddressSuggestions();
                });
    }

    private void fetchSelectedPlaceDetails(String placeId) {
        if (placesClient == null || placeId == null || placeId.isEmpty()) return;

        FetchPlaceRequest request = FetchPlaceRequest.builder(
                placeId,
                Arrays.asList(Place.Field.ID, Place.Field.ADDRESS, Place.Field.LAT_LNG)
        ).setSessionToken(autocompleteSessionToken).build();

        placesClient.fetchPlace(request)
                .addOnSuccessListener(response -> {
                    Place place = response.getPlace();

                    if (!TextUtils.isEmpty(place.getAddress())) {
                        isAddressSelectionInProgress = true;
                        edtAddress.setText(place.getAddress());
                        edtAddress.setSelection(edtAddress.getText().length());
                        isAddressSelectionInProgress = false;
                    }

                    LatLng latLng = place.getLatLng();
                    if (latLng != null) {
                        setCoordinateEditors(latLng.latitude, latLng.longitude);
                        txtCoordinates.setText("Lat: " + latLng.latitude + "   Lng: " + latLng.longitude);
                        initMapPreview(latLng.latitude, latLng.longitude);
                    }

                    autocompleteSessionToken = AutocompleteSessionToken.newInstance();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Fetch place details failed", e);
                    Toast.makeText(this, "Unable to fetch selected location", Toast.LENGTH_SHORT).show();
                });
    }

    private void clearAddressSuggestions() {
        suggestionList.clear();
        if (suggestionAdapter != null) {
            suggestionAdapter.notifyDataSetChanged();
        }
        if (recyclerAddressSuggestions != null) {
            recyclerAddressSuggestions.setVisibility(View.GONE);
        }
    }

    @SuppressLint("MissingPermission")
    private void fetchCurrentLocation() {
        FusedLocationProviderClient client = LocationServices.getFusedLocationProviderClient(this);
        client.getLastLocation()
                .addOnSuccessListener(this, location -> {
                    if (location == null) {
                        txtCoordinates.setText("Unable to fetch current location");
                        return;
                    }
                    currentLocation = location;
                    setCoordinateEditors(location.getLatitude(), location.getLongitude());
                    String currentAddress = getAddressFromCoordinates(location.getLatitude(), location.getLongitude());
                    if (!TextUtils.isEmpty(currentAddress) && edtAddress != null) {
                        isAddressSelectionInProgress = true;
                        edtAddress.setText(currentAddress);
                        edtAddress.setSelection(edtAddress.getText().length());
                        isAddressSelectionInProgress = false;
                    }
                    txtCoordinates.setText("Lat: " + location.getLatitude() + "   Lng: " + location.getLongitude());
                    initMapPreview(location.getLatitude(), location.getLongitude());
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Location fetch failed", e);
                    txtCoordinates.setText("Unable to fetch current location");
                });
    }

    private void setupCoordinateEditors() {
        TextWatcher coordinateWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                // No-op
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (isSyncingFieldsFromMap) {
                    return;
                }
                updateMapFromEditors();
            }

            @Override
            public void afterTextChanged(Editable s) {
                // No-op
            }
        };

        if (edtLat != null) {
            edtLat.addTextChangedListener(coordinateWatcher);
        }
        if (edtLng != null) {
            edtLng.addTextChangedListener(coordinateWatcher);
        }
    }

    private void setCoordinateEditors(double lat, double lng) {
        if (edtLat != null) {
            edtLat.setText(String.valueOf(lat));
        }
        if (edtLng != null) {
            edtLng.setText(String.valueOf(lng));
        }
    }

    private void updateMapFromEditors() {
        Double latValue = parseCoordinate(edtLat != null ? edtLat.getText().toString() : "");
        Double lngValue = parseCoordinate(edtLng != null ? edtLng.getText().toString() : "");

        if (latValue == null || lngValue == null) {
            return;
        }

        txtCoordinates.setText("Lat: " + latValue + "   Lng: " + lngValue);
        initMapPreview(latValue, lngValue);
    }

    private void initMapPreview(double lat, double lng) {
        FragmentManager fragmentManager = getSupportFragmentManager();
        SupportMapFragment mapFragment = (SupportMapFragment) fragmentManager.findFragmentById(R.id.map_preview_container);
        if (mapFragment == null) {
            mapFragment = SupportMapFragment.newInstance();
            fragmentManager.beginTransaction()
                    .replace(R.id.map_preview_container, mapFragment)
                    .commitNowAllowingStateLoss();
        }

        mapFragment.getMapAsync(map -> {
            boolean isFirstSetup = googleMap == null;
            googleMap = map;
            if (isFirstSetup) {
                setupMapDefaults(map);
            }
            moveMapCamera(lat, lng);

            View centerMarker = findViewById(R.id.img_map_center_marker);
            if (centerMarker != null) {
                centerMarker.bringToFront();
            }
        });
    }

    private void setupMapDefaults(GoogleMap map) {
        map.getUiSettings().setMapToolbarEnabled(false);
        map.getUiSettings().setZoomControlsEnabled(false);
        map.getUiSettings().setCompassEnabled(false);

        // The pin is a fixed overlay in the center of the view; only react when the
        // USER drags/zooms the map, not when we move the camera programmatically,
        // otherwise updating the fields would re-trigger a camera move in a loop.
        map.setOnCameraMoveStartedListener(reason -> lastCameraMoveReason = reason);

        map.setOnCameraIdleListener(() -> {
            if (lastCameraMoveReason != GoogleMap.OnCameraMoveStartedListener.REASON_GESTURE) {
                return;
            }
            LatLng target = map.getCameraPosition().target;
            if (target != null) {
                handleMapCenterChanged(target.latitude, target.longitude);
            }
        });
    }

    private void moveMapCamera(double lat, double lng) {
        if (googleMap == null) return;
        googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(new LatLng(lat, lng), 16f));
    }

    private void handleMapCenterChanged(double lat, double lng) {
        isSyncingFieldsFromMap = true;
        setCoordinateEditors(lat, lng);
        if (txtCoordinates != null) {
            txtCoordinates.setText("Lat: " + lat + "   Lng: " + lng);
        }
        isSyncingFieldsFromMap = false;

        new Thread(() -> {
            String addressFromMap = getAddressFromCoordinates(lat, lng);
            runOnUiThread(() -> {
                if (!TextUtils.isEmpty(addressFromMap) && edtAddress != null) {
                    isAddressSelectionInProgress = true;
                    edtAddress.setText(addressFromMap);
                    edtAddress.setSelection(edtAddress.getText().length());
                    isAddressSelectionInProgress = false;
                }
                clearAddressSuggestions();
            });
        }).start();
    }

    private void shareEditedAddress() {
        Double editedLat = parseCoordinate(edtLat != null ? edtLat.getText().toString() : "");
        Double editedLng = parseCoordinate(edtLng != null ? edtLng.getText().toString() : "");

        if (editedLat == null || editedLng == null) {
            Toast.makeText(this, "Please enter valid latitude and longitude", Toast.LENGTH_SHORT).show();
            return;
        }

        String lat = String.valueOf(editedLat);
        String lng = String.valueOf(editedLng);
        String addressText = edtAddress != null ? edtAddress.getText().toString().trim() : "";

        if (TextUtils.isEmpty(addressText)) {
            addressText = getAddressFromCoordinates(editedLat, editedLng);
        }

        StringBuilder deepLinkBuilder = new StringBuilder(LOCATION_SHARE_BASE_URL)
                .append("?lat=").append(Uri.encode(lat))
                .append("&lng=").append(Uri.encode(lng));

        if (!TextUtils.isEmpty(addressText)) {
            deepLinkBuilder.append("&address=").append(Uri.encode(addressText));
        }

        if (!TextUtils.isEmpty(requesterUserId)) {
            deepLinkBuilder.append("&to=").append(Uri.encode(requesterUserId));
        }

        String deepLink = deepLinkBuilder.toString();

        String shareText = "Shared delivery location"
                + "\n\nOpen in Foodzippy:"
                + "\n" + deepLink
                + "\n\nOpen in Maps:"
                + "\nhttps://www.google.com/maps/search/?api=1&query=" + lat + "," + lng;

        shareTextWithLogoViaWhatsApp(shareText);
    }

    @Nullable
    private Double parseCoordinate(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }

        try {
            return Double.parseDouble(value.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private String getAddressFromCoordinates(double lat, double lng) {
        try {
            Geocoder geocoder = new Geocoder(this, Locale.getDefault());
            List<android.location.Address> addresses = geocoder.getFromLocation(lat, lng, 1);
            if (addresses != null && !addresses.isEmpty() && addresses.get(0) != null) {
                String line = addresses.get(0).getAddressLine(0);
                if (!TextUtils.isEmpty(line)) {
                    return line.trim();
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "Reverse geocode failed", e);
        }
        return "";
    }

    private void shareTextWithLogoViaWhatsApp(String shareText) {
        Uri logoUri = getLogoImageUri();

        Intent whatsappIntent = new Intent(Intent.ACTION_SEND);
        whatsappIntent.setPackage("com.whatsapp");
        whatsappIntent.putExtra(Intent.EXTRA_TEXT, shareText);

        if (logoUri != null) {
            whatsappIntent.setType("image/png");
            whatsappIntent.putExtra(Intent.EXTRA_STREAM, logoUri);
            whatsappIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            whatsappIntent.setClipData(ClipData.newUri(getContentResolver(), "Foodzippy Logo", logoUri));
        } else {
            whatsappIntent.setType("text/plain");
        }

        try {
            startActivity(whatsappIntent);
        } catch (android.content.ActivityNotFoundException ex) {
            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.putExtra(Intent.EXTRA_TEXT, shareText);
            if (logoUri != null) {
                shareIntent.setType("image/png");
                shareIntent.putExtra(Intent.EXTRA_STREAM, logoUri);
                shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                shareIntent.setClipData(ClipData.newUri(getContentResolver(), "Foodzippy Logo", logoUri));
            } else {
                shareIntent.setType("text/plain");
            }
            startActivity(Intent.createChooser(shareIntent, "Share Address via"));
        }
    }

    @Nullable
    private Uri getLogoImageUri() {
        File cacheDir = new File(getCacheDir(), "shared");
        if (!cacheDir.exists() && !cacheDir.mkdirs()) {
            return null;
        }

        File imageFile = new File(cacheDir, "logo.png");
        try (InputStream inputStream = getResources().openRawResource(R.drawable.logo);
             OutputStream outputStream = new FileOutputStream(imageFile)) {
            byte[] buffer = new byte[8 * 1024];
            int bytesRead;
            while ((bytesRead = inputStream.read(buffer)) != -1) {
                outputStream.write(buffer, 0, bytesRead);
            }
            outputStream.flush();
            return FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", imageFile);
        } catch (IOException e) {
            Log.e(TAG, "Unable to prepare logo for sharing", e);
            return null;
        }
    }

    private interface OnAddressSuggestionClickListener {
        void onAddressSuggestionClick(AutocompletePrediction prediction);
    }

    private static class AddressSuggestionAdapter extends RecyclerView.Adapter<AddressSuggestionAdapter.SuggestionViewHolder> {
        private final List<AutocompletePrediction> items;
        private final OnAddressSuggestionClickListener listener;

        AddressSuggestionAdapter(List<AutocompletePrediction> items, OnAddressSuggestionClickListener listener) {
            this.items = items;
            this.listener = listener;
        }

        @Override
        public SuggestionViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_address_suggestion, parent, false);
            return new SuggestionViewHolder(view);
        }

        @Override
        public void onBindViewHolder(SuggestionViewHolder holder, int position) {
            AutocompletePrediction prediction = items.get(position);
            holder.txtPrimaryAddress.setText(prediction.getPrimaryText(null));
            holder.txtSecondaryAddress.setText(prediction.getSecondaryText(null));
            holder.itemView.setOnClickListener(v -> listener.onAddressSuggestionClick(prediction));
        }

        @Override
        public int getItemCount() {
            return items != null ? items.size() : 0;
        }

        static class SuggestionViewHolder extends RecyclerView.ViewHolder {
            private final TextView txtPrimaryAddress;
            private final TextView txtSecondaryAddress;

            SuggestionViewHolder(View itemView) {
                super(itemView);
                txtPrimaryAddress = itemView.findViewById(R.id.txt_primary_address);
                txtSecondaryAddress = itemView.findViewById(R.id.txt_secondary_address);
            }
        }
    }
}

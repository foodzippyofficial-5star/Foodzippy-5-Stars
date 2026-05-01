package com.cscodetech.foodzippy.activity;

import static com.cscodetech.foodzippy.utiles.Utility.changeAddress;
import static com.cscodetech.foodzippy.utiles.Utility.newAddress;

import android.annotation.SuppressLint;
import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.PopupMenu;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import android.view.ViewGroup;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.databinding.ActivityDeliveryLocationBinding;
import com.cscodetech.foodzippy.model.Address;
import com.cscodetech.foodzippy.model.MyAddress;
import com.cscodetech.foodzippy.model.User;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.retrofit.GetResult;
import com.cscodetech.foodzippy.utiles.CustPrograssbar;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.google.android.gms.common.api.Status;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.libraries.places.api.Places;
import com.google.android.libraries.places.api.model.Place;
import com.google.android.libraries.places.widget.Autocomplete;
import com.google.android.libraries.places.widget.AutocompleteActivity;
import com.google.android.libraries.places.widget.model.AutocompleteActivityMode;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.UnsupportedEncodingException;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.util.Arrays;
import java.util.List;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;

public class DeliveryLocationActivity extends BaseActivity implements GetResult.MyListener {

    private static final int AUTOCOMPLETE_REQUEST_CODE = 3001;
    private static final String LOCATION_SHARE_BASE_URL = "https://foodzippy-java-2025.web.app/location";

    private ActivityDeliveryLocationBinding binding;
    CustPrograssbar custPrograssbar;
    SessionManager sessionManager;
    User user;
    private Location currentLocation;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityDeliveryLocationBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        custPrograssbar = new CustPrograssbar();
        sessionManager = new SessionManager(DeliveryLocationActivity.this);
        user = sessionManager.getUserDetails("");

        // Initialize Places SDK
        if (!Places.isInitialized()) {
            Places.initialize(getApplicationContext(), getString(R.string.api_key));
        }

        LinearLayoutManager layoutManager = new LinearLayoutManager(this, LinearLayoutManager.VERTICAL, false);
        binding.recycleAddress.setLayoutManager(layoutManager);
        binding.recycleAddress.addItemDecoration(
                new DividerItemDecoration(this, DividerItemDecoration.VERTICAL));

        fetchCurrentLocation();
        getAddress();

        binding.imgBack.setOnClickListener(v -> finish());

        // Search bar → Places Autocomplete
        binding.lvlSearch.setOnClickListener(v -> openPlacesSearch());

        // Use Current Location → MapActivity
        binding.lvlCurrentlocation.setOnClickListener(v ->
                startActivity(new Intent(DeliveryLocationActivity.this, MapActivity.class)));

        // Add New Address -> suggestions are optional; map swipe/pin selection is also valid.
        binding.lvlAddAddress.setOnClickListener(v -> openMapForNewAddress(""));

        // Request Address → WhatsApp / share chooser
        binding.lvlRequestAddress.setOnClickListener(v -> {
            String userId = (user != null && user.getId() != null) ? user.getId() : "";
            String requestLink = LOCATION_SHARE_BASE_URL + "?mode=request_address"
                + (TextUtils.isEmpty(userId) ? "" : "&from=" + Uri.encode(userId));
            String requestMsg = "Hey! Can you share your live location with me so I can set it as my delivery address?"
                + "\n\nOpen in Foodzippy:"
                + "\n" + requestLink;
            shareTextWithLogoViaWhatsApp(requestMsg, "Request Address via");
        });
    }

    private void shareTextWithLogoViaWhatsApp(String shareText, String chooserTitle) {
        if (TextUtils.isEmpty(shareText)) {
            return;
        }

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
            startActivity(Intent.createChooser(shareIntent, chooserTitle));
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
            return FileProvider.getUriForFile(this,
                    getPackageName() + ".fileprovider",
                    imageFile);
        } catch (IOException e) {
            Log.e("DeliveryLocation", "Unable to share logo image", e);
            return null;
        }
    }

    private void openPlacesSearch() {
        List<Place.Field> fields = Arrays.asList(
                Place.Field.ID, Place.Field.NAME, Place.Field.ADDRESS, Place.Field.LAT_LNG);
        Intent intent = new Autocomplete.IntentBuilder(AutocompleteActivityMode.OVERLAY, fields)
                .build(this);
        startActivityForResult(intent, AUTOCOMPLETE_REQUEST_CODE);
    }

    private void openMapForNewAddress(String manualLocation) {
        newAddress = 1;
        Intent mapIntent = new Intent(DeliveryLocationActivity.this, MapActivity.class);
        mapIntent.putExtra(MapActivity.EXTRA_REQUIRE_SUGGESTION_SELECTION, false);
        if (!TextUtils.isEmpty(manualLocation)) {
            mapIntent.putExtra("deep_link_address", manualLocation);
        }
        startActivity(mapIntent);
    }

    @SuppressLint("MissingPermission")
    private void fetchCurrentLocation() {
        FusedLocationProviderClient client = LocationServices.getFusedLocationProviderClient(this);
        client.getLastLocation().addOnSuccessListener(this, location -> {
            if (location != null) {
                currentLocation = location;
                RecyclerView.Adapter<?> adapter = binding.recycleAddress.getAdapter();
                if (adapter != null) adapter.notifyDataSetChanged();
            }
        });
    }

    private void removeAddress(String aid) {
        custPrograssbar.prograssCreate(this);
        JSONObject jsonObject = new JSONObject();
        try {
            jsonObject.put("uid", user.getId());
            jsonObject.put("aid", aid);
            RequestBody bodyRequest = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
            Call<JsonObject> call = APIClient.getInterface().deleteAddress(bodyRequest);
            GetResult getResult = new GetResult();
            getResult.setMyListener(this);
            getResult.callForLogin(call, "2");
        } catch (JSONException e) {
            e.printStackTrace();
            custPrograssbar.closePrograssBar();
        }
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

    // ── Adapter ──────────────────────────────────────────────────────────────
    public class AdepterAddress extends RecyclerView.Adapter<AdepterAddress.BannerHolder> {
        private final Context context;
        private final List<MyAddress> listItems;
        private final String selectedAddressId;

        public AdepterAddress(Context context, List<MyAddress> mBanner) {
            this.context = context;
            this.listItems = mBanner;
            MyAddress saved = sessionManager.getAddress();
            selectedAddressId = (saved != null && saved.getId() != null) ? saved.getId() : "";
        }

        @NonNull
        @Override
        public AdepterAddress.BannerHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(context).inflate(R.layout.item_select_location, parent, false);
            return new AdepterAddress.BannerHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull AdepterAddress.BannerHolder holder, int position) {
            MyAddress address = listItems.get(position);

            holder.txtType.setText(address.getType());
            holder.txtFulladdress.setText(
                    address.getHno() + ", " + address.getLandmark() + ", " + address.getAddress());

            // SELECTED badge
            if (!selectedAddressId.isEmpty() && selectedAddressId.equals(address.getId())) {
                holder.txtSelectedBadge.setVisibility(View.VISIBLE);
            } else {
                holder.txtSelectedBadge.setVisibility(View.GONE);
            }

            // Distance
            if (currentLocation != null
                    && address.getLatMap() != null && !address.getLatMap().isEmpty()
                    && address.getLongMap() != null && !address.getLongMap().isEmpty()) {
                try {
                    float[] results = new float[1];
                    Location.distanceBetween(
                            currentLocation.getLatitude(), currentLocation.getLongitude(),
                            Double.parseDouble(address.getLatMap()),
                            Double.parseDouble(address.getLongMap()),
                            results);
                    float distMetres = results[0];
                    if (distMetres < 1000) {
                        holder.txtDistance.setText(Math.round(distMetres) + " m");
                    } else {
                        holder.txtDistance.setText(String.format("%.1f km", distMetres / 1000f));
                    }
                } catch (NumberFormatException ignored) {
                    holder.txtDistance.setText("-- m");
                }
            } else {
                holder.txtDistance.setText("-- m");
            }

            // Select on row click
            holder.itemView.setOnClickListener(v -> {
                sessionManager.setAddress(address);
                changeAddress = true;
                finish();
            });

            // 3-dot menu: Edit / Delete / Share
            holder.imgMore.setOnClickListener(v -> {
                PopupMenu popup = new PopupMenu(context, holder.imgMore);
                popup.getMenu().add(0, 1, 0, "Edit");
                popup.getMenu().add(0, 2, 1, "Delete");
                popup.getMenu().add(0, 3, 2, "Share");
                popup.setOnMenuItemClickListener(item -> {
                    if (item.getItemId() == 1) {
                        newAddress = 1;
                        startActivity(new Intent(DeliveryLocationActivity.this, MapActivity.class)
                                .putExtra("lat", Double.parseDouble(address.getLatMap()))
                                .putExtra("long", Double.parseDouble(address.getLongMap()))
                                .putExtra("landmark", address.getLandmark())
                                .putExtra("hno", address.getHno())
                                .putExtra("atype", address.getType())
                                .putExtra("newuser", "old")
                                .putExtra("userid", user.getId())
                                .putExtra("aid", address.getId()));
                        return true;
                    } else if (item.getItemId() == 2) {
                        removeAddress(address.getId());
                        return true;
                    } else if (item.getItemId() == 3) {
                        shareLocationViaWhatsApp(address);
                        return true;
                    }
                    return false;
                });
                popup.show();
            });
        }

        private String generateLocationDeepLink(String latitude, String longitude, String addressText) {
            String safeLat = latitude != null ? latitude.trim() : "";
            String safeLng = longitude != null ? longitude.trim() : "";
            String safeAddress = addressText != null ? addressText.trim() : "";

            String encodedAddress = "";
            if (!TextUtils.isEmpty(safeAddress)) {
                try {
                    encodedAddress = URLEncoder.encode(safeAddress, "UTF-8");
                } catch (UnsupportedEncodingException e) {
                    encodedAddress = Uri.encode(safeAddress);
                }
            }

            StringBuilder linkBuilder = new StringBuilder(LOCATION_SHARE_BASE_URL);
            boolean hasQuery = false;

            if (!TextUtils.isEmpty(safeLat)) {
                linkBuilder.append(hasQuery ? "&" : "?").append("lat=").append(safeLat);
                hasQuery = true;
            }

            if (!TextUtils.isEmpty(safeLng)) {
                linkBuilder.append(hasQuery ? "&" : "?").append("lng=").append(safeLng);
                hasQuery = true;
            }

            if (!TextUtils.isEmpty(encodedAddress)) {
                linkBuilder.append(hasQuery ? "&" : "?").append("address=").append(encodedAddress);
            }

            String appLink = linkBuilder.toString();
            Log.d("DEEP_LINK", "Generated app link: " + appLink);
            return appLink;
        }

        private String buildAddressText(MyAddress address) {
            if (address == null) {
                return "";
            }

            StringBuilder builder = new StringBuilder();
            appendPart(builder, address.getHno());
            appendPart(builder, address.getLandmark());
            appendPart(builder, address.getAddress());
            return builder.toString();
        }

        private void appendPart(StringBuilder builder, String part) {
            if (TextUtils.isEmpty(part)) {
                return;
            }
            if (builder.length() > 0) {
                builder.append(", ");
            }
            builder.append(part.trim());
        }

        private void shareLocationViaWhatsApp(MyAddress address) {
            if (address == null) {
                return;
            }

            String deepLink = generateLocationDeepLink(
                    address.getLatMap(),
                    address.getLongMap(),
                    buildAddressText(address));
            String mapsUrl = generateGoogleMapsUrl(address.getLatMap(), address.getLongMap());
            shareTextViaWhatsApp(deepLink, mapsUrl);
        }

        private String generateGoogleMapsUrl(String latitude, String longitude) {
            String safeLat = latitude != null ? latitude.trim() : "";
            String safeLng = longitude != null ? longitude.trim() : "";
            if (TextUtils.isEmpty(safeLat) || TextUtils.isEmpty(safeLng)) {
                return "";
            }
            return "https://www.google.com/maps/search/?api=1&query=" + safeLat + "," + safeLng;
        }

        private void shareTextViaWhatsApp(String deepLink, String mapsUrl) {
            if (TextUtils.isEmpty(deepLink) && TextUtils.isEmpty(mapsUrl)) {
                return;
            }

            StringBuilder shareTextBuilder = new StringBuilder("Delivery location");
            if (!TextUtils.isEmpty(deepLink)) {
                shareTextBuilder.append("\n\nOpen in Foodzippy app:")
                        .append("\n")
                        .append(deepLink);
            }
            if (!TextUtils.isEmpty(mapsUrl)) {
                shareTextBuilder.append("\n\nOpen in Maps:")
                        .append("\n")
                        .append(mapsUrl);
            }
            String shareText = shareTextBuilder.toString();
            DeliveryLocationActivity.this.shareTextWithLogoViaWhatsApp(shareText, "Share Location");
        }

        @Override
        public int getItemCount() {
            return listItems.size();
        }

        public class BannerHolder extends RecyclerView.ViewHolder {
            TextView txtType, txtFulladdress, txtSelectedBadge, txtDistance;
            ImageView imgMore;

            public BannerHolder(@NonNull View itemView) {
                super(itemView);
                txtType = itemView.findViewById(R.id.txt_type);
                txtFulladdress = itemView.findViewById(R.id.txt_fulladdress);
                txtSelectedBadge = itemView.findViewById(R.id.txt_selected_badge);
                txtDistance = itemView.findViewById(R.id.txt_distance);
                imgMore = itemView.findViewById(R.id.img_more);
            }
        }
    }

    // ── Places autocomplete result ────────────────────────────────────────────
    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == AUTOCOMPLETE_REQUEST_CODE) {
            if (resultCode == RESULT_OK && data != null) {
                Place place = Autocomplete.getPlaceFromIntent(data);
                Intent intent = new Intent(this, MapActivity.class);
                if (place.getLatLng() != null) {
                    intent.putExtra("lat", place.getLatLng().latitude);
                    intent.putExtra("long", place.getLatLng().longitude);
                }
                newAddress = 1;
                startActivity(intent);
            } else if (resultCode == AutocompleteActivity.RESULT_ERROR && data != null) {
                Status status = Autocomplete.getStatusFromIntent(data);
                Log.e("DeliveryLocation", "Places error: " + status.getStatusMessage());
            }
        }
    }

    // ── API callback ──────────────────────────────────────────────────────────
    @Override
    public void callback(JsonObject result, String callNo) {
        try {
            custPrograssbar.closePrograssBar();
            if (callNo.equalsIgnoreCase("1")) {
                Gson gson = new Gson();
                Address address = gson.fromJson(result.toString(), Address.class);
                if (address.getResult().equalsIgnoreCase("true")) {
                    binding.recycleAddress.setAdapter(
                            new AdepterAddress(DeliveryLocationActivity.this, address.getAddressList()));
                    changeAddress = true;
                }
            } else if (callNo.equalsIgnoreCase("2")) {
                getAddress();
            }
        } catch (Exception e) {
            Log.e("DeliveryLocation", "callback error: " + e.getMessage());
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (sessionManager != null && newAddress == 1) {
            newAddress = 0;
            getAddress();
        }
    }
}
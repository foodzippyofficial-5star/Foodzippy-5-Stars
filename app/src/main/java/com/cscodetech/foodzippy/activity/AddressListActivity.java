package com.cscodetech.foodzippy.activity;

import static com.cscodetech.foodzippy.utiles.Utility.newAddress;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.location.Location;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.databinding.ActivityAddressListBinding;
import com.cscodetech.foodzippy.model.Address;
import com.cscodetech.foodzippy.model.MyAddress;
import com.cscodetech.foodzippy.model.RestResponse;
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

import java.util.Arrays;
import java.util.List;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;

public class AddressListActivity extends BaseActivity implements GetResult.MyListener {

    private static final int AUTOCOMPLETE_REQUEST_CODE = 2001;

    private ActivityAddressListBinding binding;
    private CustPrograssbar custPrograssbar;
    private SessionManager sessionManager;
    private User user;
    // User's current location for distance calculation
    private Location currentLocation;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAddressListBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        custPrograssbar = new CustPrograssbar();
        sessionManager = new SessionManager(this);
        user = sessionManager.getUserDetails("");

        // Initialize Places SDK
        if (!Places.isInitialized()) {
            Places.initialize(getApplicationContext(), getString(R.string.api_key));
        }

        LinearLayoutManager layoutManager = new LinearLayoutManager(this, LinearLayoutManager.VERTICAL, false);
        binding.recycleAddress.setLayoutManager(layoutManager);
        binding.recycleAddress.addItemDecoration(
                new DividerItemDecoration(this, DividerItemDecoration.VERTICAL));

        // Fetch user's current location for distance display
        fetchCurrentLocation();

        // Back button
        binding.imgBack.setOnClickListener(v -> finish());

        // Search bar – opens Places Autocomplete
        binding.lvlSearch.setOnClickListener(v -> openPlacesSearch());

        // Use Current Location → opens MapActivity
        binding.lvlCurrentLocation.setOnClickListener(v ->
                startActivity(new Intent(this, MapActivity.class)));

        // Add New Address → opens MapActivity in add-mode
        binding.lvlAddAddress.setOnClickListener(v -> {
            newAddress = 1;
            startActivity(new Intent(this, MapActivity.class));
        });

        // Request Address → share via WhatsApp / other apps
        binding.lvlRequestAddress.setOnClickListener(v -> {
            String userId = (user != null && user.getId() != null) ? user.getId() : "";
            String requestMsg = "https://foodzippy-order-from-someoneelse.vercel.app/ .... Use code: " + userId;
            try {
                Intent whatsappIntent = new Intent(Intent.ACTION_SEND);
                whatsappIntent.setType("text/plain");
                whatsappIntent.setPackage("com.whatsapp");
                whatsappIntent.putExtra(Intent.EXTRA_TEXT, requestMsg);
                startActivity(whatsappIntent);
            } catch (android.content.ActivityNotFoundException e) {
                // WhatsApp not installed – fallback to any share chooser
                Intent shareIntent = new Intent(Intent.ACTION_SEND);
                shareIntent.setType("text/plain");
                shareIntent.putExtra(Intent.EXTRA_TEXT, requestMsg);
                startActivity(Intent.createChooser(shareIntent, "Request Address via"));
            } catch (Exception e) {
                e.printStackTrace();
                Toast.makeText(this, "Unable to open WhatsApp", Toast.LENGTH_SHORT).show();
            }
        });

        getAddress();
    }

    /** Launch Google Places Autocomplete overlay */
    private void openPlacesSearch() {
        List<Place.Field> fields = Arrays.asList(
                Place.Field.ID, Place.Field.NAME, Place.Field.ADDRESS, Place.Field.LAT_LNG);
        Intent intent = new Autocomplete.IntentBuilder(AutocompleteActivityMode.OVERLAY, fields)
                .build(this);
        startActivityForResult(intent, AUTOCOMPLETE_REQUEST_CODE);
    }

    @SuppressLint("MissingPermission")
    private void fetchCurrentLocation() {
        FusedLocationProviderClient client = LocationServices.getFusedLocationProviderClient(this);
        client.getLastLocation().addOnSuccessListener(this, location -> {
            if (location != null) {
                currentLocation = location;
                // refresh adapter if already loaded
                RecyclerView.Adapter<?> adapter = binding.recycleAddress.getAdapter();
                if (adapter != null) adapter.notifyDataSetChanged();
            }
        });
    }

    private void getAddress() {
        custPrograssbar.prograssCreate(this);
        JSONObject jsonObject = new JSONObject();
        try {
            jsonObject.put("uid", user.getId());
            RequestBody bodyRequest = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
            Call<JsonObject> call = APIClient.getInterface().addressList(bodyRequest);
            GetResult getResult = new GetResult();
            getResult.setMyListener(this);
            getResult.callForLogin(call, "1");
        } catch (JSONException e) {
            e.printStackTrace();
            custPrograssbar.closePrograssBar();
        }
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

    // ── Adapter ─────────────────────────────────────────────────────────────
    public class AdapterAddress extends RecyclerView.Adapter<AdapterAddress.AddressHolder> {
        private final Context context;
        private final List<MyAddress> listItems;

        // Currently saved address (to show SELECTED badge)
        private final String selectedAddressId;

        public AdapterAddress(Context context, List<MyAddress> listItems) {
            this.context = context;
            this.listItems = listItems;
            MyAddress saved = sessionManager.getAddress();
            selectedAddressId = (saved != null && saved.getId() != null) ? saved.getId() : "";
        }

        @NonNull
        @Override
        public AddressHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(context).inflate(R.layout.item_select_location, parent, false);
            return new AddressHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull AddressHolder holder, int position) {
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

            // Select address on row click
            holder.itemView.setOnClickListener(v -> {
                sessionManager.setAddress(address);
                finish();
            });

            // 3-dot menu: Edit / Delete
            holder.imgMore.setOnClickListener(v -> {
                PopupMenu popup = new PopupMenu(context, holder.imgMore);
                popup.getMenu().add(0, 1, 0, "Edit");
                popup.getMenu().add(0, 2, 1, "Delete");
                popup.setOnMenuItemClickListener(item -> {
                    if (item.getItemId() == 1) {
                        newAddress = 1;
                        startActivity(new Intent(AddressListActivity.this, MapActivity.class)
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
                    }
                    return false;
                });
                popup.show();
            });
        }

        @Override
        public int getItemCount() {
            return listItems.size();
        }

        public class AddressHolder extends RecyclerView.ViewHolder {
            TextView txtType, txtFulladdress, txtSelectedBadge, txtDistance;
            ImageView imgMore;

            public AddressHolder(@NonNull View itemView) {
                super(itemView);
                txtType = itemView.findViewById(R.id.txt_type);
                txtFulladdress = itemView.findViewById(R.id.txt_fulladdress);
                txtSelectedBadge = itemView.findViewById(R.id.txt_selected_badge);
                txtDistance = itemView.findViewById(R.id.txt_distance);
                imgMore = itemView.findViewById(R.id.img_more);
            }
        }
    }

    // ── Places autocomplete result ───────────────────────────────────────────
    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == AUTOCOMPLETE_REQUEST_CODE) {
            if (resultCode == RESULT_OK && data != null) {
                Place place = Autocomplete.getPlaceFromIntent(data);
                // Navigate to MapActivity centred on selected place
                Intent intent = new Intent(this, MapActivity.class);
                if (place.getLatLng() != null) {
                    intent.putExtra("lat", place.getLatLng().latitude);
                    intent.putExtra("long", place.getLatLng().longitude);
                }
                newAddress = 1;
                startActivity(intent);
            } else if (resultCode == AutocompleteActivity.RESULT_ERROR && data != null) {
                Status status = Autocomplete.getStatusFromIntent(data);
                Log.e("AddressList", "Places error: " + status.getStatusMessage());
            }
        }
    }

    // ── API callback ─────────────────────────────────────────────────────────
    @Override
    public void callback(JsonObject result, String callNo) {
        try {
            custPrograssbar.closePrograssBar();
            if (callNo.equalsIgnoreCase("1")) {
                Gson gson = new Gson();
                Address address = gson.fromJson(result.toString(), Address.class);
                if (address.getResult().equalsIgnoreCase("true")) {
                    binding.recycleAddress.setVisibility(View.VISIBLE);
                    binding.recycleAddress.setAdapter(
                            new AdapterAddress(AddressListActivity.this, address.getAddressList()));
                } else {
                    binding.recycleAddress.setVisibility(View.GONE);
                    sessionManager.setAddress(new MyAddress());
                }
            } else if (callNo.equalsIgnoreCase("2")) {
                Gson gson = new Gson();
                RestResponse restResponse = gson.fromJson(result.toString(), RestResponse.class);
                if (restResponse.getResult().equalsIgnoreCase("true")) {
                    getAddress();
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            custPrograssbar.closePrograssBar();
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
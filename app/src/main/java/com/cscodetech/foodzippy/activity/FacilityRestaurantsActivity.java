package com.cscodetech.foodzippy.activity;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.TextView;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.adepter.ServiceRestaurantAdapter;
import com.cscodetech.foodzippy.model.Home;
import com.cscodetech.foodzippy.model.RestuarantDataItem;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.retrofit.UserService;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.facebook.shimmer.ShimmerFrameLayout;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class FacilityRestaurantsActivity extends BaseActivity {

    private static final String TAG = "FacilityRestaurants";

    public static final String EXTRA_FACILITY_ID   = "facility_id";
    public static final String EXTRA_FACILITY_NAME = "facility_name";

    private String facilityId   = "";
    private String facilityName = "";

    private SessionManager sessionManager;

    private ImageView imgBack;
    private TextView txtFacilityName;
    private RecyclerView recyclerRestaurants;
    private ShimmerFrameLayout shimmerViewContainer;
    private TextView txtNoRestaurants;

    private ServiceRestaurantAdapter restaurantAdapter;
    private final List<RestuarantDataItem> restaurantList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_facility_restaurants);

        // Read intent extras
        facilityId   = getIntent().getStringExtra(EXTRA_FACILITY_ID);
        facilityName = getIntent().getStringExtra(EXTRA_FACILITY_NAME);
        if (facilityId   == null) facilityId   = "";
        if (facilityName == null) facilityName = "Restaurants";

        sessionManager = new SessionManager(this);

        // Bind views
        imgBack              = findViewById(R.id.img_back);
        txtFacilityName      = findViewById(R.id.txt_facility_name);
        recyclerRestaurants  = findViewById(R.id.recycler_restaurants);
        shimmerViewContainer = findViewById(R.id.shimmer_view_container);
        txtNoRestaurants     = findViewById(R.id.txt_no_restaurants);

        // Set header title
        txtFacilityName.setText(facilityName);

        // Back button
        imgBack.setOnClickListener(v -> finish());

        // Setup recycler + fetch data
        setupRecyclerView();
        fetchRestaurantData();
    }

    private void setupRecyclerView() {
        restaurantAdapter = new ServiceRestaurantAdapter(this, restaurantList, restaurant -> {
            Intent intent = new Intent(FacilityRestaurantsActivity.this, DineInRestaurantDetailActivity.class);
            intent.putExtra("restaurant_name", restaurant.getRestTitle());
            intent.putExtra("rest_id",         restaurant.getRestId());
            intent.putExtra("rest_img",        restaurant.getRestImg());
            intent.putExtra("rest_rating",     restaurant.getRestRating());
            intent.putExtra("rest_lats",       restaurant.getRestLats());
            intent.putExtra("rest_longs",      restaurant.getRestLongs());
            startActivity(intent);
        });

        recyclerRestaurants.setLayoutManager(new LinearLayoutManager(this));
        recyclerRestaurants.setAdapter(restaurantAdapter);
    }

    private void fetchRestaurantData() {
        // Show shimmer
        shimmerViewContainer.setVisibility(View.VISIBLE);
        shimmerViewContainer.startShimmer();
        recyclerRestaurants.setVisibility(View.GONE);
        txtNoRestaurants.setVisibility(View.GONE);

        try {
            JSONObject jsonObject = new JSONObject();

            // User / location details
            String uid  = "0";
            String lats = "26.9124";
            String longs = "75.7873";

            try {
                if (sessionManager.getUserDetails(SessionManager.user) != null) {
                    String tempId = sessionManager.getUserDetails(SessionManager.user).getId();
                    uid = (tempId != null && !tempId.isEmpty()) ? tempId : "0";
                }
                if (sessionManager.getAddress() != null) {
                    lats  = sessionManager.getAddress().getLatMap()  != null ? sessionManager.getAddress().getLatMap()  : "26.9124";
                    longs = sessionManager.getAddress().getLongMap() != null ? sessionManager.getAddress().getLongMap() : "75.7873";
                }
            } catch (Exception e) {
                Log.e(TAG, "Error getting user data: " + e.getMessage());
            }

            jsonObject.put("uid",          uid);
            jsonObject.put("lats",         lats);
            jsonObject.put("longs",        longs);
            jsonObject.put("service_type", "Dine-In");
            jsonObject.put("delivery_type","food");
            jsonObject.put("catid",        "");
            jsonObject.put("facility_id",  facilityId);

            Log.d(TAG, "API Request: " + jsonObject.toString());

            RequestBody requestBody = RequestBody.create(
                    MediaType.parse("application/json; charset=utf-8"),
                    jsonObject.toString()
            );

            UserService userService = APIClient.getInterface();
            userService.getHome(requestBody).enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    shimmerViewContainer.stopShimmer();
                    shimmerViewContainer.setVisibility(View.GONE);
                    recyclerRestaurants.setVisibility(View.VISIBLE);

                    Log.d(TAG, "API Response: " + (response.body() != null ? response.body().toString() : "null"));

                    if (response.isSuccessful() && response.body() != null) {
                        try {
                            Home home = new Gson().fromJson(response.body().toString(), Home.class);

                            if (home != null && "true".equalsIgnoreCase(home.getResult())
                                    && home.getResultData() != null
                                    && home.getResultData().getRestuarantData() != null) {

                                restaurantList.clear();
                                restaurantList.addAll(home.getResultData().getRestuarantData());
                                restaurantAdapter.notifyDataSetChanged();

                                Log.d(TAG, "Restaurants loaded: " + restaurantList.size());

                                txtNoRestaurants.setVisibility(
                                        restaurantList.isEmpty() ? View.VISIBLE : View.GONE);
                            } else {
                                Log.e(TAG, "No restaurant data in response");
                                txtNoRestaurants.setVisibility(View.VISIBLE);
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Parse error: " + e.getMessage());
                            e.printStackTrace();
                            txtNoRestaurants.setVisibility(View.VISIBLE);
                        }
                    } else {
                        Log.e(TAG, "API response not successful");
                        txtNoRestaurants.setVisibility(View.VISIBLE);
                    }
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    shimmerViewContainer.stopShimmer();
                    shimmerViewContainer.setVisibility(View.GONE);
                    recyclerRestaurants.setVisibility(View.VISIBLE);

                    Log.e(TAG, "API failed: " + t.getMessage());
                    Toast.makeText(FacilityRestaurantsActivity.this,
                            "Failed to load restaurants", Toast.LENGTH_SHORT).show();
                    txtNoRestaurants.setVisibility(View.VISIBLE);
                }
            });

        } catch (Exception e) {
            Log.e(TAG, "Error creating request: " + e.getMessage());
            shimmerViewContainer.stopShimmer();
            shimmerViewContainer.setVisibility(View.GONE);
            txtNoRestaurants.setVisibility(View.VISIBLE);
        }
    }
}

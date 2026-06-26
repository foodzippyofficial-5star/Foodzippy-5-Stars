package com.cscodetech.foodzippy.activity;

import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.adepter.StationRestaurantAdapter;
import com.cscodetech.foodzippy.model.Home;
import com.cscodetech.foodzippy.model.RestuarantDataItem;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.cscodetech.foodzippy.model.User;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class StationRestaurantsActivity extends BaseActivity {

    public static final String EXTRA_STATION_NAME = "station_name";
    public static final String EXTRA_STATION_CODE = "station_code";
    public static final String EXTRA_LAT = "lat";
    public static final String EXTRA_LNG = "lng";
    public static final String EXTRA_PLATFORM = "platform_no";

    private static final double RADIUS_KM = 1.0;

    private ProgressBar progressRestaurants;
    private LinearLayout layoutEmpty;
    private TextView txtEmptyMsg, txtCount, txtStationTitle, txtStationSubtitle;
    private RecyclerView recyclerRestaurants;

    private double stationLat, stationLng;
    private String stationName, stationCode, platformNo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_station_restaurants);

        stationName = getIntent().getStringExtra(EXTRA_STATION_NAME);
        stationCode = getIntent().getStringExtra(EXTRA_STATION_CODE);
        stationLat = getIntent().getDoubleExtra(EXTRA_LAT, 0);
        stationLng = getIntent().getDoubleExtra(EXTRA_LNG, 0);
        platformNo = getIntent().getStringExtra(EXTRA_PLATFORM);

        // Save station context to session. The train order context is fully
        // activated only when the user actually picks a restaurant (see adapter).
        SessionManager sm = new SessionManager(this);
        sm.setStringData(SessionManager.trainStation, stationName != null ? stationName : "");
        sm.setStringData(SessionManager.trainPlatform, platformNo != null ? platformNo : "");
        sm.setStringData(SessionManager.trainStationLat, String.valueOf(stationLat));
        sm.setStringData(SessionManager.trainStationLng, String.valueOf(stationLng));

        txtStationTitle = findViewById(R.id.txt_station_title);
        txtStationSubtitle = findViewById(R.id.txt_station_subtitle);
        progressRestaurants = findViewById(R.id.progress_restaurants);
        layoutEmpty = findViewById(R.id.layout_empty);
        txtEmptyMsg = findViewById(R.id.txt_empty_msg);
        txtCount = findViewById(R.id.txt_count);
        recyclerRestaurants = findViewById(R.id.recycler_restaurants);

        txtStationTitle.setText(stationName != null ? stationName : "Station");
        txtStationSubtitle.setText(stationCode != null
                ? stationCode + " · Restaurants within 1 km"
                : "Restaurants within 1 km");

        recyclerRestaurants.setLayoutManager(new LinearLayoutManager(this));

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        if (stationLat != 0 && stationLng != 0) {
            fetchRestaurants();
        } else {
            showEmpty("Location data not available for this station");
        }
    }

    private void fetchRestaurants() {
        progressRestaurants.setVisibility(View.VISIBLE);

        SessionManager sessionManager = new SessionManager(this);
        User user = sessionManager.getUserDetails(SessionManager.user);
        String uid = (user != null && user.getId() != null) ? user.getId() : "0";

        try {
            JSONObject json = new JSONObject();
            json.put("uid", uid);
            json.put("lats", String.valueOf(stationLat));
            json.put("longs", String.valueOf(stationLng));
            json.put("service_type", "Food Delivery");
            json.put("delivery_type", "food");

            RequestBody body = RequestBody.create(MediaType.parse("application/json"), json.toString());
            Call<JsonObject> call = APIClient.getInterface().getHome(body);

            call.enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    progressRestaurants.setVisibility(View.GONE);
                    if (!response.isSuccessful() || response.body() == null) {
                        showEmpty("Failed to load restaurants");
                        return;
                    }
                    try {
                        Home home = new Gson().fromJson(response.body().toString(), Home.class);
                        if (home == null || !"true".equalsIgnoreCase(home.getResult())
                                || home.getResultData() == null) {
                            showEmpty("No restaurants found near this station");
                            return;
                        }
                        List<RestuarantDataItem> all = home.getResultData().getRestuarantData();
                        if (all == null) all = new ArrayList<>();
                        List<RestuarantDataItem> nearby = filterByRadius(all);
                        if (nearby.isEmpty()) {
                            showEmpty("No restaurants found within 1 km of this station");
                        } else {
                            showRestaurants(nearby);
                        }
                    } catch (Exception e) {
                        showEmpty("Error loading restaurants");
                    }
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    progressRestaurants.setVisibility(View.GONE);
                    showEmpty("Network error. Please try again.");
                }
            });
        } catch (Exception e) {
            progressRestaurants.setVisibility(View.GONE);
            showEmpty("Error building request");
        }
    }

    private List<RestuarantDataItem> filterByRadius(List<RestuarantDataItem> all) {
        List<RestuarantDataItem> result = new ArrayList<>();
        for (RestuarantDataItem r : all) {
            double rLat = safeParse(r.getRestLats());
            double rLng = safeParse(r.getRestLongs());
            if (rLat == 0 && rLng == 0) continue;
            double dist = haversineKm(stationLat, stationLng, rLat, rLng);
            if (dist <= RADIUS_KM) {
                result.add(r);
            }
        }
        // Sort by distance
        result.sort((a, b) -> {
            double da = haversineKm(stationLat, stationLng, safeParse(a.getRestLats()), safeParse(a.getRestLongs()));
            double db = haversineKm(stationLat, stationLng, safeParse(b.getRestLats()), safeParse(b.getRestLongs()));
            return Double.compare(da, db);
        });
        return result;
    }

    private void showRestaurants(List<RestuarantDataItem> list) {
        txtCount.setText(String.format(Locale.getDefault(),
                "%d restaurant%s found within 1 km", list.size(), list.size() == 1 ? "" : "s"));
        txtCount.setVisibility(View.VISIBLE);

        StationRestaurantAdapter adapter = new StationRestaurantAdapter(
                this, list, stationLat, stationLng);
        adapter.setFromTrainFlow(true);
        recyclerRestaurants.setAdapter(adapter);
        recyclerRestaurants.setVisibility(View.VISIBLE);
        layoutEmpty.setVisibility(View.GONE);
    }

    private void showEmpty(String msg) {
        txtEmptyMsg.setText(msg);
        layoutEmpty.setVisibility(View.VISIBLE);
        recyclerRestaurants.setVisibility(View.GONE);
        txtCount.setVisibility(View.GONE);
    }

    private double safeParse(String val) {
        if (val == null || val.isEmpty()) return 0;
        try { return Double.parseDouble(val); } catch (NumberFormatException e) { return 0; }
    }

    private double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        final double R = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}

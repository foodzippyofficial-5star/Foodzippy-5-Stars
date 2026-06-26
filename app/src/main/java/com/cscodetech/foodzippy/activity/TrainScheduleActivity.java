package com.cscodetech.foodzippy.activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.adepter.TrainStationAdapter;
import com.cscodetech.foodzippy.model.TrainScheduleResponse;
import com.cscodetech.foodzippy.model.TrainScheduleResponse;
import com.google.gson.Gson;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.TimeUnit;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class TrainScheduleActivity extends BaseActivity {

    public static final String EXTRA_TRAIN_NO = "train_no";
    public static final String EXTRA_TRAIN_NAME = "train_name";
    public static final String EXTRA_BOARDING_CODE = "boarding_code";
    public static final String EXTRA_DESTINATION_CODE = "destination_code";

    private static final String RAPIDAPI_HOST = "irctc1.p.rapidapi.com";
    private static final String RAPIDAPI_KEY = "cc954dbdbdmshcabe51924e4b7f7p1236a3jsndd4e6c74d56d";

    private TextView txtHeaderTrainName, txtHeaderTrainNo, txtHeaderTrainType, txtRunDays, txtError;
    private ProgressBar progressSchedule;
    private RecyclerView recyclerStations;

    private final OkHttpClient httpClient = new OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_train_schedule);

        String trainNo = getIntent().getStringExtra(EXTRA_TRAIN_NO);
        String trainName = getIntent().getStringExtra(EXTRA_TRAIN_NAME);
        String boardingCode = getIntent().getStringExtra(EXTRA_BOARDING_CODE);
        String destinationCode = getIntent().getStringExtra(EXTRA_DESTINATION_CODE);

        txtHeaderTrainName = findViewById(R.id.txt_header_train_name);
        txtHeaderTrainNo = findViewById(R.id.txt_header_train_no);
        txtHeaderTrainType = findViewById(R.id.txt_header_train_type);
        txtRunDays = findViewById(R.id.txt_run_days);
        txtError = findViewById(R.id.txt_error);
        progressSchedule = findViewById(R.id.progress_schedule);
        recyclerStations = findViewById(R.id.recycler_stations);

        if (trainName != null) txtHeaderTrainName.setText(trainName);
        if (trainNo != null) txtHeaderTrainNo.setText("#" + trainNo);

        recyclerStations.setLayoutManager(new LinearLayoutManager(this));

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        if (trainNo != null && !trainNo.isEmpty()) {
            fetchSchedule(trainNo, boardingCode, destinationCode);
        } else {
            showError("Invalid train number");
        }
    }

    private void fetchSchedule(String trainNo, String boardingCode, String destinationCode) {
        progressSchedule.setVisibility(View.VISIBLE);

        Request request = new Request.Builder()
                .url("https://" + RAPIDAPI_HOST + "/api/v1/getTrainSchedule?trainNo=" + trainNo)
                .get()
                .addHeader("x-rapidapi-host", RAPIDAPI_HOST)
                .addHeader("x-rapidapi-key", RAPIDAPI_KEY)
                .build();

        httpClient.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                runOnUiThread(() -> showError("Network error. Please try again."));
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                String body = response.body() != null ? response.body().string() : "";
                runOnUiThread(() -> {
                    progressSchedule.setVisibility(View.GONE);
                    if (!response.isSuccessful() || body.isEmpty()) {
                        showError("Failed to load train schedule");
                        return;
                    }
                    try {
                        TrainScheduleResponse result = new Gson().fromJson(body, TrainScheduleResponse.class);
                        if (result != null && result.isStatus() && result.getData() != null) {
                            displaySchedule(result.getData(), boardingCode, destinationCode);
                        } else {
                            showError(result != null ? result.getMessage() : "No schedule found");
                        }
                    } catch (Exception e) {
                        showError("Error reading schedule data");
                    }
                });
            }
        });
    }

    private void displaySchedule(TrainScheduleResponse.ScheduleData data,
                                 String boardingCode, String destinationCode) { 
        txtHeaderTrainName.setText(data.getTrainName() != null ? data.getTrainName() : "");
        txtHeaderTrainNo.setText("#" + data.getTrainNumber());
        txtHeaderTrainType.setText(" · " + (data.getTrainType() != null ? data.getTrainType() : ""));

        if (data.getRunDays() != null) {
            txtRunDays.setText(data.getRunDays().toDisplayString());
        }

        List<TrainScheduleResponse.RouteStation> route = data.getRoute();
        if (route == null || route.isEmpty()) {
            showError("No station data available");
            return;
        }

        TrainStationAdapter adapter = new TrainStationAdapter(route, boardingCode, destinationCode);
        adapter.setOnStationClickListener(station -> {
            double lat = 0, lng = 0;
            try { lat = Double.parseDouble(station.getLat()); } catch (Exception ignored) {}
            try { lng = Double.parseDouble(station.getLng()); } catch (Exception ignored) {}
            Intent intent = new Intent(this, StationRestaurantsActivity.class);
            intent.putExtra(StationRestaurantsActivity.EXTRA_STATION_NAME, station.getStationName());
            intent.putExtra(StationRestaurantsActivity.EXTRA_STATION_CODE, station.getStationCode());
            intent.putExtra(StationRestaurantsActivity.EXTRA_LAT, lat);
            intent.putExtra(StationRestaurantsActivity.EXTRA_LNG, lng);
            intent.putExtra(StationRestaurantsActivity.EXTRA_PLATFORM,
                    station.getPlatformNumber() > 0 ? String.valueOf(station.getPlatformNumber()) : "");
            startActivity(intent);
        });
        recyclerStations.setAdapter(adapter);
        recyclerStations.setVisibility(View.VISIBLE);

        // Scroll to boarding station
        if (boardingCode != null) {
            for (int i = 0; i < route.size(); i++) {
                String code = route.get(i).getStationCode();
                if (code != null && code.equalsIgnoreCase(boardingCode)) {
                    final int pos = Math.max(0, i - 1);
                    recyclerStations.post(() ->
                            ((LinearLayoutManager) recyclerStations.getLayoutManager())
                                    .scrollToPositionWithOffset(pos, 0));
                    break;
                }
            }
        }
    }

    private void showError(String msg) {
        progressSchedule.setVisibility(View.GONE);
        recyclerStations.setVisibility(View.GONE);
        txtError.setText(msg);
        txtError.setVisibility(View.VISIBLE);
    }
}

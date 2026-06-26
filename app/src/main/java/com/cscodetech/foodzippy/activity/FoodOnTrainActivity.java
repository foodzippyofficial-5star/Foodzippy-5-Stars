package com.cscodetech.foodzippy.activity;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.cardview.widget.CardView;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.model.PnrStatusResponse;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.google.gson.Gson;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.TimeUnit;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class FoodOnTrainActivity extends BaseActivity {

    private static final String RAPIDAPI_HOST = "irctc1.p.rapidapi.com";
    private static final String RAPIDAPI_KEY = "cc954dbdbdmshcabe51924e4b7f7p1236a3jsndd4e6c74d56d";

    private EditText etPnr;
    private TextView btnSearchTrains;
    private ProgressBar progressPnr;
    private CardView cardPnrResult;
    private LinearLayout layoutFeatures;
    private LinearLayout layoutPassengers;

    private TextView txtTrainName, txtTrainNo, txtTravelClass;
    private TextView txtDepartureTime, txtSourceName, txtFromCode;
    private TextView txtArrivalTime, txtDestinationName, txtToCode;
    private TextView txtDuration, txtDoj;
    private TextView txtBoardingStation, txtDestinationStation;

    // Stored for passing to TrainScheduleActivity
    private String currentTrainNo;
    private String currentTrainName;
    private String currentBoardingCode;
    private String currentDestinationCode;

    private final OkHttpClient httpClient = new OkHttpClient.Builder().connectTimeout(20, TimeUnit.SECONDS).readTimeout(20, TimeUnit.SECONDS).build();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_food_on_train);

        etPnr = findViewById(R.id.et_pnr);
        btnSearchTrains = findViewById(R.id.btn_search_trains);
        progressPnr = findViewById(R.id.progress_pnr);
        cardPnrResult = findViewById(R.id.card_pnr_result);
        layoutFeatures = findViewById(R.id.layout_features);
        layoutPassengers = findViewById(R.id.layout_passengers);

        txtTrainName = findViewById(R.id.txt_train_name);
        txtTrainNo = findViewById(R.id.txt_train_no);
        txtTravelClass = findViewById(R.id.txt_travel_class);
        txtDepartureTime = findViewById(R.id.txt_departure_time);
        txtSourceName = findViewById(R.id.txt_source_name);
        txtFromCode = findViewById(R.id.txt_from_code);
        txtArrivalTime = findViewById(R.id.txt_arrival_time);
        txtDestinationName = findViewById(R.id.txt_destination_name);
        txtToCode = findViewById(R.id.txt_to_code);
        txtDuration = findViewById(R.id.txt_duration);
        txtDoj = findViewById(R.id.txt_doj);
        txtBoardingStation = findViewById(R.id.txt_boarding_station);
        txtDestinationStation = findViewById(R.id.txt_destination_station);

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        cardPnrResult.setClickable(true);
        cardPnrResult.setFocusable(true);
        cardPnrResult.setOnClickListener(v -> openTrainSchedule());

        findViewById(R.id.btn_scan_pnr).setOnClickListener(v ->
                Toast.makeText(this, "PNR Scanner coming soon", Toast.LENGTH_SHORT).show());

        btnSearchTrains.setOnClickListener(v -> searchPnr());

        etPnr.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                searchPnr();
                return true;
            }
            return false;
        });
    }

    private void searchPnr() {
        String pnr = etPnr.getText().toString().trim();
        if (TextUtils.isEmpty(pnr)) {
            etPnr.setError("Please enter your PNR number");
            etPnr.requestFocus();
            return;
        }
        if (pnr.length() < 10) {
            etPnr.setError("PNR must be 10 digits");
            etPnr.requestFocus();
            return;
        }

        hideKeyboard();
        setLoadingState(true);
        fetchPnrStatus(pnr);
    }

    private void fetchPnrStatus(String pnr) {
        Request request = new Request.Builder()
                .url("https://" + RAPIDAPI_HOST + "/api/v3/getPNRStatus?pnrNumber=" + pnr)
                .get()
                .addHeader("x-rapidapi-host", RAPIDAPI_HOST)
                .addHeader("x-rapidapi-key", RAPIDAPI_KEY)
                .build();

        httpClient.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                runOnUiThread(() -> {
                    setLoadingState(false);
                    Toast.makeText(FoodOnTrainActivity.this,
                            "Network error. Please try again.", Toast.LENGTH_SHORT).show();
                });
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                String body = response.body() != null ? response.body().string() : "";
                runOnUiThread(() -> {
                    setLoadingState(false);
                    if (!response.isSuccessful() || TextUtils.isEmpty(body)) {
                        Toast.makeText(FoodOnTrainActivity.this,
                                "Failed to fetch PNR details", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    try {
                        PnrStatusResponse result = new Gson().fromJson(body, PnrStatusResponse.class);
                        if (result != null && result.isStatus() && result.getData() != null) {
                            showPnrResult(result.getData());
                        } else {
                            String msg = result != null ? result.getMessage() : "Invalid PNR";
                            Toast.makeText(FoodOnTrainActivity.this, msg, Toast.LENGTH_LONG).show();
                        }
                    } catch (Exception e) {
                        Toast.makeText(FoodOnTrainActivity.this,
                                "Error reading response", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

    private void openTrainSchedule() {
        if (currentTrainNo == null) return;
        Intent intent = new Intent(this, TrainScheduleActivity.class);
        intent.putExtra(TrainScheduleActivity.EXTRA_TRAIN_NO, currentTrainNo);
        intent.putExtra(TrainScheduleActivity.EXTRA_TRAIN_NAME, currentTrainName);
        intent.putExtra(TrainScheduleActivity.EXTRA_BOARDING_CODE, currentBoardingCode);
        intent.putExtra(TrainScheduleActivity.EXTRA_DESTINATION_CODE, currentDestinationCode);
        startActivity(intent);
    }

    private void showPnrResult(PnrStatusResponse.PnrData data) {
        currentTrainNo = data.getTrainNo();
        currentTrainName = data.getTrainName();
        currentBoardingCode = data.getBoardingPoint();
        currentDestinationCode = data.getTo();

        // Persist PNR + train + coach/seat (from first passenger) so the cart can use it later.
        SessionManager sm = new SessionManager(this);
        sm.setStringData(SessionManager.trainPnr, data.getPnr() != null ? data.getPnr() : "");
        sm.setStringData(SessionManager.trainNumber, data.getTrainNo() != null ? data.getTrainNo() : "");
        sm.setStringData(SessionManager.trainName, data.getTrainName() != null ? data.getTrainName() : "");
        if (data.getPassengerStatus() != null && !data.getPassengerStatus().isEmpty()) {
            PnrStatusResponse.Passenger p = data.getPassengerStatus().get(0);
            sm.setStringData(SessionManager.trainCoach,
                    p.getBookingCoachId() != null ? p.getBookingCoachId() : "");
            sm.setStringData(SessionManager.trainSeat,
                    p.getBookingBerthNo() != null ? p.getBookingBerthNo() : "");
        }

        txtTrainName.setText(data.getTrainName() != null ? data.getTrainName() : "");
        txtTrainNo.setText("#" + (data.getTrainNo() != null ? data.getTrainNo() : ""));
        txtTravelClass.setText(data.getTravelClass() != null ? data.getTravelClass() : "");

        txtDepartureTime.setText(data.getDepartureTime() != null ? data.getDepartureTime() : "--:--");
        txtSourceName.setText(data.getSourceName() != null ? data.getSourceName() : "");
        txtFromCode.setText(data.getFrom() != null ? data.getFrom() : "");

        txtArrivalTime.setText(data.getArrivalTime() != null ? data.getArrivalTime() : "--:--");
        txtDestinationName.setText(data.getDestinationName() != null ? data.getDestinationName() : "");
        txtToCode.setText(data.getTo() != null ? data.getTo() : "");

        String duration = data.getDuration() != null ? data.getDuration().replace(":", "h ") + "m" : "";
        txtDuration.setText(duration);
        txtDoj.setText("Journey: " + (data.getDoj() != null ? data.getDoj() : ""));

        txtBoardingStation.setText(data.getBoardingStationName() != null ? data.getBoardingStationName() : "");
        txtDestinationStation.setText(data.getReservationUptoName() != null ? data.getReservationUptoName() : "");

        buildPassengerRows(data.getPassengerStatus());

        cardPnrResult.setVisibility(View.VISIBLE);
        layoutFeatures.setVisibility(View.GONE);
    }

    private void buildPassengerRows(List<PnrStatusResponse.Passenger> passengers) {
        layoutPassengers.removeAllViews();
        if (passengers == null || passengers.isEmpty()) return;

        for (PnrStatusResponse.Passenger p : passengers) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            rowParams.bottomMargin = dpToPx(8);
            row.setLayoutParams(rowParams);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackgroundResource(R.drawable.rounded_light_bg);
            row.setPadding(dpToPx(12), dpToPx(8), dpToPx(12), dpToPx(8));

            TextView tvNum = new TextView(this);
            tvNum.setText("P" + p.getNumber());
            tvNum.setTextColor(0xFF888888);
            tvNum.setTextSize(13);
            LinearLayout.LayoutParams numParams = new LinearLayout.LayoutParams(dpToPx(32),
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            tvNum.setLayoutParams(numParams);

            TextView tvBerth = new TextView(this);
            tvBerth.setText(p.getBookingCoachId() + " · Berth " + p.getBookingBerthNo()
                    + " (" + p.getBerthTypeFull() + ")");
            tvBerth.setTextColor(0xFF333333);
            tvBerth.setTextSize(13);
            LinearLayout.LayoutParams berthParams = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            berthParams.setMarginStart(dpToPx(8));
            tvBerth.setLayoutParams(berthParams);

            TextView tvStatus = new TextView(this);
            String status = p.getCurrentStatus() != null ? p.getCurrentStatus() : "";
            tvStatus.setText(status);
            tvStatus.setTextSize(12);
            tvStatus.setTextColor("CNF".equalsIgnoreCase(status) ? 0xFF2E7D32 : 0xFFE23744);
            tvStatus.setTypeface(null, android.graphics.Typeface.BOLD);
            tvStatus.setGravity(Gravity.END);

            row.addView(tvNum);
            row.addView(tvBerth);
            row.addView(tvStatus);
            layoutPassengers.addView(row);
        }
    }

    private void setLoadingState(boolean loading) {
        progressPnr.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnSearchTrains.setEnabled(!loading);
        btnSearchTrains.setAlpha(loading ? 0.6f : 1f);
        if (loading) {
            cardPnrResult.setVisibility(View.GONE);
            layoutFeatures.setVisibility(View.VISIBLE);
        }
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null && getCurrentFocus() != null) {
            imm.hideSoftInputFromWindow(getCurrentFocus().getWindowToken(), 0);
        }
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }
}

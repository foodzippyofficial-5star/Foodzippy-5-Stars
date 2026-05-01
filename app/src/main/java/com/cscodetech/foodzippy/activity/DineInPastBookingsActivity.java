package com.cscodetech.foodzippy.activity;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.adapter.DineBookingAdapter;
import com.cscodetech.foodzippy.model.DineBookingItem;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

public class DineInPastBookingsActivity extends AppCompatActivity {

    public static final String EXTRA_PAST_BOOKINGS_JSON = "extra_past_bookings_json";

    private RecyclerView recyclerPastBookings;
    private TextView txtNoPastBookings;
    private DineBookingAdapter dineBookingAdapter;
    private final List<DineBookingItem> pastBookingList = new ArrayList<>();

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dine_past_bookings);

        ImageView imgBack = findViewById(R.id.img_back);
        recyclerPastBookings = findViewById(R.id.recycler_past_bookings);
        txtNoPastBookings = findViewById(R.id.txt_no_past_bookings);

        imgBack.setOnClickListener(v -> finish());

        dineBookingAdapter = new DineBookingAdapter(this, pastBookingList, bookingItem -> openRestaurantDetails(bookingItem));
        recyclerPastBookings.setLayoutManager(new LinearLayoutManager(this));
        recyclerPastBookings.setAdapter(dineBookingAdapter);

        loadPastBookingsFromIntent();
    }

    private void loadPastBookingsFromIntent() {
        String pastBookingJson = getIntent().getStringExtra(EXTRA_PAST_BOOKINGS_JSON);
        if (pastBookingJson == null || pastBookingJson.trim().isEmpty()) {
            showEmptyState();
            return;
        }

        try {
            Type listType = new TypeToken<List<DineBookingItem>>() {
            }.getType();
            List<DineBookingItem> decodedList = new Gson().fromJson(pastBookingJson, listType);

            pastBookingList.clear();
            if (decodedList != null) {
                pastBookingList.addAll(decodedList);
            }

            if (pastBookingList.isEmpty()) {
                showEmptyState();
            } else {
                txtNoPastBookings.setVisibility(android.view.View.GONE);
                recyclerPastBookings.setVisibility(android.view.View.VISIBLE);
                dineBookingAdapter.updateData(new ArrayList<>(pastBookingList));
            }
        } catch (Exception ignored) {
            showEmptyState();
        }
    }

    private void showEmptyState() {
        recyclerPastBookings.setVisibility(android.view.View.GONE);
        txtNoPastBookings.setVisibility(android.view.View.VISIBLE);
    }

    private void openRestaurantDetails(DineBookingItem bookingItem) {
        if (bookingItem == null) {
            return;
        }

        Intent intent = new Intent(this, DineInRestaurantDetailActivity.class);
        intent.putExtra("restaurant_name", bookingItem.getRestaurantName());
        intent.putExtra("rest_id", bookingItem.getRestaurantId());
        intent.putExtra("rest_img", bookingItem.getRestaurantImage());
        startActivity(intent);
    }
}

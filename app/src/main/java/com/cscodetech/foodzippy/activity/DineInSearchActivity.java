package com.cscodetech.foodzippy.activity;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;

import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.cscodetech.foodzippy.adepter.ServiceRestaurantAdapter;
import com.cscodetech.foodzippy.databinding.ActivitySearchRestorentBinding;
import com.cscodetech.foodzippy.model.RestuarantDataItem;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class DineInSearchActivity extends BaseActivity {

    private ActivitySearchRestorentBinding binding;

    private ServiceRestaurantAdapter adapter;
    private final List<RestuarantDataItem> allRestaurants = new ArrayList<>();
    private final List<RestuarantDataItem> filteredRestaurants = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySearchRestorentBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.imgBack.setOnClickListener(v -> finish());

        setupRecyclerView();
        readPassedData();
        applyFilter("");

        binding.edSearch.requestFocus();
        binding.edSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                // No-op
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                applyFilter(s != null ? s.toString() : "");
            }

            @Override
            public void afterTextChanged(Editable s) {
                // No-op
            }
        });
    }

    private void setupRecyclerView() {
        adapter = new ServiceRestaurantAdapter(this, filteredRestaurants, restaurant -> {
            Intent intent = new Intent(DineInSearchActivity.this, DineInRestaurantDetailActivity.class);
            intent.putExtra("restaurant_name", restaurant.getRestTitle());
            intent.putExtra("rest_id", restaurant.getRestId());
            intent.putExtra("rest_img", restaurant.getRestImg());
            intent.putExtra("rest_rating", restaurant.getRestRating());
            intent.putExtra("rest_lats", restaurant.getRestLats());
            intent.putExtra("rest_longs", restaurant.getRestLongs());
            startActivity(intent);
        });

        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        layoutManager.setOrientation(LinearLayoutManager.VERTICAL);
        binding.myRecyclerView.setLayoutManager(layoutManager);
        binding.myRecyclerView.setItemAnimator(new DefaultItemAnimator());
        binding.myRecyclerView.setAdapter(adapter);
    }

    private void readPassedData() {
        String json = getIntent().getStringExtra("restaurants_json");
        if (json == null || json.trim().isEmpty()) {
            return;
        }

        List<RestuarantDataItem> parsedList = new Gson().fromJson(
                json,
                new TypeToken<List<RestuarantDataItem>>() { }.getType()
        );

        if (parsedList != null) {
            allRestaurants.clear();
            allRestaurants.addAll(parsedList);
        }
    }

    private void applyFilter(String rawQuery) {
        String query = rawQuery == null ? "" : rawQuery.trim().toLowerCase(Locale.ROOT);

        filteredRestaurants.clear();
        for (RestuarantDataItem item : allRestaurants) {
            if (matches(item, query)) {
                filteredRestaurants.add(item);
            }
        }

        adapter.updateData(new ArrayList<>(filteredRestaurants));
        boolean hasResults = !filteredRestaurants.isEmpty();
        binding.lvlNotfound.setVisibility(hasResults ? View.GONE : View.VISIBLE);
        binding.myRecyclerView.setVisibility(hasResults ? View.VISIBLE : View.GONE);
    }

    private boolean matches(RestuarantDataItem item, String query) {
        if (item == null) return false;
        if (query.isEmpty()) return true;

        return contains(item.getRestTitle(), query)
                || contains(item.getRestFullAddress(), query)
                || contains(item.getRestDistance(), query)
                || contains(item.getRestRating(), query)
                || contains(item.getRestDeliverytime(), query);
    }

    private boolean contains(String value, String query) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(query);
    }
}

package com.cscodetech.eatggy.activity;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cscodetech.eatggy.R;
import com.cscodetech.eatggy.adapter.SubscriptionMealAdapter;
import com.cscodetech.eatggy.model.SubscriptionMeal;

import java.util.ArrayList;
import java.util.List;

public class SubscriptionDetailActivity extends AppCompatActivity {

    private RecyclerView recyclerMeals;
    private EditText edtSearch;
    private Spinner spinnerDay;
    private TextView tabBreakfast, tabLunch, tabDinner;
    private ImageView imgBack;
    
    private SubscriptionMealAdapter mealAdapter;
    private List<SubscriptionMeal> mealList;
    private String currentMealType = "Breakfast";
    private TextView selectedTab;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_subscription_detail);

        initViews();
        setupTabs();
        setupDaySpinner();
        setupRecyclerView();
        setupSearch();
        loadSampleData();
    }

    private void initViews() {
        imgBack = findViewById(R.id.img_back);
        recyclerMeals = findViewById(R.id.recycler_meals);
        edtSearch = findViewById(R.id.edt_search);
        spinnerDay = findViewById(R.id.spinner_day);
        tabBreakfast = findViewById(R.id.tab_breakfast);
        tabLunch = findViewById(R.id.tab_lunch);
        tabDinner = findViewById(R.id.tab_dinner);

        imgBack.setOnClickListener(v -> finish());
    }

    private void setupTabs() {
        selectedTab = tabBreakfast;
        
        View.OnClickListener tabListener = v -> {
            // Reset all tabs
            tabBreakfast.setTextColor(getResources().getColor(android.R.color.darker_gray));
            tabLunch.setTextColor(getResources().getColor(android.R.color.darker_gray));
            tabDinner.setTextColor(getResources().getColor(android.R.color.darker_gray));
            
            // Set selected tab
            selectedTab = (TextView) v;
            selectedTab.setTextColor(getResources().getColor(android.R.color.holo_green_dark));
            
            // Filter meals
            currentMealType = selectedTab.getText().toString();
            if (mealAdapter != null) {
                mealAdapter.filterByMealType(currentMealType);
            }
        };

        tabBreakfast.setOnClickListener(tabListener);
        tabLunch.setOnClickListener(tabListener);
        tabDinner.setOnClickListener(tabListener);
    }

    private void setupDaySpinner() {
        String[] days = {"All Days", "Day 1", "Day 2", "Day 3", "Day 4", "Day 5", "Day 6", "Day 7"};
        
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, days);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerDay.setAdapter(adapter);

        spinnerDay.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String selectedDay = days[position];
                if (mealAdapter != null) {
                    mealAdapter.filterByDay(selectedDay);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void setupRecyclerView() {
        mealList = new ArrayList<>();
        mealAdapter = new SubscriptionMealAdapter(this, mealList);
        recyclerMeals.setLayoutManager(new LinearLayoutManager(this));
        recyclerMeals.setAdapter(mealAdapter);
    }

    private void setupSearch() {
        edtSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (mealAdapter != null) {
                    mealAdapter.filter(s.toString());
                }
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void loadSampleData() {
        // Sample breakfast items
        mealList.add(new SubscriptionMeal("1", "Aloo Paratha", 
                "North indian Food accompanied with pickle and curd", 
                "120", "", "Day 4", "Breakfast"));
        
        mealList.add(new SubscriptionMeal("2", "Chole Bhature", 
                "Spicy chickpeas served with fluffy fried bread", 
                "140", "", "Day 3", "Breakfast"));
        
        mealList.add(new SubscriptionMeal("3", "Poha", 
                "Flattened rice with peanuts and spices", 
                "80", "", "Day 5", "Breakfast"));
        
        // Sample lunch items
        mealList.add(new SubscriptionMeal("4", "Paneer Butter Masala", 
                "Creamy cottage cheese curry with butter", 
                "180", "", "Day 4", "Lunch"));
        
        mealList.add(new SubscriptionMeal("5", "Dal Makhani", 
                "Creamy black lentils with butter and cream", 
                "150", "", "Day 5", "Lunch"));
        
        mealList.add(new SubscriptionMeal("6", "Rajma Chawal", 
                "Red kidney beans curry with steamed rice", 
                "130", "", "Day 2", "Lunch"));
        
        // Sample dinner items
        mealList.add(new SubscriptionMeal("7", "Vegetable Biryani", 
                "Aromatic rice with mixed vegetables", 
                "200", "", "Day 6", "Dinner"));
        
        mealList.add(new SubscriptionMeal("8", "Fruit Salad", 
                "Fresh seasonal fruits mixed with yogurt and a hint of honey", 
                "100", "", "Day 7", "Breakfast"));

        // Filter to show breakfast by default
        mealAdapter.filterByMealType(currentMealType);
    }
}

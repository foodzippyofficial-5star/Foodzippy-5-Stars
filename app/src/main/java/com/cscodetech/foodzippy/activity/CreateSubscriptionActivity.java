package com.cscodetech.foodzippy.activity;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.adepter.SubscriptionMenuAdapter;
import com.cscodetech.foodzippy.model.SubscriptionMenuItem;

import java.util.ArrayList;
import java.util.List;

public class CreateSubscriptionActivity extends AppCompatActivity implements SubscriptionMenuAdapter.OnItemQuantityChangeListener {

    // Views
    private ImageView imgBack;
    private TextView txtRestaurantName, txtRestName, txtRestAddress, txtRating;
    private CardView cardBreakfast, cardLunch, cardDinner;
    private TextView txtTimeLabel, txtSelectedMeal;
    private CardView cardTimeSelection;
    private GridLayout gridTimeSlots;
    private TextView slot1, slot2, slot3, slot4, slot5;
    private TextView txtDurationLabel;
    private LinearLayout layoutDuration;
    private CardView cardWeekly, cardMonthly;
    private TextView txtMenuLabel;
    private RecyclerView recyclerMenuItems;
    private CardView cardSummary;
    private TextView txtSummaryMeal, txtSummaryTime, txtSummaryDuration, txtSummaryItems, txtSummaryTotal;
    private Button btnCreateSubscription;

    // Data
    private String selectedMealType = "";
    private String selectedTimeSlot = "";
    private String selectedDuration = "";
    private int totalAmount = 0;
    private int selectedItemsCount = 0;

    // Adapter
    private SubscriptionMenuAdapter menuAdapter;
    private List<SubscriptionMenuItem> menuItems = new ArrayList<>();

    // Time slots for each meal type
    private final String[] breakfastSlots = {"7:00 AM", "8:00 AM", "9:00 AM", "10:00 AM", "11:00 AM"};
    private final String[] lunchSlots = {"1:00 PM", "2:00 PM", "3:00 PM", "4:00 PM"};
    private final String[] dinnerSlots = {"7:00 PM", "8:00 PM", "9:00 PM", "10:00 PM"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_subscription);

        initViews();
        setupClickListeners();
        loadDummyMenuItems();
    }

    private void initViews() {
        imgBack = findViewById(R.id.img_back);
        txtRestaurantName = findViewById(R.id.txt_restaurant_name);
        txtRestName = findViewById(R.id.txt_rest_name);
        txtRestAddress = findViewById(R.id.txt_rest_address);
        txtRating = findViewById(R.id.txt_rating);

        cardBreakfast = findViewById(R.id.card_breakfast);
        cardLunch = findViewById(R.id.card_lunch);
        cardDinner = findViewById(R.id.card_dinner);

        txtTimeLabel = findViewById(R.id.txt_time_label);
        txtSelectedMeal = findViewById(R.id.txt_selected_meal);
        cardTimeSelection = findViewById(R.id.card_time_selection);
        gridTimeSlots = findViewById(R.id.grid_time_slots);
        slot1 = findViewById(R.id.slot_1);
        slot2 = findViewById(R.id.slot_2);
        slot3 = findViewById(R.id.slot_3);
        slot4 = findViewById(R.id.slot_4);
        slot5 = findViewById(R.id.slot_5);

        txtDurationLabel = findViewById(R.id.txt_duration_label);
        layoutDuration = findViewById(R.id.layout_duration);
        cardWeekly = findViewById(R.id.card_weekly);
        cardMonthly = findViewById(R.id.card_monthly);

        txtMenuLabel = findViewById(R.id.txt_menu_label);
        recyclerMenuItems = findViewById(R.id.recycler_menu_items);

        cardSummary = findViewById(R.id.card_summary);
        txtSummaryMeal = findViewById(R.id.txt_summary_meal);
        txtSummaryTime = findViewById(R.id.txt_summary_time);
        txtSummaryDuration = findViewById(R.id.txt_summary_duration);
        txtSummaryItems = findViewById(R.id.txt_summary_items);
        txtSummaryTotal = findViewById(R.id.txt_summary_total);

        btnCreateSubscription = findViewById(R.id.btn_create_subscription);

        // Setup RecyclerView
        recyclerMenuItems.setLayoutManager(new LinearLayoutManager(this));
        menuAdapter = new SubscriptionMenuAdapter(this, menuItems, this);
        recyclerMenuItems.setAdapter(menuAdapter);

        // Get restaurant data from intent
        if (getIntent() != null) {
            String restName = getIntent().getStringExtra("rest_name");
            String restAddress = getIntent().getStringExtra("rest_address");
            String rating = getIntent().getStringExtra("rating");

            if (restName != null) {
                txtRestName.setText(restName);
                txtRestaurantName.setText(restName);
            }
            if (restAddress != null) txtRestAddress.setText(restAddress);
            if (rating != null) txtRating.setText(rating);
        }
    }

    private void setupClickListeners() {
        imgBack.setOnClickListener(v -> finish());

        // Meal type selection
        cardBreakfast.setOnClickListener(v -> selectMealType("Breakfast"));
        cardLunch.setOnClickListener(v -> selectMealType("Lunch"));
        cardDinner.setOnClickListener(v -> selectMealType("Dinner"));

        // Time slot selection
        slot1.setOnClickListener(v -> selectTimeSlot(slot1));
        slot2.setOnClickListener(v -> selectTimeSlot(slot2));
        slot3.setOnClickListener(v -> selectTimeSlot(slot3));
        slot4.setOnClickListener(v -> selectTimeSlot(slot4));
        slot5.setOnClickListener(v -> selectTimeSlot(slot5));

        // Duration selection
        cardWeekly.setOnClickListener(v -> selectDuration("Weekly", cardWeekly, cardMonthly));
        cardMonthly.setOnClickListener(v -> selectDuration("Monthly", cardMonthly, cardWeekly));

        // Create subscription
        btnCreateSubscription.setOnClickListener(v -> createSubscription());
    }

    private void selectMealType(String mealType) {
        selectedMealType = mealType;

        // Reset card backgrounds
        cardBreakfast.setCardBackgroundColor(getResources().getColor(android.R.color.white));
        cardLunch.setCardBackgroundColor(getResources().getColor(android.R.color.white));
        cardDinner.setCardBackgroundColor(getResources().getColor(android.R.color.white));

        // Highlight selected card
        switch (mealType) {
            case "Breakfast":
                cardBreakfast.setCardBackgroundColor(0xFFE8F5E9); // Light green
                updateTimeSlots(breakfastSlots);
                txtSelectedMeal.setText("Breakfast Time Slots (7 AM - 11 AM)");
                break;
            case "Lunch":
                cardLunch.setCardBackgroundColor(0xFFE8F5E9);
                updateTimeSlots(lunchSlots);
                txtSelectedMeal.setText("Lunch Time Slots (1 PM - 4 PM)");
                break;
            case "Dinner":
                cardDinner.setCardBackgroundColor(0xFFE8F5E9);
                updateTimeSlots(dinnerSlots);
                txtSelectedMeal.setText("Dinner Time Slots (7 PM - 10 PM)");
                break;
        }

        // Show time selection
        txtTimeLabel.setVisibility(View.VISIBLE);
        cardTimeSelection.setVisibility(View.VISIBLE);

        // Reset time selection
        selectedTimeSlot = "";
        resetTimeSlotSelection();

        updateSummary();
    }

    private void updateTimeSlots(String[] slots) {
        // Hide all slots first
        slot1.setVisibility(View.GONE);
        slot2.setVisibility(View.GONE);
        slot3.setVisibility(View.GONE);
        slot4.setVisibility(View.GONE);
        slot5.setVisibility(View.GONE);

        // Show and set text for available slots
        if (slots.length > 0) {
            slot1.setText(slots[0]);
            slot1.setVisibility(View.VISIBLE);
        }
        if (slots.length > 1) {
            slot2.setText(slots[1]);
            slot2.setVisibility(View.VISIBLE);
        }
        if (slots.length > 2) {
            slot3.setText(slots[2]);
            slot3.setVisibility(View.VISIBLE);
        }
        if (slots.length > 3) {
            slot4.setText(slots[3]);
            slot4.setVisibility(View.VISIBLE);
        }
        if (slots.length > 4) {
            slot5.setText(slots[4]);
            slot5.setVisibility(View.VISIBLE);
        }
    }

    private void resetTimeSlotSelection() {
        slot1.setBackgroundResource(R.drawable.rounded_white_bg);
        slot1.setTextColor(getResources().getColor(android.R.color.black));
        slot2.setBackgroundResource(R.drawable.rounded_white_bg);
        slot2.setTextColor(getResources().getColor(android.R.color.black));
        slot3.setBackgroundResource(R.drawable.rounded_white_bg);
        slot3.setTextColor(getResources().getColor(android.R.color.black));
        slot4.setBackgroundResource(R.drawable.rounded_white_bg);
        slot4.setTextColor(getResources().getColor(android.R.color.black));
        slot5.setBackgroundResource(R.drawable.rounded_white_bg);
        slot5.setTextColor(getResources().getColor(android.R.color.black));
    }

    private void selectTimeSlot(TextView slotView) {
        selectedTimeSlot = slotView.getText().toString();

        // Reset all slots
        resetTimeSlotSelection();

        // Highlight selected slot
        slotView.setBackgroundResource(R.drawable.rounded_red_bg);
        slotView.setTextColor(getResources().getColor(android.R.color.white));

        // Show duration selection
        txtDurationLabel.setVisibility(View.VISIBLE);
        layoutDuration.setVisibility(View.VISIBLE);

        updateSummary();
    }

    private void selectDuration(String duration, CardView selected, CardView other) {
        selectedDuration = duration;

        // Reset backgrounds
        other.setCardBackgroundColor(getResources().getColor(android.R.color.white));
        selected.setCardBackgroundColor(0xFFE8F5E9);

        // Show menu items
        txtMenuLabel.setVisibility(View.VISIBLE);
        recyclerMenuItems.setVisibility(View.VISIBLE);
        cardSummary.setVisibility(View.VISIBLE);

        updateSummary();
    }

    private void loadDummyMenuItems() {
        // Add dummy menu items
        menuItems.add(new SubscriptionMenuItem("1", "Dal Makhani", "Creamy black lentil curry", 120, true));
        menuItems.add(new SubscriptionMenuItem("2", "Paneer Butter Masala", "Cottage cheese in rich gravy", 150, true));
        menuItems.add(new SubscriptionMenuItem("3", "Veg Biryani", "Aromatic rice with vegetables", 140, true));
        menuItems.add(new SubscriptionMenuItem("4", "Roti (4 pcs)", "Fresh wheat bread", 40, true));
        menuItems.add(new SubscriptionMenuItem("5", "Mixed Veg", "Seasonal vegetables curry", 100, true));
        menuItems.add(new SubscriptionMenuItem("6", "Rice", "Steamed basmati rice", 60, true));
        menuItems.add(new SubscriptionMenuItem("7", "Salad", "Fresh garden salad", 50, true));
        menuItems.add(new SubscriptionMenuItem("8", "Raita", "Yogurt with cucumber", 40, true));

        menuAdapter.notifyDataSetChanged();
    }

    @Override
    public void onQuantityChanged(int totalItems, int totalPrice) {
        selectedItemsCount = totalItems;
        totalAmount = totalPrice;

        // Multiply by days based on duration
        if (selectedDuration.equals("Weekly")) {
            totalAmount = totalPrice * 7;
        } else if (selectedDuration.equals("Monthly")) {
            totalAmount = totalPrice * 30;
        }

        updateSummary();
    }

    private void updateSummary() {
        txtSummaryMeal.setText(selectedMealType.isEmpty() ? "-" : selectedMealType);
        txtSummaryTime.setText(selectedTimeSlot.isEmpty() ? "-" : selectedTimeSlot);
        txtSummaryDuration.setText(selectedDuration.isEmpty() ? "-" : selectedDuration);
        txtSummaryItems.setText(String.valueOf(selectedItemsCount));
        txtSummaryTotal.setText("₹" + totalAmount);
    }

    private void createSubscription() {
        // Validate selections
        if (selectedMealType.isEmpty()) {
            Toast.makeText(this, "Please select a meal type", Toast.LENGTH_SHORT).show();
            return;
        }
        if (selectedTimeSlot.isEmpty()) {
            Toast.makeText(this, "Please select a delivery time", Toast.LENGTH_SHORT).show();
            return;
        }
        if (selectedDuration.isEmpty()) {
            Toast.makeText(this, "Please select subscription duration", Toast.LENGTH_SHORT).show();
            return;
        }
        if (selectedItemsCount == 0) {
            Toast.makeText(this, "Please add at least one item", Toast.LENGTH_SHORT).show();
            return;
        }

        // Show success message (locally for now)
        Toast.makeText(this, "Subscription Plan Created Successfully!\n" +
                "Meal: " + selectedMealType + "\n" +
                "Time: " + selectedTimeSlot + "\n" +
                "Duration: " + selectedDuration + "\n" +
                "Total: ₹" + totalAmount, Toast.LENGTH_LONG).show();

        finish();
    }
}

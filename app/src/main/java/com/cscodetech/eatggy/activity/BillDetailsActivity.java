package com.cscodetech.eatggy.activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.cscodetech.eatggy.R;

public class BillDetailsActivity extends AppCompatActivity {

    private TextView txtRestaurantName, txtLocation;
    private TextView txtRestaurantDetailName, txtRestaurantTiming;
    private TextView txtCoverCharge, txtPlanAmount, txtTotalAmount;
    private TextView txtToday, txtLunch, txtForOne;
    private TextView btnProceedToPay;
    private ImageView imgBack;

    private String restaurantName;
    private int numberOfGuests = 1;
    private String selectedDate = "";
    private String selectedTime = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bill_details);

        initViews();
        loadDataFromIntent();
        setupClickListeners();
        calculateBill();
    }

    private void initViews() {
        imgBack = findViewById(R.id.img_back);
        txtRestaurantName = findViewById(R.id.txt_restaurant_name);
        txtLocation = findViewById(R.id.txt_location);
        txtRestaurantDetailName = findViewById(R.id.txt_restaurant_detail_name);
        txtRestaurantTiming = findViewById(R.id.txt_restaurant_timing);
        
        txtCoverCharge = findViewById(R.id.txt_cover_charge);
        txtPlanAmount = findViewById(R.id.txt_plan_amount);
        txtTotalAmount = findViewById(R.id.txt_total_amount);
        
        txtToday = findViewById(R.id.txt_today);
        txtLunch = findViewById(R.id.txt_lunch);
        txtForOne = findViewById(R.id.txt_for_one);
        
        btnProceedToPay = findViewById(R.id.btn_proceed_to_pay);
    }

    private void loadDataFromIntent() {
        Intent intent = getIntent();
        restaurantName = intent.getStringExtra("restaurant_name");
        numberOfGuests = intent.getIntExtra("number_of_guests", 1);
        selectedDate = intent.getStringExtra("selected_date");
        selectedTime = intent.getStringExtra("selected_time");

        if (restaurantName != null) {
            txtRestaurantName.setText(restaurantName);
            txtRestaurantDetailName.setText(restaurantName);
        } else {
            txtRestaurantName.setText("Cheeligoal Veg Restaurant");
            txtRestaurantDetailName.setText("Cheeligoal Veg Restaurant");
        }

        txtLocation.setText("Jaipur");
        
        // Set timing based on selected date and time
        if (selectedDate != null && selectedTime != null) {
            txtRestaurantTiming.setText(selectedDate + " | " + selectedTime + " | 5:30 PM to 10:30 PM");
        } else {
            txtRestaurantTiming.setText("Tue, 10:30 PM | 5:30 PM to 10:30 PM");
        }

        // Update guest count in tab
        txtForOne.setText("for " + numberOfGuests);
    }

    private void setupClickListeners() {
        imgBack.setOnClickListener(v -> finish());

        // Tab selection listeners
        txtToday.setOnClickListener(v -> selectTab(txtToday));
        txtLunch.setOnClickListener(v -> selectTab(txtLunch));
        txtForOne.setOnClickListener(v -> selectTab(txtForOne));

        btnProceedToPay.setOnClickListener(v -> {
            // Proceed to payment
            Toast.makeText(this, "Proceeding to payment...", Toast.LENGTH_SHORT).show();
            // TODO: Navigate to payment activity
            // Intent paymentIntent = new Intent(this, PaymentActivity.class);
            // paymentIntent.putExtra("total_amount", calculateTotal());
            // startActivity(paymentIntent);
        });
    }

    private void selectTab(TextView selectedTab) {
        // Reset all tabs
        txtToday.setBackgroundColor(0x00000000); // Transparent
        txtToday.setTextColor(0xFF666666);
        txtLunch.setBackgroundColor(0x00000000);
        txtLunch.setTextColor(0xFF666666);
        txtForOne.setBackgroundColor(0x00000000);
        txtForOne.setTextColor(0xFF666666);

        // Highlight selected tab
        selectedTab.setBackgroundColor(0xFFE23744); // Red color
        selectedTab.setTextColor(0xFFFFFFFF); // White color
    }

    private void calculateBill() {
        // Cover charge per person
        int coverChargePerPerson = 119;
        int coverCharge = coverChargePerPerson * numberOfGuests;
        
        // Plus plan discount
        int planAmount = 1;
        
        // Calculate discount (example: 15% off)
        int discount = (int) (coverCharge * 0.15);
        
        // Total to pay
        int totalAmount = coverCharge + planAmount - discount;
        
        // Update UI
        txtCoverCharge.setText("₹" + coverCharge);
        txtPlanAmount.setText("₹" + planAmount);
        txtTotalAmount.setText("₹" + totalAmount);
    }

    private int calculateTotal() {
        int coverChargePerPerson = 119;
        int coverCharge = coverChargePerPerson * numberOfGuests;
        int planAmount = 1;
        int discount = (int) (coverCharge * 0.15);
        return coverCharge + planAmount - discount;
    }
}

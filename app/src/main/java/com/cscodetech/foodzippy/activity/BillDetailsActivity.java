package com.cscodetech.foodzippy.activity;

import android.app.Dialog;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.model.User;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import org.json.JSONObject;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class BillDetailsActivity extends AppCompatActivity {

    private static final String TAG = "BillDetailsActivity";

    private TextView txtRestaurantName, txtLocation;
    private TextView txtRestaurantDetailName, txtRestaurantTiming;
    private TextView txtCoverCharge, txtCoverChargeLabel, txtTotalAmount;
    private TextView btnProceedToPay;
    private ImageView imgBack;

    private String restaurantName;
    private String restaurantId;
    private int numberOfGuests = 1;
    private String selectedDate = "";
    private String selectedDateDisplay = "";
    private String selectedTime = "";
    private String mealType = "";
    private double perGuestAmount = 0;
    private double totalAmount = 0;
    
    private SessionManager sessionManager;
    private String bookingId = "";
    private String specialRequest = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // Make status bar transparent and extend layout to status bar
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            Window window = getWindow();
            window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
            window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
            window.setStatusBarColor(ContextCompat.getColor(this, android.R.color.transparent));
            
            // Make content appear behind status bar
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                window.getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                );
            } else {
                window.getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                );
            }
        }
        
        setContentView(R.layout.activity_bill_details);

        sessionManager = new SessionManager(this);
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
        txtCoverChargeLabel = findViewById(R.id.txt_cover_charge_label);
        txtTotalAmount = findViewById(R.id.txt_total_amount);
        
        btnProceedToPay = findViewById(R.id.btn_proceed_to_pay);
    }

    private void loadDataFromIntent() {
        Intent intent = getIntent();
        restaurantName = intent.getStringExtra("restaurant_name");
        restaurantId = intent.getStringExtra("rest_id");
        numberOfGuests = intent.getIntExtra("number_of_guests", 1);
        selectedDate = intent.getStringExtra("selected_date");
        selectedDateDisplay = intent.getStringExtra("selected_date_display");
        selectedTime = intent.getStringExtra("selected_time");
        mealType = intent.getStringExtra("meal_type");
        perGuestAmount = intent.getDoubleExtra("per_guest_amount", 0);
        totalAmount = intent.getDoubleExtra("total_amount", 0);

        if (restaurantName != null) {
            txtRestaurantName.setText(restaurantName);
            txtRestaurantDetailName.setText(restaurantName);
        } else {
            txtRestaurantName.setText("Restaurant");
            txtRestaurantDetailName.setText("Restaurant");
        }

        txtLocation.setText("Jaipur");
        
        // Set timing based on selected date and time
        String timingText = "";
        if (selectedDateDisplay != null && !selectedDateDisplay.isEmpty()) {
            timingText += selectedDateDisplay;
        }
        if (selectedTime != null && !selectedTime.isEmpty()) {
            timingText += " | " + selectedTime;
        }
        if (mealType != null && !mealType.isEmpty()) {
            timingText += " | " + mealType;
        }
        
        if (!timingText.isEmpty()) {
            txtRestaurantTiming.setText(timingText);
        } else {
            txtRestaurantTiming.setText("Select date and time");
        }
    }

    private void setupClickListeners() {
        imgBack.setOnClickListener(v -> finish());

        btnProceedToPay.setOnClickListener(v -> {
            // Show dialog to get special request, then book table
            showSpecialRequestDialog();
        });
    }

    private void calculateBill() {
        // Use per_guest_amount from API if available, otherwise use default
        double coverChargePerPerson = perGuestAmount > 0 ? perGuestAmount : 119;
        double coverCharge = coverChargePerPerson * numberOfGuests;
        
        // Plus plan discount
        double planAmount = 1;
        
        // Calculate discount (example: 15% off)
        double discount = coverCharge * 0.15;
        
        // Total to pay
        double finalTotal = coverCharge + planAmount - discount;
        
        // Update UI
        txtCoverCharge.setText("₹" + String.format("%.0f", coverCharge));
        txtCoverChargeLabel.setText("Cover Charges for " + numberOfGuests);
        txtTotalAmount.setText("₹" + String.format("%.0f", finalTotal));
    }

    private double calculateTotal() {
        double coverChargePerPerson = perGuestAmount > 0 ? perGuestAmount : 119;
        double coverCharge = coverChargePerPerson * numberOfGuests;
        double planAmount = 1;
        double discount = coverCharge * 0.15;
        return coverCharge + planAmount - discount;
    }

    private void showSpecialRequestDialog() {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_special_request);
        dialog.setCancelable(true);

        Window window = dialog.getWindow();
        if (window != null) {
            window.setLayout(
                (int) (getResources().getDisplayMetrics().widthPixels * 0.9),
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT
            );
            window.setBackgroundDrawableResource(android.R.color.transparent);
        }

        EditText edtSpecialRequest = dialog.findViewById(R.id.edt_special_request);
        CardView btnConfirm = dialog.findViewById(R.id.btn_confirm);
        CardView btnCancel = dialog.findViewById(R.id.btn_cancel);

        btnConfirm.setOnClickListener(v -> {
            specialRequest = edtSpecialRequest.getText().toString().trim();
            dialog.dismiss();
            // Open payment first, booking will happen after payment success
            openPaymentBottomSheet();
        });

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        dialog.show();
    }

    private void openPaymentBottomSheet() {
        double amountToPay = calculateTotal();
        PaymentBottomSheetFragment fragment = PaymentBottomSheetFragment.newInstance(
                restaurantName != null ? restaurantName : "Booking",
                amountToPay,
                "dinein",
                "",
                restaurantId != null ? restaurantId : "0"
        );
        
        // Set listener for payment success
        fragment.setOnPaymentSuccessListener((transactionId) -> {
            // After payment success, book the table
            bookTableAfterPayment(transactionId);
        });
        
        fragment.show(getSupportFragmentManager(), "payment_bottom_sheet");
    }

    private void bookTableAfterPayment(String transactionId) {
        try {
            User user = sessionManager.getUserDetails(SessionManager.user);
            String userId = "0";
            String customerName = "Guest";
            String customerPhone = "";
            String customerEmail = "";

            if (user != null) {
                userId = user.getId() != null ? user.getId() : "0";
                customerName = user.getName() != null ? user.getName() : "Guest";
                customerPhone = user.getMobile() != null ? user.getMobile() : "";
                customerEmail = customerPhone.isEmpty() ? "" : customerPhone + "@customer.com";
            }

            JSONObject jsonObject = new JSONObject();
            jsonObject.put("uid", userId);
            jsonObject.put("rest_id", restaurantId != null ? restaurantId : "0");
            jsonObject.put("number_of_guests", numberOfGuests);
            jsonObject.put("visiting_date", selectedDate != null ? selectedDate : "");
            jsonObject.put("meal_type", mealType != null ? mealType : "");
            jsonObject.put("booking_time", selectedTime != null ? selectedTime : "");
            jsonObject.put("customer_name", customerName);
            jsonObject.put("customer_phone", customerPhone);
            jsonObject.put("customer_email", customerEmail);
            jsonObject.put("special_request", specialRequest);
            jsonObject.put("transaction_id", transactionId);

            Log.d(TAG, "Booking table after payment: " + jsonObject.toString());

            RequestBody requestBody = RequestBody.create(
                    MediaType.parse("application/json; charset=utf-8"),
                    jsonObject.toString()
            );

            APIClient.getInterface().bookDineTable(requestBody).enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    Log.d(TAG, "Booking response: " + (response.body() != null ? response.body().toString() : "null"));

                    if (response.isSuccessful() && response.body() != null) {
                        try {
                            JsonObject body = response.body();
                            String result = body.has("Result") ? body.get("Result").getAsString() : 
                                           (body.has("result") ? body.get("result").getAsString() : "false");
                            
                            if ("true".equalsIgnoreCase(result)) {
                                String message = body.has("ResponseMsg") ? body.get("ResponseMsg").getAsString() : "Table booked successfully!";
                                Toast.makeText(BillDetailsActivity.this, message, Toast.LENGTH_LONG).show();
                                
                                // Navigate back to restaurant detail page
                                finish();
                            } else {
                                String message = body.has("ResponseMsg") ? body.get("ResponseMsg").getAsString() :
                                               (body.has("message") ? body.get("message").getAsString() : "Failed to book table");
                                Toast.makeText(BillDetailsActivity.this, message, Toast.LENGTH_SHORT).show();
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Parse error: " + e.getMessage());
                            Toast.makeText(BillDetailsActivity.this, "Table booked successfully!", Toast.LENGTH_LONG).show();
                            finish();
                        }
                    } else {
                        Toast.makeText(BillDetailsActivity.this, "Failed to confirm booking", Toast.LENGTH_SHORT).show();
                    }
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    Log.e(TAG, "Booking failed: " + t.getMessage());
                    Toast.makeText(BillDetailsActivity.this, "Network error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                }
            });

        } catch (Exception e) {
            Log.e(TAG, "Error: " + e.getMessage());
            Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
}

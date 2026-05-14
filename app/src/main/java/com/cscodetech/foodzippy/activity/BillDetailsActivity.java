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
import android.widget.LinearLayout;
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

import java.util.Locale;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class BillDetailsActivity extends AppCompatActivity {

    private static final String TAG = "BillDetailsActivity";
    private static final double PLUS_DINEIN_DISCOUNT_PERCENT = 30.0;

    private TextView txtRestaurantName, txtLocation;
    private TextView txtRestaurantDetailName, txtRestaurantTiming;
    private TextView txtCoverCharge, txtCoverChargeLabel, txtTotalAmount;
    private LinearLayout lvlPlusMembershipStatus;
    private TextView txtPlusMembershipSubtitle, txtPlusMembershipSavings;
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
    private boolean hasActivePlusMembership = false;
    private boolean isMembershipCheckInProgress = false;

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
        checkUserMembershipForDineInDiscount();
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
        lvlPlusMembershipStatus = findViewById(R.id.lvl_plus_membership_status);
        txtPlusMembershipSubtitle = findViewById(R.id.txt_plus_membership_subtitle);
        txtPlusMembershipSavings = findViewById(R.id.txt_plus_membership_savings);
        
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
            if (isMembershipCheckInProgress) {
                Toast.makeText(this, "Please wait, checking Plus benefits...", Toast.LENGTH_SHORT).show();
                return;
            }
            // Show dialog to get special request, then book table
            showSpecialRequestDialog();
        });
    }

    private void calculateBill() {
        double coverCharge = getBaseCoverCharge();
        double discount = calculateDiscountAmount(coverCharge);
        double finalTotal = Math.max(0, coverCharge - discount);

        String label = "Cover Charges for " + numberOfGuests;

        txtCoverCharge.setText(formatCurrency(coverCharge));
        txtCoverChargeLabel.setText(label);
        txtTotalAmount.setText(formatCurrency(finalTotal));
        updatePlusMembershipStatusUi(discount);
    }

    private double calculateTotal() {
        double coverCharge = getBaseCoverCharge();
        double discount = calculateDiscountAmount(coverCharge);
        return Math.max(0, coverCharge - discount);
    }

    private double getBaseCoverCharge() {
        if (totalAmount > 0) {
            return totalAmount;
        }
        double coverChargePerPerson = perGuestAmount > 0 ? perGuestAmount : 119;
        return Math.max(0, coverChargePerPerson * numberOfGuests);
    }

    private double calculateDiscountAmount(double baseAmount) {
        if (!hasActivePlusMembership) {
            return 0;
        }
        return (baseAmount * PLUS_DINEIN_DISCOUNT_PERCENT) / 100.0;
    }

    private String formatCurrency(double amount) {
        return "₹" + String.format(Locale.US, "%.0f", Math.max(0, amount));
    }

    private void updatePlusMembershipStatusUi(double discountAmount) {
        if (lvlPlusMembershipStatus == null || txtPlusMembershipSubtitle == null || txtPlusMembershipSavings == null) {
            return;
        }

        if (isMembershipCheckInProgress) {
            lvlPlusMembershipStatus.setVisibility(View.VISIBLE);
            txtPlusMembershipSubtitle.setText("Checking Plus membership benefits...");
            txtPlusMembershipSavings.setVisibility(View.GONE);
            return;
        }

        if (hasActivePlusMembership && discountAmount > 0) {
            lvlPlusMembershipStatus.setVisibility(View.VISIBLE);
            txtPlusMembershipSubtitle.setText("30% OFF on Dine-In cover charges");
            txtPlusMembershipSavings.setVisibility(View.VISIBLE);
            txtPlusMembershipSavings.setText("You saved " + formatCurrency(discountAmount) + " on this booking");
        } else {
            lvlPlusMembershipStatus.setVisibility(View.GONE);
            txtPlusMembershipSavings.setVisibility(View.VISIBLE);
        }
    }

    private void checkUserMembershipForDineInDiscount() {
        try {
            User user = sessionManager.getUserDetails(SessionManager.user);
            if (user == null || user.getId() == null || user.getId().trim().isEmpty()) {
                hasActivePlusMembership = false;
                isMembershipCheckInProgress = false;
                calculateBill();
                return;
            }

            JSONObject jsonObject = new JSONObject();
            jsonObject.put("user_id", user.getId());

            RequestBody requestBody = RequestBody.create(
                    MediaType.parse("application/json; charset=utf-8"),
                    jsonObject.toString()
            );

            isMembershipCheckInProgress = true;
            calculateBill();

            APIClient.getInterface().checkUserMembership(requestBody).enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    isMembershipCheckInProgress = false;

                    boolean membershipActive = false;
                    if (response.isSuccessful() && response.body() != null) {
                        JsonObject result = response.body();
                        boolean success = isMembershipResponseSuccess(result);
                        if (success) {
                            membershipActive = getJsonBooleanFlexible(result, "has_membership", false);
                            if (!membershipActive && result.has("membership_details")
                                    && result.get("membership_details") != null
                                    && result.get("membership_details").isJsonObject()) {
                                JsonObject membershipDetails = result.getAsJsonObject("membership_details");
                                String status = membershipDetails.has("status") && !membershipDetails.get("status").isJsonNull()
                                        ? membershipDetails.get("status").getAsString()
                                        : "";
                                membershipActive = "active".equalsIgnoreCase(status);
                            }
                        }
                    }

                    hasActivePlusMembership = membershipActive;
                    calculateBill();
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    Log.e(TAG, "Membership check failed: " + t.getMessage());
                    isMembershipCheckInProgress = false;
                    hasActivePlusMembership = false;
                    calculateBill();
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "Unable to check membership: " + e.getMessage());
            isMembershipCheckInProgress = false;
            hasActivePlusMembership = false;
            calculateBill();
        }
    }

    private boolean isMembershipResponseSuccess(JsonObject result) {
        if (result == null) {
            return false;
        }
        try {
            String responseCode = result.has("ResponseCode") && !result.get("ResponseCode").isJsonNull()
                    ? result.get("ResponseCode").getAsString() : "";
            String responseResult = result.has("Result") && !result.get("Result").isJsonNull()
                    ? result.get("Result").getAsString() : "";
            return "200".equals(responseCode)
                    || "1".equals(responseCode)
                    || "true".equalsIgnoreCase(responseResult);
        } catch (Exception e) {
            return false;
        }
    }

    private boolean getJsonBooleanFlexible(JsonObject object, String key, boolean fallback) {
        try {
            if (object == null || key == null || !object.has(key) || object.get(key).isJsonNull()) {
                return fallback;
            }

            String raw = object.get(key).getAsString();
            if (raw == null) {
                return fallback;
            }
            String normalized = raw.trim().toLowerCase(Locale.US);
            if ("1".equals(normalized) || "true".equals(normalized) || "yes".equals(normalized)) {
                return true;
            }
            if ("0".equals(normalized) || "false".equals(normalized) || "no".equals(normalized)) {
                return false;
            }
            return fallback;
        } catch (Exception e) {
            return fallback;
        }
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

            double coverCharge = getBaseCoverCharge();
            double discountAmount = calculateDiscountAmount(coverCharge);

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
            jsonObject.put("discount", discountAmount);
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

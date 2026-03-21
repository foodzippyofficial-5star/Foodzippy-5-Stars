package com.cscodetech.foodzippy.activity;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.model.PaymentItem;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.utiles.CustPrograssbar;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.razorpay.Checkout;
import com.razorpay.PaymentData;
import com.razorpay.PaymentResultWithDataListener;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class SbiCreditCardActivity extends AppCompatActivity implements PaymentResultWithDataListener {

    private static final String TAG = "SbiCreditCard";
    
    private ImageView imgBack;
    private CardView cardRazorpay, cardStripe;
    private EditText edtAmount;
    private TextView btnAmount100, btnAmount500, btnAmount1000;
    
    private SessionManager sessionManager;
    private CustPrograssbar custPrograssbar;
    private double amount = 0.0;
    
    private List<PaymentItem> paymentList = new ArrayList<>();
    private PaymentItem razorpayItem = null;
    private PaymentItem stripeItem = null;
    
    // SBI Order details
    private String sbiTransactionId = "";
    private String sbiOrderId = "";
    private String sbiRazorpayKey = "";
    private int sbiCashbackAmount = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sbi_credit_card);

        sessionManager = new SessionManager(this);
        custPrograssbar = new CustPrograssbar();
        
        initViews();
        setupListeners();
        fetchPaymentGateways();
    }

    private void initViews() {
        imgBack = findViewById(R.id.img_back);
        cardRazorpay = findViewById(R.id.card_razorpay);
        cardStripe = findViewById(R.id.card_stripe);
        edtAmount = findViewById(R.id.edt_amount);
        btnAmount100 = findViewById(R.id.btn_amount_100);
        btnAmount500 = findViewById(R.id.btn_amount_500);
        btnAmount1000 = findViewById(R.id.btn_amount_1000);
    }

    private void setupListeners() {
        imgBack.setOnClickListener(v -> onBackPressed());

        // Amount input listener
        edtAmount.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                try {
                    if (s.toString().isEmpty()) {
                        amount = 0.0;
                    } else {
                        amount = Double.parseDouble(s.toString());
                    }
                } catch (NumberFormatException e) {
                    amount = 0.0;
                }
            }
        });

        // Quick amount buttons
        btnAmount100.setOnClickListener(v -> {
            amount = 100.0;
            edtAmount.setText("100");
            edtAmount.setSelection(edtAmount.getText().length());
        });

        btnAmount500.setOnClickListener(v -> {
            amount = 500.0;
            edtAmount.setText("500");
            edtAmount.setSelection(edtAmount.getText().length());
        });

        btnAmount1000.setOnClickListener(v -> {
            amount = 1000.0;
            edtAmount.setText("1000");
            edtAmount.setSelection(edtAmount.getText().length());
        });

        // Razorpay option
        cardRazorpay.setOnClickListener(v -> {
            if (!validateAmount()) return;
            // Call SBI Add Money API first
            createSbiOrder("razorpay");
        });

        // Stripe option
        cardStripe.setOnClickListener(v -> {
            if (!validateAmount()) return;
            // Call SBI Add Money API first for Stripe
            createSbiOrder("stripe");
        });
    }

    private boolean validateAmount() {
        if (amount <= 0) {
            Toast.makeText(this, "Please enter amount", Toast.LENGTH_SHORT).show();
            edtAmount.requestFocus();
            return false;
        }
        if (amount < 1) {
            Toast.makeText(this, "Minimum amount is ₹1", Toast.LENGTH_SHORT).show();
            edtAmount.requestFocus();
            return false;
        }
        if (amount > 100000) {
            Toast.makeText(this, "Maximum amount is ₹1,00,000", Toast.LENGTH_SHORT).show();
            edtAmount.requestFocus();
            return false;
        }
        return true;
    }
    
    private void fetchPaymentGateways() {
        custPrograssbar.prograssCreate(this);
        
        JSONObject jsonObject = new JSONObject();
        try {
            jsonObject.put("uid", sessionManager.getUserDetails(SessionManager.user).getId());
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        RequestBody requestBody = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
        
        Call<JsonObject> call = APIClient.getInterface().paymentlist(requestBody);
        call.enqueue(new Callback<JsonObject>() {
            @Override
            public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                custPrograssbar.closePrograssBar();
                
                if (response.isSuccessful() && response.body() != null) {
                    try {
                        String responseData = response.body().toString();
                        JSONObject jsonObject = new JSONObject(responseData);
                        
                        if (jsonObject.getString("Result").equalsIgnoreCase("true")) {
                            Gson gson = new Gson();
                            PaymentItem[] items = gson.fromJson(jsonObject.getJSONArray("paymentdata").toString(), PaymentItem[].class);
                            
                            for (PaymentItem item : items) {
                                if (item.getmTitle().equalsIgnoreCase("Razorpay") && 
                                    (item.getmStatus() == null || item.getmStatus().equals("1"))) {
                                    razorpayItem = item;
                                    Log.d(TAG, "Razorpay configured: " + item.getmAttributes());
                                } else if (item.getmTitle().equalsIgnoreCase("Stripe") && 
                                          (item.getmStatus() == null || item.getmStatus().equals("1"))) {
                                    stripeItem = item;
                                    Log.d(TAG, "Stripe configured: " + item.getmAttributes());
                                }
                            }
                            
                            // Update UI based on availability
                            if (razorpayItem == null) {
                                cardRazorpay.setVisibility(View.GONE);
                            }
                            if (stripeItem == null) {
                                cardStripe.setVisibility(View.GONE);
                            }
                            
                        } else {
                            Toast.makeText(SbiCreditCardActivity.this, 
                                "Payment methods not available", Toast.LENGTH_SHORT).show();
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                        Toast.makeText(SbiCreditCardActivity.this, 
                            "Error loading payment methods", Toast.LENGTH_SHORT).show();
                    }
                }
            }

            @Override
            public void onFailure(Call<JsonObject> call, Throwable t) {
                custPrograssbar.closePrograssBar();
                Log.e(TAG, "API Error: " + t.getMessage());
                Toast.makeText(SbiCreditCardActivity.this, 
                    "Failed to load payment methods", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void createSbiOrder(String paymentMethod) {
        custPrograssbar.prograssCreate(this);
        
        JSONObject jsonObject = new JSONObject();
        try {
            jsonObject.put("uid", sessionManager.getUserDetails(SessionManager.user).getId());
            jsonObject.put("amount", (int) amount);
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        RequestBody requestBody = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
        
        Call<JsonObject> call = APIClient.getInterface().sbiAddMoney(requestBody);
        call.enqueue(new Callback<JsonObject>() {
            @Override
            public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                custPrograssbar.closePrograssBar();
                
                if (response.isSuccessful() && response.body() != null) {
                    try {
                        JsonObject jsonResponse = response.body();
                        Log.d(TAG, "SBI Order Response: " + jsonResponse.toString());
                        
                        String responseCode = jsonResponse.get("ResponseCode").getAsString();
                        String result = jsonResponse.get("Result").getAsString();
                        
                        if (responseCode.equals("200") && result.equals("true")) {
                            // Store order details
                            sbiRazorpayKey = jsonResponse.get("razorpay_key").getAsString();
                            sbiOrderId = jsonResponse.get("order_id").getAsString();
                            sbiTransactionId = jsonResponse.get("transaction_id").getAsString();
                            sbiCashbackAmount = jsonResponse.get("cashback_amount").getAsInt();
                            
                            Log.d(TAG, "Order created - Order ID: " + sbiOrderId + ", Transaction ID: " + sbiTransactionId);
                            
                            // Open payment gateway
                            if (paymentMethod.equals("razorpay")) {
                                openRazorpayPayment();
                            } else {
                                openStripePayment();
                            }
                        } else {
                            String msg = jsonResponse.has("ResponseMsg") ? 
                                jsonResponse.get("ResponseMsg").getAsString() : "Order creation failed";
                            Toast.makeText(SbiCreditCardActivity.this, msg, Toast.LENGTH_SHORT).show();
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                        Log.e(TAG, "Error parsing response: " + e.getMessage());
                        Toast.makeText(SbiCreditCardActivity.this, 
                            "Error creating order", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(SbiCreditCardActivity.this, 
                        "Server error. Please try again.", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<JsonObject> call, Throwable t) {
                custPrograssbar.closePrograssBar();
                Log.e(TAG, "API Error: " + t.getMessage());
                Toast.makeText(SbiCreditCardActivity.this, 
                    "Network error. Please check your connection.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void openRazorpayPayment() {
        try {
            Checkout checkout = new Checkout();
            checkout.setKeyID(sbiRazorpayKey);
            
            JSONObject options = new JSONObject();
            options.put("name", getResources().getString(R.string.app_name));
            options.put("description", "SBI Credit Card Cashback");
            options.put("order_id", sbiOrderId);
            options.put("currency", "INR");
            options.put("amount", (int)(amount * 100)); // Amount in paise
            
            JSONObject prefill = new JSONObject();
            if (sessionManager.getUserDetails(SessionManager.user).getMobile() != null) {
                prefill.put("contact", sessionManager.getUserDetails(SessionManager.user).getMobile());
            }
            options.put("prefill", prefill);
            
            JSONObject theme = new JSONObject();
            theme.put("color", "#E23744");
            options.put("theme", theme);
            
            Log.d(TAG, "Opening Razorpay with options: " + options.toString());
            checkout.open(this, options);
            
        } catch (Exception e) {
            e.printStackTrace();
            Log.e(TAG, "Razorpay Error: " + e.getMessage());
            Toast.makeText(this, "Error opening Razorpay: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void openStripePayment() {
        // For Stripe, we need to handle differently
        // For now, showing a message
        Toast.makeText(this, "Stripe payment coming soon for SBI", Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onPaymentSuccess(String razorpayPaymentId, PaymentData paymentData) {
        try {
            Log.d(TAG, "Payment Success!");
            Log.d(TAG, "Payment ID: " + razorpayPaymentId);
            Log.d(TAG, "Order ID: " + paymentData.getOrderId());
            Log.d(TAG, "Signature: " + paymentData.getSignature());
            
            // Call verify payment API
            verifySbiPayment(razorpayPaymentId, paymentData.getOrderId(), paymentData.getSignature());
            
        } catch (Exception e) {
            e.printStackTrace();
            Log.e(TAG, "Error in payment success: " + e.getMessage());
            Toast.makeText(this, "Payment successful but verification failed", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onPaymentError(int code, String description, PaymentData paymentData) {
        Log.e(TAG, "Payment Failed! Error Code: " + code + ", Description: " + description);
        Toast.makeText(this, "Payment failed: " + description, Toast.LENGTH_LONG).show();
    }

    private void verifySbiPayment(String paymentId, String orderId, String signature) {
        custPrograssbar.prograssCreate(this);
        
        JSONObject jsonObject = new JSONObject();
        try {
            jsonObject.put("razorpay_payment_id", paymentId);
            jsonObject.put("razorpay_order_id", orderId);
            jsonObject.put("razorpay_signature", signature);
            jsonObject.put("transaction_id", sbiTransactionId);
            
            Log.d(TAG, "Verifying payment with: " + jsonObject.toString());
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        RequestBody requestBody = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
        
        Call<JsonObject> call = APIClient.getInterface().sbiPaymentVerify(requestBody);
        call.enqueue(new Callback<JsonObject>() {
            @Override
            public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                custPrograssbar.closePrograssBar();
                
                if (response.isSuccessful() && response.body() != null) {
                    try {
                        JsonObject jsonResponse = response.body();
                        Log.d(TAG, "Verify Response: " + jsonResponse.toString());
                        
                        String responseCode = jsonResponse.get("ResponseCode").getAsString();
                        String result = jsonResponse.get("Result").getAsString();
                        String responseMsg = jsonResponse.get("ResponseMsg").getAsString();
                        
                        if (responseCode.equals("200") && result.equals("true")) {
                            // Payment verified successfully
                            showSuccessDialog(responseMsg);
                        } else {
                            Toast.makeText(SbiCreditCardActivity.this, responseMsg, Toast.LENGTH_LONG).show();
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                        Log.e(TAG, "Error parsing verify response: " + e.getMessage());
                        Toast.makeText(SbiCreditCardActivity.this, 
                            "Payment verification error", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(SbiCreditCardActivity.this, 
                        "Verification failed. Please contact support.", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<JsonObject> call, Throwable t) {
                custPrograssbar.closePrograssBar();
                Log.e(TAG, "Verify API Error: " + t.getMessage());
                Toast.makeText(SbiCreditCardActivity.this, 
                    "Network error during verification", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showSuccessDialog(String message) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("🎉 Success!");
        builder.setMessage(message + "\n\nCashback: ₹" + sbiCashbackAmount);
        builder.setCancelable(false);
        builder.setPositiveButton("OK", (dialog, which) -> {
            dialog.dismiss();
            finish();
        });
        
        AlertDialog dialog = builder.create();
        dialog.show();
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }
}

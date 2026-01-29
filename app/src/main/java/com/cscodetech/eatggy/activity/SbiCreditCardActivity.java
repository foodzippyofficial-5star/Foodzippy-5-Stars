package com.cscodetech.eatggy.activity;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import com.cscodetech.eatggy.R;
import com.cscodetech.eatggy.model.PaymentItem;
import com.cscodetech.eatggy.retrofit.APIClient;
import com.cscodetech.eatggy.utiles.CustPrograssbar;
import com.cscodetech.eatggy.utiles.SessionManager;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class SbiCreditCardActivity extends AppCompatActivity {

    private static final String TAG = "SbiCreditCard";
    
    private ImageView imgBack;
    private CardView cardRazorpay, cardStripe;
    
    private SessionManager sessionManager;
    private CustPrograssbar custPrograssbar;
    private double amount = 1.0; // Minimum amount for card linking (₹1)
    
    private ActivityResultLauncher<Intent> paymentLauncher;
    private List<PaymentItem> paymentList = new ArrayList<>();
    private PaymentItem razorpayItem = null;
    private PaymentItem stripeItem = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sbi_credit_card);

        sessionManager = new SessionManager(this);
        custPrograssbar = new CustPrograssbar();
        
        setupPaymentLauncher();
        initViews();
        setupListeners();
        fetchPaymentGateways();
    }
    
    private void setupPaymentLauncher() {
        paymentLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK) {
                    Toast.makeText(this, "Payment Added Successfully", Toast.LENGTH_SHORT).show();
                    finish();
                } else if (result.getResultCode() == RESULT_CANCELED) {
                    Toast.makeText(this, "Payment Cancelled", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, "Payment Failed, try again", Toast.LENGTH_SHORT).show();
                }
            }
        );
    }

    private void initViews() {
        imgBack = findViewById(R.id.img_back);
        cardRazorpay = findViewById(R.id.card_razorpay);
        cardStripe = findViewById(R.id.card_stripe);
    }

    private void setupListeners() {
        imgBack.setOnClickListener(v -> onBackPressed());

        // Razorpay option
        cardRazorpay.setOnClickListener(v -> {
            if (razorpayItem != null) {
                openRazorpayPayment();
            } else {
                Toast.makeText(this, "Razorpay not available", Toast.LENGTH_SHORT).show();
            }
        });

        // Stripe option
        cardStripe.setOnClickListener(v -> {
            if (stripeItem != null) {
                openStripePayment();
            } else {
                Toast.makeText(this, "Stripe not available", Toast.LENGTH_SHORT).show();
            }
        });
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

    private void openRazorpayPayment() {
        try {
            Intent intent = new Intent(this, RazerpayActivity.class);
            intent.putExtra("amount", amount);
            intent.putExtra("detail", razorpayItem);
            paymentLauncher.launch(intent);
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Error opening Razorpay", Toast.LENGTH_SHORT).show();
        }
    }

    private void openStripePayment() {
        try {
            Intent intent = new Intent(this, StripPaymentActivity.class);
            intent.putExtra("amount", amount);
            intent.putExtra("detail", stripeItem);
            paymentLauncher.launch(intent);
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Error opening Stripe", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }
}

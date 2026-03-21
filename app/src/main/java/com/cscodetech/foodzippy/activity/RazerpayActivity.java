package com.cscodetech.foodzippy.activity;

import android.app.Activity;
import android.os.Bundle;
import android.util.Log;
import android.view.MenuItem;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.model.PaymentItem;
import com.cscodetech.foodzippy.model.User;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.cscodetech.foodzippy.utiles.Utility;
import com.razorpay.Checkout;
import com.razorpay.PaymentResultListener;

import org.json.JSONObject;




public class RazerpayActivity extends AppCompatActivity implements PaymentResultListener {
    private static final String TAG = "RazerpayActivity";
    SessionManager sessionManager;
    double amount = 0;
    User user;
    PaymentItem paymentItem;
    String razorpayKey = "";
    
    @Override
    public void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        setContentView(R.layout.activity_razorpay);

        sessionManager = new SessionManager(this);
        user = sessionManager.getUserDetails("");
        // Fix: amount is sent as double from CartActivity
        amount = getIntent().getDoubleExtra("amount", 0.0);
        paymentItem = (PaymentItem) getIntent().getSerializableExtra("detail");
        
        Log.d(TAG, "Razorpay Payment Details:");
        Log.d(TAG, "Amount: " + amount);
        Log.d(TAG, "PaymentItem: " + (paymentItem != null ? "Available" : "NULL"));
        
        if (paymentItem == null) {
            Toast.makeText(this, "Payment configuration not found", Toast.LENGTH_LONG).show();
            Log.e(TAG, "PaymentItem is null!");
            finish();
            return;
        }
        
        Log.d(TAG, "Attributes: " + paymentItem.getmAttributes());
        
        // Parse Razorpay key from attributes
        razorpayKey = parseRazorpayKey(paymentItem.getmAttributes());
        
        if (razorpayKey == null || razorpayKey.isEmpty()) {
            Toast.makeText(this, "Razorpay API key not configured. Please contact admin.", Toast.LENGTH_LONG).show();
            Log.e(TAG, "Razorpay API key not found in attributes!");
            finish();
            return;
        }
        
        Log.d(TAG, "Parsed Razorpay Key: " + razorpayKey);
        
        if (amount <= 0) {
            Toast.makeText(this, "Invalid payment amount", Toast.LENGTH_LONG).show();
            Log.e(TAG, "Invalid amount: " + amount);
            finish();
            return;
        }
        
        startPayment(String.valueOf(amount));
    }
    
    /**
     * Parse Razorpay key from attributes string
     * Format can be: "RaZorpay_key=rzp_test_xxx,RaZorpay_secret=xxx" or similar variations
     */
    private String parseRazorpayKey(String attributes) {
        if (attributes == null || attributes.isEmpty()) {
            return null;
        }
        
        Log.d(TAG, "Parsing attributes: " + attributes);
        
        // Split by comma or other delimiters
        String[] pairs = attributes.split("[,;|]");
        
        for (String pair : pairs) {
            pair = pair.trim();
            Log.d(TAG, "Checking pair: " + pair);
            
            // Check for key=value format
            if (pair.contains("=")) {
                String[] keyValue = pair.split("=", 2);
                if (keyValue.length == 2) {
                    String key = keyValue[0].trim().toLowerCase();
                    String value = keyValue[1].trim();
                    
                    // Look for razorpay key (various possible names)
                    if (key.contains("razorpay") && key.contains("key") && !key.contains("secret")) {
                        Log.d(TAG, "Found Razorpay key: " + value);
                        return value;
                    }
                }
            }
        }
        
        // If no key=value format found, check if it's just the key directly (starts with rzp_)
        if (attributes.trim().startsWith("rzp_")) {
            return attributes.trim();
        }
        
        return null;
    }

    public void startPayment(String amount) {
        final Activity activity = this;
        final Checkout co = new Checkout();
        
        try {
            Log.d(TAG, "Setting Razorpay API Key: " + razorpayKey);
            co.setKeyID(razorpayKey);
            
            JSONObject options = new JSONObject();
            options.put("name", getResources().getString(R.string.app_name));
            options.put("description", "Order Payment");
            options.put("currency", "INR");
            
            double total = Double.parseDouble(amount);
            total = total * 100; // Convert to paise (1 rupee = 100 paise)
            options.put("amount", total);
            
            Log.d(TAG, "Payment Amount (in paise): " + total);
            
            JSONObject preFill = new JSONObject();
            // Add user contact if available
            if (user != null && user.getMobile() != null && !user.getMobile().isEmpty()) {
                preFill.put("contact", user.getMobile());
            }
            options.put("prefill", preFill);
            
            // Theme color
            JSONObject theme = new JSONObject();
            theme.put("color", "#E23744");
            options.put("theme", theme);
            
            Log.d(TAG, "Opening Razorpay checkout with options: " + options.toString());
            co.open(activity, options);
            
        } catch (Exception e) {
            Log.e(TAG, "Razorpay Error: " + e.getMessage());
            e.printStackTrace();
            Toast.makeText(activity, "Payment initialization failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
            finish();
        }
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public void onPaymentSuccess(String transactionId) {
        Log.d(TAG, "Payment Success! Transaction ID: " + transactionId);
        Toast.makeText(this, "Payment successful!", Toast.LENGTH_SHORT).show();
        Utility.tragectionID = transactionId;
        Utility.paymentsucsses = 1;
        finish();
    }

    @Override
    public void onPaymentError(int code, String description) {
        Log.e(TAG, "Payment Failed! Error Code: " + code + ", Description: " + description);
        Toast.makeText(this, "Payment failed: " + description, Toast.LENGTH_LONG).show();
        finish();
    }
}
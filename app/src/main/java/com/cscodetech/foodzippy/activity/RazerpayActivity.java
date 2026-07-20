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
    String offerId = "";
    String razorpayOrderId = "";
    int razorpayAmountPaise = 0;

    @Override
    public void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        setContentView(R.layout.activity_razorpay);

        sessionManager = new SessionManager(this);
        user = sessionManager.getUserDetails("");
        amount = getIntent().getDoubleExtra("amount", 0.0);
        paymentItem = (PaymentItem) getIntent().getSerializableExtra("detail");
        offerId = getIntent().getStringExtra("offer_id");
        if (offerId == null) offerId = "";
        razorpayOrderId = getIntent().getStringExtra("razorpay_order_id");
        if (razorpayOrderId == null) razorpayOrderId = "";
        razorpayAmountPaise = getIntent().getIntExtra("razorpay_amount", 0);

        Log.d(TAG, "Amount: " + amount);
        Log.d(TAG, "PaymentItem: " + (paymentItem != null ? "Available" : "NULL"));

        if (paymentItem == null) {
            Toast.makeText(this, "Payment configuration not found", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        razorpayKey = parseRazorpayKey(paymentItem.getmAttributes());

        if (razorpayKey == null || razorpayKey.isEmpty()) {
            Toast.makeText(this, "Razorpay API key not configured. Please contact admin.", Toast.LENGTH_LONG).show();
            Log.e(TAG, "Razorpay API key not found in attributes: " + paymentItem.getmAttributes());
            finish();
            return;
        }

        Log.d(TAG, "Using Razorpay key: " + razorpayKey + " (mode: "
                + (razorpayKey.startsWith("rzp_live_") ? "LIVE"
                   : razorpayKey.startsWith("rzp_test_") ? "TEST" : "UNKNOWN/INVALID FORMAT") + ")");
        if (!razorpayKey.startsWith("rzp_live_") && !razorpayKey.startsWith("rzp_test_")) {
            Log.e(TAG, "Razorpay key does not match expected rzp_live_/rzp_test_ format — this will cause checkout to fail with 'No appropriate payment method found'.");
        }

        if (amount <= 0) {
            Toast.makeText(this, "Invalid payment amount", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        startPayment(String.valueOf(amount));
    }

    private String parseRazorpayKey(String attributes) {
        if (attributes == null || attributes.isEmpty()) {
            return null;
        }

        Log.d(TAG, "Parsing attributes: " + attributes);

        String[] pairs = attributes.split("[,;|]");

        for (String pair : pairs) {
            pair = pair.trim();
            if (pair.contains("=")) {
                String[] keyValue = pair.split("=", 2);
                if (keyValue.length == 2) {
                    String key = keyValue[0].trim().toLowerCase();
                    String value = keyValue[1].trim();
                    if (key.contains("razorpay") && key.contains("key") && !key.contains("secret")) {
                        return value;
                    }
                }
            }
        }

        if (attributes.trim().startsWith("rzp_")) {
            return attributes.trim();
        }

        return null;
    }

    public void startPayment(String amount) {
        final Activity activity = this;
        final Checkout co = new Checkout();

        try {
            co.setKeyID(razorpayKey);

            JSONObject options = new JSONObject();
            options.put("name", getResources().getString(R.string.app_name));
            options.put("description", "Order Payment");
            options.put("currency", "INR");
            options.put("image", "https://zippy.truebasket.in/images/logo/logo.jpeg");

            double amountInPaise = razorpayAmountPaise > 0
                    ? razorpayAmountPaise
                    : Double.parseDouble(amount) * 100;
            options.put("amount", amountInPaise);

            if (!razorpayOrderId.isEmpty()) {
                options.put("order_id", razorpayOrderId);
            }

            Log.d(TAG, "Payment Amount (in paise): " + amountInPaise);

            JSONObject preFill = new JSONObject();
            if (user != null && user.getMobile() != null && !user.getMobile().isEmpty()) {
                preFill.put("contact", user.getMobile());
            }
            options.put("prefill", preFill);

            JSONObject theme = new JSONObject();
            theme.put("color", "#E23744");
            options.put("theme", theme);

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

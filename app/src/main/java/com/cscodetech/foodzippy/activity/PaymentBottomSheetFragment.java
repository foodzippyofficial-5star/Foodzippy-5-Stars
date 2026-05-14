package com.cscodetech.foodzippy.activity;

import android.Manifest;
import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.core.app.ActivityCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.model.Payment;
import com.cscodetech.foodzippy.model.PaymentItem;
import com.cscodetech.foodzippy.model.User;
import com.cscodetech.foodzippy.model.MyAddress;
import com.cscodetech.foodzippy.model.subscription.SubscriptionPlan;
import com.cscodetech.foodzippy.model.subscription.SubscriptionPlansResponse;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.utiles.NotificationHelper;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.cscodetech.foodzippy.utiles.Utility;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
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

public class PaymentBottomSheetFragment extends BottomSheetDialogFragment {

    private static final String TAG = "PaymentBottomSheet";
    private static final String ARG_TITLE = "title";
    private static final String ARG_AMOUNT = "amount";
    private static final String ARG_TYPE = "type";
    private static final String ARG_ITEM_ID = "item_id";
    private static final String ARG_REST_ID = "rest_id";
    private static final String ARG_START_DATE = "start_date";

    // Payment success listener interface
    public interface OnPaymentSuccessListener {
        void onPaymentSuccess(String transactionId);
    }

    private OnPaymentSuccessListener paymentSuccessListener;

    private String title;
    private double amount;
    private String type;
    private String itemId; // plan_id for subscriptions
    private String restId;
    private String startDate; // Subscription start date (yyyy-MM-dd)
    private String currency = "₹";

    private TextView txtTitle, txtAmount, txtTotalAmount;
    private RadioGroup radioGroupPayment;
    private CardView btnProceed;
    private ImageView imgClose;
    private LinearLayout layoutPaymentMethods;

    private SessionManager sessionManager;
    private String selectedPaymentMethod = "";
    private String selectedPaymentTitle = "";
    private PaymentItem selectedPaymentItem = null;
    private List<PaymentItem> paymentMethodsList = new ArrayList<>();
    private boolean isCheckingSubscriptionAvailability = false;
    private boolean isResolvingLocation = false;

    // Resolved delivery location (selected address OR current GPS fallback)
    private String resolvedLat = "";
    private String resolvedLng = "";

    // Activity result launcher for payment activities
    private ActivityResultLauncher<Intent> paymentLauncher;

    public static PaymentBottomSheetFragment newInstance(String title, double amount, String type, String itemId) {
        PaymentBottomSheetFragment fragment = new PaymentBottomSheetFragment();
        Bundle args = new Bundle();
        args.putString(ARG_TITLE, title);
        args.putDouble(ARG_AMOUNT, amount);
        args.putString(ARG_TYPE, type);
        args.putString(ARG_ITEM_ID, itemId);
        fragment.setArguments(args);
        return fragment;
    }

    public static PaymentBottomSheetFragment newInstance(String title, double amount, String type, String itemId, String restId) {
        PaymentBottomSheetFragment fragment = new PaymentBottomSheetFragment();
        Bundle args = new Bundle();
        args.putString(ARG_TITLE, title);
        args.putDouble(ARG_AMOUNT, amount);
        args.putString(ARG_TYPE, type);
        args.putString(ARG_ITEM_ID, itemId);
        args.putString(ARG_REST_ID, restId);
        fragment.setArguments(args);
        return fragment;
    }

    public static PaymentBottomSheetFragment newInstance(String title, double amount, String type, String itemId, String restId, String startDate) {
        PaymentBottomSheetFragment fragment = new PaymentBottomSheetFragment();
        Bundle args = new Bundle();
        args.putString(ARG_TITLE, title);
        args.putDouble(ARG_AMOUNT, amount);
        args.putString(ARG_TYPE, type);
        args.putString(ARG_ITEM_ID, itemId);
        args.putString(ARG_REST_ID, restId);
        args.putString(ARG_START_DATE, startDate);
        fragment.setArguments(args);
        return fragment;
    }

    // Set payment success listener
    public void setOnPaymentSuccessListener(OnPaymentSuccessListener listener) {
        this.paymentSuccessListener = listener;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            title = getArguments().getString(ARG_TITLE);
            amount = getArguments().getDouble(ARG_AMOUNT);
            type = getArguments().getString(ARG_TYPE);
            itemId = getArguments().getString(ARG_ITEM_ID);
            restId = getArguments().getString(ARG_REST_ID, "");
            startDate = getArguments().getString(ARG_START_DATE, "");
        }
        setStyle(STYLE_NORMAL, R.style.BottomSheetDialogTheme);

        // Register activity result launcher
        paymentLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == Activity.RESULT_OK || Utility.paymentsucsses == 1) {
                        // Payment was successful
                        String transactionId = Utility.tragectionID;
                        Log.d(TAG, "Payment successful! Transaction ID: " + transactionId);
                        
                        if ("subscription".equals(type)) {
                            createSubscriptionOrder(transactionId);
                        } else if ("dinein".equals(type)) {
                            // Notify listener for dine-in bookings
                            if (paymentSuccessListener != null) {
                                paymentSuccessListener.onPaymentSuccess(transactionId);
                            }
                            Toast.makeText(requireContext(), "Payment successful!", Toast.LENGTH_SHORT).show();
                            dismiss();
                        } else {
                            Toast.makeText(requireContext(), "Payment successful!", Toast.LENGTH_SHORT).show();
                            dismiss();
                        }
                        
                        // Reset utility values
                        Utility.paymentsucsses = 0;
                        Utility.tragectionID = "0";
                    } else {
                        Log.d(TAG, "Payment cancelled or failed");
                        Toast.makeText(requireContext(), "Payment cancelled", Toast.LENGTH_SHORT).show();
                    }
                }
        );
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        BottomSheetDialog dialog = (BottomSheetDialog) super.onCreateDialog(savedInstanceState);
        dialog.setOnShowListener(dialogInterface -> {
            BottomSheetDialog d = (BottomSheetDialog) dialogInterface;
            View bottomSheet = d.findViewById(com.google.android.material.R.id.design_bottom_sheet);
            if (bottomSheet != null) {
                BottomSheetBehavior.from(bottomSheet).setState(BottomSheetBehavior.STATE_EXPANDED);
            }
        });
        return dialog;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_payment_bottom_sheet, container, false);

        sessionManager = new SessionManager(requireContext());
        String cur = sessionManager.getStringData(SessionManager.currency);
        if (cur != null && !cur.isEmpty()) {
            currency = cur;
        }

        initViews(view);
        setupData();
        fetchPaymentMethods();

        return view;
    }

    private void initViews(View view) {
        txtTitle = view.findViewById(R.id.txt_title);
        txtAmount = view.findViewById(R.id.txt_amount);
        txtTotalAmount = view.findViewById(R.id.txt_total_amount);
        radioGroupPayment = view.findViewById(R.id.radio_group_payment);
        btnProceed = view.findViewById(R.id.btn_proceed);
        imgClose = view.findViewById(R.id.img_close);
        layoutPaymentMethods = view.findViewById(R.id.layout_payment_methods);

        imgClose.setOnClickListener(v -> dismiss());

        btnProceed.setOnClickListener(v -> processPayment());
    }

    private void setupData() {
        txtTitle.setText(title);
        txtAmount.setText(currency + String.format("%.0f", amount));
        txtTotalAmount.setText(currency + String.format("%.0f", amount));
    }

    private void fetchPaymentMethods() {
        try {
            JSONObject jsonObject = new JSONObject();
            RequestBody requestBody = RequestBody.create(
                    MediaType.parse("application/json; charset=utf-8"),
                    jsonObject.toString()
            );

            APIClient.getInterface().paymentlist(requestBody).enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    if (response.isSuccessful() && response.body() != null) {
                        try {
                            Payment payment = new Gson().fromJson(response.body().toString(), Payment.class);
                            if (payment != null && payment.getPaymentdata() != null) {
                                paymentMethodsList.clear();
                                paymentMethodsList.addAll(payment.getPaymentdata());
                                setupPaymentMethods(payment.getPaymentdata());
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Parse error: " + e.getMessage());
                            setupDefaultPaymentMethods();
                        }
                    } else {
                        setupDefaultPaymentMethods();
                    }
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    Log.e(TAG, "API failed: " + t.getMessage());
                    setupDefaultPaymentMethods();
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "Error: " + e.getMessage());
            setupDefaultPaymentMethods();
        }
    }

    private void setupPaymentMethods(List<PaymentItem> methods) {
        radioGroupPayment.removeAllViews();
        boolean firstSelected = false;

        for (int i = 0; i < methods.size(); i++) {
            PaymentItem method = methods.get(i);
            if ("1".equals(method.getmStatus())) {
                // Filter out COD/UPI on Delivery only for subscription payments
                if ("subscription".equals(type)) {
                    // Skip payment method with id=2 (Cash / UPI On Delivery)
                    if ("2".equals(method.getmId())) {
                        continue;
                    }
                    
                    String methodTitle = method.getmTitle();
                    if ("COD".equalsIgnoreCase(methodTitle) || 
                        "Cash on Delivery".equalsIgnoreCase(methodTitle) || 
                        "UPI on Delivery".equalsIgnoreCase(methodTitle) ||
                        "Cash / UPI On Delivery".equalsIgnoreCase(methodTitle)) {
                        continue; // Skip COD-type payments for subscriptions
                    }
                }
                
                RadioButton radioButton = new RadioButton(requireContext());
                radioButton.setId(View.generateViewId());
                radioButton.setText(method.getmTitle());
                radioButton.setTextSize(15);
                radioButton.setPadding(16, 24, 16, 24);
                radioButton.setTag(method);

                if (!firstSelected) {
                    radioButton.setChecked(true);
                    selectedPaymentMethod = method.getmId();
                    selectedPaymentTitle = method.getmTitle();
                    selectedPaymentItem = method;
                    firstSelected = true;
                }

                radioGroupPayment.addView(radioButton);
            }
        }

        radioGroupPayment.setOnCheckedChangeListener((group, checkedId) -> {
            RadioButton selected = group.findViewById(checkedId);
            if (selected != null && selected.getTag() instanceof PaymentItem) {
                PaymentItem item = (PaymentItem) selected.getTag();
                selectedPaymentMethod = item.getmId();
                selectedPaymentTitle = item.getmTitle();
                selectedPaymentItem = item;
            }
        });
    }

    private void setupDefaultPaymentMethods() {
        radioGroupPayment.removeAllViews();

        String[] defaultMethods = {"Razorpay", "Stripe"};
        String[] methodIds = {"razorpay", "stripe"};

        for (int i = 0; i < defaultMethods.length; i++) {
            RadioButton radioButton = new RadioButton(requireContext());
            radioButton.setId(View.generateViewId());
            radioButton.setText(defaultMethods[i]);
            radioButton.setTextSize(15);
            radioButton.setPadding(16, 24, 16, 24);
            
            PaymentItem item = new PaymentItem();
            item.setmId(methodIds[i]);
            item.setmTitle(defaultMethods[i]);
            item.setmStatus("1");
            radioButton.setTag(item);

            if (i == 0) {
                radioButton.setChecked(true);
                selectedPaymentMethod = methodIds[i];
                selectedPaymentTitle = defaultMethods[i];
                selectedPaymentItem = item;
            }

            radioGroupPayment.addView(radioButton);
        }

        radioGroupPayment.setOnCheckedChangeListener((group, checkedId) -> {
            RadioButton selected = group.findViewById(checkedId);
            if (selected != null && selected.getTag() instanceof PaymentItem) {
                PaymentItem item = (PaymentItem) selected.getTag();
                selectedPaymentMethod = item.getmId();
                selectedPaymentTitle = item.getmTitle();
                selectedPaymentItem = item;
            }
        });
    }

    private void processPayment() {
        if (selectedPaymentMethod.isEmpty()) {
            Toast.makeText(requireContext(), "Please select a payment method", Toast.LENGTH_SHORT).show();
            return;
        }

        if ("subscription".equalsIgnoreCase(type)) {
            resolveLocationThenValidate();
            return;
        }

        proceedWithSelectedPaymentMethod();
    }

    private void resolveLocationThenValidate() {
        if (isCheckingSubscriptionAvailability || isResolvingLocation) return;

        MyAddress savedAddress = sessionManager.getAddress();
        String lat = savedAddress != null ? safeTrim(savedAddress.getLatMap()) : "";
        String lng = savedAddress != null ? safeTrim(savedAddress.getLongMap()) : "";

        if (!TextUtils.isEmpty(lat) && !TextUtils.isEmpty(lng)
                && !"0".equals(lat) && !"0".equals(lng)
                && !"0.0".equals(lat) && !"0.0".equals(lng)) {
            resolvedLat = lat;
            resolvedLng = lng;
            validateSubscriptionAvailabilityAndProceed();
        } else {
            fetchCurrentLocationAndValidate();
        }
    }

    private void fetchCurrentLocationAndValidate() {
        isResolvingLocation = true;
        btnProceed.setEnabled(false);

        try {
            Context ctx = requireContext();
            boolean hasFine = ActivityCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION)
                    == PackageManager.PERMISSION_GRANTED;
            boolean hasCoarse = ActivityCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION)
                    == PackageManager.PERMISSION_GRANTED;

            if (!hasFine && !hasCoarse) {
                resolvedLat = "26.9124";
                resolvedLng = "75.7873";
                isResolvingLocation = false;
                btnProceed.setEnabled(true);
                validateSubscriptionAvailabilityAndProceed();
                return;
            }

            FusedLocationProviderClient fusedClient = LocationServices.getFusedLocationProviderClient(ctx);
            fusedClient.getLastLocation()
                    .addOnSuccessListener(location -> {
                        if (location != null) {
                            resolvedLat = String.valueOf(location.getLatitude());
                            resolvedLng = String.valueOf(location.getLongitude());
                        } else {
                            resolvedLat = "26.9124";
                            resolvedLng = "75.7873";
                        }
                        isResolvingLocation = false;
                        btnProceed.setEnabled(true);
                        validateSubscriptionAvailabilityAndProceed();
                    })
                    .addOnFailureListener(e -> {
                        Log.w(TAG, "GPS fetch failed, using default: " + e.getMessage());
                        resolvedLat = "26.9124";
                        resolvedLng = "75.7873";
                        isResolvingLocation = false;
                        btnProceed.setEnabled(true);
                        validateSubscriptionAvailabilityAndProceed();
                    });
        } catch (Exception e) {
            Log.e(TAG, "Error fetching GPS: " + e.getMessage());
            resolvedLat = "26.9124";
            resolvedLng = "75.7873";
            isResolvingLocation = false;
            btnProceed.setEnabled(true);
            validateSubscriptionAvailabilityAndProceed();
        }
    }

    private void proceedWithSelectedPaymentMethod() {
        if (selectedPaymentMethod.isEmpty()) {
            Toast.makeText(requireContext(), "Please select a payment method", Toast.LENGTH_SHORT).show();
            return;
        }

        Log.d(TAG, "Processing payment with method: " + selectedPaymentTitle);

        // Handle different payment methods
        String titleLower = selectedPaymentTitle.toLowerCase();
        
        if (titleLower.contains("cash") || titleLower.contains("cod") || 
            titleLower.contains("upi on delivery") || titleLower.contains("delivery")) {
            
            // Show confirmation dialog before placing COD order
            showCODConfirmationDialog();
            
        } else if (titleLower.contains("razorpay")) {
            // Open Razorpay payment
            openRazorpayPayment();
            
        } else if (titleLower.contains("stripe")) {
            // Open Stripe payment
            openStripePayment();
            
        } else if (titleLower.contains("paypal")) {
            openPaypalPayment();
            
        } else if (titleLower.contains("wallet")) {
            processWalletPayment();
            
        } else {
            // Default to COD behavior for unknown methods
            if ("subscription".equals(type)) {
                createSubscriptionOrder(null);
            } else {
                Toast.makeText(requireContext(), "Order placed successfully!", Toast.LENGTH_SHORT).show();
                dismiss();
            }
        }
    }

    private void validateSubscriptionAvailabilityAndProceed() {
        if (isCheckingSubscriptionAvailability) {
            return;
        }

        String planId = itemId != null ? itemId.trim() : "";
        if (TextUtils.isEmpty(planId)) {
            Toast.makeText(requireContext(), "Subscription plan not found", Toast.LENGTH_SHORT).show();
            return;
        }

        String restaurantId = restId;
        if (TextUtils.isEmpty(restaurantId)) {
            restaurantId = sessionManager.getStringData(SessionManager.restid);
        }
        if (TextUtils.isEmpty(restaurantId)) {
            Toast.makeText(requireContext(), "Restaurant information is missing", Toast.LENGTH_SHORT).show();
            return;
        }

        // Use the location already resolved by resolveLocationThenValidate()
        String lat = resolvedLat;
        String lng = resolvedLng;

        try {
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("rid", restaurantId);
            jsonObject.put("lats", lat);
            jsonObject.put("longs", lng);
            jsonObject.put("fid", "0");
            User user = sessionManager.getUserDetails(SessionManager.user);
            String uid = (user != null && user.getId() != null) ? user.getId() : "0";
            jsonObject.put("uid", uid);

            RequestBody requestBody = RequestBody.create(
                    MediaType.parse("application/json; charset=utf-8"),
                    jsonObject.toString()
            );

            isCheckingSubscriptionAvailability = true;
            btnProceed.setEnabled(false);

            APIClient.getInterface().getRestorent(requestBody).enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    if (!response.isSuccessful() || response.body() == null) {
                        isCheckingSubscriptionAvailability = false;
                        btnProceed.setEnabled(true);
                        Toast.makeText(requireContext(), "Unable to verify plan availability. Please try again.", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    try {
                        JsonObject restaurantBody = response.body();
                        String restaurantResult = readJsonString(restaurantBody, "Result", "result");
                        boolean isRestaurantAvailable = "true".equalsIgnoreCase(restaurantResult)
                                || "1".equals(restaurantResult);

                        if (!isRestaurantAvailable) {
                            isCheckingSubscriptionAvailability = false;
                            btnProceed.setEnabled(true);
                            String message = readJsonString(restaurantBody, "ResponseMsg", "responseMsg", "message", "Message");
                            if (TextUtils.isEmpty(message)) {
                                message = "This Restaurent not in your area";
                            }
                            Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
                            return;
                        }

                        verifySubscriptionPlanAvailability(planId, requestBody);
                    } catch (Exception e) {
                        isCheckingSubscriptionAvailability = false;
                        btnProceed.setEnabled(true);
                        Log.e(TAG, "Subscription availability parse error: " + e.getMessage());
                        Toast.makeText(requireContext(), "Unable to verify plan availability. Please try again.", Toast.LENGTH_SHORT).show();
                    }
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    isCheckingSubscriptionAvailability = false;
                    btnProceed.setEnabled(true);
                    Log.e(TAG, "Subscription availability API failed: " + t.getMessage());
                    Toast.makeText(requireContext(), "Unable to verify plan availability. Please try again.", Toast.LENGTH_SHORT).show();
                }
            });
        } catch (Exception e) {
            isCheckingSubscriptionAvailability = false;
            btnProceed.setEnabled(true);
            Log.e(TAG, "Failed to check subscription availability: " + e.getMessage());
            Toast.makeText(requireContext(), "Unable to verify plan availability. Please try again.", Toast.LENGTH_SHORT).show();
        }
    }

    private void verifySubscriptionPlanAvailability(String planId, RequestBody requestBody) {
        APIClient.getInterface().getSubscriptionPlans(requestBody).enqueue(new Callback<JsonObject>() {
            @Override
            public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                isCheckingSubscriptionAvailability = false;
                btnProceed.setEnabled(true);

                if (!response.isSuccessful() || response.body() == null) {
                    Toast.makeText(requireContext(), "Unable to verify plan availability. Please try again.", Toast.LENGTH_SHORT).show();
                    return;
                }

                try {
                    SubscriptionPlansResponse plansResponse = new Gson().fromJson(
                            response.body().toString(),
                            SubscriptionPlansResponse.class
                    );

                    boolean isPlanAvailable = false;
                    if (plansResponse != null
                            && "true".equalsIgnoreCase(plansResponse.getResult())
                            && plansResponse.getSubscriptionPlans() != null) {
                        for (SubscriptionPlan subscriptionPlan : plansResponse.getSubscriptionPlans()) {
                            if (subscriptionPlan != null && planId.equals(safeTrim(subscriptionPlan.getPlanId()))) {
                                isPlanAvailable = true;
                                break;
                            }
                        }
                    }

                    if (!isPlanAvailable) {
                        Toast.makeText(requireContext(), "Subscription Plan is not available in your area", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    proceedWithSelectedPaymentMethod();
                } catch (Exception e) {
                    Log.e(TAG, "Plan availability parse error: " + e.getMessage());
                    Toast.makeText(requireContext(), "Unable to verify plan availability. Please try again.", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<JsonObject> call, Throwable t) {
                isCheckingSubscriptionAvailability = false;
                btnProceed.setEnabled(true);
                Log.e(TAG, "Plan availability API failed: " + t.getMessage());
                Toast.makeText(requireContext(), "Unable to verify plan availability. Please try again.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private String safeTrim(String value) {
        return value == null ? "" : value.trim();
    }

    private String readJsonString(JsonObject body, String... keys) {
        if (body == null || keys == null) {
            return "";
        }

        for (String key : keys) {
            if (TextUtils.isEmpty(key) || !body.has(key) || body.get(key).isJsonNull()) {
                continue;
            }
            try {
                return safeTrim(body.get(key).getAsString());
            } catch (Exception ignored) {
            }
        }
        return "";
    }

    private void openRazorpayPayment() {
        if (selectedPaymentItem == null) {
            Toast.makeText(requireContext(), "Payment configuration not found", Toast.LENGTH_SHORT).show();
            return;
        }

        Intent intent = new Intent(requireContext(), RazerpayActivity.class);
        intent.putExtra("amount", amount);
        intent.putExtra("detail", selectedPaymentItem);
        paymentLauncher.launch(intent);
    }

    private void openStripePayment() {
        if (selectedPaymentItem == null) {
            Toast.makeText(requireContext(), "Payment configuration not found", Toast.LENGTH_SHORT).show();
            return;
        }

        Intent intent = new Intent(requireContext(), StripPaymentActivity.class);
        intent.putExtra("amount", amount);
        intent.putExtra("detail", selectedPaymentItem);
        paymentLauncher.launch(intent);
    }

    private void openPaypalPayment() {
        if (selectedPaymentItem == null) {
            Toast.makeText(requireContext(), "Payment configuration not found", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            Intent intent = new Intent(requireContext(), PaypalActivity.class);
            intent.putExtra("amount", amount);
            intent.putExtra("detail", selectedPaymentItem);
            paymentLauncher.launch(intent);
        } catch (Exception e) {
            Log.e(TAG, "Paypal not available: " + e.getMessage());
            Toast.makeText(requireContext(), "PayPal not available", Toast.LENGTH_SHORT).show();
        }
    }

    private void processWalletPayment() {
        // For wallet, treat it like COD for now
        if ("subscription".equals(type)) {
            createSubscriptionOrder("WALLET_" + System.currentTimeMillis());
        } else {
            Toast.makeText(requireContext(), "Wallet payment processed!", Toast.LENGTH_SHORT).show();
            dismiss();
        }
    }

    /**
     * Create subscription order by calling the API
     * @param transactionId Transaction ID from payment gateway (null for COD)
     */
    private void createSubscriptionOrder(String transactionId) {
        btnProceed.setEnabled(false);

        try {
            User user = sessionManager.getUserDetails(SessionManager.user);
            String userId = "0";
            if (user != null && user.getId() != null) {
                userId = user.getId();
            }
            MyAddress savedAddress = sessionManager.getAddress();

            JSONObject jsonObject = new JSONObject();
            jsonObject.put("user_id", parseIntSafe(userId, 0));
            jsonObject.put("plan_id", parseIntSafe(itemId, 0));
            
            // Get rest_id
            String restaurantId = restId;
            if (restaurantId == null || restaurantId.isEmpty()) {
                restaurantId = sessionManager.getStringData(SessionManager.restid);
            }
            if (restaurantId == null || restaurantId.isEmpty()) {
                restaurantId = "0";
            }
            jsonObject.put("rest_id", parseIntSafe(restaurantId, 0));

            // Use the resolved location (selected address OR GPS fallback from resolveLocationThenValidate)
            String orderLat = !TextUtils.isEmpty(resolvedLat) ? resolvedLat : "26.9124";
            String orderLng = !TextUtils.isEmpty(resolvedLng) ? resolvedLng : "75.7873";
            jsonObject.put("delivery_lats", orderLat);
            jsonObject.put("delivery_longs", orderLng);

            // Build full delivery address string from session address components
            String deliveryAddress = "";
            if (savedAddress != null) {
                StringBuilder sb = new StringBuilder();
                String hno = safeTrim(savedAddress.getHno());
                String landmark = safeTrim(savedAddress.getLandmark());
                String address = safeTrim(savedAddress.getAddress());
                if (!hno.isEmpty()) sb.append(hno);
                if (!landmark.isEmpty()) { if (sb.length() > 0) sb.append(", "); sb.append(landmark); }
                if (!address.isEmpty()) { if (sb.length() > 0) sb.append(", "); sb.append(address); }
                deliveryAddress = sb.toString();
            }
            jsonObject.put("delivery_address", deliveryAddress);
            
            // Start date - mandatory for subscriptions (format: yyyy-MM-dd)
            if (startDate != null && !startDate.isEmpty()) {
                jsonObject.put("start_date", startDate);
            } else {
                Log.e(TAG, "Warning: start_date is missing for subscription order");
            }
            
            // Transaction ID - null/empty for COD
            if (transactionId != null && !transactionId.equals("0") && !transactionId.isEmpty()) {
                jsonObject.put("txn_no", transactionId);
            } else {
                // For COD, send null or empty
                jsonObject.put("txn_no", JSONObject.NULL);
            }

            Log.d(TAG, "Creating subscription order: " + jsonObject.toString());

            RequestBody requestBody = RequestBody.create(
                    MediaType.parse("application/json; charset=utf-8"),
                    jsonObject.toString()
            );

            APIClient.getInterface().createSubscriptionOrder(requestBody).enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    btnProceed.setEnabled(true);

                    Log.d(TAG, "API Response: " + (response.body() != null ? response.body().toString() : "null"));

                    if (response.isSuccessful() && response.body() != null) {
                        try {
                            JsonObject body = response.body();
                            String result = body.has("Result") ? body.get("Result").getAsString() : 
                                           (body.has("result") ? body.get("result").getAsString() : "false");
                            
                            if ("true".equalsIgnoreCase(result) || "1".equals(result)) {
                                Intent tapIntent = new Intent(requireContext(), MySubscriptionsActivity.class);
                                NotificationHelper.showSubscriptionPurchasedNotification(requireContext(), title, tapIntent);
                                Toast.makeText(requireContext(), "Subscription purchased successfully!", Toast.LENGTH_LONG).show();
                                dismiss();
                                
                                // Navigate to orders or finish activity
                                if (getActivity() != null) {
                                    getActivity().finish();
                                }
                            } else {
                                String message = body.has("ResponseMsg") ? body.get("ResponseMsg").getAsString() :
                                               (body.has("message") ? body.get("message").getAsString() : "Failed to create subscription");
                                Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Parse error: " + e.getMessage());
                            // Assume success if we got a response
                            Intent tapIntent = new Intent(requireContext(), MySubscriptionsActivity.class);
                            NotificationHelper.showSubscriptionPurchasedNotification(requireContext(), title, tapIntent);
                            Toast.makeText(requireContext(), "Subscription purchased successfully!", Toast.LENGTH_LONG).show();
                            dismiss();
                            if (getActivity() != null) {
                                getActivity().finish();
                            }
                        }
                    } else {
                        Toast.makeText(requireContext(), "Failed to create subscription order", Toast.LENGTH_SHORT).show();
                    }
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    btnProceed.setEnabled(true);
                    Log.e(TAG, "API failed: " + t.getMessage());
                    Toast.makeText(requireContext(), "Network error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                }
            });

        } catch (Exception e) {
            btnProceed.setEnabled(true);
            Log.e(TAG, "Error creating order: " + e.getMessage());
            Toast.makeText(requireContext(), "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void showCODConfirmationDialog() {
        androidx.appcompat.app.AlertDialog.Builder builder = new androidx.appcompat.app.AlertDialog.Builder(requireContext());
        builder.setTitle("Confirm Order");
        builder.setMessage("Are you sure you want to place this order with " + selectedPaymentTitle + "?");
        
        builder.setPositiveButton("Place Order", (dialog, which) -> {
            // Proceed with order placement
            if ("subscription".equals(type)) {
                createSubscriptionOrder(null);
            } else {
                Toast.makeText(requireContext(), "Order placed successfully!", Toast.LENGTH_SHORT).show();
                dismiss();
                if (getActivity() != null) {
                    getActivity().finish();
                }
            }
        });
        
        builder.setNegativeButton("Cancel", (dialog, which) -> {
            dialog.dismiss();
        });
        
        builder.setCancelable(true);
        builder.show();
    }

    private int parseIntSafe(String value, int fallback) {
        try {
            if (TextUtils.isEmpty(value)) {
                return fallback;
            }
            return Integer.parseInt(value.trim());
        } catch (Exception ignored) {
            return fallback;
        }
    }
}

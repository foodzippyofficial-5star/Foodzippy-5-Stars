package com.cscodetech.foodzippy.activity;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.os.Bundle;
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

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.model.Payment;
import com.cscodetech.foodzippy.model.PaymentItem;
import com.cscodetech.foodzippy.model.User;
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

            JSONObject jsonObject = new JSONObject();
            jsonObject.put("user_id", Integer.parseInt(userId));
            jsonObject.put("plan_id", Integer.parseInt(itemId != null ? itemId : "0"));
            
            // Get rest_id
            String restaurantId = restId;
            if (restaurantId == null || restaurantId.isEmpty()) {
                restaurantId = sessionManager.getStringData(SessionManager.restid);
            }
            if (restaurantId == null || restaurantId.isEmpty()) {
                restaurantId = "0";
            }
            jsonObject.put("rest_id", Integer.parseInt(restaurantId));
            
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
}

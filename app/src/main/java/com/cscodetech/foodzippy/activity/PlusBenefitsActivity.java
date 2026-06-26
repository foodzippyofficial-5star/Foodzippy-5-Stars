package com.cscodetech.foodzippy.activity;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.util.TypedValue;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.databinding.ActivityPlusBenefitsBinding;
import com.cscodetech.foodzippy.databinding.CustomePaymentBinding;
import com.cscodetech.foodzippy.databinding.CustomePaymentitemBinding;
import com.cscodetech.foodzippy.model.BuyPlusModel.Benefit;
import com.cscodetech.foodzippy.model.BuyPlusModel.BenefitsByCategory;
import com.cscodetech.foodzippy.model.BuyPlusModel.BuyPlusModel;
import com.cscodetech.foodzippy.model.BuyPlusModel.MembershipPlan;
import com.cscodetech.foodzippy.model.BuyPlusModel.PrebookOffer;
import com.cscodetech.foodzippy.model.PaymentItem;
import com.cscodetech.foodzippy.model.User;
import com.cscodetech.foodzippy.model.UserBuyPlus.MembershipDetails;
import com.cscodetech.foodzippy.model.UserBuyPlus.UserBuyPlusModel;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.utiles.CustPrograssbar;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.cscodetech.foodzippy.utiles.Utility;
import com.facebook.shimmer.ShimmerFrameLayout;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class PlusBenefitsActivity extends AppCompatActivity {

    private static final String TAG = "PlusBenefitsActivity";
    private ActivityPlusBenefitsBinding binding;
    private SessionManager sessionManager;
    private CustPrograssbar custPrograssbar;
    private BottomSheetDialog mBottomSheetDialog;
    private ShimmerFrameLayout shimmerLayout;
    
    // Membership plan data
    private BuyPlusModel membershipData;
    private MembershipPlan selectedPlan;
    
    // Plus membership price (₹9 for 3 months)
    private double plusPrice = 9.0;
    
    // Payment variables
    private List<PaymentItem> paymentList = new ArrayList<>();
    private String paymentId = "";
    
    // User membership status
    private boolean userHasMembership = false;
    private MembershipDetails userMembershipDetails;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPlusBenefitsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        sessionManager = new SessionManager(this);
        custPrograssbar = new CustPrograssbar();

        // Initialize shimmer
        shimmerLayout = binding.shimmerLayout;
        
        binding.imgBack.setOnClickListener(v -> finish());
        
        // Fetch membership plans on activity start
        fetchMembershipPlans();
        
        // Buy Plus button - opens payment gateway selection
        binding.cardBuyPlus.setOnClickListener(v -> {
            if (userHasMembership) {
                // User already has membership - show details
                if (userMembershipDetails != null) {
                    String msg = "You already have " + userMembershipDetails.getPlanName() + " membership!\n" +
                                "Valid till: " + userMembershipDetails.getEndDateFormatted() + "\n" +
                                "Days remaining: " + userMembershipDetails.getDaysRemaining();
                    Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(this, "You already have an active membership!", Toast.LENGTH_SHORT).show();
                }
            } else {
                // Fetch payment methods before showing payment options
                fetchPaymentMethods();
            }
        });
        
    }
    
    /**
     * Fetch membership plans from API
     */
    private void fetchMembershipPlans() {
        // Show shimmer
        showShimmer();
        
        Call<JsonObject> call = APIClient.getInterface().getMembershipPlans();
        call.enqueue(new Callback<JsonObject>() {
            @Override
            public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                // Hide shimmer
                hideShimmer();
                
                if (response.isSuccessful() && response.body() != null) {
                    try {
                        String responseString = response.body().toString();
                        Log.d(TAG, "Membership plans response: " + responseString);
                        
                        // Parse response using Gson
                        Gson gson = new Gson();
                        membershipData = gson.fromJson(responseString, BuyPlusModel.class);
                        
                        if (membershipData != null && 
                            ("1".equals(membershipData.getResponseCode()) || "200".equals(membershipData.getResponseCode())) && 
                            membershipData.getMembershipPlans() != null && 
                            !membershipData.getMembershipPlans().isEmpty()) {
                            
                            Log.d(TAG, "Loaded " + membershipData.getMembershipPlans().size() + " membership plans");
                            
                            // Get the first plan as default
                            selectedPlan = membershipData.getMembershipPlans().get(0);
                            
                            // Update price from API
                            if (selectedPlan.getOfferPrice() != null) {
                                plusPrice = selectedPlan.getOfferPrice().doubleValue();
                                Log.d(TAG, "Updated price to: " + plusPrice);
                            }
                            
                            // Update UI with plan data
                            updateUIWithPlanData();
                            
                            // Check if user already has membership
                            checkUserMembership();
                            
                        } else {
                            Log.w(TAG, "No membership plans available or invalid response");
                            Toast.makeText(PlusBenefitsActivity.this, 
                                "Unable to load membership plans", Toast.LENGTH_SHORT).show();
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Error parsing membership plans: " + e.getMessage());
                        e.printStackTrace();
                        Toast.makeText(PlusBenefitsActivity.this, 
                            "Error loading membership data", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Log.e(TAG, "API response failed with code: " + response.code());
                    Toast.makeText(PlusBenefitsActivity.this, 
                        "Failed to load membership plans", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<JsonObject> call, Throwable t) {
                // Hide shimmer
                hideShimmer();
                Log.e(TAG, "Membership plans API failed: " + t.getMessage());
                Toast.makeText(PlusBenefitsActivity.this, 
                    "Network error. Please try again.", Toast.LENGTH_SHORT).show();
            }
        });
    }
    
    /**
     * Check if user already has membership
     */
    private void checkUserMembership() {
        try {
            User user = sessionManager.getUserDetails(SessionManager.user);
            if (user == null || user.getId() == null) {
                Log.d(TAG, "User not logged in, skipping membership check");
                return;
            }
            
            org.json.JSONObject jsonObject = new org.json.JSONObject();
            jsonObject.put("user_id", user.getId());
            
            Log.d(TAG, "Checking user membership for user_id: " + user.getId());
            
            okhttp3.RequestBody requestBody = okhttp3.RequestBody.create(
                    okhttp3.MediaType.parse("application/json; charset=utf-8"),
                    jsonObject.toString()
            );
            
            Call<JsonObject> call = APIClient.getInterface().checkUserMembership(requestBody);
            call.enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    if (response.isSuccessful() && response.body() != null) {
                        try {
                            String responseString = response.body().toString();
                            Log.d(TAG, "Check membership response: " + responseString);
                            
                            Gson gson = new Gson();
                            UserBuyPlusModel membershipStatus = gson.fromJson(responseString, UserBuyPlusModel.class);
                            
                            if (membershipStatus != null && 
                                ("1".equals(membershipStatus.getResponseCode()) || "200".equals(membershipStatus.getResponseCode()))) {
                                
                                userHasMembership = membershipStatus.getHasMembership() != null && 
                                                   membershipStatus.getHasMembership();
                                userMembershipDetails = membershipStatus.getMembershipDetails();
                                
                                Log.d(TAG, "User has membership: " + userHasMembership);
                                
                                // Update button UI based on membership status
                                updateBuyButtonUI();
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Error parsing membership check response: " + e.getMessage());
                        }
                    }
                }
                
                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    Log.e(TAG, "Check membership API failed: " + t.getMessage());
                }
            });
            
        } catch (Exception e) {
            Log.e(TAG, "Error checking user membership: " + e.getMessage());
        }
    }
    
    /**
     * Update Buy button UI based on membership status
     */
    private void updateBuyButtonUI() {
        if (userHasMembership) {
            // User already has membership
            binding.txtBuyPrice.setText("✓ Purchased");
            if (userMembershipDetails != null && userMembershipDetails.getDaysRemaining() != null) {
                binding.txtBuyDuration.setText(userMembershipDetails.getDaysRemaining() + " days remaining");
            } else {
                binding.txtBuyDuration.setText("Active membership");
            }
        }
    }
    
    /**
     * Show shimmer loading
     */
    private void showShimmer() {
        shimmerLayout.setVisibility(View.VISIBLE);
        shimmerLayout.startShimmer();
        binding.scrollContent.setVisibility(View.GONE);
    }
    
    /**
     * Hide shimmer loading
     */
    private void hideShimmer() {
        shimmerLayout.stopShimmer();
        shimmerLayout.setVisibility(View.GONE);
        binding.scrollContent.setVisibility(View.VISIBLE);
    }
    
    /**
     * Update UI with membership plan data from API
     */
    private void updateUIWithPlanData() {
        if (selectedPlan == null) return;
        
        try {
            Log.d(TAG, "Updating UI with plan: " + selectedPlan.getPlanName());
            
            String currency = sessionManager.getStringData(SessionManager.currency);
            if (currency == null || currency.isEmpty()) {
                currency = "₹";
            }
            
            // Update header plan name and subtitle
            if (selectedPlan.getPlanName() != null) {
                binding.txtPlanName.setText(selectedPlan.getPlanName());
            }
            if (selectedPlan.getPlanSubtitle() != null) {
                binding.txtPlanSubtitle.setText(selectedPlan.getPlanSubtitle());
            }
            
            // Update benefit description with savings
            if (selectedPlan.getSavings() != null) {
                binding.txtBenefitDesc.setText("Most customers like you save over " + currency + selectedPlan.getSavings() + "/-\nmonth with One Membership");
            }
            
            // Update Buy Plus button
            if (selectedPlan.getOfferPrice() != null) {
                binding.txtBuyPrice.setText("Buy " + selectedPlan.getPlanName() + " at " + currency + selectedPlan.getOfferPrice());
            }
            if (selectedPlan.getDurationMonths() != null && selectedPlan.getSavings() != null) {
                binding.txtBuyDuration.setText("for " + selectedPlan.getDurationMonths() + " months (and save " + currency + selectedPlan.getSavings() + "!)");
            }
            
            // Update prebook offer (resolve IDs at runtime because those views may be removed)
            PrebookOffer prebookOffer = selectedPlan.getPrebookOffer();
            if (prebookOffer != null) {
                int idPrebookTitle = getResources().getIdentifier("txt_prebook_title", "id", getPackageName());
                int idPrebookDiscount = getResources().getIdentifier("txt_prebook_discount", "id", getPackageName());

                TextView txtPrebookTitle = null;
                TextView txtPrebookDiscount = null;

                if (idPrebookTitle != 0) {
                    txtPrebookTitle = binding.getRoot().findViewById(idPrebookTitle);
                }
                if (idPrebookDiscount != 0) {
                    txtPrebookDiscount = binding.getRoot().findViewById(idPrebookDiscount);
                }

                if (prebookOffer.getTitle() != null && txtPrebookTitle != null) {
                    txtPrebookTitle.setText(prebookOffer.getTitle());
                }
                if (prebookOffer.getDiscount() != null && txtPrebookDiscount != null) {
                    txtPrebookDiscount.setText("Up to " + prebookOffer.getDiscount() + "% OFF");
                }
            }
            
            // Update benefits by category
            List<BenefitsByCategory> benefitsCategories = selectedPlan.getBenefitsByCategory();
            if (benefitsCategories != null && !benefitsCategories.isEmpty()) {
                Log.d(TAG, "Benefits categories: " + benefitsCategories.size());
                
                for (BenefitsByCategory category : benefitsCategories) {
                    String categoryName = category.getCategory();
                    List<Benefit> benefits = category.getBenefits();
                    
                    if (categoryName != null && benefits != null && !benefits.isEmpty()) {
                        Log.d(TAG, "Category: " + categoryName + " - Benefits: " + benefits.size());
                        
                        if (categoryName.toLowerCase().contains("food") || categoryName.toLowerCase().contains("delivery")) {
                            // Update Food section
                            binding.txtFoodTitle.setText(categoryName);
                            updateBenefitTexts(benefits, true);
                        } else if (categoryName.toLowerCase().contains("dine") || categoryName.toLowerCase().contains("restaurant")) {
                            // Update Dine-in section
                            binding.txtDineinTitle.setText(categoryName);
                            updateBenefitTexts(benefits, false);
                        }
                    }
                }
            }
            
            Log.d(TAG, "UI updated successfully");
            
        } catch (Exception e) {
            Log.e(TAG, "Error updating UI: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * Update benefit texts for Food or Dine-in sections dynamically
     */
    private void updateBenefitTexts(List<Benefit> benefits, boolean isFood) {
        try {
            // Get the appropriate container
            LinearLayout container = isFood ? binding.containerFoodBenefits : binding.containerDineinBenefits;
            
            // Clear any existing views
            container.removeAllViews();
            
            // Add all benefits dynamically
            for (int i = 0; i < benefits.size(); i++) {
                Benefit benefit = benefits.get(i);
                String title = benefit.getTitle();
                String desc = benefit.getDescription();
                
                // Create title TextView
                if (title != null && !title.isEmpty()) {
                    TextView titleView = new TextView(this);
                    titleView.setText(title);
                    titleView.setTextColor(getResources().getColor(R.color.black));
                    titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
                    titleView.setTypeface(titleView.getTypeface(), android.graphics.Typeface.BOLD);
                    
                    LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                    );
                    if (i > 0) {
                        titleParams.topMargin = (int) TypedValue.applyDimension(
                                TypedValue.COMPLEX_UNIT_DIP, 8, getResources().getDisplayMetrics());
                    }
                    titleView.setLayoutParams(titleParams);
                    container.addView(titleView);
                }
                
                // Create description TextView
                if (desc != null && !desc.isEmpty()) {
                    TextView descView = new TextView(this);
                    descView.setText(desc);
                    descView.setTextColor(getResources().getColor(R.color.gray));
                    descView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
                    
                    LinearLayout.LayoutParams descParams = new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                    );
                    descView.setLayoutParams(descParams);
                    container.addView(descView);
                }
            }
            
            Log.d(TAG, "Added " + benefits.size() + " benefits to " + (isFood ? "Food" : "Dine-in") + " section");
            
        } catch (Exception e) {
            Log.e(TAG, "Error updating benefit texts: " + e.getMessage());
        }
    }
    
    /**
     * Fetch available payment methods from API
     */
    private void fetchPaymentMethods() {
        custPrograssbar.prograssCreate(this);
        
        try {
            org.json.JSONObject jsonObject = new org.json.JSONObject();
            okhttp3.RequestBody requestBody = okhttp3.RequestBody.create(
                    okhttp3.MediaType.parse("application/json; charset=utf-8"),
                    jsonObject.toString()
            );
            
            Call<JsonObject> call = APIClient.getInterface().paymentlist(requestBody);
            call.enqueue(new Callback<JsonObject>() {
            @Override
            public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                custPrograssbar.closePrograssBar();
                
                if (response.isSuccessful() && response.body() != null) {
                    try {
                        String responseString = response.body().toString();
                        Log.d(TAG, "Payment methods response: " + responseString);
                        
                        JsonObject jsonObject = response.body();
                        if (jsonObject.has("paymentdata") && !jsonObject.get("paymentdata").isJsonNull()) {
                            paymentList.clear();
                            
                            // Parse payment methods
                            com.google.gson.JsonArray paymentArray = jsonObject.getAsJsonArray("paymentdata");
                            for (int i = 0; i < paymentArray.size(); i++) {
                                JsonObject paymentObj = paymentArray.get(i).getAsJsonObject();
                                PaymentItem item = new Gson().fromJson(paymentObj, PaymentItem.class);

                                // Show only enabled online methods for Plus purchase.
                                if (item == null) {
                                    continue;
                                }

                                String status = item.getmStatus();
                                boolean isEnabled = status == null || "1".equals(status.trim());
                                if (!isEnabled) {
                                    continue;
                                }

                                if (isDeliveryPaymentMethod(item.getmTitle(), item.getSubtitle())) {
                                    Log.d(TAG, "Skipping delivery payment method for Plus: " + item.getmTitle());
                                    continue;
                                }

                                paymentList.add(item);
                            }
                            
                            Log.d(TAG, "Loaded " + paymentList.size() + " payment methods");
                            
                            if (!paymentList.isEmpty()) {
                                // Show payment options
                                showPaymentOptions();
                            } else {
                                Toast.makeText(PlusBenefitsActivity.this, 
                                    "No payment methods available", Toast.LENGTH_SHORT).show();
                            }
                        } else {
                            Toast.makeText(PlusBenefitsActivity.this, 
                                "Payment methods not configured", Toast.LENGTH_SHORT).show();
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Error parsing payment methods: " + e.getMessage());
                        e.printStackTrace();
                        Toast.makeText(PlusBenefitsActivity.this, 
                            "Error loading payment methods", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(PlusBenefitsActivity.this, 
                        "Failed to load payment methods", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<JsonObject> call, Throwable t) {
                custPrograssbar.closePrograssBar();
                Log.e(TAG, "Payment methods API failed: " + t.getMessage());
                Toast.makeText(PlusBenefitsActivity.this, 
                    "Network error. Please try again.", Toast.LENGTH_SHORT).show();
            }
        });
        } catch (Exception e) {
            custPrograssbar.closePrograssBar();
            Log.e(TAG, "Error creating request: " + e.getMessage());
            Toast.makeText(this, "Error loading payment methods", Toast.LENGTH_SHORT).show();
        }
    }
    
    /**
     * Show payment options bottom sheet
     */
    private void showPaymentOptions() {
        if (paymentList == null || paymentList.isEmpty()) {
            Toast.makeText(this, "No online payment methods available", Toast.LENGTH_SHORT).show();
            return;
        }
        
        mBottomSheetDialog = new BottomSheetDialog(this);
        CustomePaymentBinding sheetBinding = CustomePaymentBinding.inflate(getLayoutInflater());
        
        sheetBinding.txtTotal.setText("Total: " + sessionManager.getStringData(SessionManager.currency) + plusPrice);
        
        // Add each payment method to the bottom sheet
        for (int i = 0; i < paymentList.size(); i++) {
            PaymentItem paymentItem = paymentList.get(i);
            Log.d(TAG, "Adding payment option: " + paymentItem.getmTitle());
            
            CustomePaymentitemBinding itemBinding = CustomePaymentitemBinding.inflate(getLayoutInflater());
            itemBinding.txtTitle.setText(paymentItem.getmTitle());
            itemBinding.txtSubtitel.setText(paymentItem.getSubtitle());
            
            // Load payment icon
            Glide.with(this)
                    .load(APIClient.baseUrl + "/" + paymentItem.getmImg())
                    .placeholder(R.drawable.animationbg)
                    .into(itemBinding.imgIcon);
            
            int finalI = i;
            itemBinding.getRoot().setOnClickListener(v -> {
                paymentId = paymentList.get(finalI).getmId();
                String paymentTitle = paymentList.get(finalI).getmTitle();
                PaymentItem selectedPayment = paymentList.get(finalI);
                
                Log.d(TAG, "Payment selected: " + paymentTitle + ", ID: " + paymentId);
                mBottomSheetDialog.cancel();
                
                // Handle different payment methods
                handlePaymentMethod(paymentTitle, selectedPayment);
            });
            
            sheetBinding.lvlList.addView(itemBinding.getRoot());
        }
        
        mBottomSheetDialog.setContentView(sheetBinding.getRoot());
        mBottomSheetDialog.show();
    }
    
    /**
     * Handle payment method selection and launch respective payment activity
     */
    private void handlePaymentMethod(String paymentTitle, PaymentItem paymentItem) {
        try {
            if (paymentTitle.equalsIgnoreCase("Razorpay") || paymentTitle.equalsIgnoreCase("GPay") || paymentTitle.equalsIgnoreCase("Google Pay")) {
                // Launch Razorpay payment
                Intent intent = new Intent(this, RazerpayActivity.class);
                intent.putExtra("amount", plusPrice);
                intent.putExtra("detail", paymentItem);
                intent.putExtra("type", "plus_membership");
                startActivityForResult(intent, 100);
                
            } else if (paymentTitle.equals("Stripe")) {
                // Launch Stripe payment
                Intent intent = new Intent(this, StripPaymentActivity.class);
                intent.putExtra("amount", plusPrice);
                intent.putExtra("detail", paymentItem);
                intent.putExtra("type", "plus_membership");
                startActivityForResult(intent, 100);
                
            } else if (paymentTitle.equals("Paypal")) {
                // Launch PayPal payment
                Intent intent = new Intent(this, PaypalActivity.class);
                intent.putExtra("amount", plusPrice);
                intent.putExtra("detail", paymentItem);
                intent.putExtra("type", "plus_membership");
                startActivityForResult(intent, 100);
                
            } else if (paymentTitle.equals("FlutterWave")) {
                // Launch FlutterWave payment
                Intent intent = new Intent(this, FlutterwaveActivity.class);
                intent.putExtra("amount", plusPrice);
                intent.putExtra("type", "plus_membership");
                startActivityForResult(intent, 100);
                
            } else if (paymentTitle.equals("Paytm")) {
                // Launch Paytm payment
                Intent intent = new Intent(this, PaytmActivity.class);
                intent.putExtra("amount", plusPrice);
                intent.putExtra("type", "plus_membership");
                startActivityForResult(intent, 100);
                
            } else if (paymentTitle.equals("SenangPay")) {
                // Launch SenangPay payment
                Intent intent = new Intent(this, SenangpayActivity.class);
                intent.putExtra("amount", plusPrice);
                intent.putExtra("detail", paymentItem);
                intent.putExtra("type", "plus_membership");
                startActivityForResult(intent, 100);
                
            } else if (isDeliveryPaymentMethod(paymentTitle, paymentItem != null ? paymentItem.getSubtitle() : "")) {
                Toast.makeText(this, "COD not available for Plus membership", Toast.LENGTH_SHORT).show();
                
            } else {
                Log.w(TAG, "Unknown payment method: " + paymentTitle);
                Toast.makeText(this, "Payment method not supported", Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            Log.e(TAG, "Error launching payment: " + e.getMessage());
            e.printStackTrace();
            Toast.makeText(this, "Error processing payment", Toast.LENGTH_SHORT).show();
        }
    }

    private boolean isDeliveryPaymentMethod(String title, String subtitle) {
        String normalizedTitle = title != null ? title.trim().toLowerCase(Locale.US) : "";
        String normalizedSubtitle = subtitle != null ? subtitle.trim().toLowerCase(Locale.US) : "";
        String combined = (normalizedTitle + " " + normalizedSubtitle).trim();

        if (combined.contains("cod") || combined.contains("cash on delivery")) {
            return true;
        }

        if (combined.contains("cash/upi on delivery") || combined.contains("cash / upi on delivery")) {
            return true;
        }

        boolean hasDeliveryPhrase = combined.contains("on delivery") || combined.contains("pay on delivery");
        boolean hasCashOrUpi = combined.contains("cash") || combined.contains("upi");
        return hasDeliveryPhrase && hasCashOrUpi;
    }
    
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        
        if (requestCode == 100) {
            // Check if payment was successful using Utility class
            if (Utility.paymentsucsses == 1) {
                // Payment successful - get transaction ID from Utility
                String transactionId = Utility.tragectionID;
                if (transactionId == null || transactionId.isEmpty() || transactionId.equals("0")) {
                    transactionId = "TXN_" + System.currentTimeMillis();
                }
                
                Log.d(TAG, "Payment successful with transaction ID: " + transactionId);
                
                // Reset payment status
                Utility.paymentsucsses = 0;
                Utility.tragectionID = "0";
                
                // Call API to purchase membership
                purchaseMembership(transactionId);
                
            } else {
                // Payment failed or cancelled
                Toast.makeText(this, "Payment cancelled or failed", Toast.LENGTH_SHORT).show();
            }
        }
    }
    
    /**
     * Call API to purchase Plus membership after successful payment
     */
    private void purchaseMembership(String transactionId) {
        custPrograssbar.prograssCreate(this);
        
        try {
            User user = sessionManager.getUserDetails(SessionManager.user);
            String userId = user != null && user.getId() != null ? user.getId() : "";
            String planId = selectedPlan != null && selectedPlan.getID() != null ? 
                           selectedPlan.getID().toString() : "1";
            
            // Create request body
            org.json.JSONObject jsonObject = new org.json.JSONObject();
            jsonObject.put("user_id", userId);
            jsonObject.put("plan_id", planId);
            jsonObject.put("payment_method", paymentId.toLowerCase());
            jsonObject.put("transaction_no", transactionId);
            
            Log.d(TAG, "Purchase membership request: " + jsonObject.toString());
            
            okhttp3.RequestBody requestBody = okhttp3.RequestBody.create(
                    okhttp3.MediaType.parse("application/json; charset=utf-8"),
                    jsonObject.toString()
            );
            
            Call<JsonObject> call = APIClient.getInterface().purchaseMembership(requestBody);
            call.enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    custPrograssbar.closePrograssBar();
                    
                    if (response.isSuccessful() && response.body() != null) {
                        try {
                            JsonObject jsonObject = response.body();
                            Log.d(TAG, "Purchase response: " + jsonObject.toString());
                            
                            String responseCode = jsonObject.has("ResponseCode") ? 
                                                 jsonObject.get("ResponseCode").getAsString() : "";
                            String responseMsg = jsonObject.has("ResponseMsg") ? 
                                                jsonObject.get("ResponseMsg").getAsString() : "";
                            
                            if ("1".equals(responseCode) || "200".equals(responseCode)) {
                                // Success
                                Toast.makeText(PlusBenefitsActivity.this, 
                                    responseMsg.isEmpty() ? "Plus membership activated successfully!" : responseMsg, 
                                    Toast.LENGTH_LONG).show();
                                
                                // Update session if needed
                                if (jsonObject.has("membership_data")) {
                                    // Store membership data in session
                                    JsonObject membershipData = jsonObject.getAsJsonObject("membership_data");
                                    Log.d(TAG, "Membership data: " + membershipData.toString());
                                }
                                
                                // Close activity after 2 seconds
                                new android.os.Handler().postDelayed(() -> finish(), 2000);
                                
                            } else {
                                // Error
                                Toast.makeText(PlusBenefitsActivity.this, 
                                    responseMsg.isEmpty() ? "Failed to activate membership" : responseMsg, 
                                    Toast.LENGTH_SHORT).show();
                            }
                            
                        } catch (Exception e) {
                            Log.e(TAG, "Error parsing purchase response: " + e.getMessage());
                            Toast.makeText(PlusBenefitsActivity.this, 
                                "Error processing membership activation", Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        Log.e(TAG, "Purchase API failed with code: " + response.code());
                        Toast.makeText(PlusBenefitsActivity.this, 
                            "Failed to activate membership", Toast.LENGTH_SHORT).show();
                    }
                }
                
                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    custPrograssbar.closePrograssBar();
                    Log.e(TAG, "Purchase API error: " + t.getMessage());
                    Toast.makeText(PlusBenefitsActivity.this, 
                        "Network error. Please try again.", Toast.LENGTH_SHORT).show();
                }
            });
            
        } catch (Exception e) {
            custPrograssbar.closePrograssBar();
            Log.e(TAG, "Error creating purchase request: " + e.getMessage());
            Toast.makeText(this, "Error processing membership purchase", Toast.LENGTH_SHORT).show();
        }
    }
    
    /**
     * Show coupon code dialog
     */
    private void showCouponDialog() {
        // Create dialog
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(this);
        
        // Create custom view for dialog
        android.view.LayoutInflater inflater = getLayoutInflater();
        android.view.View dialogView = inflater.inflate(R.layout.dialog_coupon_code, null);
        builder.setView(dialogView);
        
        android.app.AlertDialog dialog = builder.create();
        
        // Make dialog background transparent for rounded corners
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }
        
        // Get views
        android.widget.EditText etCouponCode = dialogView.findViewById(R.id.et_coupon_code);
        android.widget.Button btnApply = dialogView.findViewById(R.id.btn_apply_coupon);
        android.widget.Button btnCancel = dialogView.findViewById(R.id.btn_cancel);
        android.widget.ImageView imgClose = dialogView.findViewById(R.id.img_close);
        
        // Close button
        imgClose.setOnClickListener(v -> dialog.dismiss());
        btnCancel.setOnClickListener(v -> dialog.dismiss());
        
        // Apply coupon button
        btnApply.setOnClickListener(v -> {
            String couponCode = etCouponCode.getText().toString().trim();
            
            if (couponCode.isEmpty()) {
                etCouponCode.setError("Please enter coupon code");
                return;
            }
            
            // Get plan ID
            int planId = 1; // Default plan ID
            if (selectedPlan != null && selectedPlan.getID() != null) {
                planId = selectedPlan.getID().intValue();
            }
            
            // Verify coupon
            verifyCoupon(couponCode, planId, dialog);
        });
        
        dialog.show();
    }
    
    /**
     * Verify coupon code with API
     */
    private void verifyCoupon(String couponCode, int planId, android.app.AlertDialog dialog) {
        custPrograssbar.prograssCreate(this);
        
        try {
            org.json.JSONObject jsonObject = new org.json.JSONObject();
            jsonObject.put("coupon_code", couponCode);
            jsonObject.put("plan_id", planId);
            
            Log.d(TAG, "Verifying coupon: " + jsonObject.toString());
            
            okhttp3.RequestBody requestBody = okhttp3.RequestBody.create(
                    okhttp3.MediaType.parse("application/json; charset=utf-8"),
                    jsonObject.toString()
            );
            
            Call<JsonObject> call = APIClient.getInterface().verifyCoupon(requestBody);
            call.enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    custPrograssbar.closePrograssBar();
                    
                    if (response.isSuccessful() && response.body() != null) {
                        try {
                            JsonObject jsonResponse = response.body();
                            Log.d(TAG, "Coupon response: " + jsonResponse.toString());
                            
                            String responseCode = jsonResponse.has("ResponseCode") ? 
                                    jsonResponse.get("ResponseCode").getAsString() : "";
                            String responseMsg = jsonResponse.has("ResponseMsg") ? 
                                    jsonResponse.get("ResponseMsg").getAsString() : "";
                            
                            if ("200".equals(responseCode) || "1".equals(responseCode)) {
                                // Coupon is valid - dismiss dialog and show success
                                dialog.dismiss();
                                
                                // Get coupon details
                                String discountValue = "0";
                                String discountType = "fixed";
                                String validTo = "";
                                
                                if (jsonResponse.has("coupon_details")) {
                                    JsonObject couponDetails = jsonResponse.getAsJsonObject("coupon_details");
                                    if (couponDetails.has("discount_value")) {
                                        discountValue = couponDetails.get("discount_value").getAsString();
                                    }
                                    if (couponDetails.has("discount_type")) {
                                        discountType = couponDetails.get("discount_type").getAsString();
                                    }
                                    if (couponDetails.has("valid_to_formatted")) {
                                        validTo = couponDetails.get("valid_to_formatted").getAsString();
                                    }
                                }
                                
                                // Show success dialog
                                showCouponSuccessDialog(couponCode, discountValue, discountType, validTo);
                                
                            } else {
                                // Coupon invalid
                                Toast.makeText(PlusBenefitsActivity.this, 
                                        responseMsg.isEmpty() ? "Invalid coupon code" : responseMsg, 
                                        Toast.LENGTH_SHORT).show();
                            }
                            
                        } catch (Exception e) {
                            Log.e(TAG, "Error parsing coupon response: " + e.getMessage());
                            Toast.makeText(PlusBenefitsActivity.this, 
                                    "Error verifying coupon", Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        Log.e(TAG, "Coupon API failed with code: " + response.code());
                        Toast.makeText(PlusBenefitsActivity.this, 
                                "Failed to verify coupon", Toast.LENGTH_SHORT).show();
                    }
                }
                
                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    custPrograssbar.closePrograssBar();
                    Log.e(TAG, "Coupon API error: " + t.getMessage());
                    Toast.makeText(PlusBenefitsActivity.this, 
                            "Network error. Please try again.", Toast.LENGTH_SHORT).show();
                }
            });
            
        } catch (Exception e) {
            custPrograssbar.closePrograssBar();
            Log.e(TAG, "Error creating coupon request: " + e.getMessage());
            Toast.makeText(this, "Error verifying coupon", Toast.LENGTH_SHORT).show();
        }
    }
    
    /**
     * Show coupon success dialog
     */
    private void showCouponSuccessDialog(String couponCode, String discountValue, String discountType, String validTo) {
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(this);
        
        android.view.View dialogView = getLayoutInflater().inflate(R.layout.dialog_coupon_success, null);
        builder.setView(dialogView);
        
        android.app.AlertDialog dialog = builder.create();
        
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }
        
        // Get views
        android.widget.TextView txtCouponCode = dialogView.findViewById(R.id.txt_coupon_code);
        android.widget.TextView txtDiscountValue = dialogView.findViewById(R.id.txt_discount_value);
        android.widget.TextView txtValidTo = dialogView.findViewById(R.id.txt_valid_to);
        android.widget.Button btnOk = dialogView.findViewById(R.id.btn_ok);
        
        // Set data
        txtCouponCode.setText(couponCode);
        
        String discountText;
        if ("percentage".equalsIgnoreCase(discountType)) {
            discountText = discountValue + "% OFF";
        } else {
            discountText = "₹" + discountValue + " OFF";
        }
        txtDiscountValue.setText(discountText);
        
        if (!validTo.isEmpty()) {
            txtValidTo.setText("Valid till: " + validTo);
            txtValidTo.setVisibility(View.VISIBLE);
        } else {
            txtValidTo.setVisibility(View.GONE);
        }
        
        btnOk.setOnClickListener(v -> dialog.dismiss());
        
        dialog.show();
    }
}

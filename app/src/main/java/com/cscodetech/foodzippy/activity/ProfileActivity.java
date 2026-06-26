package com.cscodetech.foodzippy.activity;

import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.view.WindowCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.adepter.OrderHistoryAdapter;
import com.cscodetech.foodzippy.adepter.ProfileMenuAdapter;
import com.cscodetech.foodzippy.map.OrderTrackerActivity;
import com.cscodetech.foodzippy.model.Order;
import com.cscodetech.foodzippy.model.OrderHistoryItem;
import com.cscodetech.foodzippy.model.ProfileMenuItem;
import com.cscodetech.foodzippy.model.ProfileModel;
import com.cscodetech.foodzippy.model.User;
import com.cscodetech.foodzippy.model.UserDetails;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.retrofit.UserService;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.facebook.shimmer.ShimmerFrameLayout;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

import org.json.JSONException;
import org.json.JSONObject;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ProfileActivity extends BaseActivity implements OrderHistoryAdapter.OnOrderClickListener {

    private static final String TAG = "ProfileActivity";
    
    private TextView txtUserName, txtUserPhone;
    private SessionManager sessionManager;
    private RecyclerView recyclerOrderHistory;
    private RecyclerView recyclerProfileMenu;
    private OrderHistoryAdapter orderHistoryAdapter;
    private ProfileMenuAdapter profileMenuAdapter;
    private List<OrderHistoryItem> orderHistoryList = new ArrayList<>();
    private List<ProfileMenuItem> menuItems = new ArrayList<>();
    // removed CustPrograssbar - using shimmer for loading in this screen
    private ShimmerFrameLayout shimmerOrdersContainer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // Enable edge-to-edge for header to extend into status bar
        enableEdgeToEdge();
        
        setContentView(R.layout.activity_profile);

        sessionManager = new SessionManager(this);
        
        // Initialize views
        txtUserName = findViewById(R.id.txt_user_name);
        txtUserPhone = findViewById(R.id.txt_user_phone);
        recyclerOrderHistory = findViewById(R.id.recycler_order_history);
        recyclerProfileMenu = findViewById(R.id.recycler_profile_menu);
        shimmerOrdersContainer = findViewById(R.id.shimmer_orders_container);
        
        // Setup RecyclerView
        recyclerOrderHistory.setLayoutManager(new LinearLayoutManager(this));
        orderHistoryAdapter = new OrderHistoryAdapter(this, orderHistoryList, this);
        recyclerOrderHistory.setAdapter(orderHistoryAdapter);

        // Setup Profile Menu RecyclerView
        setupProfileMenu();

        // Back button click listener
        findViewById(R.id.img_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        // Open wallet when user taps on the money card
        View cardEmptyMoney = findViewById(R.id.card_empty_money);
        if (cardEmptyMoney != null) {
            Log.d(TAG, "card_empty_money view found, setting click listener");
            cardEmptyMoney.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Log.d(TAG, "Zippy Money card clicked!");
                    try {
                        Intent intent = new Intent(ProfileActivity.this, MywalletActivity.class);
                        startActivity(intent);
                        Log.d(TAG, "MywalletActivity started successfully");
                    } catch (Exception e) {
                        Log.e(TAG, "Error opening wallet: " + e.getMessage(), e);
                        Toast.makeText(ProfileActivity.this, "Unable to open wallet: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    }
                }
            });
        } else {
            Log.e(TAG, "card_empty_money view is NULL!");
            Toast.makeText(this, "Error: Wallet button not found", Toast.LENGTH_SHORT).show();
        }

        // Open Buy Plus screen when user taps on Plus Membership card
        View cardBuyPlus = findViewById(R.id.card_buy_plus);
        if (cardBuyPlus != null) {
            Log.d(TAG, "card_buy_plus view found");
            cardBuyPlus.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Log.d(TAG, "Buy Plus card clicked!");
                    startActivity(new Intent(ProfileActivity.this, PlusBenefitsActivity.class));
                }
            });
        }

        // Open refunds screen when user taps on My Refunds card
        View cardMyRefunds = findViewById(R.id.card_my_refunds);
        if (cardMyRefunds != null) {
            Log.d(TAG, "card_my_refunds view found");
            cardMyRefunds.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Log.d(TAG, "My Refunds card clicked!");
                    startActivity(new Intent(ProfileActivity.this, RefundsActivity.class));
                }
            });
        }

        // Open subscription history screen when user taps on Subscription History card
        View cardPaymentMode = findViewById(R.id.card_payment_mode);
        if (cardPaymentMode != null) {
            Log.d(TAG, "card_payment_mode view found");
            cardPaymentMode.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Log.d(TAG, "Subscription History card clicked!");
                    startActivity(new Intent(ProfileActivity.this, SubscriptionHistoryActivity.class));
                }
            });
        }

        // Open saved address screen when user taps on Saved Address card
        View cardSavedAddress = findViewById(R.id.card_saved_address);
        if (cardSavedAddress != null) {
            Log.d(TAG, "card_saved_address view found");
            cardSavedAddress.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Log.d(TAG, "Saved Address card clicked!");
                    startActivity(new Intent(ProfileActivity.this, DeliveryLocationActivity.class));
                }
            });
        }

        // Logout button click listener
        TextView btnLogout = findViewById(R.id.btn_logout);
        if (btnLogout != null) {
            btnLogout.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Log.d(TAG, "Logout button clicked!");
                    showLogoutConfirmationDialog();
                }
            });
        }
        
        // Load user profile data
        loadUserProfile();
    }
    
    private void setupProfileMenu() {
        try {
            // Create menu items
            menuItems.clear();
            menuItems.add(new ProfileMenuItem(R.drawable.ic_credit_card, "Foodzippy SBI Bank Credit Card"));
            menuItems.add(new ProfileMenuItem(R.drawable.voucher, "My Vouchers"));
            menuItems.add(new ProfileMenuItem(R.drawable.ic_date_range, "Account Statements"));
            menuItems.add(new ProfileMenuItem(R.drawable.ic_restaurant, "Order Food on Train"));
            menuItems.add(new ProfileMenuItem(R.drawable.ic_offer_tag, "Corporate Cashback"));
            menuItems.add(new ProfileMenuItem(R.drawable.ic_user, "Student Cashback"));
            menuItems.add(new ProfileMenuItem(R.drawable.ic_restaurant, "Registered as Restaurant"));
            menuItems.add(new ProfileMenuItem(R.drawable.ic_favorite_border, "Favourites"));
            menuItems.add(new ProfileMenuItem(R.drawable.ic_star_rate, "Partner Rewards"));
            menuItems.add(new ProfileMenuItem(R.drawable.ic_info, "Allow restaurants to contact you"));
            menuItems.add(new ProfileMenuItem(R.drawable.ic_info, "FAQ"));
            menuItems.add(new ProfileMenuItem(R.drawable.ic_info, "Help and Support"));
            menuItems.add(new ProfileMenuItem(R.drawable.ic_refer_earn_a, "Refer a Friend"));
            
            // Setup adapter with click listener
            profileMenuAdapter = new ProfileMenuAdapter(menuItems, item -> {
                // Handle menu item click
                String title = item.getTitle().trim();
                Log.d(TAG, "Menu item clicked: " + title);
                Toast.makeText(this, "Clicked: " + title, Toast.LENGTH_SHORT).show();
                
                if (title.equalsIgnoreCase("Order Food on Train")) {
                    Log.d(TAG, "Opening FoodOnTrainActivity");
                    startActivity(new Intent(ProfileActivity.this, FoodOnTrainActivity.class));
                } else if (title.equalsIgnoreCase("Favourites")) {
                    // Open Favourites screen
                    Log.d(TAG, "Opening FavouritesActivity");
                    Intent intent = new Intent(ProfileActivity.this, FavouritesActivity.class);
                    startActivity(intent);
                } else if (title.equalsIgnoreCase("Foodzippy SBI Bank Credit Card")) {
                    // Open SBI Credit Card screen
                    Log.d(TAG, "Opening SbiCreditCardActivity");
                    Intent intent = new Intent(ProfileActivity.this, SbiCreditCardActivity.class);
                    startActivity(intent);
                } else if (title.equalsIgnoreCase("Corporate Rewards") || title.equalsIgnoreCase("Corporate Cashback")) {
                    // Open Corporate Rewards screen
                    Log.d(TAG, "Opening CorporateRewardsActivity");
                    Intent intent = new Intent(ProfileActivity.this, CorporateRewardsActivity.class);
                    startActivity(intent);
                } else if (title.equalsIgnoreCase("Student Rewards") || title.equalsIgnoreCase("Student Cashback")) {
                    // Open Student Rewards screen
                    Log.d(TAG, "Opening StudentRewardsActivity");
                    Intent intent = new Intent(ProfileActivity.this, StudentRewardsActivity.class);
                    startActivity(intent);
                } else if (title.equalsIgnoreCase("Registered as Restaurant")) {
                    Log.d(TAG, "Fetching restaurant registration link");
                    fetchAndOpenRestaurantRegisterLink();
                } else if (title.equalsIgnoreCase("FAQ")) {
                    Log.d(TAG, "Opening FaqActivity");
                    Intent intent = new Intent(ProfileActivity.this, FaqActivity.class);
                    startActivity(intent);
                } else if (title.equalsIgnoreCase("Help and Support")) {
                    Log.d(TAG, "Opening HelpSupportChatActivity");
                    Intent intent = new Intent(ProfileActivity.this, HelpSupportChatActivity.class);
                    startActivity(intent);
                } else if (title.equalsIgnoreCase("Refer a Friend") || title.equalsIgnoreCase("Referral")) {
                    Log.d(TAG, "Opening ReferlActivity");
                    Intent intent = new Intent(ProfileActivity.this, ReferlActivity.class);
                    startActivity(intent);
                } else {
                    // Open Coming Soon screen for other features
                    Log.d(TAG, "Opening ComingSoonActivity for: " + title);
                    Intent intent = new Intent(ProfileActivity.this, ComingSoonActivity.class);
                    intent.putExtra("feature_name", item.getTitle());
                    startActivity(intent);
                }
            });
            
            if (recyclerProfileMenu != null) {
                recyclerProfileMenu.setLayoutManager(new LinearLayoutManager(this));
                recyclerProfileMenu.setAdapter(profileMenuAdapter);
                recyclerProfileMenu.setNestedScrollingEnabled(false);
                recyclerProfileMenu.setHasFixedSize(true);
                recyclerProfileMenu.setItemViewCacheSize(20);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error setting up profile menu: " + e.getMessage(), e);
            Toast.makeText(this, "Error loading menu", Toast.LENGTH_SHORT).show();
        }
    }
    
    private void enableEdgeToEdge() {
        Window window = getWindow();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowCompat.setDecorFitsSystemWindows(window, false);
            window.setStatusBarColor(android.graphics.Color.TRANSPARENT);
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
            window.setStatusBarColor(android.graphics.Color.TRANSPARENT);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Refresh profile data when coming back to this screen
        loadUserProfile();
        loadOrderHistory();
        
        // Re-setup menu to ensure click listeners are active
        if (recyclerProfileMenu != null && profileMenuAdapter != null) {
            profileMenuAdapter.notifyDataSetChanged();
            recyclerProfileMenu.scrollToPosition(0);
        }
    }

    private void loadUserProfile() {
        // First try to get data from session
        User user = sessionManager.getUserDetails(SessionManager.user);
        if (user != null) {
            // Show cached data immediately
            displayUserData(user.getName(), user.getMobile());
            
            // Then fetch fresh data from API
            fetchUserProfileFromApi(user.getId());
        } else {
            Log.e(TAG, "No user found in session");
            Toast.makeText(this, "Please login to view profile", Toast.LENGTH_SHORT).show();
        }
    }

    private void fetchUserProfileFromApi(String userId) {
        if (userId == null || userId.isEmpty()) {
            Log.e(TAG, "User ID is null or empty");
            return;
        }

        Log.d(TAG, "Fetching profile for user ID: " + userId);

        try {
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("uid", userId);

            RequestBody requestBody = RequestBody.create(
                    MediaType.parse("application/json; charset=utf-8"),
                    jsonObject.toString()
            );

            UserService userService = APIClient.getInterface();
            Call<JsonObject> call = userService.getUserProfile(requestBody);
            
            call.enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    if (response.isSuccessful() && response.body() != null) {
                        Log.d(TAG, "Profile API Response: " + response.body().toString());
                        
                        Gson gson = new Gson();
                        ProfileModel profileModel = gson.fromJson(response.body(), ProfileModel.class);
                        
                        if (profileModel != null && profileModel.isSuccess()) {
                            UserDetails userDetails = profileModel.getUserDetails();
                            if (userDetails != null) {
                                Log.d(TAG, "Profile loaded successfully - Name: " + userDetails.getName()  + ", Mobile: " + userDetails.getMobile()  + ", Email: " + userDetails.getEmail());
                                
                                // Update UI with fresh data from API
                                runOnUiThread(() -> {
                                    displayUserData(
                                            userDetails.getName(),
                                            userDetails.getMobile()
                                    );
                                });
                                
                                // Update session with fresh data
                                updateSessionUserData(userDetails);
                            } else {
                                Log.e(TAG, "UserDetails is null in response");
                            }
                        } else {
                            String errorMsg = profileModel != null ? profileModel.getResponseMsg() : "Unknown error";
                            Log.e(TAG, "Profile API returned error: " + errorMsg);
                        }
                    } else {
                        Log.e(TAG, "Profile API failed - Response code: " + response.code());
                    }
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    Log.e(TAG, "Profile API call failed: " + t.getMessage(), t);
                }
            });

        } catch (JSONException e) {
            Log.e(TAG, "Error creating JSON request: " + e.getMessage(), e);
        }
    }

    private void displayUserData(String name, String mobile) {
        if (name != null && !name.isEmpty()) {
            txtUserName.setText(name);
        } else {
            txtUserName.setText("Guest User");
        }

        if (mobile != null && !mobile.isEmpty()) {
            // Get country code from session
            User user = sessionManager.getUserDetails(SessionManager.user);
            String ccode = "";
            if (user != null && user.getCcode() != null && !user.getCcode().isEmpty()) {
                ccode = user.getCcode() + " ";
            }
            txtUserPhone.setText(ccode + mobile);
        } else {
            txtUserPhone.setText("");
        }
    }

    private void updateSessionUserData(UserDetails userDetails) {
        // Update the user object in session with fresh data from API
        User user = sessionManager.getUserDetails(SessionManager.user);
        if (user != null) {
            user.setName(userDetails.getName());
            user.setMobile(userDetails.getMobile());
            user.setWallet(userDetails.getWallet());
            if (userDetails.getCcode() != null) {
                user.setCcode(userDetails.getCcode());
            }
            sessionManager.setUserDetails(SessionManager.user, user);
            Log.d(TAG, "Session user data updated");
        }
    }
    
    private void loadOrderHistory() {
        User user = sessionManager.getUserDetails(SessionManager.user);
        if (user == null || user.getId() == null) {
            Log.e(TAG, "No user found in session");
            return;
        }
        
        // Show shimmer and hide recyclerview
        if (shimmerOrdersContainer != null) {
            shimmerOrdersContainer.startShimmer();
            shimmerOrdersContainer.setVisibility(View.VISIBLE);
        }
        if (recyclerOrderHistory != null) {
            recyclerOrderHistory.setVisibility(View.GONE);
        }
        
        try {
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("uid", user.getId());
            jsonObject.put("page", "1");
            
            Log.d(TAG, "Order History API Request: " + jsonObject.toString());
            
            RequestBody requestBody = RequestBody.create(
                    MediaType.parse("application/json; charset=utf-8"),
                    jsonObject.toString()
            );
            
            UserService userService = APIClient.getInterface();
            Call<JsonObject> call = userService.getOrderHistry(requestBody);
            
            call.enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    // Stop and hide shimmer
                    if (shimmerOrdersContainer != null) {
                        shimmerOrdersContainer.stopShimmer();
                        shimmerOrdersContainer.setVisibility(View.GONE);
                    }
                    if (recyclerOrderHistory != null) {
                        recyclerOrderHistory.setVisibility(View.VISIBLE);
                    }
                    
                    if (response.isSuccessful() && response.body() != null) {
                        Log.d(TAG, "Order History API Response: " + response.body().toString());
                        
                        Gson gson = new Gson();
                        Order order = gson.fromJson(response.body(), Order.class);
                        
                        if (order != null && order.getResult() != null && order.getResult().equalsIgnoreCase("true")) {
                            orderHistoryList.clear();
                            if (order.getOrderHistory() != null && !order.getOrderHistory().isEmpty()) {
                                Log.d(TAG, "API returned " + order.getOrderHistory().size() + " orders");
                                orderHistoryList.addAll(order.getOrderHistory());
                                Log.d(TAG, "List now has " + orderHistoryList.size() + " orders");
                                Log.d(TAG, "Adapter item count: " + orderHistoryAdapter.getItemCount());
                                orderHistoryAdapter.notifyDataSetChanged();
                                recyclerOrderHistory.post(() -> {
                                    recyclerOrderHistory.requestLayout();
                                    recyclerOrderHistory.invalidate();
                                    Log.d(TAG, "RecyclerView child count: " + recyclerOrderHistory.getChildCount());
                                    Log.d(TAG, "RecyclerView height: " + recyclerOrderHistory.getHeight());
                                });
                            } else {
                                Log.d(TAG, "No orders found in API response");
                            }
                        } else {
                            String errorMsg = order != null ? order.getResponseMsg() : "Unknown error";
                            Log.e(TAG, "Order History API returned error: " + errorMsg);
                        }
                    } else {
                        Log.e(TAG, "Order History API failed - Response code: " + response.code());
                    }
                }
                
                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    // Stop shimmer on error
                    if (shimmerOrdersContainer != null) {
                        shimmerOrdersContainer.stopShimmer();
                        shimmerOrdersContainer.setVisibility(View.GONE);
                    }
                    if (recyclerOrderHistory != null) {
                        recyclerOrderHistory.setVisibility(View.VISIBLE);
                    }
                    
                    Log.e(TAG, "Order History API call failed: " + t.getMessage(), t);
                }
            });
            
        } catch (JSONException e) {
            Log.e(TAG, "Error creating JSON request: " + e.getMessage(), e);
        }
    }
    
    @Override
    public void onReorderClick(OrderHistoryItem order) {
        // Call cancel order API
        cancelOrder(order.getOrderId());
    }
    
    @Override
    public void onOrderClick(OrderHistoryItem order) {
        // Navigate to order tracker screen (map preview is handled inside tracker screen now)
        Intent intent = new Intent(this, OrderTrackerActivity.class);
        intent.putExtra("oid", order.getOrderId());
        startActivity(intent);
    }
    
    private void cancelOrder(String orderId) {
        User user = sessionManager.getUserDetails(SessionManager.user);
        if (user == null || user.getId() == null) {
            Log.e(TAG, "No user found in session");
            Toast.makeText(this, "Please login to cancel order", Toast.LENGTH_SHORT).show();
            return;
        }
        
        if (orderId == null || orderId.isEmpty()) {
            Log.e(TAG, "Order ID is null or empty");
            Toast.makeText(this, "Invalid order", Toast.LENGTH_SHORT).show();
            return;
        }
        
        
        try {
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("uid", user.getId());
            jsonObject.put("order_id", orderId);
            
            Log.d(TAG, "Cancel Order API Request: " + jsonObject.toString());
            
            RequestBody requestBody = RequestBody.create(
                    MediaType.parse("application/json; charset=utf-8"),
                    jsonObject.toString()
            );
            
            UserService userService = APIClient.getInterface();
            Call<JsonObject> call = userService.orderCancel(requestBody);
            
            call.enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    if (response.isSuccessful() && response.body() != null) {
                        Log.d(TAG, "Cancel Order API Response: " + response.body().toString());
                        
                        try {
                            JsonObject responseBody = response.body();
                            String result = responseBody.has("Result") ? responseBody.get("Result").getAsString() : "";
                            String responseMsg = responseBody.has("ResponseMsg") ? responseBody.get("ResponseMsg").getAsString() : "";
                            
                            if (result.equalsIgnoreCase("true")) {
                                Toast.makeText(ProfileActivity.this, "Order cancelled successfully", Toast.LENGTH_SHORT).show();
                                // Refresh the order list to show updated status
                                loadOrderHistory();
                            } else {
                                Toast.makeText(ProfileActivity.this, responseMsg, Toast.LENGTH_SHORT).show();
                                Log.e(TAG, "Cancel Order API returned error: " + responseMsg);
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Error parsing cancel order response: " + e.getMessage(), e);
                            Toast.makeText(ProfileActivity.this, "Error cancelling order", Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        Toast.makeText(ProfileActivity.this, "Failed to cancel order", Toast.LENGTH_SHORT).show();
                        Log.e(TAG, "Cancel Order API failed - Response code: " + response.code());
                    }
                }
                
                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    Toast.makeText(ProfileActivity.this, "Network error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                    Log.e(TAG, "Cancel Order API call failed: " + t.getMessage(), t);
                }
            });
            
        } catch (JSONException e) {
            Toast.makeText(this, "Error creating request", Toast.LENGTH_SHORT).show();
            Log.e(TAG, "Error creating JSON request: " + e.getMessage(), e);
        }
    }

    private void fetchAndOpenRestaurantRegisterLink() {
        UserService userService = APIClient.getInterface();
        Call<JsonObject> call = userService.getRestaurantRegisterLink();

        call.enqueue(new Callback<JsonObject>() {
            @Override
            public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                if (!response.isSuccessful() || response.body() == null) {
                    Log.e(TAG, "Register link API failed - Response code: " + response.code());
                    Toast.makeText(ProfileActivity.this, "Unable to open registration link", Toast.LENGTH_SHORT).show();
                    return;
                }

                try {
                    JsonObject body = response.body();
                    String result = body.has("Result") ? body.get("Result").getAsString() : "false";
                    String registerLink = body.has("register_link") ? body.get("register_link").getAsString() : "";
                    String responseMsg = body.has("ResponseMsg") ? body.get("ResponseMsg").getAsString() : "";

                    if (!"true".equalsIgnoreCase(result) || registerLink == null || registerLink.trim().isEmpty()) {
                        Toast.makeText(ProfileActivity.this,
                                responseMsg.isEmpty() ? "Registration link not available" : responseMsg,
                                Toast.LENGTH_SHORT).show();
                        return;
                    }

                    Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(registerLink.trim()));
                    startActivity(browserIntent);
                } catch (Exception e) {
                    Log.e(TAG, "Error parsing register link response: " + e.getMessage(), e);
                    Toast.makeText(ProfileActivity.this, "Unable to open registration link", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<JsonObject> call, Throwable t) {
                Log.e(TAG, "Register link API call failed: " + t.getMessage(), t);
                Toast.makeText(ProfileActivity.this, "Network error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void logoutUserFromApi() {
        User user = sessionManager.getUserDetails(SessionManager.user);
        if (user == null || user.getId() == null || user.getId().trim().isEmpty()) {
            Log.e(TAG, "User not found in session. Logging out locally.");
            completeLogoutAndGoToLogin();
            return;
        }

        try {
            JSONObject jsonObject = new JSONObject();
            try {
                jsonObject.put("user_id", Integer.parseInt(user.getId().trim()));
            } catch (NumberFormatException ignored) {
                jsonObject.put("user_id", user.getId().trim());
            }

            RequestBody requestBody = RequestBody.create(
                    MediaType.parse("application/json; charset=utf-8"),
                    jsonObject.toString()
            );

            Call<JsonObject> call = APIClient.getInterface().userLogout(requestBody);
            call.enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    if (response.isSuccessful() && response.body() != null) {
                        JsonObject body = response.body();
                        String result = "";
                        if (body.has("Result") && !body.get("Result").isJsonNull()) {
                            result = body.get("Result").getAsString();
                        } else if (body.has("result") && !body.get("result").isJsonNull()) {
                            result = body.get("result").getAsString();
                        }

                        String responseMsg = "";
                        if (body.has("ResponseMsg") && !body.get("ResponseMsg").isJsonNull()) {
                            responseMsg = body.get("ResponseMsg").getAsString();
                        } else if (body.has("message") && !body.get("message").isJsonNull()) {
                            responseMsg = body.get("message").getAsString();
                        }

                        Log.d(TAG, "Logout API response result=" + result + ", message=" + responseMsg);
                    } else {
                        Log.e(TAG, "Logout API failed - Response code: " + response.code());
                    }

                    completeLogoutAndGoToLogin();
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    Log.e(TAG, "Logout API call failed: " + t.getMessage(), t);
                    completeLogoutAndGoToLogin();
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "Error creating logout request: " + e.getMessage(), e);
            completeLogoutAndGoToLogin();
        }
    }

    private void completeLogoutAndGoToLogin() {
        sessionManager.logoutUser();
        Intent intent = new Intent(ProfileActivity.this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void showLogoutConfirmationDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Logout")
                .setMessage("Are you sure you want to logout?")
                .setCancelable(true)
                .setPositiveButton("Yes", (dialog, which) -> {
                    dialog.dismiss();
                    logoutUserFromApi();
                })
                .setNegativeButton("No", (dialog, which) -> dialog.dismiss())
                .show();
    }
}

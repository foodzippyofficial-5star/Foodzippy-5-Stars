package com.cscodetech.eatggy.activity;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cscodetech.eatggy.R;
import com.cscodetech.eatggy.adepter.OrderHistoryAdapter;
import com.cscodetech.eatggy.map.OrderTrackerActivity;
import com.cscodetech.eatggy.model.Order;
import com.cscodetech.eatggy.model.OrderHistoryItem;
import com.cscodetech.eatggy.model.ProfileModel;
import com.cscodetech.eatggy.model.User;
import com.cscodetech.eatggy.model.UserDetails;
import com.cscodetech.eatggy.retrofit.APIClient;
import com.cscodetech.eatggy.retrofit.UserService;
import com.cscodetech.eatggy.utiles.CustPrograssbar;
import com.cscodetech.eatggy.utiles.SessionManager;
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
    private OrderHistoryAdapter orderHistoryAdapter;
    private List<OrderHistoryItem> orderHistoryList = new ArrayList<>();
    private CustPrograssbar custPrograssbar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        sessionManager = new SessionManager(this);
        custPrograssbar = new CustPrograssbar();
        
        // Initialize views
        txtUserName = findViewById(R.id.txt_user_name);
        txtUserPhone = findViewById(R.id.txt_user_phone);
        recyclerOrderHistory = findViewById(R.id.recycler_order_history);
        
        // Setup RecyclerView
        recyclerOrderHistory.setLayoutManager(new LinearLayoutManager(this));
        orderHistoryAdapter = new OrderHistoryAdapter(this, orderHistoryList, this);
        recyclerOrderHistory.setAdapter(orderHistoryAdapter);

        // Back button click listener
        findViewById(R.id.img_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        // Open wallet when user taps on the money card
        findViewById(R.id.card_empty_money).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(ProfileActivity.this, MywalletActivity.class));
            }
        });

        // Open Buy Plus screen when user taps on Plus Membership card
        findViewById(R.id.card_buy_plus).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(ProfileActivity.this, PlusBenefitsActivity.class));
            }
        });

        // Open refunds screen when user taps on My Refunds card
        findViewById(R.id.card_my_refunds).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(ProfileActivity.this, RefundsActivity.class));
            }
        });

        // Open subscription history screen when user taps on Subscription History card
        findViewById(R.id.card_payment_mode).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(ProfileActivity.this, SubscriptionHistoryActivity.class));
            }
        });

        // Open saved address screen when user taps on Saved Address card
        findViewById(R.id.card_saved_address).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(ProfileActivity.this, DeliveryLocationActivity.class));
            }
        });

        // Open favourites screen when user taps on favourites menu
        findViewById(R.id.menu_favourites).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(ProfileActivity.this, FavouritesActivity.class));
            }
        });
        
        // Load user profile data
        loadUserProfile();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Refresh profile data when coming back to this screen
        loadUserProfile();
        loadOrderHistory();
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
                                Log.d(TAG, "Profile loaded successfully - Name: " + userDetails.getName() 
                                        + ", Mobile: " + userDetails.getMobile() 
                                        + ", Email: " + userDetails.getEmail());
                                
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
        
        custPrograssbar.prograssCreate(this);
        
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
                    custPrograssbar.closePrograssBar();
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
                    custPrograssbar.closePrograssBar();
                    Log.e(TAG, "Order History API call failed: " + t.getMessage(), t);
                }
            });
            
        } catch (JSONException e) {
            custPrograssbar.closePrograssBar();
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
        // Navigate to order details screen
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
        
        custPrograssbar.prograssCreate(this);
        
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
                    custPrograssbar.closePrograssBar();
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
                    custPrograssbar.closePrograssBar();
                    Toast.makeText(ProfileActivity.this, "Network error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                    Log.e(TAG, "Cancel Order API call failed: " + t.getMessage(), t);
                }
            });
            
        } catch (JSONException e) {
            custPrograssbar.closePrograssBar();
            Toast.makeText(this, "Error creating request", Toast.LENGTH_SHORT).show();
            Log.e(TAG, "Error creating JSON request: " + e.getMessage(), e);
        }
    }
}

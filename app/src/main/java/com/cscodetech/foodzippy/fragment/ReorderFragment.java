package com.cscodetech.foodzippy.fragment;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.cardview.widget.CardView;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.activity.RestaurantsActivity;
import com.cscodetech.foodzippy.model.Order;
import com.cscodetech.foodzippy.model.OrderHistoryItem;
import com.cscodetech.foodzippy.model.User;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.retrofit.GetResult;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.facebook.shimmer.ShimmerFrameLayout;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import android.graphics.Color;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;

public class ReorderFragment extends Fragment implements GetResult.MyListener {

    private static final String TAG = "ReorderFragment";
    private RecyclerView recyclerReorder;
    private ReorderAdapter adapter;
    private SessionManager sessionManager;
    private User user;
    private EditText edtSearch;
    private ShimmerFrameLayout shimmerContainer;
    private View emptyState;
    private View orderNowButton;
    
    private List<OrderHistoryItem> allOrders = new ArrayList<>();
    private List<OrderHistoryItem> filteredOrders = new ArrayList<>();
    private String currentFilter = "all"; // all, price_149_300, price_gt_300
    private CardView cardPrice149300, cardPriceGt300;
    private android.widget.TextView txtPrice149300, txtPriceGt300;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_reorder, container, false);
        
        sessionManager = new SessionManager(getContext());
        user = sessionManager.getUserDetails("");
        
        recyclerReorder = view.findViewById(R.id.recycler_reorder);
        edtSearch = view.findViewById(R.id.edt_search);
        shimmerContainer = view.findViewById(R.id.shimmer_reorder_container);
        emptyState = view.findViewById(R.id.layout_empty_reorder);
        orderNowButton = view.findViewById(R.id.btn_order_now);
        
        recyclerReorder.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new ReorderAdapter(filteredOrders, new ReorderAdapter.OnReorderClickListener() {
            @Override
            public void onReorderClick(OrderHistoryItem order) {
                handleReorder(order);
            }
        });
        recyclerReorder.setAdapter(adapter);
        
        // Back button is optional in this layout.
        View backButton = view.findViewById(R.id.img_back);
        if (backButton != null) {
            backButton.setOnClickListener(v -> {
                if (getActivity() != null) {
                    getActivity().onBackPressed();
                }
            });
        }

        if (orderNowButton != null) {
            orderNowButton.setOnClickListener(v -> navigateToFoodTab());
        }
        
        // Filter tabs
        cardPrice149300 = view.findViewById(R.id.card_price_149_300);
        cardPriceGt300 = view.findViewById(R.id.card_price_gt_300);

        txtPrice149300 = view.findViewById(R.id.txt_price_149_300);
        txtPriceGt300 = view.findViewById(R.id.txt_price_gt_300);

        cardPrice149300.setOnClickListener(v -> {
            currentFilter = currentFilter.equals("price_149_300") ? "all" : "price_149_300";
            updateFilterSelectionUI();
            filterOrders(edtSearch.getText().toString());
        });

        cardPriceGt300.setOnClickListener(v -> {
            currentFilter = currentFilter.equals("price_gt_300") ? "all" : "price_gt_300";
            updateFilterSelectionUI();
            filterOrders(edtSearch.getText().toString());
        });

        updateFilterSelectionUI();

        // Search functionality
        edtSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterOrders(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
        
        // Load order history
        loadOrderHistory();
        
        return view;
    }
    
    private void loadOrderHistory() {
        if (user == null || user.getId() == null) {
            Toast.makeText(getContext(), "Please login to view orders", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Show shimmer and hide recyclerview
        shimmerContainer.startShimmer();
        shimmerContainer.setVisibility(View.VISIBLE);
        recyclerReorder.setVisibility(View.GONE);
        if (emptyState != null) {
            emptyState.setVisibility(View.GONE);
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
            
            Call<JsonObject> call = APIClient.getInterface().getOrderHistry(requestBody);
            GetResult getResult = new GetResult();
            getResult.setMyListener(this);
            getResult.callForLogin(call, "1");
        } catch (Exception e) {
            Log.e(TAG, "Error creating API request: " + e.getMessage(), e);
            shimmerContainer.stopShimmer();
            shimmerContainer.setVisibility(View.GONE);
            recyclerReorder.setVisibility(View.VISIBLE);
        }
    }

    @Override
    public void callback(JsonObject result, String callNo) {
        try {
            // Stop and hide shimmer
            shimmerContainer.stopShimmer();
            shimmerContainer.setVisibility(View.GONE);
            recyclerReorder.setVisibility(View.VISIBLE);
            
            if (callNo.equalsIgnoreCase("1")) {
                Log.d(TAG, "Order History API Response: " + result.toString());
                
                Gson gson = new Gson();
                Order order = gson.fromJson(result.toString(), Order.class);
                
                if (order != null && order.getResult() != null && order.getResult().equalsIgnoreCase("true")) {
                    allOrders.clear();
                    if (order.getOrderHistory() != null && !order.getOrderHistory().isEmpty()) {
                        Log.d(TAG, "Orders found: " + order.getOrderHistory().size());
                        for (OrderHistoryItem item : order.getOrderHistory()) {
                            if (isCompletedOrder(item)) {
                                allOrders.add(item);
                            }
                        }
                        filterOrders(edtSearch.getText().toString());
                    } else {
                        Log.d(TAG, "No orders found");
                        filteredOrders.clear();
                        adapter.notifyDataSetChanged();
                        if (emptyState != null) {
                            recyclerReorder.setVisibility(View.GONE);
                            emptyState.setVisibility(View.VISIBLE);
                        }
                        Toast.makeText(getContext(), "No orders found", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    String errorMsg = order != null ? order.getResponseMsg() : "Unknown error";
                    Log.e(TAG, "API returned error: " + errorMsg);
                    Toast.makeText(getContext(), errorMsg, Toast.LENGTH_SHORT).show();
                }
            } else if (callNo.equalsIgnoreCase("2")) {
                // Reorder API response
                Log.d(TAG, "Reorder API Response: " + result.toString());
                
                Gson gson = new Gson();
                JsonObject response = result.getAsJsonObject();
                
                String resultStatus = response.has("Result") ? response.get("Result").getAsString() : "";
                String responseMsg = response.has("ResponseMsg") ? response.get("ResponseMsg").getAsString() : "Order placed successfully!";
                
                if (resultStatus.equalsIgnoreCase("true")) {
                    Toast.makeText(getContext(), responseMsg, Toast.LENGTH_LONG).show();
                    // Reload order history
                    loadOrderHistory();
                } else {
                    Toast.makeText(getContext(), responseMsg, Toast.LENGTH_SHORT).show();
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Error parsing response: " + e.getMessage(), e);
            Toast.makeText(getContext(), "Error processing response", Toast.LENGTH_SHORT).show();
        }
    }
    
    private void filterOrders(String searchText) {
        filteredOrders.clear();

        List<OrderHistoryItem> candidates = new ArrayList<>();

        if (searchText == null || searchText.isEmpty()) {
            for (OrderHistoryItem order : allOrders) {
                if (isCompletedOrder(order)) {
                    candidates.add(order);
                }
            }
        } else {
            String query = searchText.toLowerCase();
            for (OrderHistoryItem order : allOrders) {
                if (!isCompletedOrder(order)) {
                    continue;
                }
                if ((order.getRestName() != null && order.getRestName().toLowerCase().contains(query)) ||
                    (order.getOrderItems() != null && order.getOrderItems().toLowerCase().contains(query))) {
                    candidates.add(order);
                }
            }
        }

        // Apply price filters
        for (OrderHistoryItem order : candidates) {
            double price = 0.0;
            try {
                String p = order.getOrderTotal() != null ? order.getOrderTotal() : "0";
                p = p.replaceAll("[^0-9.]", "");
                if (p.isEmpty()) p = "0";
                price = Double.parseDouble(p);
            } catch (Exception e) {
                price = 0.0;
            }

            boolean accept = true;
            if ("price_149_300".equals(currentFilter)) {
                accept = price >= 149 && price <= 300;
            } else if ("price_gt_300".equals(currentFilter)) {
                accept = price > 300;
            } else if ("favorites".equals(currentFilter)) {
                // No favorite flag available in model; keeping as accept-all for now.
                accept = true;
            }

            if (accept) filteredOrders.add(order);
        }

        adapter.notifyDataSetChanged();

        if (emptyState != null) {
            if (filteredOrders.isEmpty()) {
                recyclerReorder.setVisibility(View.GONE);
                emptyState.setVisibility(View.VISIBLE);
            } else {
                recyclerReorder.setVisibility(View.VISIBLE);
                emptyState.setVisibility(View.GONE);
            }
        }
    }

    private void navigateToFoodTab() {
        if (getActivity() == null) {
            return;
        }

        View bottomNavView = getActivity().findViewById(R.id.bottom_navigation);
        if (bottomNavView instanceof BottomNavigationView) {
            ((BottomNavigationView) bottomNavView).setSelectedItemId(R.id.menu_food);
        }
    }

    private boolean isCompletedOrder(OrderHistoryItem order) {
        return order != null
                && order.getOStatus() != null
                && "completed".equalsIgnoreCase(order.getOStatus().trim());
    }

    private void updateFilterSelectionUI() {
        // Reset to default
        int defaultCardColor = Color.WHITE;
        int selectedCardColor = Color.parseColor("#E31E24");
        int defaultTextColor = Color.parseColor("#666666");
        int selectedTextColor = Color.WHITE;

        cardPrice149300.setCardBackgroundColor(defaultCardColor);
        cardPriceGt300.setCardBackgroundColor(defaultCardColor);

        txtPrice149300.setTextColor(defaultTextColor);
        txtPriceGt300.setTextColor(defaultTextColor);

        switch (currentFilter) {
            case "price_149_300":
                cardPrice149300.setCardBackgroundColor(selectedCardColor);
                txtPrice149300.setTextColor(selectedTextColor);
                break;
            case "price_gt_300":
                cardPriceGt300.setCardBackgroundColor(selectedCardColor);
                txtPriceGt300.setTextColor(selectedTextColor);
                break;
            default:
                // all selected - nothing highlighted
                break;
        }
    }
    
    private void handleReorder(OrderHistoryItem order) {
        // Show confirmation dialog
        if (order != null && order.getOrderId() != null) {
            new AlertDialog.Builder(getContext())
                    .setTitle("Reorder Confirmation")
                    .setMessage("Do you want to reorder from " + (order.getRestName() != null ? order.getRestName() : "this restaurant") + "?")
                    .setPositiveButton("Yes, Reorder", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            callReorderAPI(order.getOrderId());
                        }
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        }
    }
    
    private void callReorderAPI(String orderId) {
        if (user == null || user.getId() == null) {
            Toast.makeText(getContext(), "Please login to reorder", Toast.LENGTH_SHORT).show();
            return;
        }
        
        try {
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("uid", user.getId());
            jsonObject.put("order_id", orderId);
            
            Log.d(TAG, "Reorder API Request: " + jsonObject.toString());
            
            RequestBody requestBody = RequestBody.create(
                    MediaType.parse("application/json; charset=utf-8"),
                    jsonObject.toString()
            );
            
            Call<JsonObject> call = APIClient.getInterface().getReorder(requestBody);
            GetResult getResult = new GetResult();
            getResult.setMyListener(this);
            getResult.callForLogin(call, "2");
            
            Toast.makeText(getContext(), "Processing reorder...", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Log.e(TAG, "Error creating reorder API request: " + e.getMessage(), e);
            Toast.makeText(getContext(), "Error processing reorder", Toast.LENGTH_SHORT).show();
        }
    }

    // Adapter class
    static class ReorderAdapter extends RecyclerView.Adapter<ReorderAdapter.ViewHolder> {
        private List<OrderHistoryItem> orders;
        private OnReorderClickListener listener;

        interface OnReorderClickListener {
            void onReorderClick(OrderHistoryItem order);
        }

        ReorderAdapter(List<OrderHistoryItem> orders, OnReorderClickListener listener) {
            this.orders = orders;
            this.listener = listener;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_reorder, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            OrderHistoryItem order = orders.get(position);
            
            holder.txtRestaurant.setText(order.getRestName() != null ? order.getRestName() : "Unknown Restaurant");
            holder.txtTime.setText("• " + (order.getRestLandmark() != null ? order.getRestLandmark() : ""));
            holder.txtItems.setText("Total: ₹" + (order.getOrderTotal() != null ? order.getOrderTotal() : "0"));
            holder.txtItemName.setText(order.getOrderItems() != null ? order.getOrderItems() : "");
            holder.txtPrice.setText("₹" + (order.getOrderTotal() != null ? order.getOrderTotal() : "0"));
            holder.txtStatus.setText(order.getOStatus() != null ? order.getOStatus() : "Unknown");
            
            // Set status color
            if (order.getOStatus() != null) {
                switch (order.getOStatus().toLowerCase()) {
                    case "pending":
                        holder.txtStatus.setTextColor(0xFFFF9800); // Orange
                        break;
                    case "complete":
                    case "completed":
                        holder.txtStatus.setTextColor(0xFF4CAF50); // Green
                        break;
                    case "cancelled":
                        holder.txtStatus.setTextColor(0xFFF44336); // Red
                        break;
                    default:
                        holder.txtStatus.setTextColor(0xFF666666); // Gray
                        break;
                }
            }
            
            holder.btnReorder.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onReorderClick(order);
                }
            });
        }

        @Override
        public int getItemCount() {
            return orders.size();
        }

        static class ViewHolder extends RecyclerView.ViewHolder {
            android.widget.TextView txtRestaurant;
            android.widget.TextView txtTime;
            android.widget.TextView txtItems;
            android.widget.TextView txtItemName;
            android.widget.TextView txtPrice;
            android.widget.TextView txtStatus;
            View btnReorder;

            ViewHolder(@NonNull View itemView) {
                super(itemView);
                txtRestaurant = itemView.findViewById(R.id.txt_restaurant);
                txtTime = itemView.findViewById(R.id.txt_time);
                txtItems = itemView.findViewById(R.id.txt_items);
                txtItemName = itemView.findViewById(R.id.txt_item_name);
                txtPrice = itemView.findViewById(R.id.txt_price);
                txtStatus = itemView.findViewById(R.id.txt_status);
                btnReorder = itemView.findViewById(R.id.btn_reorder);
            }
        }
    }
}

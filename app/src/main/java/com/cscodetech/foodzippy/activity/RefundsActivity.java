package com.cscodetech.foodzippy.activity;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.databinding.ActivityRefundsBinding;
import com.cscodetech.foodzippy.databinding.RefundItemBinding;
import com.cscodetech.foodzippy.model.User;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.google.gson.JsonObject;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class RefundsActivity extends BaseActivity {
    private static final String TAG = "RefundsActivity";
    private static final int DEFAULT_LIMIT = 10;
    private static final int DEFAULT_OFFSET = 0;

    private ActivityRefundsBinding binding;
    private SessionManager sessionManager;
    private List<RefundItem> refundList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRefundsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        sessionManager = new SessionManager(this);

        // Set current date
        SimpleDateFormat dateFormat = new SimpleDateFormat("'Today,' d MMM yyyy", Locale.getDefault());
        binding.txtDate.setText(dateFormat.format(new Date()));

        // Back button
        binding.imgBack.setOnClickListener(v -> finish());

        // Setup RecyclerView
        binding.recyclerRefunds.setLayoutManager(new LinearLayoutManager(this));
        binding.recyclerRefunds.setItemAnimator(new DefaultItemAnimator());

        refundList = new ArrayList<>();
        fetchRefundsFromApi("all", DEFAULT_LIMIT, DEFAULT_OFFSET);
    }

    private void fetchRefundsFromApi(String status, int limit, int offset) {
        showLoader("Loading refunds...");

        try {
            int userId = getLoggedInUserId();

            JSONObject jsonObject = new JSONObject();
            jsonObject.put("user_id", userId);
            jsonObject.put("status", status);
            jsonObject.put("limit", limit);
            jsonObject.put("offset", offset);

            RequestBody requestBody = RequestBody.create(
                    MediaType.parse("application/json"),
                    jsonObject.toString()
            );

            Call<JsonObject> call = APIClient.getInterface().getUserRefundList(requestBody);
            call.enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    hideLoader();
                    if (isFinishing() || isDestroyed()) return;

                    if (!response.isSuccessful() || response.body() == null) {
                        Log.e(TAG, "Refund API failed with code: " + response.code());
                        showEmptyState();
                        return;
                    }

                    parseRefundResponse(response.body().toString());
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    hideLoader();
                    Log.e(TAG, "Refund API call failed: " + t.getMessage());
                    if (!isFinishing() && !isDestroyed()) {
                        showEmptyState();
                    }
                }
            });
        } catch (Exception e) {
            hideLoader();
            Log.e(TAG, "Error creating refund request: " + e.getMessage());
            showEmptyState();
        }
    }

    private void parseRefundResponse(String responseString) {
        try {
            JSONObject response = new JSONObject(responseString);
            String result = response.optString("Result");

            if (!"true".equalsIgnoreCase(result)) {
                showEmptyState();
                return;
            }

            String currency = "₹";
            JSONObject summaryObj = response.optJSONObject("summary");
            if (summaryObj != null) {
                String apiCurrency = summaryObj.optString("currency", "");
                if (!apiCurrency.isEmpty()) {
                    currency = apiCurrency;
                }
            }

            JSONArray refundArray = response.optJSONArray("refund_requests");
            refundList.clear();

            if (refundArray != null) {
                for (int i = 0; i < refundArray.length(); i++) {
                    JSONObject itemObj = refundArray.optJSONObject(i);
                    if (itemObj == null) continue;

                    String reason = itemObj.optString("reason", "Refund request");
                    String orderId = itemObj.optString("order_id", "");
                    String title = orderId.isEmpty()
                            ? reason
                            : "Order #" + orderId + " - " + reason;

                    String createdOn = itemObj.optString("created_on", "");
                    String amount = itemObj.optString("amount", "0");
                    String status = itemObj.optString("status", "");

                    String amountText = formatAmount(currency, amount, status);

                    refundList.add(new RefundItem(title, createdOn, amountText));
                }
            }

            updateRefundListUi();
        } catch (Exception e) {
            Log.e(TAG, "Error parsing refund response: " + e.getMessage());
            showEmptyState();
        }
    }

    private int getLoggedInUserId() {
        try {
            User user = sessionManager.getUserDetails(SessionManager.user);
            if (user != null && user.getId() != null && !user.getId().isEmpty()) {
                return Integer.parseInt(user.getId());
            }
        } catch (Exception e) {
            Log.d(TAG, "Using fallback user id for refunds: " + e.getMessage());
        }
        return 0;
    }

    private String formatAmount(String currency, String amount, String status) {
        String sign = "approved".equalsIgnoreCase(status) ? "+" : "";
        return sign + currency + amount;
    }

    private void updateRefundListUi() {
        if (!refundList.isEmpty()) {
            binding.recyclerRefunds.setVisibility(View.VISIBLE);
            binding.lvlEmpty.setVisibility(View.GONE);
            binding.recyclerRefunds.setAdapter(new RefundAdapter(refundList));
        } else {
            showEmptyState();
        }
    }

    private void showEmptyState() {
        refundList.clear();
        binding.recyclerRefunds.setVisibility(View.GONE);
        binding.lvlEmpty.setVisibility(View.VISIBLE);
    }

    // Refund Item Model
    public static class RefundItem {
        private String title;
        private String time;
        private String amount;

        public RefundItem(String title, String time, String amount) {
            this.title = title;
            this.time = time;
            this.amount = amount;
        }

        public String getTitle() { return title; }
        public String getTime() { return time; }
        public String getAmount() { return amount; }
    }

    // Refund Adapter
    public class RefundAdapter extends RecyclerView.Adapter<RefundAdapter.ViewHolder> {
        private final List<RefundItem> items;

        public RefundAdapter(List<RefundItem> items) {
            this.items = items;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            RefundItemBinding binding = RefundItemBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false
            );
            return new ViewHolder(binding);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            RefundItem item = items.get(position);
            holder.binding.txtRefundTitle.setText(item.getTitle());
            holder.binding.txtRefundTime.setText(item.getTime());
            holder.binding.txtRefundAmount.setText(item.getAmount());
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        public class ViewHolder extends RecyclerView.ViewHolder {
            RefundItemBinding binding;

            public ViewHolder(RefundItemBinding binding) {
                super(binding.getRoot());
                this.binding = binding;
            }
        }
    }
}

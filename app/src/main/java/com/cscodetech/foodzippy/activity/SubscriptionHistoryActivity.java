package com.cscodetech.foodzippy.activity;

import android.app.Dialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.cscodetech.foodzippy.adapter.SubscriptionHistoryAdapter;
import com.cscodetech.foodzippy.databinding.ActivitySubscriptionHistoryBinding;
import com.cscodetech.foodzippy.databinding.DialogCancelSubscriptionBinding;
import com.cscodetech.foodzippy.model.BuyPlusHistoryModel.BuyPlusHistoryModel;
import com.cscodetech.foodzippy.model.BuyPlusHistoryModel.MembershipHistory;
import com.cscodetech.foodzippy.model.User;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.retrofit.UserService;
import com.cscodetech.foodzippy.utiles.SessionManager;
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

public class SubscriptionHistoryActivity extends AppCompatActivity implements SubscriptionHistoryAdapter.OnCancelClickListener {

    private static final String TAG = "SubscriptionHistory";
    private ActivitySubscriptionHistoryBinding binding;
    private SessionManager sessionManager;
    private UserService userService;
    private SubscriptionHistoryAdapter adapter;
    private List<MembershipHistory> historyList = new ArrayList<>();
    private Gson gson = new Gson();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            binding = ActivitySubscriptionHistoryBinding.inflate(getLayoutInflater());
            setContentView(binding.getRoot());

            sessionManager = new SessionManager(this);
            userService = APIClient.getInterface();

            setupRecyclerView();
            setupClickListeners();
            fetchMembershipHistory();
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void setupRecyclerView() {
        adapter = new SubscriptionHistoryAdapter(this, historyList, this);
        binding.recyclerSubscriptions.setLayoutManager(new LinearLayoutManager(this));
        binding.recyclerSubscriptions.setAdapter(adapter);
    }

    private void setupClickListeners() {
        binding.imgBack.setOnClickListener(v -> finish());

        binding.btnExplorePlus.setOnClickListener(v -> {
            startActivity(new Intent(this, PlusBenefitsActivity.class));
        });
    }

    private void showShimmer() {
        binding.shimmerLayout.setVisibility(View.VISIBLE);
        binding.shimmerLayout.startShimmer();
        binding.recyclerSubscriptions.setVisibility(View.GONE);
        binding.layoutEmpty.setVisibility(View.GONE);
    }

    private void hideShimmer() {
        binding.shimmerLayout.stopShimmer();
        binding.shimmerLayout.setVisibility(View.GONE);
    }

    private void fetchMembershipHistory() {
        showShimmer();

        User user = sessionManager.getUserDetails(SessionManager.user);
        if (user == null || user.getId() == null) {
            hideShimmer();
            showEmptyState();
            Toast.makeText(this, "Please login to view subscription history", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("user_id", user.getId());

            RequestBody requestBody = RequestBody.create(
                    MediaType.parse("application/json; charset=utf-8"),
                    jsonObject.toString()
            );

            userService.getMembershipHistory(requestBody).enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    hideShimmer();

                    if (response.isSuccessful() && response.body() != null) {
                        try {
                            Log.d(TAG, "History Response: " + response.body().toString());
                            
                            BuyPlusHistoryModel historyModel = gson.fromJson(
                                    response.body().toString(),
                                    BuyPlusHistoryModel.class
                            );

                            if (historyModel != null && "200".equals(historyModel.getResponseCode())) {
                                List<MembershipHistory> list = historyModel.getMembershipHistory();
                                if (list != null && !list.isEmpty()) {
                                    historyList.clear();
                                    historyList.addAll(list);
                                    adapter.updateData(historyList);
                                    showContent();
                                } else {
                                    showEmptyState();
                                }
                            } else {
                                showEmptyState();
                            }
                        } catch (Exception e) {
                            e.printStackTrace();
                            showEmptyState();
                        }
                    } else {
                        showEmptyState();
                    }
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    hideShimmer();
                    showEmptyState();
                    Toast.makeText(SubscriptionHistoryActivity.this, "Network error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                }
            });

        } catch (Exception e) {
            e.printStackTrace();
            hideShimmer();
            showEmptyState();
        }
    }

    private void showContent() {
        binding.layoutEmpty.setVisibility(View.GONE);
        binding.recyclerSubscriptions.setVisibility(View.VISIBLE);
    }

    private void showEmptyState() {
        binding.layoutEmpty.setVisibility(View.VISIBLE);
        binding.recyclerSubscriptions.setVisibility(View.GONE);
    }

    @Override
    public void onCancelClick(MembershipHistory history) {
        Log.d(TAG, "onCancelClick called for membership: " + history.getMembershipID());
        showCancelDialog(history);
    }

    private void showCancelDialog(MembershipHistory history) {
        Log.d(TAG, "showCancelDialog called");
        
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setCancelable(true);
        
        DialogCancelSubscriptionBinding dialogBinding = DialogCancelSubscriptionBinding.inflate(getLayoutInflater());
        dialog.setContentView(dialogBinding.getRoot());

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dialog.getWindow().setLayout(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.WRAP_CONTENT
            );
        }

        // Handle radio button selection
        dialogBinding.radioGroupReasons.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == dialogBinding.radioOther.getId()) {
                dialogBinding.layoutCustomReason.setVisibility(View.VISIBLE);
            } else {
                dialogBinding.layoutCustomReason.setVisibility(View.GONE);
            }
        });

        // Keep Benefits button
        dialogBinding.btnKeepSubscription.setOnClickListener(v -> dialog.dismiss());

        // Keep first reason selected by default so confirm works in one tap.
        dialogBinding.radioNotSatisfied.setChecked(true);

        // Confirm Cancel button
        dialogBinding.btnConfirmCancel.setOnClickListener(v -> {
            String reason = getSelectedReason(dialogBinding);
            if (reason.isEmpty()) {
                Toast.makeText(this, "Please select a reason", Toast.LENGTH_SHORT).show();
                return;
            }

            if (dialogBinding.radioOther.isChecked()) {
                String customReason = dialogBinding.edtCustomReason.getText().toString().trim();
                if (customReason.isEmpty()) {
                    dialogBinding.layoutCustomReason.setError("Please enter your reason");
                    return;
                }
                reason = customReason;
            }

            dialog.dismiss();
            cancelMembership(history, reason);
        });

        dialog.show();
    }

    private String getSelectedReason(DialogCancelSubscriptionBinding dialogBinding) {
        int selectedId = dialogBinding.radioGroupReasons.getCheckedRadioButtonId();
        if (selectedId == -1) {
            return "";
        }

        if (selectedId == dialogBinding.radioNotSatisfied.getId()) {
            return "Not satisfied with benefits";
        } else if (selectedId == dialogBinding.radioTooExpensive.getId()) {
            return "Too expensive";
        } else if (selectedId == dialogBinding.radioNotUsing.getId()) {
            return "Not using the app anymore";
        } else if (selectedId == dialogBinding.radioFoundAlternative.getId()) {
            return "Found a better alternative";
        } else if (selectedId == dialogBinding.radioOther.getId()) {
            return "Other";
        }

        return "";
    }

    private void cancelMembership(MembershipHistory history, String reason) {
        showShimmer();

        User user = sessionManager.getUserDetails(SessionManager.user);
        if (user == null || user.getId() == null) {
            hideShimmer();
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            JSONObject jsonObject = new JSONObject();
            String userId = user.getId() != null ? user.getId().trim() : "";
            Long membershipId = history.getMembershipID();

            if (userId.isEmpty() || membershipId == null) {
                hideShimmer();
                Toast.makeText(this, "Invalid subscription details", Toast.LENGTH_SHORT).show();
                return;
            }

            // Send both legacy and new keys for backend compatibility.
            jsonObject.put("user_id", userId);
            jsonObject.put("uid", userId);
            jsonObject.put("membership_id", String.valueOf(membershipId));
            jsonObject.put("mid", String.valueOf(membershipId));
            jsonObject.put("reason", reason);

            Log.d(TAG, "Cancel Request: " + jsonObject.toString());

            RequestBody requestBody = RequestBody.create(
                    MediaType.parse("application/json; charset=utf-8"),
                    jsonObject.toString()
            );

            userService.cancelMembership(requestBody).enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    hideShimmer();
                    
                    Log.d(TAG, "Cancel Response Code: " + response.code());
                    Log.d(TAG, "Cancel Response Body: " + (response.body() != null ? response.body().toString() : "null"));

                    if (response.isSuccessful() && response.body() != null) {
                        try {
                            JsonObject responseObj = response.body();
                            String responseCode = responseObj.has("ResponseCode") ? 
                                    responseObj.get("ResponseCode").getAsString() : "0";
                            String responseMsg = responseObj.has("ResponseMsg") ? 
                                    responseObj.get("ResponseMsg").getAsString() : "Something went wrong";

                            // Check for both "200" and "1" as success codes
                            if ("200".equals(responseCode) || "1".equals(responseCode)) {
                                Toast.makeText(SubscriptionHistoryActivity.this, 
                                        "Subscription cancelled successfully", Toast.LENGTH_SHORT).show();
                                
                                // Refresh the list
                                fetchMembershipHistory();
                            } else {
                                Toast.makeText(SubscriptionHistoryActivity.this, 
                                        responseMsg, Toast.LENGTH_SHORT).show();
                            }
                        } catch (Exception e) {
                            e.printStackTrace();
                            Toast.makeText(SubscriptionHistoryActivity.this, 
                                    "Error processing response", Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        Toast.makeText(SubscriptionHistoryActivity.this, 
                                "Failed to cancel subscription", Toast.LENGTH_SHORT).show();
                    }
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    hideShimmer();
                    Toast.makeText(SubscriptionHistoryActivity.this, 
                            "Network error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                }
            });

        } catch (Exception e) {
            e.printStackTrace();
            hideShimmer();
            Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
    }
    
    @Override
    protected void onPause() {
        super.onPause();
        binding.shimmerLayout.stopShimmer();
    }
}

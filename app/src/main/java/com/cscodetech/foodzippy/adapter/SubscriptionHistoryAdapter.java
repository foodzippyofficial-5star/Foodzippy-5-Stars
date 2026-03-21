package com.cscodetech.foodzippy.adapter;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.cscodetech.foodzippy.databinding.ItemSubscriptionHistoryBinding;
import com.cscodetech.foodzippy.model.BuyPlusHistoryModel.MembershipHistory;

import java.util.List;

public class SubscriptionHistoryAdapter extends RecyclerView.Adapter<SubscriptionHistoryAdapter.ViewHolder> {

    private static final String TAG = "SubscriptionAdapter";
    private Context context;
    private List<MembershipHistory> historyList;
    private OnCancelClickListener cancelClickListener;

    public interface OnCancelClickListener {
        void onCancelClick(MembershipHistory history);
    }

    public SubscriptionHistoryAdapter(Context context, List<MembershipHistory> historyList, OnCancelClickListener listener) {
        this.context = context;
        this.historyList = historyList;
        this.cancelClickListener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemSubscriptionHistoryBinding binding = ItemSubscriptionHistoryBinding.inflate(
                LayoutInflater.from(context), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        MembershipHistory history = historyList.get(position);
        holder.bind(history, position);
    }

    @Override
    public int getItemCount() {
        return historyList != null ? historyList.size() : 0;
    }

    public void updateData(List<MembershipHistory> newList) {
        this.historyList = newList;
        notifyDataSetChanged();
    }

    class ViewHolder extends RecyclerView.ViewHolder {
        ItemSubscriptionHistoryBinding binding;

        ViewHolder(ItemSubscriptionHistoryBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(MembershipHistory history, int position) {
            // Set plan name and subtitle
            binding.txtPlanName.setText(history.getPlanName() != null ? history.getPlanName() : "foodZippy+");
            binding.txtPlanSubtitle.setText(history.getPlanSubtitle() != null ? history.getPlanSubtitle() : "Premium Membership");

            // Set gradient background based on API colors
            try {
                String colorStart = history.getColorStart() != null ? history.getColorStart() : "#E23744";
                String colorEnd = history.getColorEnd() != null ? history.getColorEnd() : "#FF6B6B";
                
                GradientDrawable gradient = new GradientDrawable(
                        GradientDrawable.Orientation.TL_BR,
                        new int[]{Color.parseColor(colorStart), Color.parseColor(colorEnd)}
                );
                gradient.setCornerRadii(new float[]{16, 16, 16, 16, 0, 0, 0, 0});
                binding.layoutHeader.setBackground(gradient);
            } catch (Exception e) {
                // Keep default gradient if colors are invalid
            }

            // Set status
            String status = history.getStatus() != null ? history.getStatus().trim() : "";
            String statusText = history.getStatusText() != null ? history.getStatusText() : status;
            String statusIcon = history.getStatusIcon() != null ? history.getStatusIcon() : "✓";
            
            binding.txtStatus.setText(statusText);
            binding.txtStatusIcon.setText(statusIcon);

            // Set status badge color based on status
            GradientDrawable statusBg = new GradientDrawable();
            statusBg.setCornerRadius(32);
            if ("active".equalsIgnoreCase(status)) {
                statusBg.setColor(Color.parseColor("#4CAF50"));
            } else if ("cancelled".equalsIgnoreCase(status)) {
                statusBg.setColor(Color.parseColor("#F44336"));
            } else if ("expired".equalsIgnoreCase(status)) {
                statusBg.setColor(Color.parseColor("#9E9E9E"));
            } else {
                statusBg.setColor(Color.parseColor("#FFFFFF33"));
            }
            binding.layoutStatus.setBackground(statusBg);

            // Show days remaining for active subscriptions
            if ("active".equalsIgnoreCase(status) && history.getDaysRemaining() != null) {
                binding.layoutDaysRemaining.setVisibility(View.VISIBLE);
                binding.txtDaysRemaining.setText(history.getDaysRemaining() + " days remaining");
            } else {
                binding.layoutDaysRemaining.setVisibility(View.GONE);
            }

            // Set dates
            binding.txtStartDate.setText(history.getStartDateFormatted() != null ? history.getStartDateFormatted() : "N/A");
            binding.txtEndDate.setText(history.getEndDateFormatted() != null ? history.getEndDateFormatted() : "N/A");

            // Set payment info
            if (history.getPaidAmount() != null) {
                binding.txtAmount.setText("₹" + history.getPaidAmount());
            } else {
                binding.txtAmount.setText("₹0");
            }
            binding.txtPaymentMethod.setText(history.getPaymentMethod() != null ? history.getPaymentMethod() : "N/A");
            binding.txtTransactionId.setText(history.getTransactionNo() != null ? history.getTransactionNo() : "N/A");
            binding.txtPurchasedAt.setText(history.getPurchasedAtFormatted() != null ? history.getPurchasedAtFormatted() : "N/A");

            // Show cancel button only for active subscriptions
            Log.d(TAG, "Position " + position + " - Status: '" + status + "', isActive: " + history.getIsActive());
            
            // Check both status and isActive flag
            boolean isActiveSubscription = "active".equalsIgnoreCase(status) || 
                                           (history.getIsActive() != null && history.getIsActive());
            
            Log.d(TAG, "Position " + position + " - isActiveSubscription: " + isActiveSubscription);
            
            if (isActiveSubscription) {
                binding.btnCancel.setVisibility(View.VISIBLE);
                binding.btnCancel.setEnabled(true);
                binding.btnCancel.setClickable(true);
                
                // Remove any existing click listeners first
                binding.btnCancel.setOnClickListener(null);
                
                // Set new click listener
                binding.btnCancel.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        int adapterPosition = ViewHolder.this.getAdapterPosition();
                        if (adapterPosition == RecyclerView.NO_POSITION) {
                            Log.w(TAG, "Cancel click ignored: invalid adapter position");
                            return;
                        }

                        MembershipHistory selectedHistory = historyList.get(adapterPosition);
                        Log.d(TAG, "Cancel button clicked! Position: " + adapterPosition + ", MembershipID: " + selectedHistory.getMembershipID());
                        if (cancelClickListener != null) {
                            cancelClickListener.onCancelClick(selectedHistory);
                        } else {
                            Log.e(TAG, "cancelClickListener is NULL!");
                        }
                    }
                });
                
                Log.d(TAG, "Cancel button visibility set to VISIBLE for position: " + position);
            } else {
                binding.btnCancel.setVisibility(View.GONE);
                binding.btnCancel.setOnClickListener(null);
                Log.d(TAG, "Cancel button visibility set to GONE for position: " + position);
            }
        }
    }
}

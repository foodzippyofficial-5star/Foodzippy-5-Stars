package com.cscodetech.foodzippy.adepter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.model.OrderHistoryItem;

import java.util.List;

public class PendingOrderBottomAdapter extends RecyclerView.Adapter<PendingOrderBottomAdapter.PendingOrderViewHolder> {

    public interface OnPendingOrderClickListener {
        void onPendingOrderClick(OrderHistoryItem item);
    }

    private final Context context;
    private final List<OrderHistoryItem> pendingOrders;
    private final OnPendingOrderClickListener listener;

    public PendingOrderBottomAdapter(Context context, List<OrderHistoryItem> pendingOrders, OnPendingOrderClickListener listener) {
        this.context = context;
        this.pendingOrders = pendingOrders;
        this.listener = listener;
    }

    @NonNull
    @Override
    public PendingOrderViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_pending_order_bottom, parent, false);
        return new PendingOrderViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PendingOrderViewHolder holder, int position) {
        OrderHistoryItem item = pendingOrders.get(position);

        holder.txtRestName.setText(item.getRestName() != null ? item.getRestName() : "Restaurant");
        holder.txtItems.setText(item.getOrderItems() != null ? item.getOrderItems() : "");
        holder.txtStatus.setText(item.getOStatus() != null ? item.getOStatus() : "Pending");

        String total = item.getOrderTotal() != null ? item.getOrderTotal() : "0";
        holder.txtTotal.setText("\u20B9" + total);

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onPendingOrderClick(item);
            }
        });
    }

    @Override
    public int getItemCount() {
        return pendingOrders != null ? pendingOrders.size() : 0;
    }

    static class PendingOrderViewHolder extends RecyclerView.ViewHolder {
        TextView txtRestName;
        TextView txtItems;
        TextView txtStatus;
        TextView txtTotal;

        PendingOrderViewHolder(@NonNull View itemView) {
            super(itemView);
            txtRestName = itemView.findViewById(R.id.txt_pending_rest_name);
            txtItems = itemView.findViewById(R.id.txt_pending_order_items);
            txtStatus = itemView.findViewById(R.id.txt_pending_status);
            txtTotal = itemView.findViewById(R.id.txt_pending_order_total);
        }
    }
}

package com.cscodetech.foodzippy.adepter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.model.OrderHistoryItem;
import com.cscodetech.foodzippy.retrofit.APIClient;

import java.util.List;

public class OrderHistoryAdapter extends RecyclerView.Adapter<OrderHistoryAdapter.OrderViewHolder> {

    private Context context;
    private List<OrderHistoryItem> orderList;
    private OnOrderClickListener listener;

    public interface OnOrderClickListener {
        void onReorderClick(OrderHistoryItem order);
        void onOrderClick(OrderHistoryItem order);
    }

    public OrderHistoryAdapter(Context context, List<OrderHistoryItem> orderList, OnOrderClickListener listener) {
        this.context = context;
        this.orderList = orderList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public OrderViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_order_history, parent, false);
        return new OrderViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull OrderViewHolder holder, int position) {
        OrderHistoryItem order = orderList.get(position);
        android.util.Log.d("OrderHistoryAdapter", "Binding order at position " + position + ": " + order.getRestName());

        // Restaurant name
        holder.txtRestName.setText(order.getRestName());
        
        // Restaurant location
        holder.txtRestLocation.setText(order.getRestLandmark());
        
        // Load order image from API response (thumbnail preferred, restaurant image fallback)
        String imagePath = !isEmpty(order.getOrderThumbnail()) ? order.getOrderThumbnail() : order.getRestImage();
        if (!isEmpty(imagePath)) {
            Glide.with(context)
                    .load(buildImageUrl(imagePath))
                    .placeholder(R.drawable.food_icon)
                    .error(R.drawable.food_icon)
                    .into(holder.imgRest);
        } else {
            holder.imgRest.setImageResource(R.drawable.food_icon);
        }
        
        // Order status
        String status = order.getOStatus();
        if (status != null) {
            holder.txtStatus.setText(status);
            // Set status color - green for delivered
            if (status.equalsIgnoreCase("Completed") || status.equalsIgnoreCase("Delivered")) {
                holder.txtStatus.setTextColor(0xFF00C569); // Green color
            } else if (status.equalsIgnoreCase("Cancelled") || status.equalsIgnoreCase("Rejected")) {
                holder.txtStatus.setTextColor(context.getResources().getColor(android.R.color.holo_red_dark));
            } else {
                holder.txtStatus.setTextColor(context.getResources().getColor(android.R.color.holo_orange_dark));
            }
        }
        
        // Order items
        holder.txtOrderItems.setText(order.getOrderItems());
        
        // Order date with bill total
        holder.txtOrderDate.setText("Ordered: " + order.getOrderCompleteDate() + "  •  Bill Total: ₹" + order.getOrderTotal());
        
        // Card click
        holder.cardOrder.setOnClickListener(v -> {
            if (listener != null) {
                listener.onOrderClick(order);
            }
        });
    }

    @Override
    public int getItemCount() {
        int count = orderList != null ? orderList.size() : 0;
        android.util.Log.d("OrderHistoryAdapter", "getItemCount called: " + count);
        return count;
    }

    private boolean isEmpty(String value) {
        return value == null || value.trim().isEmpty();
    }

    private String buildImageUrl(String imagePath) {
        String trimmed = imagePath.trim();
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            return trimmed;
        }

        String base = APIClient.baseUrl;
        if (!base.endsWith("/")) {
            base = base + "/";
        }
        if (trimmed.startsWith("/")) {
            trimmed = trimmed.substring(1);
        }
        return base + trimmed;
    }

    public static class OrderViewHolder extends RecyclerView.ViewHolder {
        CardView cardOrder;
        ImageView imgRest;
        TextView txtRestName, txtRestLocation, txtStatus, txtOrderItems, txtOrderDate;

        public OrderViewHolder(@NonNull View itemView) {
            super(itemView);
            cardOrder = itemView.findViewById(R.id.card_order);
            imgRest = itemView.findViewById(R.id.img_rest);
            txtRestName = itemView.findViewById(R.id.txt_rest_name);
            txtRestLocation = itemView.findViewById(R.id.txt_rest_location);
            txtStatus = itemView.findViewById(R.id.txt_status);
            txtOrderItems = itemView.findViewById(R.id.txt_order_items);
            txtOrderDate = itemView.findViewById(R.id.txt_order_date);
        }
    }
}

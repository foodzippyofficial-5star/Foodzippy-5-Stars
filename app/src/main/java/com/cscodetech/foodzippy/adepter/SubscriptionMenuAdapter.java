package com.cscodetech.foodzippy.adepter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.model.SubscriptionMenuItem;

import java.util.List;

public class SubscriptionMenuAdapter extends RecyclerView.Adapter<SubscriptionMenuAdapter.MenuViewHolder> {

    private Context context;
    private List<SubscriptionMenuItem> menuItems;
    private OnItemQuantityChangeListener listener;

    public interface OnItemQuantityChangeListener {
        void onQuantityChanged(int totalItems, int totalPrice);
    }

    public SubscriptionMenuAdapter(Context context, List<SubscriptionMenuItem> menuItems, OnItemQuantityChangeListener listener) {
        this.context = context;
        this.menuItems = menuItems;
        this.listener = listener;
    }

    @NonNull
    @Override
    public MenuViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_subscription_menu, parent, false);
        return new MenuViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MenuViewHolder holder, int position) {
        SubscriptionMenuItem item = menuItems.get(position);

        holder.txtItemName.setText(item.getName());
        holder.txtItemDescription.setText(item.getDescription());
        holder.txtItemPrice.setText("₹" + item.getPrice());

        // Veg/Non-veg indicator
        if (item.isVeg()) {
            holder.imgVegIndicator.setImageResource(R.drawable.veg_indicator);
        } else {
            holder.imgVegIndicator.setImageResource(R.drawable.nonveg_dot);
        }

        // Show/hide add button or quantity controls
        if (item.getQuantity() > 0) {
            holder.btnAdd.setVisibility(View.GONE);
            holder.layoutQuantity.setVisibility(View.VISIBLE);
            holder.txtQuantity.setText(String.valueOf(item.getQuantity()));
        } else {
            holder.btnAdd.setVisibility(View.VISIBLE);
            holder.layoutQuantity.setVisibility(View.GONE);
        }

        // Add button click
        holder.btnAdd.setOnClickListener(v -> {
            item.setQuantity(1);
            notifyItemChanged(position);
            calculateTotal();
        });

        // Plus button click
        holder.btnPlus.setOnClickListener(v -> {
            item.setQuantity(item.getQuantity() + 1);
            notifyItemChanged(position);
            calculateTotal();
        });

        // Minus button click
        holder.btnMinus.setOnClickListener(v -> {
            if (item.getQuantity() > 0) {
                item.setQuantity(item.getQuantity() - 1);
                notifyItemChanged(position);
                calculateTotal();
            }
        });
    }

    private void calculateTotal() {
        int totalItems = 0;
        int totalPrice = 0;

        for (SubscriptionMenuItem item : menuItems) {
            if (item.getQuantity() > 0) {
                totalItems += item.getQuantity();
                totalPrice += item.getPrice() * item.getQuantity();
            }
        }

        if (listener != null) {
            listener.onQuantityChanged(totalItems, totalPrice);
        }
    }

    @Override
    public int getItemCount() {
        return menuItems != null ? menuItems.size() : 0;
    }

    public static class MenuViewHolder extends RecyclerView.ViewHolder {
        ImageView imgItem, imgVegIndicator;
        TextView txtItemName, txtItemDescription, txtItemPrice, txtQuantity, btnAdd;
        LinearLayout layoutQuantity;
        ImageView btnMinus, btnPlus;

        public MenuViewHolder(@NonNull View itemView) {
            super(itemView);
            imgItem = itemView.findViewById(R.id.img_item);
            imgVegIndicator = itemView.findViewById(R.id.img_veg_indicator);
            txtItemName = itemView.findViewById(R.id.txt_item_name);
            txtItemDescription = itemView.findViewById(R.id.txt_item_description);
            txtItemPrice = itemView.findViewById(R.id.txt_item_price);
            txtQuantity = itemView.findViewById(R.id.txt_quantity);
            btnAdd = itemView.findViewById(R.id.btn_add);
            layoutQuantity = itemView.findViewById(R.id.layout_quantity);
            btnMinus = itemView.findViewById(R.id.btn_minus);
            btnPlus = itemView.findViewById(R.id.btn_plus);
        }
    }
}

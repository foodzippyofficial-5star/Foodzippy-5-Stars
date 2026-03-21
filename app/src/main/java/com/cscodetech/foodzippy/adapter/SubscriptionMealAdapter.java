package com.cscodetech.foodzippy.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.model.SubscriptionMeal;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SubscriptionMealAdapter extends RecyclerView.Adapter<SubscriptionMealAdapter.ViewHolder> {

    private Context context;
    private List<SubscriptionMeal> mealList;
    private List<SubscriptionMeal> mealListFull;
    private Map<String, Integer> itemQuantities = new HashMap<>();
    private Map<String, Integer> itemAddonPrices = new HashMap<>(); // Track addon price per item
    private OnItemAddedListener listener;
    private OnAddonClickListener addonClickListener;
    
    public interface OnItemAddedListener {
        void onItemCountChanged(int totalItems, int totalPrice);
    }
    
    public interface OnAddonClickListener {
        void onAddonClick(SubscriptionMeal meal);
    }

    public SubscriptionMealAdapter(Context context, List<SubscriptionMeal> mealList) {
        this.context = context;
        this.mealList = mealList;
        this.mealListFull = new ArrayList<>(mealList);
    }
    
    public SubscriptionMealAdapter(Context context, List<SubscriptionMeal> mealList, OnItemAddedListener listener) {
        this.context = context;
        this.mealList = mealList;
        this.mealListFull = new ArrayList<>(mealList);
        this.listener = listener;
    }
    
    public void setAddonClickListener(OnAddonClickListener addonClickListener) {
        this.addonClickListener = addonClickListener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_subscription_meal, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        SubscriptionMeal meal = mealList.get(position);

        holder.txtDay.setText(meal.getDay());
        holder.txtMealName.setText(meal.getName());
        holder.txtMealDescription.setText(meal.getDescription());
        
        // Show price with addon if selected
        int basePrice = 0;
        try {
            basePrice = Integer.parseInt(meal.getPrice());
        } catch (NumberFormatException e) {
            basePrice = 0;
        }
        int addonPrice = itemAddonPrices.getOrDefault(meal.getId(), 0);
        if (addonPrice > 0) {
            holder.txtPrice.setText("₹" + (basePrice + addonPrice));
        } else {
            holder.txtPrice.setText("₹" + meal.getPrice());
        }

        // Load image with loader - no static placeholder
        if (meal.getImage() != null && !meal.getImage().isEmpty()) {
            holder.imgProgress.setVisibility(View.VISIBLE);
            Glide.with(context)
                    .load(meal.getImage())
                    .listener(new com.bumptech.glide.request.RequestListener<android.graphics.drawable.Drawable>() {
                        @Override
                        public boolean onLoadFailed(com.bumptech.glide.load.engine.GlideException e, Object model, com.bumptech.glide.request.target.Target<android.graphics.drawable.Drawable> target, boolean isFirstResource) {
                            holder.imgProgress.setVisibility(View.GONE);
                            return false;
                        }

                        @Override
                        public boolean onResourceReady(android.graphics.drawable.Drawable resource, Object model, com.bumptech.glide.request.target.Target<android.graphics.drawable.Drawable> target, com.bumptech.glide.load.DataSource dataSource, boolean isFirstResource) {
                            holder.imgProgress.setVisibility(View.GONE);
                            return false;
                        }
                    })
                    .into(holder.imgMeal);
        } else {
            holder.imgProgress.setVisibility(View.GONE);
            holder.imgMeal.setImageResource(R.drawable.cake);
        }
        
        // Get current quantity
        int quantity = itemQuantities.getOrDefault(meal.getId(), 0);
        
        // Update UI based on quantity
        if (quantity > 0) {
            holder.btnAddCart.setVisibility(View.GONE);
            holder.layoutQuantity.setVisibility(View.VISIBLE);
            holder.txtQuantity.setText(String.valueOf(quantity));
        } else {
            holder.btnAddCart.setVisibility(View.VISIBLE);
            holder.layoutQuantity.setVisibility(View.GONE);
        }

        // Add-on button listener - show popup if has addons
        holder.btnAddOn.setOnClickListener(v -> {
            if (meal.hasAddons() && addonClickListener != null) {
                addonClickListener.onAddonClick(meal);
            } else {
                Toast.makeText(context, "No add-ons available", Toast.LENGTH_SHORT).show();
            }
        });

        // Add button listener (when no items)
        holder.btnAddCart.setOnClickListener(v -> {
            itemQuantities.put(meal.getId(), 1);
            notifyItemChanged(position);
            updateTotalCount();
            Toast.makeText(context, "Added: " + meal.getName(), Toast.LENGTH_SHORT).show();
        });
        
        // Plus button listener
        holder.btnPlus.setOnClickListener(v -> {
            int currentQty = itemQuantities.getOrDefault(meal.getId(), 0);
            itemQuantities.put(meal.getId(), currentQty + 1);
            notifyItemChanged(position);
            updateTotalCount();
        });
        
        // Minus button listener
        holder.btnMinus.setOnClickListener(v -> {
            int currentQty = itemQuantities.getOrDefault(meal.getId(), 0);
            if (currentQty > 1) {
                itemQuantities.put(meal.getId(), currentQty - 1);
            } else {
                itemQuantities.remove(meal.getId());
            }
            notifyItemChanged(position);
            updateTotalCount();
        });
    }
    
    private void updateTotalCount() {
        if (listener != null) {
            int totalItems = 0;
            int totalPrice = 0;
            
            for (Map.Entry<String, Integer> entry : itemQuantities.entrySet()) {
                totalItems += entry.getValue();
                
                // Find meal price
                for (SubscriptionMeal meal : mealListFull) {
                    if (meal.getId().equals(entry.getKey())) {
                        try {
                            int basePrice = Integer.parseInt(meal.getPrice());
                            int addonPrice = itemAddonPrices.getOrDefault(meal.getId(), 0);
                            totalPrice += (basePrice + addonPrice) * entry.getValue();
                        } catch (NumberFormatException e) {
                            // ignore
                        }
                        break;
                    }
                }
            }
            
            listener.onItemCountChanged(totalItems, totalPrice);
        }
    }
    
    public int getTotalItems() {
        int total = 0;
        for (int qty : itemQuantities.values()) {
            total += qty;
        }
        return total;
    }
    
    public int getTotalPrice() {
        int totalPrice = 0;
        for (Map.Entry<String, Integer> entry : itemQuantities.entrySet()) {
            for (SubscriptionMeal meal : mealListFull) {
                if (meal.getId().equals(entry.getKey())) {
                    try {
                        int basePrice = Integer.parseInt(meal.getPrice());
                        int addonPrice = itemAddonPrices.getOrDefault(meal.getId(), 0);
                        totalPrice += (basePrice + addonPrice) * entry.getValue();
                    } catch (NumberFormatException e) {
                        // ignore
                    }
                    break;
                }
            }
        }
        return totalPrice;
    }
    
    public void updateAddonPrice(String mealId, int addonPrice) {
        itemAddonPrices.put(mealId, addonPrice);
        notifyDataSetChanged();
        updateTotalCount();
    }

    @Override
    public int getItemCount() {
        return mealList.size();
    }

    public void filter(String query) {
        mealList.clear();
        if (query.isEmpty()) {
            mealList.addAll(mealListFull);
        } else {
            String filterPattern = query.toLowerCase().trim();
            for (SubscriptionMeal meal : mealListFull) {
                if (meal.getName().toLowerCase().contains(filterPattern) ||
                    meal.getDescription().toLowerCase().contains(filterPattern)) {
                    mealList.add(meal);
                }
            }
        }
        notifyDataSetChanged();
    }

    public void filterByMealType(String mealType) {
        mealList.clear();
        for (SubscriptionMeal meal : mealListFull) {
            if (meal.getMealType().equalsIgnoreCase(mealType)) {
                mealList.add(meal);
            }
        }
        notifyDataSetChanged();
    }

    public void filterByDay(String day) {
        mealList.clear();
        if (day.isEmpty() || day.equals("All Days")) {
            mealList.addAll(mealListFull);
        } else {
            for (SubscriptionMeal meal : mealListFull) {
                if (meal.getDay().equalsIgnoreCase(day)) {
                    mealList.add(meal);
                }
            }
        }
        notifyDataSetChanged();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView txtDay, txtMealName, txtMealDescription, txtPrice, btnAddOn, txtQuantity;
        ImageView imgMeal, btnPlus, btnMinus;
        View btnAddCart, imgProgress;
        LinearLayout layoutQuantity;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            txtDay = itemView.findViewById(R.id.txt_day);
            txtMealName = itemView.findViewById(R.id.txt_meal_name);
            txtMealDescription = itemView.findViewById(R.id.txt_meal_description);
            txtPrice = itemView.findViewById(R.id.txt_price);
            imgMeal = itemView.findViewById(R.id.img_meal);
            imgProgress = itemView.findViewById(R.id.img_progress);
            btnAddOn = itemView.findViewById(R.id.btn_add_on);
            btnAddCart = itemView.findViewById(R.id.btn_add_cart);
            layoutQuantity = itemView.findViewById(R.id.layout_quantity);
            txtQuantity = itemView.findViewById(R.id.txt_quantity);
            btnPlus = itemView.findViewById(R.id.btn_plus);
            btnMinus = itemView.findViewById(R.id.btn_minus);
        }
    }
}

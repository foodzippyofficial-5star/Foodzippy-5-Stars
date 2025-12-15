package com.cscodetech.eatggy.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.cscodetech.eatggy.R;
import com.cscodetech.eatggy.model.SubscriptionMeal;

import java.util.ArrayList;
import java.util.List;

public class SubscriptionMealAdapter extends RecyclerView.Adapter<SubscriptionMealAdapter.ViewHolder> {

    private Context context;
    private List<SubscriptionMeal> mealList;
    private List<SubscriptionMeal> mealListFull;

    public SubscriptionMealAdapter(Context context, List<SubscriptionMeal> mealList) {
        this.context = context;
        this.mealList = mealList;
        this.mealListFull = new ArrayList<>(mealList);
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
        holder.txtPrice.setText("₹" + meal.getPrice());
        holder.checkboxMeal.setChecked(meal.isSelected());

        // Load image
        Glide.with(context)
                .load(meal.getImage())
                .placeholder(R.drawable.subs_cake)
                .error(R.drawable.subs_cake)
                .into(holder.imgMeal);

        // Checkbox listener
        holder.checkboxMeal.setOnCheckedChangeListener((buttonView, isChecked) -> {
            meal.setSelected(isChecked);
        });

        // Add-on button listener
        holder.btnAddOn.setOnClickListener(v -> {
            Toast.makeText(context, "Add-on for " + meal.getName(), Toast.LENGTH_SHORT).show();
        });

        // Plus button listener
        holder.btnAddCart.setOnClickListener(v -> {
            Toast.makeText(context, "Added to cart: " + meal.getName(), Toast.LENGTH_SHORT).show();
        });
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
        TextView txtDay, txtMealName, txtMealDescription, txtPrice, btnAddOn;
        CheckBox checkboxMeal;
        ImageView imgMeal;
        View btnAddCart;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            txtDay = itemView.findViewById(R.id.txt_day);
            txtMealName = itemView.findViewById(R.id.txt_meal_name);
            txtMealDescription = itemView.findViewById(R.id.txt_meal_description);
            txtPrice = itemView.findViewById(R.id.txt_price);
            checkboxMeal = itemView.findViewById(R.id.checkbox_meal);
            imgMeal = itemView.findViewById(R.id.img_meal);
            btnAddOn = itemView.findViewById(R.id.btn_add_on);
            btnAddCart = itemView.findViewById(R.id.btn_add_cart);
        }
    }
}

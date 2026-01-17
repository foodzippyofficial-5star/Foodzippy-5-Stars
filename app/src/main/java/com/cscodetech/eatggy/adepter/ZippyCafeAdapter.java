package com.cscodetech.eatggy.adepter;

import android.content.Context;
import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.cscodetech.eatggy.R;
import com.cscodetech.eatggy.model.ZippyCafeItem;
import com.cscodetech.eatggy.retrofit.APIClient;

import java.util.List;

public class ZippyCafeAdapter extends RecyclerView.Adapter<ZippyCafeAdapter.ViewHolder> {

    private Context context;
    private List<ZippyCafeItem> itemList;
    private ZippyCafeClickListener listener;

    public interface ZippyCafeClickListener {
        void onZippyCafeItemClick(ZippyCafeItem item, int position);
        void onZippyCafeAddClick(ZippyCafeItem item, int position);
    }

    public ZippyCafeAdapter(Context context, List<ZippyCafeItem> itemList, ZippyCafeClickListener listener) {
        this.context = context;
        this.itemList = itemList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_zippy_cafe_food, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ZippyCafeItem item = itemList.get(position);

        // Food name
        holder.txtFoodName.setText(item.getFoodName());

        // Prices
        holder.txtOldPrice.setText("₹" + item.getOldPrice());
        holder.txtOldPrice.setPaintFlags(holder.txtOldPrice.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
        holder.txtNewPrice.setText("₹" + item.getNewPrice());

        // Rating
        holder.txtRating.setText(item.getRating() + " (" + item.getReviews() + ")");

        // Restaurant name
        holder.txtRestaurantName.setText(item.getRestaurantName());

        // Veg/Non-veg indicator
        if (item.getIsVeg() != null && item.getIsVeg().equals("1")) {
            holder.imgVegIndicator.setImageResource(R.drawable.ic_veg);
            holder.imgVegIndicator.setVisibility(View.VISIBLE);
        } else if (item.getIsVeg() != null && item.getIsVeg().equals("0")) {
            holder.imgVegIndicator.setImageResource(R.drawable.ic_nonveg);
            holder.imgVegIndicator.setVisibility(View.VISIBLE);
        } else {
            holder.imgVegIndicator.setVisibility(View.GONE);
        }

        // Food image
        String imageUrl = item.getFoodImage();
        if (imageUrl != null && !imageUrl.isEmpty()) {
            // Check if it's a local drawable resource (without http and ends with .jpg/.png)
            if (!imageUrl.startsWith("http") && (imageUrl.endsWith(".jpg") || imageUrl.endsWith(".png"))) {
                // Load from local drawable by removing the extension
                String drawableName = imageUrl.replaceAll("\\.(jpg|png)$", "");
                int drawableId = context.getResources().getIdentifier(drawableName, "drawable", context.getPackageName());
                if (drawableId != 0) {
                    Glide.with(context)
                            .load(drawableId)
                            .placeholder(R.drawable.animationbg)
                            .error(R.drawable.pizza)
                            .centerCrop()
                            .into(holder.imgFood);
                } else {
                    holder.imgFood.setImageResource(R.drawable.pizza);
                }
            } else {
                // Load from API URL
                if (!imageUrl.startsWith("http")) {
                    imageUrl = APIClient.baseUrl + "/" + imageUrl;
                }
                Glide.with(context)
                        .load(imageUrl)
                        .placeholder(R.drawable.animationbg)
                        .error(R.drawable.pizza)
                        .centerCrop()
                        .into(holder.imgFood);
            }
        } else {
            holder.imgFood.setImageResource(R.drawable.pizza);
        }

        // Click listeners
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onZippyCafeItemClick(item, holder.getAdapterPosition());
            }
        });

        holder.btnAdd.setOnClickListener(v -> {
            if (listener != null) {
                listener.onZippyCafeAddClick(item, holder.getAdapterPosition());
            }
        });
    }

    @Override
    public int getItemCount() {
        return itemList != null ? itemList.size() : 0;
    }

    public void updateList(List<ZippyCafeItem> newList) {
        this.itemList = newList;
        notifyDataSetChanged();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView imgFood, imgVegIndicator;
        CardView btnAdd;
        TextView txtFoodName, txtOldPrice, txtNewPrice, txtRating, txtRestaurantName;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            imgFood = itemView.findViewById(R.id.img_food);
            imgVegIndicator = itemView.findViewById(R.id.img_veg_indicator);
            btnAdd = itemView.findViewById(R.id.btn_add);
            txtFoodName = itemView.findViewById(R.id.txt_food_name);
            txtOldPrice = itemView.findViewById(R.id.txt_old_price);
            txtNewPrice = itemView.findViewById(R.id.txt_new_price);
            txtRating = itemView.findViewById(R.id.txt_rating);
            txtRestaurantName = itemView.findViewById(R.id.txt_restaurant_name);
        }
    }
}

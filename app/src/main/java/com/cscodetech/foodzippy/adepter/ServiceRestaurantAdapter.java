package com.cscodetech.foodzippy.adepter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.model.RestuarantDataItem;
import com.cscodetech.foodzippy.retrofit.APIClient;

import java.util.List;

public class ServiceRestaurantAdapter extends RecyclerView.Adapter<ServiceRestaurantAdapter.ViewHolder> {

    private Context context;
    private List<RestuarantDataItem> restaurantList;
    private OnRestaurantClickListener listener;

    public interface OnRestaurantClickListener {
        void onRestaurantClick(RestuarantDataItem restaurant);
    }

    public ServiceRestaurantAdapter(Context context, List<RestuarantDataItem> restaurantList, OnRestaurantClickListener listener) {
        this.context = context;
        this.restaurantList = restaurantList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_service_restaurant, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        RestuarantDataItem restaurant = restaurantList.get(position);
        
        holder.txtName.setText(restaurant.getRestTitle());
        holder.txtRating.setText(restaurant.getRestRating() != null ? restaurant.getRestRating() : "4.0");
        holder.txtDeliveryTime.setText(restaurant.getRestDeliverytime() != null ? restaurant.getRestDeliverytime() : "25-30 mins");
        holder.txtAddress.setText(restaurant.getRestFullAddress() != null ? restaurant.getRestFullAddress() : "");
        
        // Cost for two
        if (restaurant.getRestCostfortwo() != null && !restaurant.getRestCostfortwo().isEmpty()) {
            holder.txtCostForTwo.setText("₹" + restaurant.getRestCostfortwo() + " for two");
            holder.txtCostForTwo.setVisibility(View.VISIBLE);
        } else {
            holder.txtCostForTwo.setVisibility(View.GONE);
        }
        
        // Coupon/Offer
        if (restaurant.getCouTitle() != null && !restaurant.getCouTitle().isEmpty()) {
            holder.txtOffer.setText(restaurant.getCouTitle());
            holder.txtOffer.setVisibility(View.VISIBLE);
        } else {
            holder.txtOffer.setVisibility(View.GONE);
        }
        
        // Distance
        if (restaurant.getRestDistance() != null && !restaurant.getRestDistance().isEmpty()) {
            holder.txtDistance.setText(restaurant.getRestDistance() + " km");
            holder.txtDistance.setVisibility(View.VISIBLE);
        } else {
            holder.txtDistance.setVisibility(View.GONE);
        }
        
        // Veg/Non-veg indicator (int type: 1 = veg, 0 = non-veg)
        if (restaurant.getRestIsVeg() == 1) {
            holder.imgVegIndicator.setImageResource(R.drawable.ic_veg);
        } else {
            holder.imgVegIndicator.setImageResource(R.drawable.ic_nonveg);
        }
        
        // Open/Closed status (int type: 1 = open, 0 = closed)
        if (restaurant.getRestIsopen() == 1) {
            holder.txtStatus.setText("Open");
            holder.txtStatus.setTextColor(context.getResources().getColor(R.color.colorgreen));
        } else {
            holder.txtStatus.setText("Closed");
            holder.txtStatus.setTextColor(context.getResources().getColor(R.color.red));
        }
        
        // Load restaurant image
        String imageUrl = restaurant.getRestImg();
        if (imageUrl != null && !imageUrl.isEmpty()) {
            String fullUrl = imageUrl.startsWith("http") ? imageUrl : APIClient.baseUrl + "/" + imageUrl;
            Glide.with(context)
                .load(fullUrl)
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .placeholder(R.drawable.animationbg)
                .error(R.drawable.animationbg)
                .into(holder.imgRestaurant);
        }
        
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onRestaurantClick(restaurant);
            }
        });
    }

    @Override
    public int getItemCount() {
        return restaurantList != null ? restaurantList.size() : 0;
    }

    public void updateData(List<RestuarantDataItem> newList) {
        this.restaurantList = newList;
        notifyDataSetChanged();
    }

    public void appendRestaurants(List<RestuarantDataItem> newItems) {
        if (newItems == null || newItems.isEmpty()) return;
        int oldSize = restaurantList != null ? restaurantList.size() : 0;
        if (restaurantList == null) restaurantList = new java.util.ArrayList<>();
        restaurantList.addAll(newItems);
        notifyItemRangeInserted(oldSize, newItems.size());
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView imgRestaurant, imgVegIndicator;
        TextView txtName, txtRating, txtDeliveryTime, txtAddress, txtCostForTwo, txtOffer, txtDistance, txtStatus;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            imgRestaurant = itemView.findViewById(R.id.img_restaurant);
            imgVegIndicator = itemView.findViewById(R.id.img_veg_indicator);
            txtName = itemView.findViewById(R.id.txt_restaurant_name);
            txtRating = itemView.findViewById(R.id.txt_rating);
            txtDeliveryTime = itemView.findViewById(R.id.txt_delivery_time);
            txtAddress = itemView.findViewById(R.id.txt_address);
            txtCostForTwo = itemView.findViewById(R.id.txt_cost_for_two);
            txtOffer = itemView.findViewById(R.id.txt_offer);
            txtDistance = itemView.findViewById(R.id.txt_distance);
            txtStatus = itemView.findViewById(R.id.txt_status);
        }
    }
}

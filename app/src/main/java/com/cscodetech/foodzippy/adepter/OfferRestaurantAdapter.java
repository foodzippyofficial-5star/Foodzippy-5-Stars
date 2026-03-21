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

import com.bumptech.glide.Glide;
import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.model.OfferRestaurantItem;
import com.cscodetech.foodzippy.retrofit.APIClient;

import java.util.List;

public class OfferRestaurantAdapter extends RecyclerView.Adapter<OfferRestaurantAdapter.ViewHolder> {

    private Context context;
    private List<OfferRestaurantItem> restaurantList;
    private OnRestaurantClickListener listener;
    private String discountText;

    public interface OnRestaurantClickListener {
        void onRestaurantClick(OfferRestaurantItem restaurant, int position);
    }

    public OfferRestaurantAdapter(Context context, List<OfferRestaurantItem> restaurantList, String discountText) {
        this.context = context;
        this.restaurantList = restaurantList;
        this.discountText = discountText;
    }

    public void setOnRestaurantClickListener(OnRestaurantClickListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_offer_restaurant, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        OfferRestaurantItem restaurant = restaurantList.get(position);

        // Set restaurant image
        if (restaurant.getRestImg() != null && !restaurant.getRestImg().isEmpty()) {
            String imageUrl = APIClient.baseUrl + "/" + restaurant.getRestImg();
            Glide.with(context)
                    .load(imageUrl)
                    .placeholder(R.drawable.testimage)
                    .error(R.drawable.testimage)
                    .centerCrop()
                    .into(holder.imgRestaurant);
        }

        // Set offer badge
        if (discountText != null && !discountText.isEmpty()) {
            holder.txtOfferBadge.setText(discountText);
            holder.layoutOfferBadge.setVisibility(View.VISIBLE);
        } else {
            holder.layoutOfferBadge.setVisibility(View.GONE);
        }

        // Set delivery time
        if (restaurant.getRestDeliverytime() != null && !restaurant.getRestDeliverytime().isEmpty()) {
            holder.txtDeliveryTime.setText(restaurant.getRestDeliverytime() + " MINS");
        }

        // Set restaurant name
        holder.txtRestaurantName.setText(restaurant.getRestTitle());

        // Set rating
        if (restaurant.getRestRating() != null && !restaurant.getRestRating().isEmpty()) {
            holder.txtRating.setText(restaurant.getRestRating());
        }

        // Set rating count - using placeholder for now
        holder.txtRatingCount.setText("(5.6K+)");

        // Set location
        if (restaurant.getRestFullAddress() != null && !restaurant.getRestFullAddress().isEmpty()) {
            String location = restaurant.getRestFullAddress();
            if (restaurant.getRestDistance() != null && !restaurant.getRestDistance().isEmpty()) {
                location += ", " + restaurant.getRestDistance() + " km";
            }
            holder.txtLocation.setText(location);
        }

        // Set cuisine and cost
        String cuisineCost = "";
        if (restaurant.getRestSdesc() != null && !restaurant.getRestSdesc().isEmpty()) {
            cuisineCost = restaurant.getRestSdesc();
        }
        if (restaurant.getRestCostfortwo() != null && !restaurant.getRestCostfortwo().isEmpty()) {
            if (!cuisineCost.isEmpty()) {
                cuisineCost += " • ";
            }
            cuisineCost += "₹" + restaurant.getRestCostfortwo() + " for two";
        }
        holder.txtCuisineCost.setText(cuisineCost);

        // Click listener
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onRestaurantClick(restaurant, position);
            }
        });
    }

    @Override
    public int getItemCount() {
        return restaurantList != null ? restaurantList.size() : 0;
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView imgRestaurant;
        LinearLayout layoutOfferBadge;
        TextView txtOfferBadge;
        LinearLayout layoutBestBadge;
        TextView txtBestBadge;
        TextView txtDeliveryTime;
        TextView txtRestaurantName;
        TextView txtRating;
        TextView txtRatingCount;
        TextView txtLocation;
        TextView txtCuisineCost;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            imgRestaurant = itemView.findViewById(R.id.img_restaurant);
            layoutOfferBadge = itemView.findViewById(R.id.layout_offer_badge);
            txtOfferBadge = itemView.findViewById(R.id.txt_offer_badge);
            layoutBestBadge = itemView.findViewById(R.id.layout_best_badge);
            txtBestBadge = itemView.findViewById(R.id.txt_best_badge);
            txtDeliveryTime = itemView.findViewById(R.id.txt_delivery_time);
            txtRestaurantName = itemView.findViewById(R.id.txt_restaurant_name);
            txtRating = itemView.findViewById(R.id.txt_rating);
            txtRatingCount = itemView.findViewById(R.id.txt_rating_count);
            txtLocation = itemView.findViewById(R.id.txt_location);
            txtCuisineCost = itemView.findViewById(R.id.txt_cuisine_cost);
        }
    }
}

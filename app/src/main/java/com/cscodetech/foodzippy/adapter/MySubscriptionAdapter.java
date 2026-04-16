package com.cscodetech.foodzippy.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.model.subscription.ActiveSubscription;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.utiles.Utility;

import java.util.List;

public class MySubscriptionAdapter extends RecyclerView.Adapter<MySubscriptionAdapter.ViewHolder> {

    private Context context;
    private List<ActiveSubscription> subscriptionList;
    private OnSubscriptionClickListener listener;

    public interface OnSubscriptionClickListener {
        void onSubscriptionClick(ActiveSubscription subscription);
    }

    public MySubscriptionAdapter(Context context, List<ActiveSubscription> subscriptionList, OnSubscriptionClickListener listener) {
        this.context = context;
        this.subscriptionList = subscriptionList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_subscription_card, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ActiveSubscription subscription = subscriptionList.get(position);

        // Plan title
        holder.txtPlanTitle.setText(Utility.sanitizeDisplayText(subscription.getPlanTitle()));

        // Restaurant name
        if (subscription.getRestaurant() != null) {
            holder.txtRestaurantName.setText(Utility.sanitizeDisplayText(subscription.getRestaurant().getName()));
            
            String imageUrl = subscription.getRestaurant().getImage();
            if (imageUrl != null && !imageUrl.isEmpty()) {
                if (!imageUrl.startsWith("http")) {
                    // Add leading slash if missing
                    if (!imageUrl.startsWith("/")) {
                        imageUrl = "/" + imageUrl;
                    }
                    imageUrl = APIClient.baseUrl + imageUrl;
                }
                Glide.with(context)
                        .load(imageUrl)
                        .placeholder(R.drawable.placeholder)
                        .error(R.drawable.placeholder)
                        .into(holder.imgRestaurant);
            }
        }

        // Status
        String status = subscription.getStatus();
        if (status != null) {
            holder.txtStatus.setText(capitalizeFirst(status));
            if ("active".equalsIgnoreCase(status)) {
                holder.txtStatus.setBackgroundResource(R.drawable.badge_bg_green);
            } else if ("completed".equalsIgnoreCase(status)) {
                holder.txtStatus.setBackgroundResource(R.drawable.badge_completed);
            } else {
                holder.txtStatus.setBackgroundResource(R.drawable.badge_pending);
            }
        }

        // Days remaining
        holder.txtDaysRemaining.setText(subscription.getDaysRemaining() + " Days");

        // Meals delivered
        if (subscription.getStatistics() != null) {
            int completed = subscription.getStatistics().getCompletedDeliveries();
            int total = subscription.getStatistics().getTotalDeliveries();
            holder.txtMealsDelivered.setText(completed + "/" + total);
            holder.txtHolidays.setText(String.valueOf(subscription.getStatistics().getHolidayDeliveries()));

            // Progress
            int progress = subscription.getStatistics().getProgressPercentage();
            holder.progressBar.setProgress(progress);
            holder.txtProgressPercent.setText(progress + "%");
        }

        // Dates
        holder.txtStartDate.setText(subscription.getStartDateFormatted() != null ? 
                subscription.getStartDateFormatted() : subscription.getStartDate());
        holder.txtEndDate.setText(subscription.getEndDateFormatted() != null ? 
                subscription.getEndDateFormatted() : subscription.getEndDate());

        // Click listeners
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onSubscriptionClick(subscription);
            }
        });

        holder.btnViewDetails.setOnClickListener(v -> {
            if (listener != null) {
                listener.onSubscriptionClick(subscription);
            }
        });
    }

    @Override
    public int getItemCount() {
        return subscriptionList.size();
    }

    private String capitalizeFirst(String str) {
        if (str == null || str.isEmpty()) return str;
        return str.substring(0, 1).toUpperCase() + str.substring(1).toLowerCase();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView imgRestaurant;
        TextView txtPlanTitle, txtRestaurantName, txtStatus;
        TextView txtDaysRemaining, txtMealsDelivered, txtHolidays;
        ProgressBar progressBar;
        TextView txtProgressPercent;
        TextView txtStartDate, txtEndDate;
        TextView btnViewDetails;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            imgRestaurant = itemView.findViewById(R.id.img_restaurant);
            txtPlanTitle = itemView.findViewById(R.id.txt_plan_title);
            txtRestaurantName = itemView.findViewById(R.id.txt_restaurant_name);
            txtStatus = itemView.findViewById(R.id.txt_status);
            txtDaysRemaining = itemView.findViewById(R.id.txt_days_remaining);
            txtMealsDelivered = itemView.findViewById(R.id.txt_meals_delivered);
            txtHolidays = itemView.findViewById(R.id.txt_holidays);
            progressBar = itemView.findViewById(R.id.progress_bar);
            txtProgressPercent = itemView.findViewById(R.id.txt_progress_percent);
            txtStartDate = itemView.findViewById(R.id.txt_start_date);
            txtEndDate = itemView.findViewById(R.id.txt_end_date);
            btnViewDetails = itemView.findViewById(R.id.btn_view_details);
        }
    }
}

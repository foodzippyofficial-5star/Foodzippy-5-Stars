package com.cscodetech.foodzippy.adapter;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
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
import com.cscodetech.foodzippy.model.DineBookingItem;
import com.cscodetech.foodzippy.retrofit.APIClient;

import java.util.ArrayList;
import java.util.List;

public class DineBookingAdapter extends RecyclerView.Adapter<DineBookingAdapter.DineBookingViewHolder> {

    public interface OnBookingClickListener {
        void onBookingClick(DineBookingItem bookingItem);
    }

    private final Context context;
    private final List<DineBookingItem> bookingList = new ArrayList<>();
    private final OnBookingClickListener listener;

    public DineBookingAdapter(Context context, List<DineBookingItem> initialList, OnBookingClickListener listener) {
        this.context = context;
        if (initialList != null) {
            bookingList.addAll(initialList);
        }
        this.listener = listener;
    }

    @NonNull
    @Override
    public DineBookingViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_dine_booking, parent, false);
        return new DineBookingViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull DineBookingViewHolder holder, int position) {
        DineBookingItem item = bookingList.get(position);

        holder.txtRestaurantName.setText(nonEmpty(item.getRestaurantName(), "Restaurant"));
        holder.txtStatus.setText(nonEmpty(item.getBookingStatus(), "Pending"));
        holder.txtDateTime.setText(buildDateTimeText(item));
        holder.txtMeta.setText(buildMetaText(item));
        holder.txtAmount.setText(buildAmountText(item));

        String remaining = item.getTimeRemainingText();
        if (remaining == null || remaining.trim().isEmpty()) {
            holder.txtRemaining.setVisibility(View.GONE);
        } else {
            holder.txtRemaining.setVisibility(View.VISIBLE);
            holder.txtRemaining.setText(remaining);
        }

        applyStatusStyle(holder.txtStatus, item.getBookingStatusColor());
        bindRestaurantImage(holder.imgRestaurant, item.getRestaurantImage());

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onBookingClick(item);
            }
        });
    }

    @Override
    public int getItemCount() {
        return bookingList.size();
    }

    public void updateData(List<DineBookingItem> updatedList) {
        bookingList.clear();
        if (updatedList != null) {
            bookingList.addAll(updatedList);
        }
        notifyDataSetChanged();
    }

    private void bindRestaurantImage(ImageView imageView, String imagePath) {
        if (imagePath == null || imagePath.trim().isEmpty()) {
            imageView.setImageResource(R.drawable.restaurent_image);
            return;
        }

        String cleanPath = imagePath.trim();
        String fullUrl;
        if (cleanPath.startsWith("http://") || cleanPath.startsWith("https://")) {
            fullUrl = cleanPath;
        } else {
            fullUrl = APIClient.baseUrl + (cleanPath.startsWith("/") ? cleanPath.substring(1) : cleanPath);
        }

        Glide.with(context)
                .load(fullUrl)
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .placeholder(R.drawable.restaurent_image)
                .error(R.drawable.restaurent_image)
                .into(imageView);
    }

    private void applyStatusStyle(TextView statusView, String statusColor) {
        int backgroundColor = parseColor(statusColor, "#FFF3E0");
        int textColor = isColorDark(backgroundColor) ? Color.WHITE : Color.parseColor("#333333");

        GradientDrawable drawable = new GradientDrawable();
        drawable.setCornerRadius(40f);
        drawable.setColor(backgroundColor);

        statusView.setBackground(drawable);
        statusView.setTextColor(textColor);
    }

    private int parseColor(String colorText, String fallback) {
        try {
            if (colorText != null && !colorText.trim().isEmpty()) {
                return Color.parseColor(colorText.trim());
            }
        } catch (Exception ignored) {
            // Fall back to a safe color.
        }
        return Color.parseColor(fallback);
    }

    private boolean isColorDark(int color) {
        double darkness = 1 - (0.299 * Color.red(color)
                + 0.587 * Color.green(color)
                + 0.114 * Color.blue(color)) / 255;
        return darkness >= 0.5;
    }

    private String buildDateTimeText(DineBookingItem item) {
        String date = nonEmpty(item.getVisitingDate(), "Date not available");
        String time = item.getBookingTime();
        if (time == null || time.trim().isEmpty()) {
            return date;
        }
        return date + " | " + time;
    }

    private String buildMetaText(DineBookingItem item) {
        String mealType = nonEmpty(item.getMealType(), "Meal");
        int guests = item.getNumberOfGuests();
        return mealType + " | " + guests + (guests == 1 ? " guest" : " guests");
    }

    private String buildAmountText(DineBookingItem item) {
        String total = item.getFormattedTotal();
        if (total == null || total.trim().isEmpty()) {
            return "Total: NA";
        }
        return "Total: " + total;
    }

    private String nonEmpty(String value, String fallback) {
        if (value == null || value.trim().isEmpty()) {
            return fallback;
        }
        return value.trim();
    }

    static class DineBookingViewHolder extends RecyclerView.ViewHolder {
        ImageView imgRestaurant;
        TextView txtRestaurantName;
        TextView txtStatus;
        TextView txtDateTime;
        TextView txtMeta;
        TextView txtAmount;
        TextView txtRemaining;

        DineBookingViewHolder(@NonNull View itemView) {
            super(itemView);
            imgRestaurant = itemView.findViewById(R.id.img_booking_restaurant);
            txtRestaurantName = itemView.findViewById(R.id.txt_booking_restaurant_name);
            txtStatus = itemView.findViewById(R.id.txt_booking_status);
            txtDateTime = itemView.findViewById(R.id.txt_booking_datetime);
            txtMeta = itemView.findViewById(R.id.txt_booking_meta);
            txtAmount = itemView.findViewById(R.id.txt_booking_amount);
            txtRemaining = itemView.findViewById(R.id.txt_booking_remaining);
        }
    }
}

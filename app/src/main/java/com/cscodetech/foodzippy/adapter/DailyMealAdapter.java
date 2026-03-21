package com.cscodetech.foodzippy.adapter;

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
import com.cscodetech.foodzippy.model.subscription.DailyMeal;
import com.cscodetech.foodzippy.retrofit.APIClient;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class DailyMealAdapter extends RecyclerView.Adapter<DailyMealAdapter.ViewHolder> {

    private Context context;
    private List<DailyMeal> mealList;
    private OnSkipMealListener listener;

    public interface OnSkipMealListener {
        void onSkipMeal(DailyMeal meal, int position);
    }

    public DailyMealAdapter(Context context, List<DailyMeal> mealList, OnSkipMealListener listener) {
        this.context = context;
        this.mealList = mealList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_daily_meal, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        DailyMeal meal = mealList.get(position);

        // Parse and display date
        String dayName = meal.getDayName();
        String dateFormatted = meal.getDateFormatted();
        String deliveryDate = meal.getDeliveryDate();

        if (dayName != null && dayName.length() >= 3) {
            holder.txtDayName.setText(dayName.substring(0, 3));
        } else {
            holder.txtDayName.setText(dayName != null ? dayName : "");
        }

        // Parse date to get day number and month
        try {
            if (deliveryDate != null && !deliveryDate.isEmpty()) {
                SimpleDateFormat inputFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
                Date date = inputFormat.parse(deliveryDate);
                if (date != null) {
                    SimpleDateFormat dayFormat = new SimpleDateFormat("dd", Locale.getDefault());
                    SimpleDateFormat monthFormat = new SimpleDateFormat("MMM", Locale.getDefault());
                    holder.txtDayDate.setText(dayFormat.format(date));
                    holder.txtMonth.setText(monthFormat.format(date));
                }
            } else if (dateFormatted != null) {
                holder.txtDayDate.setText(dateFormatted);
                holder.txtMonth.setVisibility(View.GONE);
            }
        } catch (ParseException e) {
            holder.txtDayDate.setText(dateFormatted != null ? dateFormatted : "");
        }

        // Show meal type badge (Breakfast/Lunch/Dinner)
        String mealType = meal.getMealType();
        if (mealType != null && !mealType.isEmpty()) {
            holder.layoutMealType.setVisibility(View.VISIBLE);
            switch (mealType.toLowerCase()) {
                case "breakfast":
                    holder.txtMealTypeIcon.setText("☕");
                    holder.txtMealType.setText("Breakfast");
                    break;
                case "lunch":
                    holder.txtMealTypeIcon.setText("🍽️");
                    holder.txtMealType.setText("Lunch");
                    break;
                case "dinner":
                    holder.txtMealTypeIcon.setText("🌙");
                    holder.txtMealType.setText("Dinner");
                    break;
                default:
                    holder.txtMealTypeIcon.setText("🍴");
                    holder.txtMealType.setText(capitalizeFirst(mealType));
                    break;
            }
        } else {
            holder.layoutMealType.setVisibility(View.GONE);
        }

        // Meal info
        holder.txtMealTitle.setText(meal.getItemTitle() != null ? meal.getItemTitle() : "Meal");
        
        String price = meal.getItemPrice();
        if (price != null && !price.isEmpty()) {
            holder.txtMealPrice.setText("₹" + price);
            holder.txtMealPrice.setVisibility(View.VISIBLE);
        } else {
            holder.txtMealPrice.setVisibility(View.GONE);
        }

        // Veg indicator
        if (meal.isVeg()) {
            holder.imgVegIndicator.setColorFilter(context.getResources().getColor(android.R.color.holo_green_dark));
        } else if (meal.isEgg()) {
            holder.imgVegIndicator.setColorFilter(context.getResources().getColor(android.R.color.holo_orange_dark));
        } else {
            holder.imgVegIndicator.setColorFilter(context.getResources().getColor(android.R.color.holo_red_dark));
        }

        // Status
        String status = meal.getStatus();
        if (status != null) {
            holder.txtStatus.setText(capitalizeFirst(status));
            
            if ("delivered".equalsIgnoreCase(status)) {
                holder.txtStatus.setBackgroundResource(R.drawable.badge_bg_green);
                holder.txtStatus.setTextColor(context.getResources().getColor(android.R.color.white));
            } else if ("holiday".equalsIgnoreCase(status)) {
                holder.txtStatus.setBackgroundResource(R.drawable.badge_holiday);
                holder.txtStatus.setTextColor(context.getResources().getColor(android.R.color.white));
            } else {
                holder.txtStatus.setBackgroundResource(R.drawable.badge_scheduled);
                holder.txtStatus.setTextColor(context.getResources().getColor(android.R.color.white));
            }
        }

        // Today badge
        if (meal.isToday()) {
            holder.txtTodayBadge.setVisibility(View.VISIBLE);
            holder.itemView.setBackgroundResource(R.drawable.card_today_bg);
        } else {
            holder.txtTodayBadge.setVisibility(View.GONE);
            holder.itemView.setBackgroundResource(0);
        }

        // Skip button - only show for future scheduled meals
        if (meal.isFuture() && !meal.isHoliday() && "scheduled".equalsIgnoreCase(status)) {
            holder.btnSkipMeal.setVisibility(View.VISIBLE);
            holder.btnSkipMeal.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onSkipMeal(meal, position);
                }
            });
        } else {
            holder.btnSkipMeal.setVisibility(View.GONE);
        }

        // Holiday overlay
        if (meal.isHoliday()) {
            holder.overlayHoliday.setVisibility(View.VISIBLE);
        } else {
            holder.overlayHoliday.setVisibility(View.GONE);
        }

        // Meal image
        String mealImg = meal.getItemImg();
        if (mealImg != null && !mealImg.isEmpty()) {
            if (!mealImg.startsWith("http")) {
                // Add leading slash if missing
                if (!mealImg.startsWith("/")) {
                    mealImg = "/" + mealImg;
                }
                mealImg = APIClient.baseUrl + mealImg;
            }
            Glide.with(context)
                    .load(mealImg)
                    .placeholder(R.drawable.hotel_menu)
                    .error(R.drawable.hotel_menu)
                    .into(holder.imgMeal);
        } else {
            holder.imgMeal.setImageResource(R.drawable.hotel_menu);
        }

        // Past items appear faded
        if (meal.isPast()) {
            holder.itemView.setAlpha(0.6f);
        } else {
            holder.itemView.setAlpha(1.0f);
        }
    }

    @Override
    public int getItemCount() {
        return mealList.size();
    }

    private String capitalizeFirst(String str) {
        if (str == null || str.isEmpty()) return str;
        return str.substring(0, 1).toUpperCase() + str.substring(1).toLowerCase();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView txtDayName, txtDayDate, txtMonth;
        TextView txtMealTitle, txtMealPrice;
        TextView txtMealType, txtMealTypeIcon;
        LinearLayout layoutMealType;
        ImageView imgVegIndicator, imgMeal;
        TextView txtStatus, txtTodayBadge;
        LinearLayout btnSkipMeal, overlayHoliday;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            txtDayName = itemView.findViewById(R.id.txt_day_name);
            txtDayDate = itemView.findViewById(R.id.txt_day_date);
            txtMonth = itemView.findViewById(R.id.txt_month);
            txtMealTitle = itemView.findViewById(R.id.txt_meal_title);
            txtMealPrice = itemView.findViewById(R.id.txt_meal_price);
            txtMealType = itemView.findViewById(R.id.txt_meal_type);
            txtMealTypeIcon = itemView.findViewById(R.id.txt_meal_type_icon);
            layoutMealType = itemView.findViewById(R.id.layout_meal_type);
            imgVegIndicator = itemView.findViewById(R.id.img_veg_indicator);
            imgMeal = itemView.findViewById(R.id.img_meal);
            txtStatus = itemView.findViewById(R.id.txt_status);
            txtTodayBadge = itemView.findViewById(R.id.txt_today_badge);
            btnSkipMeal = itemView.findViewById(R.id.btn_skip_meal);
            overlayHoliday = itemView.findViewById(R.id.overlay_holiday);
        }
    }
}

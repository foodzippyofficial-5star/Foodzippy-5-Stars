package com.cscodetech.foodzippy.adapter;

import android.content.Context;
import android.graphics.Color;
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
import com.cscodetech.foodzippy.model.subscription.PlanItem;
import com.cscodetech.foodzippy.model.subscription.SubscriptionPlan;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.utiles.SessionManager;

import java.util.List;

public class SubscriptionPlanAdapter extends RecyclerView.Adapter<SubscriptionPlanAdapter.PlanViewHolder> {

    private Context context;
    private List<SubscriptionPlan> planList;
    private OnPlanClickListener listener;
    private String currency = "₹";
    private boolean purchaseBlocked = false;

    public interface OnPlanClickListener {
        void onPlanClick(SubscriptionPlan plan);
        void onBuyClick(SubscriptionPlan plan);
    }

    public SubscriptionPlanAdapter(Context context, List<SubscriptionPlan> planList, OnPlanClickListener listener) {
        this.context = context;
        this.planList = planList;
        this.listener = listener;
        
        // Get currency from session
        SessionManager sessionManager = new SessionManager(context);
        String cur = sessionManager.getStringData(SessionManager.currency);
        if (cur != null && !cur.isEmpty()) {
            this.currency = cur;
        }
    }

    public void setPurchaseBlocked(boolean purchaseBlocked) {
        this.purchaseBlocked = purchaseBlocked;
    }

    @NonNull
    @Override
    public PlanViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_subscription_plan, parent, false);
        return new PlanViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PlanViewHolder holder, int position) {
        SubscriptionPlan plan = planList.get(position);

        holder.txtPlanTitle.setText(plan.getPlanTitle());
        holder.txtPlanDescription.setText(plan.getPlanDescription());
        holder.txtDuration.setText(plan.getPlanDays() + " Days");
        holder.txtTotalPrice.setText(currency + plan.getPlanTotalPrice());
        
        if (plan.getPlanPerDayPrice() != null) {
            holder.txtPerDayPrice.setText(currency + String.format("%.0f", plan.getPlanPerDayPrice()) + "/day");
        }
        
        // Show meal items preview (first 3 items)
        if (plan.getPlanItems() != null && !plan.getPlanItems().isEmpty()) {
            StringBuilder mealsPreview = new StringBuilder();
            int count = 0;
            for (PlanItem item : plan.getPlanItems()) {
                if (count < 3) {
                    if (count > 0) mealsPreview.append(" • ");
                    mealsPreview.append(item.getItemTitle());
                    count++;
                }
            }
            if (plan.getPlanItems().size() > 3) {
                mealsPreview.append(" +").append(plan.getPlanItems().size() - 3).append(" more");
            }
            holder.txtMealsPreview.setText(mealsPreview.toString());
            holder.txtMealsPreview.setVisibility(View.VISIBLE);
            
            // Load first item image if available
            PlanItem firstItem = plan.getPlanItems().get(0);
            if (firstItem.getItemImg() != null && !firstItem.getItemImg().isEmpty()) {
                String imgUrl = firstItem.getItemImg();
                if (!imgUrl.startsWith("http")) {
                    imgUrl = APIClient.baseUrl + "/" + imgUrl;
                }
                Glide.with(context)
                        .load(imgUrl)
                        .placeholder(R.drawable.placeholder)
                        .into(holder.imgPlan);
            }
        } else {
            holder.txtMealsPreview.setVisibility(View.GONE);
        }
        
        // Show subscribed badge for currently subscribed plan.
        if (plan.isSubscribed()) {
            holder.cardSubscribedBadge.setVisibility(View.VISIBLE);
            holder.btnBuy.setVisibility(View.GONE);
        } else {
            holder.cardSubscribedBadge.setVisibility(View.GONE);
            holder.btnBuy.setVisibility(View.VISIBLE);

            if (purchaseBlocked) {
                holder.btnBuy.setEnabled(false);
                holder.btnBuy.setClickable(false);
                holder.btnBuy.setAlpha(0.55f);
                holder.btnBuy.setCardBackgroundColor(Color.parseColor("#BDBDBD"));
            } else {
                holder.btnBuy.setEnabled(true);
                holder.btnBuy.setClickable(true);
                holder.btnBuy.setAlpha(1f);
                holder.btnBuy.setCardBackgroundColor(Color.parseColor("#0C831F"));
            }
        }

        // Click listeners
        holder.cardPlan.setOnClickListener(v -> {
            if (listener != null) {
                listener.onPlanClick(plan);
            }
        });

        holder.btnBuy.setOnClickListener(v -> {
            if (listener != null) {
                listener.onBuyClick(plan);
            }
        });
    }

    @Override
    public int getItemCount() {
        return planList != null ? planList.size() : 0;
    }

    static class PlanViewHolder extends RecyclerView.ViewHolder {
        CardView cardPlan;
        ImageView imgPlan;
        TextView txtPlanTitle, txtPlanDescription, txtDuration;
        TextView txtTotalPrice, txtPerDayPrice, txtMealsPreview;
        CardView btnBuy;
        CardView cardSubscribedBadge;

        public PlanViewHolder(@NonNull View itemView) {
            super(itemView);
            cardPlan = itemView.findViewById(R.id.card_plan);
            imgPlan = itemView.findViewById(R.id.img_plan);
            txtPlanTitle = itemView.findViewById(R.id.txt_plan_title);
            txtPlanDescription = itemView.findViewById(R.id.txt_plan_description);
            txtDuration = itemView.findViewById(R.id.txt_duration);
            txtTotalPrice = itemView.findViewById(R.id.txt_total_price);
            txtPerDayPrice = itemView.findViewById(R.id.txt_per_day_price);
            txtMealsPreview = itemView.findViewById(R.id.txt_meals_preview);
            btnBuy = itemView.findViewById(R.id.btn_buy);
            cardSubscribedBadge = itemView.findViewById(R.id.card_subscribed_badge);
        }
    }
}

package com.cscodetech.foodzippy.adapter;

import android.content.Context;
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
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.utiles.SessionManager;

import java.util.List;

public class PlanDayItemAdapter extends RecyclerView.Adapter<PlanDayItemAdapter.ItemViewHolder> {

    private Context context;
    private List<PlanItem> itemList;
    private String currency = "₹";

    public PlanDayItemAdapter(Context context, List<PlanItem> itemList) {
        this.context = context;
        this.itemList = itemList;
        
        // Get currency from session
        SessionManager sessionManager = new SessionManager(context);
        String cur = sessionManager.getStringData(SessionManager.currency);
        if (cur != null && !cur.isEmpty()) {
            this.currency = cur;
        }
    }

    @NonNull
    @Override
    public ItemViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_plan_day_meal, parent, false);
        return new ItemViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ItemViewHolder holder, int position) {
        PlanItem item = itemList.get(position);

        holder.txtItemTitle.setText(item.getItemTitle());
        holder.txtMealType.setText(item.getMealType());
        holder.txtPrice.setText(currency + item.getPrice());
        
        // Set veg/non-veg indicator
        if (item.isVegetarian()) {
            holder.imgVegIndicator.setImageResource(R.drawable.veg_indicator);
        } else if (item.hasEgg()) {
            holder.imgVegIndicator.setImageResource(R.drawable.nonveg_dot);
        } else {
            holder.imgVegIndicator.setImageResource(R.drawable.nonveg_dot);
        }
        
        // Load item image
        if (item.getItemImg() != null && !item.getItemImg().isEmpty()) {
            String imgUrl = item.getItemImg();
            if (!imgUrl.startsWith("http")) {
                imgUrl = APIClient.baseUrl + "/" + imgUrl;
            }
            Glide.with(context)
                    .load(imgUrl)
                    .placeholder(R.drawable.placeholder)
                    .into(holder.imgItem);
        }
        
        // Set meal type badge color
        switch (item.getMealType().toLowerCase()) {
            case "breakfast":
                holder.cardMealType.setCardBackgroundColor(context.getResources().getColor(android.R.color.holo_orange_light));
                break;
            case "lunch":
                holder.cardMealType.setCardBackgroundColor(context.getResources().getColor(android.R.color.holo_green_light));
                break;
            case "dinner":
                holder.cardMealType.setCardBackgroundColor(context.getResources().getColor(android.R.color.holo_blue_light));
                break;
            default:
                holder.cardMealType.setCardBackgroundColor(context.getResources().getColor(android.R.color.darker_gray));
                break;
        }
    }

    @Override
    public int getItemCount() {
        return itemList != null ? itemList.size() : 0;
    }

    public void updateList(List<PlanItem> newList) {
        this.itemList = newList;
        notifyDataSetChanged();
    }

    static class ItemViewHolder extends RecyclerView.ViewHolder {
        CardView cardItem, cardMealType;
        ImageView imgItem, imgVegIndicator;
        TextView txtItemTitle, txtMealType, txtPrice;

        public ItemViewHolder(@NonNull View itemView) {
            super(itemView);
            cardItem = itemView.findViewById(R.id.card_item);
            cardMealType = itemView.findViewById(R.id.card_meal_type);
            imgItem = itemView.findViewById(R.id.img_item);
            imgVegIndicator = itemView.findViewById(R.id.img_veg_indicator);
            txtItemTitle = itemView.findViewById(R.id.txt_item_title);
            txtMealType = itemView.findViewById(R.id.txt_meal_type);
            txtPrice = itemView.findViewById(R.id.txt_price);
        }
    }
}

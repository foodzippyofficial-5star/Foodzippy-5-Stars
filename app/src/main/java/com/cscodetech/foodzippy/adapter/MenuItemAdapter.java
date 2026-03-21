package com.cscodetech.foodzippy.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.model.MenuitemDatum;
import com.cscodetech.foodzippy.retrofit.APIClient;

import java.util.List;

public class MenuItemAdapter extends RecyclerView.Adapter<MenuItemAdapter.ViewHolder> {

    private Context context;
    private List<MenuitemDatum> menuItemList;
    private OnMenuItemClickListener listener;

    public interface OnMenuItemClickListener {
        void onMenuItemClick(MenuitemDatum menuItem);
    }

    public MenuItemAdapter(Context context, List<MenuitemDatum> menuItemList, OnMenuItemClickListener listener) {
        this.context = context;
        this.menuItemList = menuItemList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_menu_item, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        MenuitemDatum item = menuItemList.get(position);

        holder.txtTitle.setText(item.getTitle());
        holder.txtPrice.setText("₹" + item.getPrice());
        
        if (item.getCdesc() != null && !item.getCdesc().isEmpty()) {
            holder.txtDescription.setVisibility(View.VISIBLE);
            holder.txtDescription.setText(item.getCdesc());
        } else {
            holder.txtDescription.setVisibility(View.GONE);
        }

        // Veg/Non-veg indicator
        if (item.getIsVeg() != null && item.getIsVeg().equals("1")) {
            holder.imgVegIndicator.setColorFilter(context.getResources().getColor(android.R.color.holo_green_dark));
        } else {
            holder.imgVegIndicator.setColorFilter(context.getResources().getColor(android.R.color.holo_red_dark));
        }

        // Load image
        if (item.getItemImg() != null && !item.getItemImg().isEmpty()) {
            holder.imgItem.setVisibility(View.VISIBLE);
            String imageUrl = item.getItemImg();
            if (!imageUrl.startsWith("http")) {
                imageUrl = APIClient.baseUrl + "/" + imageUrl;
            }
            Glide.with(context)
                    .load(imageUrl)
                    .placeholder(R.drawable.hotel_menu)
                    .error(R.drawable.hotel_menu)
                    .centerCrop()
                    .into(holder.imgItem);
        } else {
            holder.imgItem.setVisibility(View.GONE);
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onMenuItemClick(item);
            }
        });
    }

    @Override
    public int getItemCount() {
        return menuItemList != null ? menuItemList.size() : 0;
    }

    public void updateData(List<MenuitemDatum> newList) {
        this.menuItemList = newList;
        notifyDataSetChanged();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView imgItem, imgVegIndicator;
        TextView txtTitle, txtPrice, txtDescription;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            imgItem = itemView.findViewById(R.id.img_menu_item);
            imgVegIndicator = itemView.findViewById(R.id.img_veg_indicator);
            txtTitle = itemView.findViewById(R.id.txt_menu_title);
            txtPrice = itemView.findViewById(R.id.txt_menu_price);
            txtDescription = itemView.findViewById(R.id.txt_menu_description);
        }
    }
}

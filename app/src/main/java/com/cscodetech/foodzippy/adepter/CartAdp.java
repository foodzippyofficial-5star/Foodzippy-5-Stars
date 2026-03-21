package com.cscodetech.foodzippy.adepter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.databinding.ItemCartBinding;
import com.cscodetech.foodzippy.model.MenuitemDataItem;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.utiles.Product;
import com.cscodetech.foodzippy.utiles.SessionManager;

import java.util.List;

public class CartAdp extends RecyclerView.Adapter<CartAdp.MyViewHolder> {
    private Context mContext;
    private List<MenuitemDataItem> categoryList;

    SessionManager sessionManager;

    public interface RecyclerTouchListener {
        public void onCartItem(String titel, int position);
    }

    public class MyViewHolder extends RecyclerView.ViewHolder {
        private final ItemCartBinding binding;

        public MyViewHolder(ItemCartBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }

    public CartAdp(Context mContext, List<MenuitemDataItem> categoryList) {
        this.mContext = mContext;
        this.categoryList = categoryList;
        sessionManager = new SessionManager(mContext);
    }
    
    public void updateData(List<MenuitemDataItem> newList) {
        this.categoryList = newList;
        notifyDataSetChanged();
    }

    @Override
    public MyViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        ItemCartBinding binding = ItemCartBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new MyViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(final MyViewHolder holder, int position) {
        MenuitemDataItem dataItem = categoryList.get(position);
        
        // Set title with null check
        String title = dataItem.getTitle();
        if (title == null || title.isEmpty()) {
            title = "Item " + (position + 1);
        }
        holder.binding.txtTitle.setText(title);

        // Load item image
        if (dataItem.getItemImg() != null && !dataItem.getItemImg().isEmpty()) {
            String imageUrl = dataItem.getItemImg();
            // Add base URL if not a full URL
            if (!imageUrl.startsWith("http")) {
                imageUrl = APIClient.baseUrl + "/" + imageUrl;
            }
            Glide.with(mContext)
                .load(imageUrl)
                .placeholder(R.drawable.test1)
                .error(R.drawable.test1)
                .centerCrop()
                .into(holder.binding.imgItem);
        } else {
            holder.binding.imgItem.setImageResource(R.drawable.test1);
        }

        new Product().setJoinPlayrList(holder.binding.lvlCart, dataItem, mContext);

        if (dataItem.getAddonTitel() != null && !dataItem.getAddonTitel().isEmpty()) {
            holder.binding.txtPextra.setVisibility(android.view.View.VISIBLE);
            holder.binding.txtPextra.setText(dataItem.getAddonTitel());
            String[] separated = dataItem.getAddonPrice().split(",");
            int aprice = 0;
            for (String price : separated) {
                try {
                    aprice = aprice + Integer.parseInt(price.trim());
                } catch (NumberFormatException e) {
                    // Ignore parsing errors
                }
            }
            double tdata = dataItem.getPrice() + aprice;
            if (tdata == (long) tdata)
                holder.binding.txtPrice.setText(sessionManager.getStringData(SessionManager.currency) + String.format("%d", (long) tdata));
            else
                holder.binding.txtPrice.setText(sessionManager.getStringData(SessionManager.currency) + String.format("%.2f", tdata));
        } else {
            holder.binding.txtPextra.setVisibility(android.view.View.GONE);
            double price = dataItem.getPrice();
            if (price == (long) price)
                holder.binding.txtPrice.setText(sessionManager.getStringData(SessionManager.currency) + String.format("%d", (long) price));
            else
                holder.binding.txtPrice.setText(sessionManager.getStringData(SessionManager.currency) + String.format("%.2f", price));
        }

        switch (dataItem.getIsVeg()) {
            case 0:
                holder.binding.txtTitle.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_nonveg, 0, 0, 0);
                break;
            case 1:
                holder.binding.txtTitle.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_veg, 0, 0, 0);
                break;
            case 2:
                holder.binding.txtTitle.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_veg, 0, 0, 0);
                break;
            default:
                holder.binding.txtTitle.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_veg, 0, 0, 0);
                break;
        }
    }

    @Override
    public int getItemCount() {
        return categoryList.size();
    }
}
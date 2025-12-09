package com.cscodetech.eatggy.adepter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import com.cscodetech.eatggy.R;
import com.cscodetech.eatggy.databinding.ItemCartBinding; // Generated ViewBinding class
import com.cscodetech.eatggy.model.MenuitemDataItem;
import com.cscodetech.eatggy.utiles.Product;
import com.cscodetech.eatggy.utiles.SessionManager;

import java.util.List;

public class CartAdp extends RecyclerView.Adapter<CartAdp.MyViewHolder> {
    private Context mContext;
    private List<MenuitemDataItem> categoryList;

    SessionManager sessionManager;

    public interface RecyclerTouchListener {
        public void onCartItem(String titel, int position);
    }

    public class MyViewHolder extends RecyclerView.ViewHolder {
        private final ItemCartBinding binding; // ViewBinding instance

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

    @Override
    public MyViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        ItemCartBinding binding = ItemCartBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new MyViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(final MyViewHolder holder, int position) {
        MenuitemDataItem dataItem = categoryList.get(position);
        holder.binding.txtTitle.setText("" + dataItem.getTitle());

        new Product().setJoinPlayrList(holder.binding.lvlCart, dataItem, mContext);

        if (dataItem.getAddonTitel() != null) {
            holder.binding.txtPextra.setText("" + dataItem.getAddonTitel());
            String[] separated = dataItem.getAddonPrice().split(",");
            int aprice = 0;
            for (String price : separated) {
                aprice = aprice + Integer.parseInt(price);
            }
            double tdata = dataItem.getPrice() + aprice;
            if (tdata == (long) tdata)
                holder.binding.txtPrice.setText(sessionManager.getStringData(SessionManager.currency) + String.format("%d", (long) tdata));
            else
                holder.binding.txtPrice.setText(sessionManager.getStringData(SessionManager.currency) + String.format("%s", tdata));
        } else {
            holder.binding.txtPrice.setText(sessionManager.getStringData(SessionManager.currency) + dataItem.getPrice());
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
        }
    }

    @Override
    public int getItemCount() {
        return categoryList.size();
    }
}
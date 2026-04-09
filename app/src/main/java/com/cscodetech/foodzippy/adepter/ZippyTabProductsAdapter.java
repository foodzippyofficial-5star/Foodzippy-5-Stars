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
import com.cscodetech.foodzippy.model.MenuitemDataItem;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.utiles.MyHelper;

import java.util.List;

public class ZippyTabProductsAdapter extends RecyclerView.Adapter<ZippyTabProductsAdapter.ViewHolder> {

    public interface OnAddClickListener {
        void onAddClick();
    }

    private final Context context;
    private final List<MenuitemDataItem> itemList;
    private final MyHelper myHelper;
    private final OnAddClickListener onAddClickListener;

    private final String restaurantId;
    private final String restaurantTitle;
    private final String restaurantAddress;
    private final String restaurantImage;

    public ZippyTabProductsAdapter(
            Context context,
            List<MenuitemDataItem> itemList,
            MyHelper myHelper,
            OnAddClickListener onAddClickListener,
            String restaurantId,
            String restaurantTitle,
            String restaurantAddress,
            String restaurantImage
    ) {
        this.context = context;
        this.itemList = itemList;
        this.myHelper = myHelper;
        this.onAddClickListener = onAddClickListener;
        this.restaurantId = restaurantId;
        this.restaurantTitle = restaurantTitle;
        this.restaurantAddress = restaurantAddress;
        this.restaurantImage = restaurantImage;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_zippy_tab_product, parent, false);

        ViewGroup.LayoutParams params = view.getLayoutParams();
        if (params != null) {
            int horizontalMarginPx = (int) (16 * parent.getResources().getDisplayMetrics().density);
            params.width = parent.getResources().getDisplayMetrics().widthPixels - (horizontalMarginPx * 2);
            view.setLayoutParams(params);
        }

        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        MenuitemDataItem item = itemList.get(position);

        holder.txtName.setText(item.getTitle() != null ? item.getTitle() : "Item");
        String desc = item.getCdesc();
        if (desc != null && !desc.isEmpty()) {
            holder.txtDesc.setVisibility(View.VISIBLE);
            holder.txtDesc.setText(desc);
        } else {
            holder.txtDesc.setVisibility(View.GONE);
        }
        holder.txtPrice.setText("\u20B9" + (int) item.getPrice());

        String imageUrl = item.getItemImg();
        if (imageUrl != null && !imageUrl.isEmpty()) {
            String fullUrl;
            if (imageUrl.startsWith("http://") || imageUrl.startsWith("https://")) {
                fullUrl = imageUrl;
            } else {
                fullUrl = imageUrl.startsWith("/")
                        ? APIClient.baseUrl + imageUrl
                        : APIClient.baseUrl + "/" + imageUrl;
            }

            Glide.with(context)
                    .load(fullUrl)
                    .placeholder(R.drawable.animationbg)
                    .error(R.drawable.pizza)
                    .centerCrop()
                    .into(holder.imgProduct);
        } else {
            holder.imgProduct.setImageResource(R.drawable.pizza);
        }

        int currentQty = 0;
        if (myHelper != null && item.getId() != null) {
            currentQty = myHelper.getCard(item.getId());
        }
        updateQuantityUI(holder, currentQty);

        holder.imgAdd.setOnClickListener(v -> {
            int newQty = increaseItemQty(item);
            updateQuantityUI(holder, newQty);
            notifyCartChanged();
        });

        holder.imgPlus.setOnClickListener(v -> {
            int newQty = increaseItemQty(item);
            updateQuantityUI(holder, newQty);
            notifyCartChanged();
        });

        holder.txtMinus.setOnClickListener(v -> {
            int newQty = decreaseItemQty(item);
            updateQuantityUI(holder, newQty);
            notifyCartChanged();
        });
    }

    private int increaseItemQty(MenuitemDataItem item) {
        if (myHelper == null || item == null || item.getId() == null) {
            return 0;
        }

        int currentQty = myHelper.getCard(item.getId());

        item.setRid(restaurantId);
        item.setRtitel(restaurantTitle);
        item.setRlocation(restaurantAddress);
        item.setRimage(restaurantImage);
        item.setAddonID("");
        item.setAddonTitel("");
        item.setAddonPrice("");

        if (currentQty > 0) {
            int nextQty = currentQty + 1;
            myHelper.updateData(item.getId(), nextQty);
            return nextQty;
        } else {
            item.setQty(1);
            myHelper.insertData(item);
            return 1;
        }
    }

    private int decreaseItemQty(MenuitemDataItem item) {
        if (myHelper == null || item == null || item.getId() == null) {
            return 0;
        }

        int currentQty = myHelper.getCard(item.getId());
        if (currentQty <= 1) {
            myHelper.deleteRData(item.getId());
            return 0;
        }

        int nextQty = currentQty - 1;
        myHelper.updateData(item.getId(), nextQty);
        return nextQty;
    }

    private void updateQuantityUI(ViewHolder holder, int qty) {
        if (qty > 0) {
            holder.imgAdd.setVisibility(View.GONE);
            holder.layoutQuantity.setVisibility(View.VISIBLE);
            holder.txtCount.setText(String.valueOf(qty));
        } else {
            holder.imgAdd.setVisibility(View.VISIBLE);
            holder.layoutQuantity.setVisibility(View.GONE);
            holder.txtCount.setText("0");
        }
    }

    private void notifyCartChanged() {
        if (onAddClickListener != null) {
            onAddClickListener.onAddClick();
        }
    }

    @Override
    public int getItemCount() {
        return itemList != null ? itemList.size() : 0;
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView imgProduct;
        ImageView imgAdd;
        ImageView imgPlus;
        LinearLayout layoutQuantity;
        TextView txtName;
        TextView txtDesc;
        TextView txtPrice;
        TextView txtCount;
        TextView txtMinus;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            imgProduct = itemView.findViewById(R.id.img_zippy_tab_product);
            imgAdd = itemView.findViewById(R.id.img_zippy_tab_add);
            imgPlus = itemView.findViewById(R.id.img_zippy_plus);
            layoutQuantity = itemView.findViewById(R.id.layout_zippy_quantity);
            txtName = itemView.findViewById(R.id.txt_zippy_tab_product_name);
            txtDesc = itemView.findViewById(R.id.txt_zippy_tab_product_desc);
            txtPrice = itemView.findViewById(R.id.txt_zippy_tab_product_price);
            txtCount = itemView.findViewById(R.id.txt_zippy_count);
            txtMinus = itemView.findViewById(R.id.txt_zippy_minus);
        }
    }
}

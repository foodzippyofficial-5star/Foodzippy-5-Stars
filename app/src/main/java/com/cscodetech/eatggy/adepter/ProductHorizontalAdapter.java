package com.cscodetech.eatggy.adepter;

import static com.cscodetech.eatggy.utiles.SessionManager.currency;

import android.content.Context;
import android.graphics.Paint;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.cscodetech.eatggy.R;
import com.cscodetech.eatggy.model.MenuitemDataItem;
import com.cscodetech.eatggy.retrofit.APIClient;
import com.cscodetech.eatggy.utiles.SessionManager;

import java.util.List;

public class ProductHorizontalAdapter extends RecyclerView.Adapter<ProductHorizontalAdapter.ViewHolder> {

    private static final String TAG = "ProductHorizontalAdp";
    private Context context;
    private List<MenuitemDataItem> productList;
    private ProductClickListener listener;
    private SessionManager sessionManager;
    private String restaurantId;

    public interface ProductClickListener {
        void onProductClick(MenuitemDataItem product, int position);
        void onAddClick(MenuitemDataItem product, int position);
    }

    public ProductHorizontalAdapter(Context context, List<MenuitemDataItem> productList, String restaurantId, ProductClickListener listener) {
        this.context = context;
        this.productList = productList;
        this.restaurantId = restaurantId;
        this.listener = listener;
        this.sessionManager = new SessionManager(context);
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_product_card, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        MenuitemDataItem product = productList.get(position);
        Log.d(TAG, "onBindViewHolder position " + position + ", product: " + product.getTitle());

        // Product Name
        holder.txtProductName.setText(product.getTitle());

        // Price
        String currencySymbol = sessionManager.getStringData(currency);
        holder.txtPrice.setText(currencySymbol + " " + String.format("%.2f", product.getPrice()));

        // Product Image
        String imageUrl = APIClient.baseUrl + "/" + product.getItemImg();
        Log.d(TAG, "Loading image: " + imageUrl);
        if (product.getItemImg() != null && !product.getItemImg().isEmpty()) {
            Glide.with(context)
                    .load(imageUrl)
                    .placeholder(R.drawable.animationbg)
                    .into(holder.imgProduct);
        }

        // Veg/Non-Veg Indicator
        if (product.getIsVeg() == 1) {
            holder.vegDot.setBackgroundResource(R.drawable.veg_dot_green);
        } else {
            holder.vegDot.setBackgroundResource(R.drawable.veg_dot_red);
        }

        // Bestseller tag - show randomly for demo or based on some criteria
        holder.layoutBestseller.setVisibility(View.GONE);

        // Hide original price for now (can be implemented if discount data available)
        holder.txtOriginalPrice.setVisibility(View.GONE);

        // Click listeners
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onProductClick(product, position);
            }
        });

        holder.btnAdd.setOnClickListener(v -> {
            if (listener != null) {
                listener.onAddClick(product, position);
            }
        });
    }

    @Override
    public int getItemCount() {
        return productList != null ? Math.min(productList.size(), 6) : 0; // Show max 6 items
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView imgProduct;
        TextView txtProductName;
        TextView txtPrice;
        TextView txtOriginalPrice;
        CardView btnAdd;
        FrameLayout layoutVegIndicator;
        View vegDot;
        LinearLayout layoutBestseller;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            imgProduct = itemView.findViewById(R.id.img_product);
            txtProductName = itemView.findViewById(R.id.txt_product_name);
            txtPrice = itemView.findViewById(R.id.txt_price);
            txtOriginalPrice = itemView.findViewById(R.id.txt_original_price);
            btnAdd = itemView.findViewById(R.id.btn_add);
            layoutVegIndicator = itemView.findViewById(R.id.layout_veg_indicator);
            vegDot = itemView.findViewById(R.id.veg_dot);
            layoutBestseller = itemView.findViewById(R.id.layout_bestseller);
        }
    }
}

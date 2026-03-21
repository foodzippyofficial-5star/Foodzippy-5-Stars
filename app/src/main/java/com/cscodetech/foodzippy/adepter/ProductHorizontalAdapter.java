package com.cscodetech.foodzippy.adepter;

import static com.cscodetech.foodzippy.utiles.SessionManager.currency;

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
import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.model.MenuitemDataItem;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.cscodetech.foodzippy.utiles.Product;
import com.cscodetech.foodzippy.utiles.MyHelper;

import java.util.List;

public class ProductHorizontalAdapter extends RecyclerView.Adapter<ProductHorizontalAdapter.ViewHolder> {

    private static final String TAG = "ProductHorizontalAdp";
    private Context context;
    private List<MenuitemDataItem> productList;
    private ProductClickListener listener;
    private SessionManager sessionManager;
    private String restaurantId;
    private MyHelper myHelper;

    public interface ProductClickListener {
        void onProductClick(MenuitemDataItem product, int position);
        void onAddClick(MenuitemDataItem product, int position);
        void onCartUpdated(); // Called when cart is updated
    }

    public ProductHorizontalAdapter(Context context, List<MenuitemDataItem> productList, String restaurantId, ProductClickListener listener) {
        this.context = context;
        this.productList = productList;
        this.restaurantId = restaurantId;
        this.listener = listener;
        this.sessionManager = new SessionManager(context);
        this.myHelper = new MyHelper(context);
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

        // Check if item is in cart and show appropriate UI
        int cartQuantity = myHelper.getCard(product.getId());
        updateCartUI(holder, cartQuantity, product, position);

        // Click listeners
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onProductClick(product, position);
            }
        });

        holder.btnAdd.setOnClickListener(v -> {
            // Set restaurant ID for the product
            if (product.getRid() == null || product.getRid().isEmpty()) {
                product.setRid(restaurantId);
            }
            
            // Show bottom sheet with add to cart functionality
            Product.bottonProductDetails(context, product, () -> {
                // Callback after item added to cart
                notifyItemChanged(position);
                if (listener != null) {
                    listener.onCartUpdated();
                }
            });
        });
    }

    private void updateCartUI(ViewHolder holder, int quantity, MenuitemDataItem product, int position) {
        if (quantity > 0) {
            // Item is in cart - show quantity controller
            holder.btnAdd.setVisibility(View.GONE);
            holder.quantityController.setVisibility(View.VISIBLE);
            holder.txtQuantity.setText(String.valueOf(quantity));
            
            // Setup quantity controller buttons
            holder.btnPlus.setOnClickListener(v -> {
                int newQty = quantity + 1;
                myHelper.updateData(product.getId(), newQty);
                holder.txtQuantity.setText(String.valueOf(newQty));
                if (listener != null) {
                    listener.onCartUpdated();
                }
                // Refresh this item to update UI
                notifyItemChanged(position);
            });
            
            holder.btnMinus.setOnClickListener(v -> {
                int newQty = quantity - 1;
                if (newQty > 0) {
                    myHelper.updateData(product.getId(), newQty);
                    holder.txtQuantity.setText(String.valueOf(newQty));
                } else {
                    // Remove item from cart
                    myHelper.deleteRData(product.getId());
                }
                if (listener != null) {
                    listener.onCartUpdated();
                }
                // Refresh this item to update UI
                notifyItemChanged(position);
            });
        } else {
            // Item not in cart - show ADD button
            holder.btnAdd.setVisibility(View.VISIBLE);
            holder.quantityController.setVisibility(View.GONE);
        }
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
        
        // Quantity Controller views
        LinearLayout quantityController;
        TextView btnMinus;
        TextView txtQuantity;
        TextView btnPlus;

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
            
            // Initialize quantity controller views
            quantityController = itemView.findViewById(R.id.quantity_controller);
            if (quantityController != null) {
                btnMinus = quantityController.findViewById(R.id.btn_minus);
                txtQuantity = quantityController.findViewById(R.id.txt_quantity);
                btnPlus = quantityController.findViewById(R.id.btn_plus);
            }
        }
    }
}

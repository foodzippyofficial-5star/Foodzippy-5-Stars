package com.cscodetech.eatggy.adepter;

import android.content.Context;
import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.cscodetech.eatggy.R;
import com.cscodetech.eatggy.activity.HomeActivity;
import com.cscodetech.eatggy.model.MenuitemDataItem;
import com.cscodetech.eatggy.model.ZippyCafeItem;
import com.cscodetech.eatggy.retrofit.APIClient;
import com.cscodetech.eatggy.utiles.MyHelper;
import com.foodzippy.customer.cart.CartManager;

import java.util.List;

public class ZippyCafeAdapter extends RecyclerView.Adapter<ZippyCafeAdapter.ViewHolder> {

    private Context context;
    private List<ZippyCafeItem> itemList;
    private List<MenuitemDataItem> menuItemList;
    private ZippyCafeClickListener listener;
    private MyHelper myHelper;
    
    // Restaurant data for cart
    private String restaurantId;
    private String restaurantTitle;
    private String restaurantLocation;
    private String restaurantImage;

    public interface ZippyCafeClickListener {
        void onZippyCafeItemClick(ZippyCafeItem item, int position);
        void onZippyCafeAddClick(ZippyCafeItem item, int position);
    }

    public ZippyCafeAdapter(Context context, List<ZippyCafeItem> itemList, List<MenuitemDataItem> menuItemList, ZippyCafeClickListener listener, MyHelper myHelper) {
        this.context = context;
        this.itemList = itemList;
        this.menuItemList = menuItemList;
        this.listener = listener;
        this.myHelper = myHelper;
    }
    
    // Set restaurant data after creation
    public void setRestaurantData(String rid, String title, String location, String image) {
        this.restaurantId = rid;
        this.restaurantTitle = title;
        this.restaurantLocation = location;
        this.restaurantImage = image;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_zippy_cafe_food, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ZippyCafeItem item = itemList.get(position);
        CartManager cartManager = CartManager.getInstance();

        // Food name
        holder.txtFoodName.setText(item.getFoodName());

        // Prices
        holder.txtOldPrice.setText("₹" + item.getOldPrice());
        holder.txtOldPrice.setPaintFlags(holder.txtOldPrice.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
        holder.txtNewPrice.setText("₹" + item.getNewPrice());

        // Rating
        holder.txtRating.setText(item.getRating() + " (" + item.getReviews() + ")");

        // Restaurant name
        holder.txtRestaurantName.setText(item.getRestaurantName());

        // Veg/Non-veg indicator
        if (item.getIsVeg() != null && item.getIsVeg().equals("1")) {
            holder.imgVegIndicator.setImageResource(R.drawable.ic_veg);
            holder.imgVegIndicator.setVisibility(View.VISIBLE);
        } else if (item.getIsVeg() != null && item.getIsVeg().equals("0")) {
            holder.imgVegIndicator.setImageResource(R.drawable.ic_nonveg);
            holder.imgVegIndicator.setVisibility(View.VISIBLE);
        } else {
            holder.imgVegIndicator.setVisibility(View.GONE);
        }

        // Food image - Load from API dynamically
        String imageUrl = item.getFoodImage();
        android.util.Log.d("ZippyCafeAdapter", "Loading image for " + item.getFoodName() + " | URL: " + imageUrl);
        
        if (imageUrl != null && !imageUrl.isEmpty()) {
            // Check if it's already a full URL
            if (imageUrl.startsWith("http://") || imageUrl.startsWith("https://")) {
                // Already a complete URL
                android.util.Log.d("ZippyCafeAdapter", "Loading from full URL: " + imageUrl);
                Glide.with(context)
                        .load(imageUrl)
                        .placeholder(R.drawable.animationbg)
                        .error(R.drawable.pizza)
                        .centerCrop()
                        .into(holder.imgFood);
            } else {
                // Relative path - prepend base URL
                // Make sure to add "/" if not present
                String fullUrl = imageUrl.startsWith("/") 
                    ? APIClient.baseUrl + imageUrl 
                    : APIClient.baseUrl + "/" + imageUrl;
                    
                android.util.Log.d("ZippyCafeAdapter", "Loading from relative URL. Base: " + APIClient.baseUrl + " | Full: " + fullUrl);
                Glide.with(context)
                        .load(fullUrl)
                        .thumbnail(Glide.with(context).load(R.drawable.animationbg))
                        .placeholder(R.drawable.animationbg)
                        .error(R.drawable.pizza)
                        .centerCrop()
                        .into(holder.imgFood);
            }
        } else {
            // No image URL - show placeholder
            android.util.Log.w("ZippyCafeAdapter", "No image URL for " + item.getFoodName() + ", showing placeholder");
            holder.imgFood.setImageResource(R.drawable.pizza);
        }

        // Cart quantity management
        String menuItemId = item.getId();
        int quantity = cartManager.getQuantity(menuItemId);
        
        if (quantity > 0) {
            // Show quantity controls, hide add button
            holder.btnAdd.setVisibility(View.GONE);
            holder.layoutQuantityCounter.setVisibility(View.VISIBLE);
            holder.txtQuantity.setText(String.valueOf(quantity));
        } else {
            // Show add button, hide quantity controls
            holder.btnAdd.setVisibility(View.VISIBLE);
            holder.layoutQuantityCounter.setVisibility(View.GONE);
        }

        // Click listeners
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onZippyCafeItemClick(item, holder.getAdapterPosition());
            }
        });

        // Add button click (first time adding to cart)
        holder.btnAdd.setOnClickListener(v -> {
            cartManager.addItem(menuItemId, item.getFoodName(), item.getNewPrice(), item.getFoodImage());
            holder.btnAdd.setVisibility(View.GONE);
            holder.layoutQuantityCounter.setVisibility(View.VISIBLE);
            holder.txtQuantity.setText("1");
            
            if (listener != null) {
                listener.onZippyCafeAddClick(item, holder.getAdapterPosition());
            }
        });

        // Plus button click
        holder.btnPlus.setOnClickListener(v -> {
            cartManager.addItem(menuItemId, item.getFoodName(), item.getNewPrice(), item.getFoodImage());
            int newQuantity = cartManager.getQuantity(menuItemId);
            holder.txtQuantity.setText(String.valueOf(newQuantity));
            
            // Update MyHelper for cart persistence
            if (myHelper != null && menuItemList != null && position < menuItemList.size()) {
                MenuitemDataItem menuItem = menuItemList.get(position);
                
                android.util.Log.d("ZippyCafeAdapter", "=== Plus button clicked ===" );
                android.util.Log.d("ZippyCafeAdapter", "Restaurant ID: " + restaurantId);
                android.util.Log.d("ZippyCafeAdapter", "Item ID: " + menuItem.getId());
                android.util.Log.d("ZippyCafeAdapter", "Item Title: " + menuItem.getTitle());
                android.util.Log.d("ZippyCafeAdapter", "Checking if exists: " + myHelper.getID(menuItem.getId()));
                
                // Check if item exists in database
                if (myHelper.getID(menuItem.getId()) == -1) {
                    // Item doesn't exist - insert it with full restaurant data
                    android.util.Log.d("ZippyCafeAdapter", "Item not in DB, inserting with restaurant data");
                    menuItem.setRid(restaurantId);
                    menuItem.setRtitel(restaurantTitle);
                    menuItem.setRlocation(restaurantLocation);
                    menuItem.setRimage(restaurantImage);
                    menuItem.setQty(newQuantity);
                    menuItem.setAddonID("");
                    menuItem.setAddonTitel("");
                    menuItem.setAddonPrice("");
                    
                    android.util.Log.d("ZippyCafeAdapter", "About to insert - RID: " + menuItem.getRid());
                    myHelper.insertData(menuItem);
                } else {
                    // Item exists - just update quantity
                    android.util.Log.d("ZippyCafeAdapter", "Item exists in DB, updating quantity to: " + newQuantity);
                    myHelper.updateData(menuItem.getId(), newQuantity);
                }
                
                // Update cart counter in toolbar
                if (HomeActivity.getInstance() != null) {
                    HomeActivity.getInstance().cartCounter();
                }
            }
        });

        // Minus button click
        holder.btnMinus.setOnClickListener(v -> {
            cartManager.removeItem(menuItemId);
            int newQuantity = cartManager.getQuantity(menuItemId);
            
            if (newQuantity > 0) {
                holder.txtQuantity.setText(String.valueOf(newQuantity));
                
                // Update MyHelper for cart persistence
                if (myHelper != null && menuItemList != null && position < menuItemList.size()) {
                    MenuitemDataItem menuItem = menuItemList.get(position);
                    myHelper.updateData(menuItem.getId(), newQuantity);
                    
                    // Update cart counter in toolbar
                    if (HomeActivity.getInstance() != null) {
                        HomeActivity.getInstance().cartCounter();
                    }
                }
            } else {
                holder.layoutQuantityCounter.setVisibility(View.GONE);
                holder.btnAdd.setVisibility(View.VISIBLE);
                
                // Remove from MyHelper
                if (myHelper != null && menuItemList != null && position < menuItemList.size()) {
                    MenuitemDataItem menuItem = menuItemList.get(position);
                    myHelper.deleteRData(menuItem.getId());
                    
                    // Update cart counter in toolbar
                    if (HomeActivity.getInstance() != null) {
                        HomeActivity.getInstance().cartCounter();
                    }
                }
            }
        });
    }

    @Override
    public int getItemCount() {
        return itemList != null ? itemList.size() : 0;
    }

    public void updateList(List<ZippyCafeItem> newList) {
        this.itemList = newList;
        notifyDataSetChanged();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView imgFood, imgVegIndicator;
        CardView btnAdd, btnPlus, btnMinus;
        LinearLayout layoutQuantityCounter;
        TextView txtFoodName, txtOldPrice, txtNewPrice, txtRating, txtRestaurantName, txtQuantity;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            imgFood = itemView.findViewById(R.id.img_food);
            imgVegIndicator = itemView.findViewById(R.id.img_veg_indicator);
            btnAdd = itemView.findViewById(R.id.btn_add);
            txtFoodName = itemView.findViewById(R.id.txt_food_name);
            txtOldPrice = itemView.findViewById(R.id.txt_old_price);
            txtNewPrice = itemView.findViewById(R.id.txt_new_price);
            txtRating = itemView.findViewById(R.id.txt_rating);
            txtRestaurantName = itemView.findViewById(R.id.txt_restaurant_name);
            
            // Quantity controls
            layoutQuantityCounter = itemView.findViewById(R.id.layout_quantity_counter);
            btnPlus = itemView.findViewById(R.id.btn_plus);
            btnMinus = itemView.findViewById(R.id.btn_minus);
            txtQuantity = itemView.findViewById(R.id.txt_quantity);
        }
    }
}

package com.cscodetech.foodzippy.adepter;

import static com.cscodetech.foodzippy.utiles.SessionManager.currency;

import android.content.Context;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.model.MenuitemDataItem;
import com.cscodetech.foodzippy.model.MyAddress;
import com.cscodetech.foodzippy.model.ProductDataItem;
import com.cscodetech.foodzippy.model.RestuarantDataItem;
import com.cscodetech.foodzippy.model.Restorent;
import com.cscodetech.foodzippy.model.User;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;

public class FlashRestaurantAdapter extends RecyclerView.Adapter<FlashRestaurantAdapter.ViewHolder> {

    private static final String TAG = "FlashRestaurantAdapter";
    private Context context;
    private List<RestuarantDataItem> restaurantList;
    private RecyclerTouchListener listener;
    private SessionManager sessionManager;

    public interface RecyclerTouchListener {
        void onRestaurantClick(String rid, int position);
        void onViewItemsClick(String rid, int position);
        void onCartUpdated();
    }

    public FlashRestaurantAdapter(Context context, List<RestuarantDataItem> restaurantList, RecyclerTouchListener listener) {
        this.context = context;
        this.restaurantList = restaurantList;
        this.listener = listener;
        this.sessionManager = new SessionManager(context);
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_flash_restaurant, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        RestuarantDataItem restaurant = restaurantList.get(position);

        // Reset visibility (important for RecyclerView recycling)
        holder.itemView.setVisibility(View.VISIBLE);
        holder.itemView.getLayoutParams().height = ViewGroup.LayoutParams.WRAP_CONTENT;

        // Restaurant Name
        holder.txtTitle.setText(restaurant.getRestTitle());

        // Rating
        holder.txtStar.setText(restaurant.getRestRating());

        // Reviews count
        holder.txtReviews.setText("(61)");

        // Delivery Time
        holder.txtTime.setText(restaurant.getRestDeliverytime() + " " + context.getString(R.string.mins));

        // Offer/Price info
        if (restaurant.getCouTitle() != null && !restaurant.getCouTitle().isEmpty()) {
            holder.txtOffertitle.setText(restaurant.getCouTitle());
        } else {
            String currencySymbol = sessionManager.getStringData(currency);
            holder.txtOffertitle.setText("Items at " + currencySymbol + restaurant.getRestCostfortwo());
        }

        // Show products - this is Flash delivery, so we load products
        holder.recyclerProducts.setVisibility(View.VISIBLE);
        holder.btnViewItems.setVisibility(View.VISIBLE);
        
        // Load restaurant products
        loadRestaurantProducts(holder, restaurant.getRestId());

        // View Items button click
        holder.btnViewItems.setOnClickListener(v -> {
            if (listener != null) {
                listener.onViewItemsClick(restaurant.getRestId(), position);
            }
        });
    }

    private void loadRestaurantProducts(ViewHolder holder, String restaurantId) {
        try {
            User user = sessionManager.getUserDetails(SessionManager.user);
            MyAddress myAddress = sessionManager.getAddress();
            
            String userId = (user != null && user.getId() != null) ? user.getId() : "0";
            String latitude = (myAddress != null && myAddress.getLatMap() != null) ? myAddress.getLatMap() : "0";
            String longitude = (myAddress != null && myAddress.getLongMap() != null) ? myAddress.getLongMap() : "0";
            
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("uid", userId);
            jsonObject.put("rid", restaurantId);
            jsonObject.put("fid", "0");
            jsonObject.put("lats", latitude);
            jsonObject.put("longs", longitude);

            RequestBody bodyRequest = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
            Call<JsonObject> call = APIClient.getInterface().getRestorent(bodyRequest);

            call.enqueue(new retrofit2.Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, retrofit2.Response<JsonObject> response) {
                    try {
                        if (response.isSuccessful() && response.body() != null) {
                            Restorent restorent = new Gson().fromJson(response.body().toString(), Restorent.class);
                            if (restorent != null && restorent.getResultData() != null) {
                                List<ProductDataItem> productData = restorent.getResultData().getProductData();
                                if (productData != null && !productData.isEmpty()) {
                                    // Get menu items from categories (limit to 4-6 items, price <= 99 only)
                                    List<MenuitemDataItem> menuItems = new ArrayList<>();
                                    for (ProductDataItem category : productData) {
                                        if (category.getMenuitemData() != null) {
                                            for (MenuitemDataItem item : category.getMenuitemData()) {
                                                if (item.getPrice() <= 99) {
                                                    menuItems.add(item);
                                                    if (menuItems.size() >= 6) break;
                                                }
                                            }
                                            if (menuItems.size() >= 6) break;
                                        }
                                    }
                                    
                                    if (!menuItems.isEmpty()) {
                                        // Limit to 6 items
                                        if (menuItems.size() > 6) {
                                            menuItems = menuItems.subList(0, 6);
                                        }
                                        holder.itemView.setVisibility(View.VISIBLE);
                                        
                                        ProductHorizontalAdapter productAdapter = new ProductHorizontalAdapter(
                                            context, 
                                            menuItems, 
                                            restorent.getResultData().getRestuarantData().get(0).getRestId(),
                                            new ProductHorizontalAdapter.ProductClickListener() {
                                                @Override
                                                public void onProductClick(MenuitemDataItem product, int position) {
                                                    // Handle product click if needed
                                                }

                                                @Override
                                                public void onAddClick(MenuitemDataItem product, int position) {
                                                    // Handle add to cart
                                                    if (listener != null) {
                                                        listener.onCartUpdated();
                                                    }
                                                }

                                                @Override
                                                public void onCartUpdated() {
                                                    if (listener != null) {
                                                        listener.onCartUpdated();
                                                    }
                                                }
                                            }
                                        );
                                        
                                        holder.recyclerProducts.setLayoutManager(
                                            new LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false)
                                        );
                                        holder.recyclerProducts.setAdapter(productAdapter);
                                        holder.recyclerProducts.setVisibility(View.VISIBLE);
                                    } else {
                                        // No products <= 99, hide entire restaurant card
                                        holder.itemView.setVisibility(View.GONE);
                                        holder.itemView.getLayoutParams().height = 0;
                                    }
                                } else {
                                    holder.itemView.setVisibility(View.GONE);
                                    holder.itemView.getLayoutParams().height = 0;
                                }
                            }
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Error parsing products: " + e.getMessage());
                        holder.recyclerProducts.setVisibility(View.GONE);
                    }
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    Log.e(TAG, "Products API call failed: " + t.getMessage());
                    holder.recyclerProducts.setVisibility(View.GONE);
                }
            });
            
        } catch (Exception e) {
            Log.e(TAG, "Error creating request: " + e.getMessage());
            holder.recyclerProducts.setVisibility(View.GONE);
        }
    }

    public void appendRestaurants(List<RestuarantDataItem> newItems) {
        if (newItems == null || newItems.isEmpty()) return;
        int oldSize = restaurantList != null ? restaurantList.size() : 0;
        if (restaurantList == null) restaurantList = new ArrayList<>();
        restaurantList.addAll(newItems);
        notifyItemRangeInserted(oldSize, newItems.size());
    }

    @Override
    public int getItemCount() {
        return restaurantList != null ? restaurantList.size() : 0;
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView txtTitle;
        TextView txtStar;
        TextView txtReviews;
        TextView txtTime;
        TextView txtOffertitle;
        LinearLayout btnViewItems;
        RecyclerView recyclerProducts;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            txtTitle = itemView.findViewById(R.id.txt_title);
            txtStar = itemView.findViewById(R.id.txt_star);
            txtReviews = itemView.findViewById(R.id.txt_reviews);
            txtTime = itemView.findViewById(R.id.txt_time);
            txtOffertitle = itemView.findViewById(R.id.txt_offertitle);
            btnViewItems = itemView.findViewById(R.id.btn_view_items);
            recyclerProducts = itemView.findViewById(R.id.recycler_products);
        }
    }
}

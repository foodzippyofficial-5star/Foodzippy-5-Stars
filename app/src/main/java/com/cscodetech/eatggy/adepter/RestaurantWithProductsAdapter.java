package com.cscodetech.eatggy.adepter;

import static com.cscodetech.eatggy.utiles.SessionManager.currency;

import android.content.Context;
import android.content.Intent;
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
import com.cscodetech.eatggy.R;
import com.cscodetech.eatggy.activity.RestaurantsActivity;
import com.cscodetech.eatggy.model.MenuitemDataItem;
import com.cscodetech.eatggy.model.MyAddress;
import com.cscodetech.eatggy.model.ProductDataItem;
import com.cscodetech.eatggy.model.RestuarantDataItem;
import com.cscodetech.eatggy.model.Restorent;
import com.cscodetech.eatggy.model.User;
import com.cscodetech.eatggy.retrofit.APIClient;
import com.cscodetech.eatggy.retrofit.GetResult;
import com.cscodetech.eatggy.utiles.SessionManager;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;

public class RestaurantWithProductsAdapter extends RecyclerView.Adapter<RestaurantWithProductsAdapter.ViewHolder> {

    private static final String TAG = "RestaurantProductsAdp";
    private Context context;
    private List<RestuarantDataItem> restaurantList;
    private RecyclerTouchListener listener;
    private SessionManager sessionManager;

    public interface RecyclerTouchListener {
        void onRestaurantClick(String rid, int position);
        void onViewItemsClick(String rid, int position);
        void onCartUpdated();
    }

    public RestaurantWithProductsAdapter(Context context, List<RestuarantDataItem> restaurantList, RecyclerTouchListener listener) {
        this.context = context;
        this.restaurantList = restaurantList;
        this.listener = listener;
        this.sessionManager = new SessionManager(context);
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_restorent_new, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        RestuarantDataItem restaurant = restaurantList.get(position);

        // Restaurant Name
        holder.txtTitle.setText(restaurant.getRestTitle());

        // Rating
        holder.txtStar.setText(restaurant.getRestRating());

        // Reviews - can be calculated or shown if available
        holder.txtReviews.setText("");

        // Delivery Time
        holder.txtTime.setText(restaurant.getRestDeliverytime() + " " + context.getString(R.string.mins));

        // Offer/Price info
        if (restaurant.getCouTitle() != null && !restaurant.getCouTitle().isEmpty()) {
            holder.lvlOfferdata.setVisibility(View.VISIBLE);
            holder.txtOffertitle.setText(restaurant.getCouTitle());
        } else {
            // Show starting price
            String currencySymbol = sessionManager.getStringData(currency);
            holder.txtOffertitle.setText("Items at " + currencySymbol + " " + restaurant.getRestCostfortwo());
            holder.lvlOfferdata.setVisibility(View.VISIBLE);
        }

        // Restaurant Image
        Glide.with(context)
            .load(APIClient.baseUrl + "/" + restaurant.getRestImg())
            .placeholder(R.drawable.placeholder)
            .into(holder.imgRestaurant);

        // Set favorite icon and selected state based on model
        if (restaurant.getIsfavourite() == 1) {
            holder.imgFavorite.setImageResource(R.drawable.ic_favorite);
            holder.imgFavorite.setSelected(true);
        } else {
            holder.imgFavorite.setImageResource(R.drawable.ic_favorite_profile);
            holder.imgFavorite.setSelected(false);
        }

        // Hide products RecyclerView - showing simple restaurant list like Swiggy
        holder.recyclerProducts.setVisibility(View.GONE);
        holder.btnViewItems.setVisibility(View.GONE);

        // Favorite button click
        holder.imgFavorite.setOnClickListener(v -> {
            // Compute new state and apply immediately for instant feedback
            int newFav = (restaurant.getIsfavourite() == 1) ? 0 : 1;
            if (newFav == 1) {
                holder.imgFavorite.setImageResource(R.drawable.ic_favorite);
            } else {
                holder.imgFavorite.setImageResource(R.drawable.ic_favorite_profile);
            }
            holder.imgFavorite.setSelected(newFav == 1);
            // Call API to update favorite status (will update model on response)
            toggleFavorite(restaurant, position);
        });

        // Whole card click - navigate to restaurant detail
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onRestaurantClick(restaurant.getRestId(), position);
            }
        });
    }

    private void loadRestaurantProducts(ViewHolder holder, String restaurantId) {
        try {
            // Get user and address from session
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
                        Log.d(TAG, "API Response for rid " + restaurantId + ": " + (response.isSuccessful() ? "SUCCESS" : "FAILED"));
                        if (response.isSuccessful() && response.body() != null) {
                            Log.d(TAG, "Response body: " + response.body().toString().substring(0, Math.min(200, response.body().toString().length())));
                            Restorent restorent = new Gson().fromJson(response.body().toString(), Restorent.class);
                            if (restorent != null && restorent.getResultData() != null) {
                                List<ProductDataItem> productData = restorent.getResultData().getProductData();
                                Log.d(TAG, "ProductData size: " + (productData != null ? productData.size() : "null"));
                                if (productData != null && !productData.isEmpty()) {
                                    // Get menu items from first category
                                    List<MenuitemDataItem> menuItems = new ArrayList<>();
                                    for (ProductDataItem category : productData) {
                                        if (category.getMenuitemData() != null) {
                                            Log.d(TAG, "Category: " + category.getTitle() + ", items: " + category.getMenuitemData().size());
                                            menuItems.addAll(category.getMenuitemData());
                                            if (menuItems.size() >= 6) break; // Max 6 items
                                        }
                                    }
                                    
                                    Log.d(TAG, "Total menu items collected: " + menuItems.size());

                                    if (!menuItems.isEmpty()) {
                                        Log.d(TAG, "Creating adapter with " + menuItems.size() + " items for restaurant " + restaurantId);
                                        ProductHorizontalAdapter adapter = new ProductHorizontalAdapter(
                                                context,
                                                menuItems,
                                                restaurantId,
                                                new ProductHorizontalAdapter.ProductClickListener() {
                                                    @Override
                                                    public void onProductClick(MenuitemDataItem product, int pos) {
                                                        // Open restaurant detail
                                                        context.startActivity(new Intent(context, RestaurantsActivity.class)
                                                                .putExtra("rid", restaurantId));
                                                    }

                                                    @Override
                                                    public void onAddClick(MenuitemDataItem product, int pos) {
                                                        // Handled by bottonProductDetails now
                                                    }

                                                    @Override
                                                    public void onCartUpdated() {
                                                        // Notify parent fragment to update cart count
                                                        if (listener != null) {
                                                            listener.onCartUpdated();
                                                        }
                                                    }
                                                });
                                        holder.recyclerProducts.setAdapter(adapter);
                                        holder.recyclerProducts.setVisibility(View.VISIBLE);
                                        Log.d(TAG, "Adapter set successfully, recycler visibility: " + holder.recyclerProducts.getVisibility());
                                    } else {
                                        holder.recyclerProducts.setVisibility(View.GONE);
                                    }
                                } else {
                                    holder.recyclerProducts.setVisibility(View.GONE);
                                }
                            }
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Error parsing restaurant data: " + e.getMessage());
                        holder.recyclerProducts.setVisibility(View.GONE);
                    }
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    Log.e(TAG, "Failed to load restaurant products: " + t.getMessage());
                    holder.recyclerProducts.setVisibility(View.GONE);
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "Error creating request: " + e.getMessage());
            holder.recyclerProducts.setVisibility(View.GONE);
        }
    }

    private void toggleFavorite(RestuarantDataItem restaurant, int position) {
        try {
            User user = sessionManager.getUserDetails(SessionManager.user);
            String userId = (user != null && user.getId() != null) ? user.getId() : "0";
            
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("uid", userId);
            jsonObject.put("rid", restaurant.getRestId());

            RequestBody bodyRequest = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
            Call<JsonObject> call = APIClient.getInterface().getRestorentFavrit(bodyRequest);
            
            call.enqueue(new retrofit2.Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, retrofit2.Response<JsonObject> response) {
                    try {
                        if (response.isSuccessful() && response.body() != null) {
                            Log.d(TAG, "Favorite API Response: " + response.body().toString());
                            // Update the favorite status in the local model
                            if (restaurant.getIsfavourite() == 1) {
                                restaurant.setIsfavourite(0);
                            } else {
                                restaurant.setIsfavourite(1);
                            }
                            // Notify adapter to refresh the item
                            notifyItemChanged(position);
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Error parsing favorite response: " + e.getMessage());
                    }
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    Log.e(TAG, "Favorite API call failed: " + t.getMessage());
                    // Revert the icon on failure
                    notifyItemChanged(position);
                }
            });
            
        } catch (Exception e) {
            Log.e(TAG, "Error toggling favorite: " + e.getMessage());
        }
    }

    public void updateList(List<RestuarantDataItem> newList) {
        this.restaurantList = newList;
        notifyDataSetChanged();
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
        LinearLayout lvlOfferdata;
        LinearLayout btnViewItems;
        RecyclerView recyclerProducts;
        TextView txtAdTag;
        ImageView imgFavorite;
        ImageView imgRestaurant;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            txtTitle = itemView.findViewById(R.id.txt_title);
            txtStar = itemView.findViewById(R.id.txt_star);
            txtReviews = itemView.findViewById(R.id.txt_reviews);
            txtTime = itemView.findViewById(R.id.txt_time);
            txtOffertitle = itemView.findViewById(R.id.txt_offertitle);
            lvlOfferdata = itemView.findViewById(R.id.lvl_offerdata);
            btnViewItems = itemView.findViewById(R.id.btn_view_items);
            recyclerProducts = itemView.findViewById(R.id.recycler_products);
            txtAdTag = itemView.findViewById(R.id.txt_ad_tag);
            imgFavorite = itemView.findViewById(R.id.img_favorite);
            imgRestaurant = itemView.findViewById(R.id.img_restorent);
        }
    }
}

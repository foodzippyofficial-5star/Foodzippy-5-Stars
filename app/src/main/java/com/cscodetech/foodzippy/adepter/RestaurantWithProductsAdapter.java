package com.cscodetech.foodzippy.adepter;

import static com.cscodetech.foodzippy.utiles.SessionManager.currency;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.activity.RestaurantsActivity;
import com.cscodetech.foodzippy.model.MenuitemDataItem;
import com.cscodetech.foodzippy.model.MyAddress;
import com.cscodetech.foodzippy.model.ProductDataItem;
import com.cscodetech.foodzippy.model.RestuarantDataItem;
import com.cscodetech.foodzippy.model.Restorent;
import com.cscodetech.foodzippy.model.User;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.retrofit.GetResult;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;

public class RestaurantWithProductsAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final String TAG = "RestaurantProductsAdp";
    private static final int VIEW_TYPE_RESTAURANT = 0;
    private static final int VIEW_TYPE_BANNER = 1;
    private static final int BANNER_INTERVAL = 15;

    private Context context;
    private List<RestuarantDataItem> restaurantList;
    private RecyclerTouchListener listener;
    private SessionManager sessionManager;
    private String bannerUrl = null;
    private final Handler sliderHandler = new Handler(Looper.getMainLooper());
    private static final long IMAGE_SLIDE_INTERVAL_MS = 2200L;

    public interface RecyclerTouchListener {
        void onRestaurantClick(String rid, int position, int isPreorder);
        void onViewItemsClick(String rid, int position);
        void onCartUpdated();
    }

    public RestaurantWithProductsAdapter(Context context, List<RestuarantDataItem> restaurantList, RecyclerTouchListener listener) {
        this.context = context;
        this.restaurantList = restaurantList;
        this.listener = listener;
        this.sessionManager = new SessionManager(context);
    }

    public void setBannerUrl(String url) {
        this.bannerUrl = url;
        notifyDataSetChanged();
    }

    private boolean isBannerPosition(int pos) {
        return !TextUtils.isEmpty(bannerUrl) && pos % (BANNER_INTERVAL + 1) == BANNER_INTERVAL;
    }

    private int restaurantIndexForPosition(int pos) {
        return pos - pos / (BANNER_INTERVAL + 1);
    }

    @Override
    public int getItemViewType(int position) {
        return isBannerPosition(position) ? VIEW_TYPE_BANNER : VIEW_TYPE_RESTAURANT;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == VIEW_TYPE_BANNER) {
            View view = LayoutInflater.from(context).inflate(R.layout.item_ads_banner, parent, false);
            return new BannerViewHolder(view);
        }
        View view = LayoutInflater.from(context).inflate(R.layout.item_restorent_new, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        if (holder instanceof BannerViewHolder) {
            if (!TextUtils.isEmpty(bannerUrl) && canStartGlideRequest()) {
                Glide.with(((BannerViewHolder) holder).imgBanner)
                        .load(bannerUrl)
                        .placeholder(R.drawable.placeholder)
                        .into(((BannerViewHolder) holder).imgBanner);
            }
            return;
        }
        int restaurantIndex = restaurantIndexForPosition(position);
        if (restaurantList == null || restaurantIndex < 0 || restaurantIndex >= restaurantList.size()) return;
        ViewHolder vh = (ViewHolder) holder;
        RestuarantDataItem restaurant = restaurantList.get(restaurantIndex);
        vh.boundRestaurantId = restaurant.getRestId();

        vh.txtTitle.setText(restaurant.getRestTitle());
        vh.txtLocation.setText(buildLocationText(restaurant));
        vh.txtStar.setText(restaurant.getRestRating());
        vh.txtReviews.setText("");
        vh.txtTime.setText(restaurant.getRestDeliverytime() + " " + context.getString(R.string.mins));

        if (vh.txtOffertitle != null) {
            vh.txtOffertitle.setVisibility(View.GONE);
        }

        bindDiscountBadges(vh, restaurant);
        stopImageSlider(vh);
        startImageSlider(vh, restaurant);

        if (restaurant.getIsfavourite() == 1) {
            vh.imgFavorite.setImageResource(R.drawable.ic_favorite);
            vh.imgFavorite.setSelected(true);
        } else {
            vh.imgFavorite.setImageResource(R.drawable.ic_favorite_profile);
            vh.imgFavorite.setSelected(false);
        }

        vh.recyclerProducts.setVisibility(View.GONE);
        vh.btnViewItems.setVisibility(View.GONE);

        vh.imgFavorite.setOnClickListener(v -> {
            int newFav = (restaurant.getIsfavourite() == 1) ? 0 : 1;
            if (newFav == 1) {
                vh.imgFavorite.setImageResource(R.drawable.ic_favorite);
            } else {
                vh.imgFavorite.setImageResource(R.drawable.ic_favorite_profile);
            }
            vh.imgFavorite.setSelected(newFav == 1);
            toggleFavorite(restaurant, restaurantIndex);
        });

        vh.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onRestaurantClick(restaurant.getRestId(), restaurantIndex, restaurant.getIsPreorder());
            }
        });
    }

    @Override
    public void onViewRecycled(@NonNull RecyclerView.ViewHolder holder) {
        if (holder instanceof ViewHolder) {
            stopImageSlider((ViewHolder) holder);
        }
        super.onViewRecycled(holder);
    }

    private void startImageSlider(@NonNull ViewHolder holder, @NonNull RestuarantDataItem restaurant) {
        List<String> imagePaths = restaurant.getAllRestaurantImages();
        if (imagePaths == null || imagePaths.isEmpty()) {
            if (canStartGlideRequest()) {
                Glide.with(holder.imgRestaurant)
                    .load(R.drawable.placeholder)
                    .into(holder.imgRestaurant);
            }
            return;
        }

        holder.imageSliderPaths = imagePaths;
        holder.imageSliderIndex = 0;
        setSliderImage(holder, 0, false);

        if (imagePaths.size() <= 1) {
            return;
        }

        holder.imageSliderRunnable = new Runnable() {
            @Override
            public void run() {
                int adapterPosition = holder.getAdapterPosition();
                if (adapterPosition == RecyclerView.NO_POSITION) {
                    return;
                }
                RestuarantDataItem currentItem = restaurantList.get(adapterPosition);
                if (holder.boundRestaurantId == null || currentItem == null || currentItem.getRestId() == null
                        || !TextUtils.equals(holder.boundRestaurantId, currentItem.getRestId())) {
                    return;
                }
                if (holder.imageSliderPaths == null || holder.imageSliderPaths.size() <= 1) {
                    return;
                }
                if (!canStartGlideRequest()) {
                    return;
                }

                holder.imageSliderIndex = (holder.imageSliderIndex + 1) % holder.imageSliderPaths.size();
                setSliderImage(holder, holder.imageSliderIndex, true);
                sliderHandler.postDelayed(this, IMAGE_SLIDE_INTERVAL_MS);
            }
        };
        sliderHandler.postDelayed(holder.imageSliderRunnable, IMAGE_SLIDE_INTERVAL_MS);
    }

    private void stopImageSlider(@NonNull ViewHolder holder) {
        if (holder.imageSliderRunnable != null) {
            sliderHandler.removeCallbacks(holder.imageSliderRunnable);
            holder.imageSliderRunnable = null;
        }
        holder.imageSliderPaths = null;
        holder.imageSliderIndex = 0;
    }

    private void setSliderImage(@NonNull ViewHolder holder, int index, boolean withSlideAnimation) {
        if (holder.imageSliderPaths == null || holder.imageSliderPaths.isEmpty()) {
            return;
        }
        String path = holder.imageSliderPaths.get(index);

        if (withSlideAnimation) {
            float startX = holder.imgRestaurant.getWidth() > 0 ? holder.imgRestaurant.getWidth() : 120f;
            holder.imgRestaurant.animate().cancel();
            holder.imgRestaurant.setTranslationX(startX);
            holder.imgRestaurant.setAlpha(0.9f);
        }

        if (!canStartGlideRequest()) {
            return;
        }

        Glide.with(holder.imgRestaurant)
            .load(APIClient.baseUrl + "/" + path)
            .placeholder(R.drawable.placeholder)
            .into(holder.imgRestaurant);

        if (withSlideAnimation) {
            holder.imgRestaurant.animate()
                .translationX(0f)
                .alpha(1f)
                .setDuration(420)
                .setInterpolator(new DecelerateInterpolator())
                .start();
        }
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

    public void appendRestaurants(List<RestuarantDataItem> newItems) {
        if (newItems == null || newItems.isEmpty()) return;
        if (restaurantList == null) restaurantList = new ArrayList<>();
        restaurantList.addAll(newItems);
        notifyDataSetChanged();
    }

    @Override
    public void onDetachedFromRecyclerView(@NonNull RecyclerView recyclerView) {
        sliderHandler.removeCallbacksAndMessages(null);
        super.onDetachedFromRecyclerView(recyclerView);
    }

    private boolean canStartGlideRequest() {
        if (!(context instanceof Activity)) {
            return true;
        }
        Activity activity = (Activity) context;
        return !activity.isFinishing() && !activity.isDestroyed();
    }

    @Override
    public int getItemCount() {
        int n = restaurantList != null ? restaurantList.size() : 0;
        return TextUtils.isEmpty(bannerUrl) ? n : n + n / BANNER_INTERVAL;
    }

    static class BannerViewHolder extends RecyclerView.ViewHolder {
        ImageView imgBanner;
        BannerViewHolder(@NonNull View itemView) {
            super(itemView);
            imgBanner = itemView.findViewById(R.id.img_banner);
        }
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView txtTitle;
        TextView txtLocation;
        TextView txtStar;
        TextView txtReviews;
        TextView txtTime;
        TextView txtOffertitle;
        TextView txtDiscountBottom;
        LinearLayout lvlOfferdata;
        LinearLayout lvlDiscountBottom;
        LinearLayout btnViewItems;
        RecyclerView recyclerProducts;
        TextView txtAdTag;
        ImageView imgFavorite;
        ImageView imgRestaurant;
        Runnable imageSliderRunnable;
        List<String> imageSliderPaths;
        int imageSliderIndex;
        String boundRestaurantId;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            txtTitle = itemView.findViewById(R.id.txt_title);
            txtLocation = itemView.findViewById(R.id.txt_location);
            txtStar = itemView.findViewById(R.id.txt_star);
            txtReviews = itemView.findViewById(R.id.txt_reviews);
            txtTime = itemView.findViewById(R.id.txt_time);
            txtOffertitle = itemView.findViewById(R.id.txt_offertitle);
            lvlOfferdata = itemView.findViewById(R.id.lvl_offerdata);
            lvlDiscountBottom = itemView.findViewById(R.id.lvl_discount_bottom);
            txtDiscountBottom = itemView.findViewById(R.id.txt_discount_bottom);
            btnViewItems = itemView.findViewById(R.id.btn_view_items);
            recyclerProducts = itemView.findViewById(R.id.recycler_products);
            txtAdTag = itemView.findViewById(R.id.txt_ad_tag);
            imgFavorite = itemView.findViewById(R.id.img_favorite);
            imgRestaurant = itemView.findViewById(R.id.img_restorent);
        }
    }

    private void bindDiscountBadges(ViewHolder holder, RestuarantDataItem restaurant) {
        String discountText = getDiscountPercentText(restaurant);
        if (TextUtils.isEmpty(discountText)) {
            if (holder.lvlDiscountBottom != null) {
                holder.lvlDiscountBottom.setVisibility(View.GONE);
            }
            if (holder.lvlOfferdata != null) {
                holder.lvlOfferdata.setVisibility(View.GONE);
            }
            return;
        }

        if (holder.txtDiscountBottom != null) {
            holder.txtDiscountBottom.setText(discountText);
        }
        if (holder.lvlDiscountBottom != null) {
            holder.lvlDiscountBottom.setVisibility(View.VISIBLE);
        }
        if (holder.lvlOfferdata != null) {
            holder.lvlOfferdata.setVisibility(View.VISIBLE);
        }
    }

    private String getDiscountPercentText(RestuarantDataItem restaurant) {
        if (restaurant == null) {
            return null;
        }

        String[] candidates = new String[]{restaurant.getCouTitle(), restaurant.getCouSubtitle()};
        for (String raw : candidates) {
            String percentValue = extractPercentValue(raw);
            if (!TextUtils.isEmpty(percentValue)) {
                return percentValue + "% off";
            }
        }

        return null;
    }

    private String extractPercentValue(String raw) {
        if (raw == null) {
            return null;
        }

        Matcher matcher = Pattern.compile("(\\d{1,3})\\s*%")
            .matcher(raw);
        if (!matcher.find()) {
            return null;
        }

        try {
            int percent = Integer.parseInt(matcher.group(1));
            if (percent <= 0) {
                return null;
            }
            return String.valueOf(percent);
        } catch (Exception e) {
            return null;
        }
    }

    private String buildLocationText(RestuarantDataItem restaurant) {
        if (restaurant == null) {
            return "";
        }

        String address = restaurant.getRestFullAddress();
        if (TextUtils.isEmpty(address)) {
            address = restaurant.getRestLandmark();
        }

        if (TextUtils.isEmpty(address)) {
            address = "";
        }

        String distance = restaurant.getRestDistance();
        if (TextUtils.isEmpty(distance)) {
            return address;
        }

        String distanceText = distance.trim();
        if (!distanceText.toLowerCase().endsWith("km")) {
            distanceText = distanceText + " km";
        }

        if (TextUtils.isEmpty(address)) {
            return distanceText;
        }

        return address.trim() + " • " + distanceText;
    }
}

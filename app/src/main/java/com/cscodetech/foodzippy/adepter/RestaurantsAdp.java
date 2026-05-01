package com.cscodetech.foodzippy.adepter;

import static com.cscodetech.foodzippy.utiles.SessionManager.currency;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.databinding.ItemRestorentBinding; // Generated ViewBinding class
import com.cscodetech.foodzippy.model.RestuarantDataItem;
import com.cscodetech.foodzippy.model.RestResponse;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import org.json.JSONObject;

import java.util.List;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class RestaurantsAdp extends RecyclerView.Adapter<RestaurantsAdp.MyViewHolder> {
    private Context mContext;
    private List<RestuarantDataItem> categoryList;
    private RecyclerTouchListener listener;
    private FavoriteChangeListener favoriteChangeListener;
    SessionManager sessionManager;

    public interface RecyclerTouchListener {
        public void onRestaurantsItem(String rid, int position);
    }
    
    public interface FavoriteChangeListener {
        void onFavoriteChanged();
    }

    public class MyViewHolder extends RecyclerView.ViewHolder {
        private final ItemRestorentBinding binding; // ViewBinding instance

        public MyViewHolder(ItemRestorentBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }

    public RestaurantsAdp(Context mContext, List<RestuarantDataItem> categoryList, final RecyclerTouchListener listener) {
        this.mContext = mContext;
        this.categoryList = categoryList;
        this.listener = listener;
        sessionManager = new SessionManager(mContext);
    }
    
    public void setFavoriteChangeListener(FavoriteChangeListener listener) {
        this.favoriteChangeListener = listener;
    }

    @Override
    public MyViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        ItemRestorentBinding binding = ItemRestorentBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new MyViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(final MyViewHolder holder, int position) {
        RestuarantDataItem item = categoryList.get(position);
        
        // Add logging for debugging
        android.util.Log.d("RestaurantsAdp", "Binding item at position " + position + 
                " - ID: " + item.getRestId() + 
                ", Name: " + item.getRestTitle() + 
                ", IsFavorite: " + item.getIsfavourite());
        
        holder.binding.txtTitle.setText(item.getRestTitle());
        holder.binding.txtStar.setText(item.getRestRating());
        holder.binding.txtSdesc.setText(item.getRestSdesc());

        holder.binding.txtLocation.setText(buildLocationText(item));
        holder.binding.txtTime.setText(item.getRestDeliverytime() + " " + mContext.getResources().getString(R.string.mins));
        holder.binding.txtPrice.setText(sessionManager.getStringData(currency) + " " + item.getRestCostfortwo() + " " + mContext.getResources().getString(R.string.fortwo));

        Glide.with(mContext).load(APIClient.baseUrl + "/" + item.getRestImg()).thumbnail(Glide.with(mContext).load(R.drawable.animationbg)).into(holder.binding.imageView);

        // Set favorite icon based on current status
        updateFavoriteIcon(holder.binding.imgFavorite, item.getIsfavourite());
        
        // Handle favorite icon click
        holder.binding.imgFavorite.setOnClickListener(v -> {
            int currentPosition = holder.getAdapterPosition();
            if (currentPosition != RecyclerView.NO_POSITION) {
                RestuarantDataItem clickedItem = categoryList.get(currentPosition);
                toggleFavorite(clickedItem, holder.binding.imgFavorite, currentPosition);
            }
        });

        holder.binding.lvlItmeclik.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int currentPosition = holder.getAdapterPosition();
                if (currentPosition != RecyclerView.NO_POSITION && listener != null) {
                    RestuarantDataItem clickedItem = categoryList.get(currentPosition);
                    listener.onRestaurantsItem(clickedItem.getRestId(), currentPosition);
                }
            }
        });
        if (item.getCouTitle() != null && !item.getCouTitle().isEmpty()) {
            holder.binding.lvlOfferdata.setVisibility(View.VISIBLE);
            holder.binding.txtOffertitle.setVisibility(View.VISIBLE);
            holder.binding.txtOffers.setText("" + item.getCouSubtitle());
            holder.binding.txtOffertitle.setText("" + item.getCouTitle());
        } else {
            holder.binding.lvlOfferdata.setVisibility(View.GONE);
            holder.binding.txtOffertitle.setVisibility(View.GONE);
        }
    }

    private String buildLocationText(RestuarantDataItem item) {
        if (item == null) {
            return "";
        }

        String address = item.getRestFullAddress();
        if (address == null || address.trim().isEmpty()) {
            address = item.getRestLandmark();
        }

        String distance = item.getRestDistance();

        StringBuilder locationText = new StringBuilder();
        if (address != null && !address.trim().isEmpty()) {
            locationText.append(address.trim());
        }

        if (distance != null && !distance.trim().isEmpty()) {
            if (locationText.length() > 0) {
                locationText.append(" • ");
            }
            locationText.append(distance.trim());
            if (!distance.trim().toLowerCase().endsWith("km")) {
                locationText.append(" km");
            }
        }

        return locationText.toString();
    }

    private void updateFavoriteIcon(ImageView imgFavorite, int isFavourite) {
        if (isFavourite == 1) {
            imgFavorite.setImageResource(R.drawable.ic_favorite);
            try {
                imgFavorite.setColorFilter(android.graphics.Color.parseColor("#E23744"));
            } catch (Exception e) {
                imgFavorite.setColorFilter(android.graphics.Color.RED);
            }
        } else {
            imgFavorite.setImageResource(R.drawable.ic_favorite_border);
            try {
                imgFavorite.setColorFilter(android.graphics.Color.parseColor("#888888"));
            } catch (Exception e) {
                imgFavorite.setColorFilter(android.graphics.Color.DKGRAY);
            }
        }
    }

    private void toggleFavorite(RestuarantDataItem item, ImageView imgFavorite, int position) {
        try {
            String uid = "0";
            if (sessionManager.getUserDetails(SessionManager.user) != null) {
                uid = sessionManager.getUserDetails(SessionManager.user).getId();
            }

            JSONObject jsonObject = new JSONObject();
            jsonObject.put("uid", uid);
            jsonObject.put("rid", item.getRestId());

            RequestBody bodyRequest = RequestBody.create(
                    MediaType.parse("application/json"),
                    jsonObject.toString()
            );

            Call<JsonObject> call = APIClient.getInterface().getRestorentFavrit(bodyRequest);
            call.enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    if (response.isSuccessful() && response.body() != null) {
                        try {
                            Gson gson = new Gson();
                            RestResponse restResponse = gson.fromJson(response.body(), RestResponse.class);

                            if (restResponse != null && "true".equalsIgnoreCase(restResponse.getResult())) {
                                // Toggle the favorite status
                                int currentStatus = item.getIsfavourite();
                                if (currentStatus == 1) {
                                    item.setIsfavourite(0);
                                    android.widget.Toast.makeText(mContext, "Removed from favorites", android.widget.Toast.LENGTH_SHORT).show();
                                } else {
                                    item.setIsfavourite(1);
                                    android.widget.Toast.makeText(mContext, "Added to favorites", android.widget.Toast.LENGTH_SHORT).show();
                                }
                                updateFavoriteIcon(imgFavorite, item.getIsfavourite());
                                notifyItemChanged(position);
                                
                                // Notify listener to refresh the list
                                if (favoriteChangeListener != null) {
                                    favoriteChangeListener.onFavoriteChanged();
                                }
                            }
                        } catch (Exception e) {
                            android.widget.Toast.makeText(mContext, "Error updating favorite", android.widget.Toast.LENGTH_SHORT).show();
                        }
                    }
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    android.widget.Toast.makeText(mContext, "Network error", android.widget.Toast.LENGTH_SHORT).show();
                }
            });

        } catch (Exception e) {
            android.widget.Toast.makeText(mContext, "Error: " + e.getMessage(), android.widget.Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public int getItemCount() {
        int count = categoryList != null ? categoryList.size() : 0;
        android.util.Log.d("RestaurantsAdp", "getItemCount() returning: " + count);
        return count;
    }
}
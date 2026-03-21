package com.cscodetech.foodzippy.activity;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;

import androidx.recyclerview.widget.LinearLayoutManager;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.adepter.RestaurantsAdp;
import com.cscodetech.foodzippy.databinding.ActivityFavouritesBinding;
import com.cscodetech.foodzippy.model.FavouriteResponse;
import com.cscodetech.foodzippy.model.MyAddress;
import com.cscodetech.foodzippy.model.RestuarantDataItem;
import com.cscodetech.foodzippy.model.User;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.retrofit.GetResult;
import com.facebook.shimmer.ShimmerFrameLayout;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;

public class FavouritesActivity extends BaseActivity implements GetResult.MyListener, RestaurantsAdp.RecyclerTouchListener {

    private static final String TAG = "FavouritesActivity";
    private ActivityFavouritesBinding binding;
    private SessionManager sessionManager;
    // shimmer container will replace the old CustPrograssbar
    private ShimmerFrameLayout shimmerFavouritesContainer;
    private User user;
    private MyAddress myAddress;
    private RestaurantsAdp restaurantsAdp;
    private List<RestuarantDataItem> favouritesList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityFavouritesBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        sessionManager = new SessionManager(this);
        // shimmer will be referenced via binding
        shimmerFavouritesContainer = binding.shimmerFavouritesContainer;
        user = sessionManager.getUserDetails("");
        myAddress = sessionManager.getAddress();

        binding.imgBack.setOnClickListener(v -> finish());

        // Setup RecyclerView
        binding.recyclerFavourites.setLayoutManager(new LinearLayoutManager(this));
        restaurantsAdp = new RestaurantsAdp(this, favouritesList, this);
        
        // Set favorite change listener to refresh the list when favorite is toggled
        restaurantsAdp.setFavoriteChangeListener(new RestaurantsAdp.FavoriteChangeListener() {
            @Override
            public void onFavoriteChanged() {
                // Refresh favorites list after a small delay
                new android.os.Handler().postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        getFavourites();
                    }
                }, 500);
            }
        });
        
        binding.recyclerFavourites.setAdapter(restaurantsAdp);

        // Load favourites
        getFavourites();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Refresh favourites when coming back to this screen
        getFavourites();
    }

    private void getFavourites() {
        // start shimmer and hide content while loading
        if (binding.shimmerFavouritesContainer != null) {
            binding.shimmerFavouritesContainer.startShimmer();
            binding.shimmerFavouritesContainer.setVisibility(View.VISIBLE);
        }
        binding.recyclerFavourites.setVisibility(View.GONE);
        binding.lvlNotfound.setVisibility(View.GONE);
        try {
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("uid", user.getId());
            
            // Static latitude and longitude
            jsonObject.put("lats", "26.9124");
            jsonObject.put("longs", "75.7873");
            
            Log.d(TAG, "Favourites API Request: " + jsonObject.toString());
            
            RequestBody bodyRequest = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
            Call<JsonObject> call = APIClient.getInterface().getFavrits(bodyRequest);
            GetResult getResult = new GetResult();
            getResult.setMyListener(this);
            getResult.callForLogin(call, "1");
        } catch (Exception e) {
            Log.e(TAG, "Error creating API request: " + e.getMessage(), e);
            // stop shimmer and show empty state
            if (binding.shimmerFavouritesContainer != null) {
                binding.shimmerFavouritesContainer.stopShimmer();
                binding.shimmerFavouritesContainer.setVisibility(View.GONE);
            }
            showEmptyState();
        }
    }

    @Override
    public void callback(JsonObject result, String callNo) {
        try {
            // stop shimmer when response received
            if (binding.shimmerFavouritesContainer != null) {
                binding.shimmerFavouritesContainer.stopShimmer();
                binding.shimmerFavouritesContainer.setVisibility(View.GONE);
            }
            if (callNo.equalsIgnoreCase("1")) {
                Log.d(TAG, "========== FAVOURITES API RESPONSE START ==========");
                Log.d(TAG, "Raw Response: " + result.toString());
                
                Gson gson = new Gson();
                FavouriteResponse favouriteResponse = gson.fromJson(result.toString(), FavouriteResponse.class);
                
                Log.d(TAG, "Parsed Response - Result: " + (favouriteResponse != null ? favouriteResponse.getResult() : "null"));
                Log.d(TAG, "Parsed Response - Message: " + (favouriteResponse != null ? favouriteResponse.getResponseMsg() : "null"));
                
                if (favouriteResponse != null && favouriteResponse.getResult() != null 
                        && favouriteResponse.getResult().equalsIgnoreCase("true")) {
                    
                    List<RestuarantDataItem> restaurants = favouriteResponse.getRestuarantData();
                    
                    Log.d(TAG, "Restaurants list is null? " + (restaurants == null));
                    Log.d(TAG, "Restaurants count: " + (restaurants != null ? restaurants.size() : 0));
                    
                    if (restaurants != null && !restaurants.isEmpty()) {
                        Log.d(TAG, "Processing " + restaurants.size() + " favourite restaurants");
                        
                        // Log each restaurant details with ALL fields
                        for (int i = 0; i < restaurants.size(); i++) {
                            RestuarantDataItem rest = restaurants.get(i);
                            Log.d(TAG, "========================================");
                            Log.d(TAG, "Restaurant [" + i + "]:");
                            Log.d(TAG, "  rest_id: " + rest.getRestId());
                            Log.d(TAG, "  rest_title: " + rest.getRestTitle());
                            Log.d(TAG, "  rest_img: " + rest.getRestImg());
                            Log.d(TAG, "  rest_rating: " + rest.getRestRating());
                            Log.d(TAG, "  rest_deliverytime: " + rest.getRestDeliverytime());
                            Log.d(TAG, "  rest_costfortwo: " + rest.getRestCostfortwo());
                            Log.d(TAG, "  rest_full_address: " + rest.getRestFullAddress());
                            Log.d(TAG, "  IS_FAVOURITE: " + rest.getIsfavourite());
                            Log.d(TAG, "========================================");
                        }
                        
                        Log.d(TAG, "Current favouritesList size before clear: " + favouritesList.size());
                        favouritesList.clear();
                        Log.d(TAG, "favouritesList cleared, size: " + favouritesList.size());
                        favouritesList.addAll(restaurants);
                        Log.d(TAG, "Added restaurants to list, new size: " + favouritesList.size());
                        
                        Log.d(TAG, "Calling notifyDataSetChanged on adapter");
                        restaurantsAdp.notifyDataSetChanged();
                        
                        // Show RecyclerView, hide empty state
                        binding.recyclerFavourites.setVisibility(View.VISIBLE);
                        binding.lvlNotfound.setVisibility(View.GONE);
                        
                        Log.d(TAG, "RecyclerView visibility set to VISIBLE");
                        Log.d(TAG, "========== FAVOURITES DISPLAY SUCCESS ==========");
                    } else {
                        Log.d(TAG, "No favourites found - restaurants list is null or empty");
                        showEmptyState();
                        Log.d(TAG, "========== FAVOURITES EMPTY ==========");
                    }
                } else {
                    String errorMsg = favouriteResponse != null ? favouriteResponse.getResponseMsg() : "Unknown error";
                    Log.e(TAG, "API returned error or false result: " + errorMsg);
                    showEmptyState();
                    Log.d(TAG, "========== FAVOURITES API ERROR ==========");
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "========== FAVOURITES PARSING ERROR ==========");
            Log.e(TAG, "Error parsing favourites response: " + e.getMessage(), e);
            e.printStackTrace();
            showEmptyState();
        }
    }
    
    private void showEmptyState() {
        // ensure shimmer is stopped
        if (binding.shimmerFavouritesContainer != null) {
            binding.shimmerFavouritesContainer.stopShimmer();
            binding.shimmerFavouritesContainer.setVisibility(View.GONE);
        }
        binding.recyclerFavourites.setVisibility(View.GONE);
        binding.lvlNotfound.setVisibility(View.VISIBLE);
    }

    @Override
    public void onRestaurantsItem(String rid, int position) {
        // Handle restaurant click - open restaurant details
        Log.d(TAG, "Restaurant clicked: " + rid);
        Intent intent = new Intent(this, RestaurantsActivity.class);
        intent.putExtra("rid", rid);
        startActivity(intent);
    }
}

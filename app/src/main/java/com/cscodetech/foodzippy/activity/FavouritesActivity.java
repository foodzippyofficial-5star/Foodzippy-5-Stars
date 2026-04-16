package com.cscodetech.foodzippy.activity;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.PopupMenu;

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
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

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
    private final List<RestuarantDataItem> allFavouritesList = new ArrayList<>();

    private static final int FILTER_ALL = 0;
    private static final int FILTER_VEG = 1;
    private static final int FILTER_NON_VEG = 2;
    private static final int FILTER_TOP_RATED = 3;

    private static final int SORT_DEFAULT = 0;
    private static final int SORT_RATING_DESC = 1;
    private static final int SORT_DELIVERY_ASC = 2;
    private static final int SORT_COST_ASC = 3;
    private static final int SORT_COST_DESC = 4;

    private int selectedFilter = FILTER_ALL;
    private int selectedSort = SORT_DEFAULT;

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
        setupFilterSortActions();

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

    private void setupFilterSortActions() {
        if (binding.btnFilter != null) {
            binding.btnFilter.setOnClickListener(this::showFilterMenu);
        }
        if (binding.btnSort != null) {
            binding.btnSort.setOnClickListener(this::showSortMenu);
        }
        updateFilterSortLabels();
    }

    private void showFilterMenu(View anchor) {
        PopupMenu popupMenu = new PopupMenu(this, anchor);
        popupMenu.getMenu().add(0, FILTER_ALL, 0, "All");
        popupMenu.getMenu().add(0, FILTER_VEG, 1, "Veg Only");
        popupMenu.getMenu().add(0, FILTER_NON_VEG, 2, "Non-Veg Only");
        popupMenu.getMenu().add(0, FILTER_TOP_RATED, 3, "Top Rated (4.0+)");

        popupMenu.setOnMenuItemClickListener(item -> {
            selectedFilter = item.getItemId();
            applyFiltersAndSorting();
            updateFilterSortLabels();
            return true;
        });

        popupMenu.show();
    }

    private void showSortMenu(View anchor) {
        PopupMenu popupMenu = new PopupMenu(this, anchor);
        popupMenu.getMenu().add(0, SORT_DEFAULT, 0, "Default");
        popupMenu.getMenu().add(0, SORT_RATING_DESC, 1, "Rating: High to Low");
        popupMenu.getMenu().add(0, SORT_DELIVERY_ASC, 2, "Delivery Time: Fastest");
        popupMenu.getMenu().add(0, SORT_COST_ASC, 3, "Cost for Two: Low to High");
        popupMenu.getMenu().add(0, SORT_COST_DESC, 4, "Cost for Two: High to Low");

        popupMenu.setOnMenuItemClickListener(item -> {
            selectedSort = item.getItemId();
            applyFiltersAndSorting();
            updateFilterSortLabels();
            return true;
        });

        popupMenu.show();
    }

    private void updateFilterSortLabels() {
        if (binding.btnFilter != null) {
            String filterLabel;
            switch (selectedFilter) {
                case FILTER_VEG:
                    filterLabel = "Filter: Veg";
                    break;
                case FILTER_NON_VEG:
                    filterLabel = "Filter: Non-Veg";
                    break;
                case FILTER_TOP_RATED:
                    filterLabel = "Filter: Top Rated";
                    break;
                default:
                    filterLabel = "Filter";
                    break;
            }
            binding.btnFilter.setText(filterLabel);
        }

        if (binding.btnSort != null) {
            String sortLabel;
            switch (selectedSort) {
                case SORT_RATING_DESC:
                    sortLabel = "Sort: Rating";
                    break;
                case SORT_DELIVERY_ASC:
                    sortLabel = "Sort: Fastest";
                    break;
                case SORT_COST_ASC:
                    sortLabel = "Sort: Cost ↑";
                    break;
                case SORT_COST_DESC:
                    sortLabel = "Sort: Cost ↓";
                    break;
                default:
                    sortLabel = "Sort By ▼";
                    break;
            }
            binding.btnSort.setText(sortLabel);
        }
    }

    private void applyFiltersAndSorting() {
        List<RestuarantDataItem> filtered = new ArrayList<>();

        for (RestuarantDataItem item : allFavouritesList) {
            if (item == null) {
                continue;
            }

            if (selectedFilter == FILTER_VEG && item.getRestIsVeg() != 1) {
                continue;
            }
            if (selectedFilter == FILTER_NON_VEG && item.getRestIsVeg() == 1) {
                continue;
            }
            if (selectedFilter == FILTER_TOP_RATED && parseDouble(item.getRestRating(), 0.0) < 4.0) {
                continue;
            }

            filtered.add(item);
        }

        sortList(filtered);

        favouritesList.clear();
        favouritesList.addAll(filtered);
        restaurantsAdp.notifyDataSetChanged();

        if (favouritesList.isEmpty()) {
            // Keep source list intact so changing filter back to "All" restores items.
            binding.recyclerFavourites.setVisibility(View.GONE);
            binding.lvlNotfound.setVisibility(View.VISIBLE);
        } else {
            binding.recyclerFavourites.setVisibility(View.VISIBLE);
            binding.lvlNotfound.setVisibility(View.GONE);
        }
    }

    private void sortList(List<RestuarantDataItem> list) {
        Comparator<RestuarantDataItem> comparator;

        switch (selectedSort) {
            case SORT_RATING_DESC:
                comparator = (a, b) -> Double.compare(parseDouble(b.getRestRating(), 0.0), parseDouble(a.getRestRating(), 0.0));
                break;
            case SORT_DELIVERY_ASC:
                comparator = (a, b) -> Integer.compare(parseMinutes(a.getRestDeliverytime()), parseMinutes(b.getRestDeliverytime()));
                break;
            case SORT_COST_ASC:
                comparator = (a, b) -> Double.compare(parseDouble(a.getRestCostfortwo(), Double.MAX_VALUE), parseDouble(b.getRestCostfortwo(), Double.MAX_VALUE));
                break;
            case SORT_COST_DESC:
                comparator = (a, b) -> Double.compare(parseDouble(b.getRestCostfortwo(), 0.0), parseDouble(a.getRestCostfortwo(), 0.0));
                break;
            default:
                comparator = (a, b) -> 0;
                break;
        }

        if (selectedSort != SORT_DEFAULT) {
            Collections.sort(list, comparator);
        }
    }

    private double parseDouble(String raw, double fallback) {
        if (raw == null) {
            return fallback;
        }
        String numeric = raw.replaceAll("[^0-9.]", "").trim();
        if (numeric.isEmpty()) {
            return fallback;
        }
        try {
            return Double.parseDouble(numeric);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private int parseMinutes(String raw) {
        if (raw == null) {
            return Integer.MAX_VALUE;
        }
        String lower = raw.toLowerCase(Locale.US);
        String numeric = lower.replaceAll("[^0-9]", "").trim();
        if (numeric.isEmpty()) {
            return Integer.MAX_VALUE;
        }
        try {
            return Integer.parseInt(numeric);
        } catch (NumberFormatException e) {
            return Integer.MAX_VALUE;
        }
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
                        allFavouritesList.clear();
                        allFavouritesList.addAll(restaurants);
                        applyFiltersAndSorting();
                        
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
        favouritesList.clear();
        allFavouritesList.clear();
        if (restaurantsAdp != null) {
            restaurantsAdp.notifyDataSetChanged();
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

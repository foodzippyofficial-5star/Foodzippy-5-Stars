package com.cscodetech.foodzippy.activity;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.adepter.CombinedSearchAdapter;
import com.cscodetech.foodzippy.adepter.RestaurantsAdp;
import com.cscodetech.foodzippy.model.MenuitemDataItem;
import com.cscodetech.foodzippy.model.MyAddress;
import com.cscodetech.foodzippy.model.RetorentList;
import com.cscodetech.foodzippy.model.RestuarantDataItem;
import com.cscodetech.foodzippy.model.User;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.retrofit.GetResult;
import com.cscodetech.foodzippy.utiles.CustPrograssbar;
import com.cscodetech.foodzippy.utiles.MyHelper;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;

import org.json.JSONObject;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class SearchActivity extends AppCompatActivity implements GetResult.MyListener, RestaurantsAdp.RecyclerTouchListener {

    private static final String TAG = "SearchActivity";
    private static final String PREFS_NAME = "SearchPrefs";
    private static final String KEY_RECENT_SEARCHES = "recent_searches";
    private static final int MAX_RECENT_SEARCHES = 10;
    private static final int VOICE_RECOGNITION_REQUEST_CODE = 1001;

    // Interface for recent search click listener
    interface OnSearchClickListener {
        void onSearchClick(String query);
    }

    private AutoCompleteTextView edSearch;
    private android.widget.ImageView imgBack;
    private android.widget.ImageView imgMic;
    private RecyclerView recyclerRecentSearches;
    private RecyclerView recyclerSearchResults;
    private View lvlRecentSearches;
    private View lvlNotFound;

    private RecentSearchAdapter recentSearchAdapter;
    private ArrayAdapter<String> restaurantSuggestionAdapter;

    private List<String> recentSearches = new ArrayList<>();

    private SessionManager sessionManager;
    private CustPrograssbar custPrograssbar;
    private MyAddress myAddress;
    private User user;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_search);

        sessionManager = new SessionManager(this);
        custPrograssbar = new CustPrograssbar();
        myAddress = sessionManager.getAddress();
        user = sessionManager.getUserDetails("");

        initViews();
        loadRecentSearches();
        setupListeners();
        setupRecyclerViews();

        // Auto-focus on search field and show keyboard
        edSearch.requestFocus();
        edSearch.postDelayed(() -> {
            android.view.inputmethod.InputMethodManager imm = 
                (android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.showSoftInput(edSearch, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT);
            }
        }, 200);
    }

    private void initViews() {
        imgBack = findViewById(R.id.img_back);
        edSearch = findViewById(R.id.ed_search);
        restaurantSuggestionAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, new ArrayList<>());
        edSearch.setAdapter(restaurantSuggestionAdapter);
        edSearch.setThreshold(1);
        imgMic = findViewById(R.id.img_mic);
        recyclerRecentSearches = findViewById(R.id.recycler_recent_searches);
        recyclerSearchResults = findViewById(R.id.recycler_search_results);
        lvlRecentSearches = findViewById(R.id.lvl_recent_searches);
        lvlNotFound = findViewById(R.id.lvl_not_found);
    }

    private void setupListeners() {
        imgBack.setOnClickListener(v -> {
            finish();
            overridePendingTransition(R.anim.fade_in, R.anim.slide_out_to_top);
        });

        imgMic.setOnClickListener(v -> startVoiceRecognition());

        edSearch.setOnItemClickListener((parent, view, position, id) -> {
            String selected = (String) parent.getItemAtPosition(position);
            edSearch.setText(selected);
            edSearch.setSelection(selected.length());
            saveRecentSearch(selected);
            performSearch(selected);
        });

        edSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String query = s.toString().trim();
                if (query.length() > 0) {
                    performSearch(query);
                } else {
                    showRecentSearches();
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        edSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH) {
                String query = edSearch.getText().toString().trim();
                if (!query.isEmpty()) {
                    saveRecentSearch(query);
                    performSearch(query);
                }
                return true;
            }
            return false;
        });
    }

    private void setupRecyclerViews() {
        // Recent searches with GridLayoutManager for horizontal wrapping
        GridLayoutManager gridLayoutManager = new GridLayoutManager(this, 1);
        gridLayoutManager.setOrientation(GridLayoutManager.HORIZONTAL);
        recyclerRecentSearches.setLayoutManager(gridLayoutManager);

        recentSearchAdapter = new RecentSearchAdapter(recentSearches, query -> {
            edSearch.setText(query);
            edSearch.setSelection(query.length());
            performSearch(query);
        });
        recyclerRecentSearches.setAdapter(recentSearchAdapter);

        // Search results
        recyclerSearchResults.setLayoutManager(new LinearLayoutManager(this));
    }

    private void showRecentSearches() {
        lvlRecentSearches.setVisibility(recentSearches.isEmpty() ? View.GONE : View.VISIBLE);
        recyclerSearchResults.setVisibility(View.GONE);
        lvlNotFound.setVisibility(View.GONE);
    }

    private void performSearch(String query) {
        if (query.isEmpty()) {
            showRecentSearches();
            return;
        }

        lvlRecentSearches.setVisibility(View.GONE);
        recyclerSearchResults.setVisibility(View.GONE);
        lvlNotFound.setVisibility(View.GONE);

        JSONObject jsonObject = new JSONObject();
        try {
            jsonObject.put("uid", user != null ? user.getId() : 0);
            jsonObject.put("keyword", query);
            jsonObject.put("lats", myAddress != null ? myAddress.getLatMap() : "0");
            jsonObject.put("longs", myAddress != null ? myAddress.getLongMap() : "0");
        } catch (Exception e) {
            e.printStackTrace();
        }

        RequestBody bodyRequest = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
        Call<JsonObject> call = APIClient.getInterface().getCombinedSearch(bodyRequest);
        call.enqueue(new Callback<JsonObject>() {
            @Override
            public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                if (isFinishing() || isDestroyed()) return;
                if (!response.isSuccessful() || response.body() == null) {
                    runOnUiThread(() -> {
                        recyclerSearchResults.setVisibility(View.GONE);
                        lvlNotFound.setVisibility(View.VISIBLE);
                    });
                    return;
                }
                parseCombinedResponse(response.body());
            }

            @Override
            public void onFailure(Call<JsonObject> call, Throwable t) {
                Log.e(TAG, "Combined search failed: " + t.getMessage());
                runOnUiThread(() -> {
                    recyclerSearchResults.setVisibility(View.GONE);
                    lvlNotFound.setVisibility(View.VISIBLE);
                });
            }
        });
    }

    private void parseCombinedResponse(JsonObject json) {
        List<CombinedSearchAdapter.SearchResultItem> resultList = new ArrayList<>();

        // --- Food Items ---
        if (json.has("food_items") && !json.get("food_items").isJsonNull()) {
            JsonArray foodArray = json.getAsJsonArray("food_items");
            if (foodArray != null && foodArray.size() > 0) {
                resultList.add(CombinedSearchAdapter.SearchResultItem.header("FOOD ITEMS"));
                for (int i = 0; i < foodArray.size(); i++) {
                    try {
                        JsonObject f = foodArray.get(i).getAsJsonObject();
                        int    id       = f.has("item_id")    ? f.get("item_id").getAsInt()       : 0;
                        String name     = f.has("item_name")  ? f.get("item_name").getAsString()   : "";
                        String img      = f.has("item_img")   ? f.get("item_img").getAsString()    : "";
                        String price    = f.has("item_price") ? f.get("item_price").getAsString()  : "0";
                        int    isVeg    = f.has("is_veg")     ? f.get("is_veg").getAsInt()         : 0;
                        String restName = "";
                        if (f.has("restaurant") && !f.get("restaurant").isJsonNull()) {
                            JsonObject r = f.getAsJsonObject("restaurant");
                            if (r.has("rest_name")) restName = r.get("rest_name").getAsString();
                        }
                        resultList.add(CombinedSearchAdapter.SearchResultItem.food(id, name, img, price, isVeg, restName));
                    } catch (Exception ignored) {}
                }
            }
        }

        // --- Restaurants (if API returns them) ---
        if (json.has("restaurants") && !json.get("restaurants").isJsonNull()) {
            JsonArray restArray = json.getAsJsonArray("restaurants");
            if (restArray != null && restArray.size() > 0) {
                resultList.add(CombinedSearchAdapter.SearchResultItem.header("RESTAURANTS"));
                Gson gson = new Gson();
                for (int i = 0; i < restArray.size(); i++) {
                    try {
                        RestuarantDataItem r = gson.fromJson(restArray.get(i), RestuarantDataItem.class);
                        if (r != null) resultList.add(CombinedSearchAdapter.SearchResultItem.restaurant(r));
                    } catch (Exception ignored) {}
                }
            }
        }

        final List<CombinedSearchAdapter.SearchResultItem> finalList = resultList;
        runOnUiThread(() -> {
            if (finalList.isEmpty()) {
                recyclerSearchResults.setVisibility(View.GONE);
                lvlNotFound.setVisibility(View.VISIBLE);
            } else {
                lvlNotFound.setVisibility(View.GONE);
                recyclerSearchResults.setVisibility(View.VISIBLE);
                CombinedSearchAdapter adapter = new CombinedSearchAdapter(
                        SearchActivity.this, finalList, new CombinedSearchAdapter.OnItemClickListener() {
                    @Override
                    public void onFoodItemClick(int itemId) {
                        showItemDetailSheet(itemId);
                    }
                    @Override
                    public void onRestaurantClick(String restId) {
                        startActivity(new Intent(SearchActivity.this, RestaurantsActivity.class)
                                .putExtra("rid", restId));
                    }
                });
                recyclerSearchResults.setAdapter(adapter);
            }
        });
    }

    private void startVoiceRecognition() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.RECORD_AUDIO}, 102);
                return;
            }
        }

        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault());
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Say something to search...");

        try {
            startActivityForResult(intent, VOICE_RECOGNITION_REQUEST_CODE);
        } catch (Exception e) {
            Toast.makeText(this, "Voice recognition not supported", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == VOICE_RECOGNITION_REQUEST_CODE && resultCode == RESULT_OK && data != null) {
            ArrayList<String> result = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (result != null && !result.isEmpty()) {
                String voiceText = result.get(0);
                edSearch.setText(voiceText);
                edSearch.setSelection(voiceText.length());
                performSearch(voiceText);
                saveRecentSearch(voiceText);
            }
        }
    }

    private void loadRecentSearches() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String json = prefs.getString(KEY_RECENT_SEARCHES, null);
        
        if (json != null) {
            Type type = new TypeToken<List<String>>(){}.getType();
            recentSearches = new Gson().fromJson(json, type);
            if (recentSearches == null) {
                recentSearches = new ArrayList<>();
            }
        }
    }

    private void saveRecentSearch(String query) {
        if (query == null || query.trim().isEmpty()) {
            return;
        }

        query = query.trim();

        // Remove if already exists (to move to top)
        recentSearches.remove(query);

        // Add to beginning
        recentSearches.add(0, query);

        // Limit to MAX_RECENT_SEARCHES
        if (recentSearches.size() > MAX_RECENT_SEARCHES) {
            recentSearches = recentSearches.subList(0, MAX_RECENT_SEARCHES);
        }

        // Save to SharedPreferences
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String json = new Gson().toJson(recentSearches);
        prefs.edit().putString(KEY_RECENT_SEARCHES, json).apply();

        // Update UI
        if (recentSearchAdapter != null) {
            recentSearchAdapter.updateData(recentSearches);
        }
    }

    @Override
    public void callback(JsonObject result, String callNo) {
        // no longer used — search now goes through Retrofit directly
    }

    @Override
    public void onRestaurantsItem(String rid, int position) {
        startActivity(new Intent(this, RestaurantsActivity.class).putExtra("rid", rid));
    }

    private void showItemDetailSheet(int itemId) {
        if (isFinishing() || isDestroyed()) return;

        BottomSheetDialog sheet = new BottomSheetDialog(this);
        View sheetView = LayoutInflater.from(this).inflate(R.layout.bottom_sheet_item_detail, null);
        sheet.setContentView(sheetView);
        sheet.setCancelable(true);

        ImageView imgItem       = sheetView.findViewById(R.id.img_item_detail);
        ImageView imgTypeBadge  = sheetView.findViewById(R.id.img_item_type_badge);
        LinearLayout layoutPrep = sheetView.findViewById(R.id.layout_prep_time);
        TextView txtPrepTime    = sheetView.findViewById(R.id.txt_prep_time);
        ImageView btnClose      = sheetView.findViewById(R.id.btn_item_detail_close);
        TextView txtName        = sheetView.findViewById(R.id.txt_detail_item_name);
        TextView txtPrice       = sheetView.findViewById(R.id.txt_detail_item_price);
        TextView txtCategory    = sheetView.findViewById(R.id.txt_detail_category);
        TextView txtDesc        = sheetView.findViewById(R.id.txt_detail_description);
        ImageView imgRest       = sheetView.findViewById(R.id.img_detail_restaurant);
        TextView txtRestName    = sheetView.findViewById(R.id.txt_detail_rest_name);
        TextView txtRestAddr    = sheetView.findViewById(R.id.txt_detail_rest_address);
        TextView txtRating      = sheetView.findViewById(R.id.txt_detail_rest_rating);
        TextView txtDelivery    = sheetView.findViewById(R.id.txt_detail_delivery_time);
        LinearLayout layoutCart = sheetView.findViewById(R.id.layout_cart_action);
        com.facebook.shimmer.ShimmerFrameLayout loadingOverlay =
                sheetView.findViewById(R.id.layout_item_detail_loading);
        loadingOverlay.startShimmer();
        LinearLayout lvlViewCart    = sheetView.findViewById(R.id.lvl_detail_view_cart);
        TextView txtItemCount       = sheetView.findViewById(R.id.txt_detail_item_count);
        TextView txtCartTotal       = sheetView.findViewById(R.id.txt_detail_cart_total);
        TextView txtViewCartBtn     = sheetView.findViewById(R.id.txt_detail_view_cart_btn);

        btnClose.setOnClickListener(v -> sheet.dismiss());

        sheet.setOnShowListener(dialog -> {
            android.widget.FrameLayout bottomSheet =
                    sheet.findViewById(com.google.android.material.R.id.design_bottom_sheet);
            if (bottomSheet != null) {
                int h = (int) (getResources().getDisplayMetrics().heightPixels * 0.92f);
                bottomSheet.getLayoutParams().height = h;
                bottomSheet.requestLayout();
                BottomSheetBehavior<android.widget.FrameLayout> behavior =
                        BottomSheetBehavior.from(bottomSheet);
                behavior.setSkipCollapsed(true);
                behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
            }
        });

        sheet.show();

        APIClient.getInterface().getItemDetails(itemId).enqueue(new Callback<JsonObject>() {
            @Override
            public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                if (isFinishing() || !sheet.isShowing()) return;
                if (!response.isSuccessful() || response.body() == null) {
                    runOnUiThread(() -> { loadingOverlay.stopShimmer(); loadingOverlay.setVisibility(View.GONE); });
                    return;
                }
                try {
                    JsonObject json = response.body();
                    if (!"200".equals(json.has("ResponseCode") ? json.get("ResponseCode").getAsString() : "")) return;
                    JsonObject data = json.getAsJsonObject("ItemData");
                    if (data == null) return;

                    String name  = data.has("item_name")  && !data.get("item_name").isJsonNull()  ? data.get("item_name").getAsString()  : "";
                    String image = data.has("image")      && !data.get("image").isJsonNull()      ? data.get("image").getAsString()      : "";
                    String price = data.has("price")      && !data.get("price").isJsonNull()      ? data.get("price").getAsString()      : "0";
                    String desc  = data.has("description")&& !data.get("description").isJsonNull()? data.get("description").getAsString(): "";
                    int isVeg    = data.has("is_veg")     && !data.get("is_veg").isJsonNull()     ? data.get("is_veg").getAsInt()        : 0;
                    int isCust   = data.has("is_customize")&&!data.get("is_customize").isJsonNull()? data.get("is_customize").getAsInt() : 0;
                    int prepTime = data.has("preparation_time")&&!data.get("preparation_time").isJsonNull()? data.get("preparation_time").getAsInt():0;

                    String catName = "";
                    if (data.has("category") && !data.get("category").isJsonNull()) {
                        JsonObject cat = data.getAsJsonObject("category");
                        if (cat.has("category_name") && !cat.get("category_name").isJsonNull())
                            catName = cat.get("category_name").getAsString();
                    }

                    String restName="", restAddr="", restImage="", restRating="", deliveryTime="";
                    int restId = 0;
                    if (data.has("restaurant") && !data.get("restaurant").isJsonNull()) {
                        JsonObject r = data.getAsJsonObject("restaurant");
                        if (r.has("restaurant_id")   && !r.get("restaurant_id").isJsonNull())   restId       = r.get("restaurant_id").getAsInt();
                        if (r.has("restaurant_name") && !r.get("restaurant_name").isJsonNull()) restName     = r.get("restaurant_name").getAsString();
                        if (r.has("restaurant_address")&&!r.get("restaurant_address").isJsonNull()) restAddr = r.get("restaurant_address").getAsString();
                        if (r.has("restaurant_image")&& !r.get("restaurant_image").isJsonNull()) restImage   = r.get("restaurant_image").getAsString();
                        if (r.has("restaurant_rating")&&!r.get("restaurant_rating").isJsonNull()) restRating = r.get("restaurant_rating").getAsString();
                        if (r.has("delivery_time")   && !r.get("delivery_time").isJsonNull())   deliveryTime = r.get("delivery_time").getAsString() + " mins";
                    }

                    final String fName=name, fImage=image, fPrice=price, fDesc=desc, fCat=catName;
                    final String fRestName=restName, fRestAddr=restAddr, fRestImg=restImage;
                    final String fRating=restRating, fDelivery=deliveryTime;
                    final int fIsVeg=isVeg, fIsCust=isCust, fPrepTime=prepTime, fRestId=restId;

                    runOnUiThread(() -> {
                        if (isFinishing() || !sheet.isShowing()) return;

                        Glide.with(SearchActivity.this).load(APIClient.baseUrl + fImage)
                                .centerCrop().placeholder(R.drawable.restaurent_image).into(imgItem);
                        txtName.setText(fName);

                        SessionManager sm = new SessionManager(SearchActivity.this);
                        String sym = sm.getStringData(SessionManager.currency);
                        if (sym == null || sym.isEmpty()) sym = "₹";
                        txtPrice.setText(sym + fPrice);

                        if (!fDesc.isEmpty())  { txtDesc.setText(fDesc); txtDesc.setVisibility(View.VISIBLE); }
                        if (!fCat.isEmpty())   { txtCategory.setText(fCat); txtCategory.setVisibility(View.VISIBLE); }
                        imgTypeBadge.setImageResource(fIsVeg == 1 ? R.drawable.ic_veg : R.drawable.ic_nonveg);
                        if (fPrepTime > 0)     { txtPrepTime.setText(fPrepTime + " min"); layoutPrep.setVisibility(View.VISIBLE); }
                        if (!fRestName.isEmpty()) txtRestName.setText(fRestName);
                        if (!fRestAddr.isEmpty()) txtRestAddr.setText(fRestAddr);
                        if (!fRating.isEmpty())   txtRating.setText(fRating);
                        if (!fDelivery.isEmpty()) txtDelivery.setText(fDelivery);
                        if (!fRestImg.isEmpty()) {
                            Glide.with(SearchActivity.this).load(APIClient.baseUrl + fRestImg)
                                    .centerCrop().placeholder(R.drawable.restaurent_image).into(imgRest);
                        }

                        MenuitemDataItem cartItem = new MenuitemDataItem();
                        cartItem.setId(String.valueOf(itemId));
                        cartItem.setTitle(fName);
                        try { cartItem.setPrice(Double.parseDouble(fPrice)); } catch (Exception ignored) {}
                        cartItem.setItemImg(fImage);
                        cartItem.setIsVeg(fIsVeg);
                        cartItem.setIsCustomize(fIsCust);
                        cartItem.setCdesc(fDesc);
                        cartItem.setRid(String.valueOf(fRestId));
                        cartItem.setRtitel(fRestName);

                        Runnable refreshViewCart = () -> {
                            MyHelper helper = new MyHelper(SearchActivity.this);
                            List<MenuitemDataItem> cartItems = helper.getCData();
                            if (cartItems == null || cartItems.isEmpty()) { lvlViewCart.setVisibility(View.GONE); return; }
                            double total = 0; int count = 0;
                            for (MenuitemDataItem ci : cartItems) {
                                if (ci == null || ci.getQty() <= 0) continue;
                                total += ci.getPrice() * ci.getQty(); count += ci.getQty();
                            }
                            if (count <= 0) { lvlViewCart.setVisibility(View.GONE); return; }
                            SessionManager sm2 = new SessionManager(SearchActivity.this);
                            String s = sm2.getStringData(SessionManager.currency);
                            if (s == null || s.isEmpty()) s = "₹";
                            final String sf = s;
                            final int cf = count;
                            final double tf = total;
                            txtItemCount.setText(cf + (cf == 1 ? " item" : " items"));
                            txtCartTotal.setText(sf + String.format(java.util.Locale.US, "%.0f", tf));
                            View.OnClickListener openCart = v -> {
                                startActivity(new Intent(SearchActivity.this, CartActivity.class));
                                sheet.dismiss();
                            };
                            lvlViewCart.setOnClickListener(openCart);
                            txtViewCartBtn.setOnClickListener(openCart);
                            lvlViewCart.setVisibility(View.VISIBLE);
                        };

                        com.cscodetech.foodzippy.utiles.Product.setJoinPlayrList(layoutCart, cartItem, SearchActivity.this, refreshViewCart);
                        refreshViewCart.run();

                        loadingOverlay.stopShimmer();
                        loadingOverlay.animate().alpha(0f).setDuration(250)
                                .withEndAction(() -> loadingOverlay.setVisibility(View.GONE)).start();
                    });
                } catch (Exception e) {
                    Log.e(TAG, "Item detail parse error: " + e.getMessage());
                    runOnUiThread(() -> { loadingOverlay.stopShimmer(); loadingOverlay.setVisibility(View.GONE); });
                }
            }

            @Override
            public void onFailure(Call<JsonObject> call, Throwable t) {
                Log.e(TAG, "Item detail fetch failed: " + t.getMessage());
                runOnUiThread(() -> { loadingOverlay.stopShimmer(); loadingOverlay.setVisibility(View.GONE); });
            }
        });
    }

    // Recent Search Adapter
    class RecentSearchAdapter extends RecyclerView.Adapter<RecentSearchAdapter.ViewHolder> {
        private List<String> searches;
        private OnSearchClickListener listener;

        RecentSearchAdapter(List<String> searches, OnSearchClickListener listener) {
            this.searches = searches;
            this.listener = listener;
        }

        void updateData(List<String> newSearches) {
            this.searches = newSearches;
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_recent_search, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            String query = searches.get(position);
            holder.txtSearchQuery.setText(query);
            holder.itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onSearchClick(query);
                }
            });
        }

        @Override
        public int getItemCount() {
            return searches.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView txtSearchQuery;

            ViewHolder(View itemView) {
                super(itemView);
                txtSearchQuery = itemView.findViewById(R.id.txt_search_query);
            }
        }
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        overridePendingTransition(R.anim.fade_in, R.anim.slide_out_to_top);
    }
}

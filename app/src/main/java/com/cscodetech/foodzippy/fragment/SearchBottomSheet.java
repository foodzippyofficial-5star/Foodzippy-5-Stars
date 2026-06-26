package com.cscodetech.foodzippy.fragment;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognizerIntent;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.activity.CartActivity;
import com.cscodetech.foodzippy.activity.RestaurantsActivity;
import com.cscodetech.foodzippy.adepter.CombinedSearchAdapter;
import com.cscodetech.foodzippy.model.MenuitemDataItem;
import com.cscodetech.foodzippy.model.MyAddress;
import com.cscodetech.foodzippy.model.RetorentList;
import com.cscodetech.foodzippy.model.RestuarantDataItem;
import com.cscodetech.foodzippy.model.User;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.utiles.MyHelper;
import com.cscodetech.foodzippy.utiles.Product;
import com.cscodetech.foodzippy.utiles.SessionManager;
import android.view.Gravity;
import android.view.Window;
import android.view.WindowManager;

import androidx.fragment.app.DialogFragment;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;

import org.json.JSONObject;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class SearchBottomSheet extends DialogFragment {

    private static final String TAG = "SearchBottomSheet";
    private static final String PREFS_NAME = "SearchPrefs";
    private static final String KEY_RECENT = "recent_searches";
    private static final int MAX_RECENT = 10;
    private static final int VOICE_REQUEST_CODE = 1002;
    private static final int DEBOUNCE_MS = 350;

    private EditText edSearch;
    private ImageView btnBack, btnClear, imgMic;
    private RecyclerView recyclerResults, recyclerRecent;
    private LinearLayout lvlRecentSearches, lvlNotFound;

    private List<String> recentSearches = new ArrayList<>();
    private RecentChipAdapter recentAdapter;

    private final Handler searchHandler = new Handler(Looper.getMainLooper());
    private Runnable searchRunnable;

    private SessionManager sessionManager;
    private MyAddress myAddress;
    private User user;

    // Track in-flight calls to cancel them on new query
    private Call<JsonObject> pendingFoodCall;
    private Call<JsonObject> pendingRestCall;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setStyle(STYLE_NO_FRAME, R.style.TopSheetDialog);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.bottom_sheet_search, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        sessionManager = new SessionManager(requireContext());
        myAddress = sessionManager.getAddress();
        user = sessionManager.getUserDetails("");

        edSearch        = view.findViewById(R.id.ed_search);
        btnBack         = view.findViewById(R.id.btn_search_back);
        btnClear        = view.findViewById(R.id.btn_clear_search);
        imgMic          = view.findViewById(R.id.img_mic);
        recyclerResults = view.findViewById(R.id.recycler_results);
        recyclerRecent  = view.findViewById(R.id.recycler_recent);
        lvlRecentSearches = view.findViewById(R.id.lvl_recent_searches);
        lvlNotFound       = view.findViewById(R.id.lvl_not_found);

        recyclerResults.setLayoutManager(new LinearLayoutManager(requireContext()));

        // Recent searches chips (horizontal)
        GridLayoutManager gridLM = new GridLayoutManager(requireContext(), 1);
        gridLM.setOrientation(GridLayoutManager.HORIZONTAL);
        recyclerRecent.setLayoutManager(gridLM);
        loadRecentSearches();
        recentAdapter = new RecentChipAdapter(recentSearches, this::onRecentClick);
        recyclerRecent.setAdapter(recentAdapter);
        showRecentSearches();

        btnBack.setOnClickListener(v -> dismiss());

        btnClear.setOnClickListener(v -> {
            edSearch.setText("");
            showRecentSearches();
        });

        imgMic.setOnClickListener(v -> startVoiceRecognition());

        edSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void afterTextChanged(Editable s) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String q = s.toString().trim();
                btnClear.setVisibility(q.isEmpty() ? View.GONE : View.VISIBLE);
                if (q.isEmpty()) {
                    cancelPending();
                    showRecentSearches();
                } else {
                    expandSheet();
                    scheduleSearch(q);
                }
            }
        });

        edSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH) {
                String q = edSearch.getText().toString().trim();
                if (!q.isEmpty()) { saveRecentSearch(q); scheduleSearch(q); }
                return true;
            }
            return false;
        });

        // Auto-show keyboard
        edSearch.requestFocus();
        edSearch.postDelayed(() -> {
            android.view.inputmethod.InputMethodManager imm =
                    (android.view.inputmethod.InputMethodManager)
                            requireContext().getSystemService(android.content.Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.showSoftInput(edSearch, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT);
        }, 150);
    }

    @Override
    public void onStart() {
        super.onStart();
        if (getDialog() == null || getDialog().getWindow() == null) return;
        Window window = getDialog().getWindow();
        int screenW = getResources().getDisplayMetrics().widthPixels;
        int screenH = getResources().getDisplayMetrics().heightPixels;
        window.setLayout(screenW, (int) (screenH * 0.38f));
        window.setGravity(Gravity.TOP);
        // dim the area below the sheet
        window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        window.setDimAmount(0.4f);
    }

    // ─── sheet expansion ────────────────────────────────────────────────────

    private void expandSheet() {
        if (getDialog() == null || getDialog().getWindow() == null) return;
        Window window = getDialog().getWindow();
        int screenW = getResources().getDisplayMetrics().widthPixels;
        int screenH = getResources().getDisplayMetrics().heightPixels;
        WindowManager.LayoutParams lp = window.getAttributes();
        lp.width  = screenW;
        lp.height = (int) (screenH * 0.92f);
        window.setAttributes(lp);
    }

    // ─── search debounce ────────────────────────────────────────────────────

    private void scheduleSearch(String query) {
        searchHandler.removeCallbacks(searchRunnable != null ? searchRunnable : () -> {});
        searchRunnable = () -> performSearch(query);
        searchHandler.postDelayed(searchRunnable, DEBOUNCE_MS);
    }

    private void cancelPending() {
        searchHandler.removeCallbacks(searchRunnable != null ? searchRunnable : () -> {});
        if (pendingFoodCall != null) { pendingFoodCall.cancel(); pendingFoodCall = null; }
        if (pendingRestCall != null) { pendingRestCall.cancel(); pendingRestCall = null; }
    }

    // ─── API calls ──────────────────────────────────────────────────────────

    private void performSearch(String query) {
        if (getActivity() == null) return;
        cancelPending();

        JSONObject bodyJson = new JSONObject();
        try {
            bodyJson.put("uid",     user != null ? user.getId() : 0);
            bodyJson.put("keyword", query);
            bodyJson.put("lats",    myAddress != null ? myAddress.getLatMap()  : "0");
            bodyJson.put("longs",   myAddress != null ? myAddress.getLongMap() : "0");
        } catch (Exception e) { e.printStackTrace(); }

        RequestBody body = RequestBody.create(MediaType.parse("application/json"), bodyJson.toString());

        // Use array as mutable container for lambda capture
        final List<RestuarantDataItem>[] restHolder = new List[]{null};
        final JsonArray[]               foodHolder  = new JsonArray[]{null};
        final int[]                     pending     = {2};

        Runnable onBothDone = () -> {
            if (getActivity() == null) return;
            buildAndShow(query, restHolder[0], foodHolder[0]);
        };

        // Call 1 — restaurants (existing working endpoint)
        pendingRestCall = APIClient.getInterface().getSearchRestorent(body);
        pendingRestCall.enqueue(new Callback<JsonObject>() {
            @Override
            public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                if (call.isCanceled()) return;
                try {
                    if (response.isSuccessful() && response.body() != null) {
                        RetorentList parsed = new Gson().fromJson(response.body().toString(), RetorentList.class);
                        restHolder[0] = parsed.getRestuarantData();
                    }
                } catch (Exception ignored) {}
                if (--pending[0] == 0) onBothDone.run();
            }
            @Override
            public void onFailure(Call<JsonObject> call, Throwable t) {
                if (!call.isCanceled()) if (--pending[0] == 0) onBothDone.run();
            }
        });

        // Call 2 — food items (combined search)
        RequestBody body2 = RequestBody.create(MediaType.parse("application/json"), bodyJson.toString());
        pendingFoodCall = APIClient.getInterface().getCombinedSearch(body2);
        pendingFoodCall.enqueue(new Callback<JsonObject>() {
            @Override
            public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                if (call.isCanceled()) return;
                try {
                    if (response.isSuccessful() && response.body() != null) {
                        JsonObject json = response.body();
                        if (json.has("food_items") && !json.get("food_items").isJsonNull())
                            foodHolder[0] = json.getAsJsonArray("food_items");
                    }
                } catch (Exception ignored) {}
                if (--pending[0] == 0) onBothDone.run();
            }
            @Override
            public void onFailure(Call<JsonObject> call, Throwable t) {
                if (!call.isCanceled()) if (--pending[0] == 0) onBothDone.run();
            }
        });
    }

    private void buildAndShow(String query, List<RestuarantDataItem> restaurants, JsonArray foodItems) {
        List<CombinedSearchAdapter.SearchResultItem> list = new ArrayList<>();

        boolean hasFood = foodItems != null && foodItems.size() > 0;
        boolean hasRest = restaurants != null && !restaurants.isEmpty();

        // Top "Dish" suggestion row — first food item shown as highlight
        if (hasFood) {
            try {
                JsonObject first = foodItems.get(0).getAsJsonObject();
                int    id   = first.has("item_id")   ? first.get("item_id").getAsInt()    : 0;
                String name = first.has("item_name")  ? first.get("item_name").getAsString() : query;
                String img  = first.has("item_img")   ? first.get("item_img").getAsString()  : "";
                list.add(CombinedSearchAdapter.SearchResultItem.dishSuggestion(id, name, img));
            } catch (Exception ignored) {}
        }

        // Restaurants section
        if (hasRest) {
            list.add(CombinedSearchAdapter.SearchResultItem.header(
                    "RESTAURANTS RELEVANT FOR '" + query.toUpperCase(Locale.US) + "'"));
            for (RestuarantDataItem r : restaurants) {
                if (r != null) list.add(CombinedSearchAdapter.SearchResultItem.restaurant(r));
            }
        }

        // Food items section (from index 1 onward — index 0 was the suggestion)
        if (hasFood && foodItems.size() > 1) {
            list.add(CombinedSearchAdapter.SearchResultItem.header("MORE RESULTS MATCHING YOUR QUERY"));
            for (int i = 1; i < foodItems.size(); i++) {
                try {
                    JsonObject f = foodItems.get(i).getAsJsonObject();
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
                    list.add(CombinedSearchAdapter.SearchResultItem.food(id, name, img, price, isVeg, restName));
                } catch (Exception ignored) {}
            }
        } else if (hasFood && foodItems.size() == 1) {
            // Only 1 food item (shown as suggestion) — show it again as a food row so user can add to cart
            try {
                JsonObject f = foodItems.get(0).getAsJsonObject();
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
                list.add(CombinedSearchAdapter.SearchResultItem.food(id, name, img, price, isVeg, restName));
            } catch (Exception ignored) {}
        }

        final List<CombinedSearchAdapter.SearchResultItem> finalList = list;
        if (getActivity() == null) return;
        getActivity().runOnUiThread(() -> {
            if (getActivity() == null) return;
            if (finalList.isEmpty()) {
                recyclerResults.setVisibility(View.GONE);
                lvlNotFound.setVisibility(View.VISIBLE);
                lvlRecentSearches.setVisibility(View.GONE);
            } else {
                lvlNotFound.setVisibility(View.GONE);
                lvlRecentSearches.setVisibility(View.GONE);
                recyclerResults.setVisibility(View.VISIBLE);
                CombinedSearchAdapter adapter = new CombinedSearchAdapter(
                        requireContext(), finalList, new CombinedSearchAdapter.OnItemClickListener() {
                    @Override
                    public void onFoodItemClick(int itemId) {
                        saveRecentSearch(edSearch.getText().toString().trim());
                        showItemDetailSheet(itemId);
                    }
                    @Override
                    public void onRestaurantClick(String restId) {
                        saveRecentSearch(edSearch.getText().toString().trim());
                        startActivity(new Intent(requireContext(), RestaurantsActivity.class)
                                .putExtra("rid", restId));
                    }
                });
                recyclerResults.setAdapter(adapter);
            }
        });
    }

    // ─── item detail sheet ──────────────────────────────────────────────────

    private void showItemDetailSheet(int itemId) {
        if (getActivity() == null || getActivity().isFinishing()) return;

        BottomSheetDialog sheet = new BottomSheetDialog(requireActivity());
        View sv = LayoutInflater.from(requireActivity()).inflate(R.layout.bottom_sheet_item_detail, null);
        sheet.setContentView(sv);
        sheet.setCancelable(true);

        ImageView imgItem       = sv.findViewById(R.id.img_item_detail);
        ImageView imgTypeBadge  = sv.findViewById(R.id.img_item_type_badge);
        LinearLayout layoutPrep = sv.findViewById(R.id.layout_prep_time);
        TextView txtPrepTime    = sv.findViewById(R.id.txt_prep_time);
        ImageView btnClose      = sv.findViewById(R.id.btn_item_detail_close);
        TextView txtName        = sv.findViewById(R.id.txt_detail_item_name);
        TextView txtPrice       = sv.findViewById(R.id.txt_detail_item_price);
        TextView txtCategory    = sv.findViewById(R.id.txt_detail_category);
        TextView txtDesc        = sv.findViewById(R.id.txt_detail_description);
        ImageView imgRest       = sv.findViewById(R.id.img_detail_restaurant);
        TextView txtRestName    = sv.findViewById(R.id.txt_detail_rest_name);
        TextView txtRestAddr    = sv.findViewById(R.id.txt_detail_rest_address);
        TextView txtRating      = sv.findViewById(R.id.txt_detail_rest_rating);
        TextView txtDelivery    = sv.findViewById(R.id.txt_detail_delivery_time);
        LinearLayout layoutCart = sv.findViewById(R.id.layout_cart_action);
        com.facebook.shimmer.ShimmerFrameLayout loadingOverlay = sv.findViewById(R.id.layout_item_detail_loading);
        loadingOverlay.startShimmer();
        LinearLayout lvlViewCart   = sv.findViewById(R.id.lvl_detail_view_cart);
        TextView txtItemCount      = sv.findViewById(R.id.txt_detail_item_count);
        TextView txtCartTotal      = sv.findViewById(R.id.txt_detail_cart_total);
        TextView txtViewCartBtn    = sv.findViewById(R.id.txt_detail_view_cart_btn);

        btnClose.setOnClickListener(v -> sheet.dismiss());

        sheet.setOnShowListener(dialog -> {
            FrameLayout bs = sheet.findViewById(com.google.android.material.R.id.design_bottom_sheet);
            if (bs != null) {
                int h = (int) (getResources().getDisplayMetrics().heightPixels * 0.92f);
                bs.getLayoutParams().height = h;
                bs.requestLayout();
                BottomSheetBehavior<FrameLayout> beh = BottomSheetBehavior.from(bs);
                beh.setSkipCollapsed(true);
                beh.setState(BottomSheetBehavior.STATE_EXPANDED);
            }
        });

        sheet.show();

        APIClient.getInterface().getItemDetails(itemId).enqueue(new Callback<JsonObject>() {
            @Override
            public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                if (getActivity() == null || !sheet.isShowing()) return;
                if (!response.isSuccessful() || response.body() == null) {
                    getActivity().runOnUiThread(() -> { loadingOverlay.stopShimmer(); loadingOverlay.setVisibility(View.GONE); });
                    return;
                }
                try {
                    JsonObject json = response.body();
                    if (!"200".equals(json.has("ResponseCode") ? json.get("ResponseCode").getAsString() : "")) return;
                    JsonObject data = json.getAsJsonObject("ItemData");
                    if (data == null) return;

                    String name  = g(data, "item_name");
                    String image = g(data, "image");
                    String price = data.has("price") && !data.get("price").isJsonNull() ? data.get("price").getAsString() : "0";
                    String desc  = g(data, "description");
                    int isVeg    = data.has("is_veg")         && !data.get("is_veg").isJsonNull()         ? data.get("is_veg").getAsInt()         : 0;
                    int isCust   = data.has("is_customize")   && !data.get("is_customize").isJsonNull()   ? data.get("is_customize").getAsInt()   : 0;
                    int prepTime = data.has("preparation_time")&&!data.get("preparation_time").isJsonNull()? data.get("preparation_time").getAsInt():0;
                    String catName = "";
                    if (data.has("category") && !data.get("category").isJsonNull()) {
                        JsonObject cat = data.getAsJsonObject("category");
                        catName = g(cat, "category_name");
                    }
                    String rName="", rAddr="", rImg="", rRating="", rTime=""; int rId=0;
                    if (data.has("restaurant") && !data.get("restaurant").isJsonNull()) {
                        JsonObject r = data.getAsJsonObject("restaurant");
                        rId     = data.has("restaurant_id")      && !r.get("restaurant_id").isJsonNull()      ? r.get("restaurant_id").getAsInt()      : 0;
                        rName   = g(r, "restaurant_name");
                        rAddr   = g(r, "restaurant_address");
                        rImg    = g(r, "restaurant_image");
                        rRating = g(r, "restaurant_rating");
                        rTime   = r.has("delivery_time") && !r.get("delivery_time").isJsonNull() ? r.get("delivery_time").getAsString() + " mins" : "";
                    }

                    final String fName=name, fImg=image, fPrice=price, fDesc=desc, fCat=catName;
                    final String fRN=rName, fRA=rAddr, fRI=rImg, fRR=rRating, fRT=rTime;
                    final int fIsVeg=isVeg, fIsCust=isCust, fPrep=prepTime, fRId=rId;

                    getActivity().runOnUiThread(() -> {
                        if (getActivity() == null || !sheet.isShowing()) return;
                        Glide.with(getActivity()).load(APIClient.baseUrl + fImg).centerCrop()
                                .placeholder(R.drawable.restaurent_image).into(imgItem);
                        txtName.setText(fName);
                        SessionManager sm = new SessionManager(getActivity());
                        String sym = sm.getStringData(SessionManager.currency);
                        if (sym == null || sym.isEmpty()) sym = "₹";
                        txtPrice.setText(sym + fPrice);
                        if (!fDesc.isEmpty())  { txtDesc.setText(fDesc); txtDesc.setVisibility(View.VISIBLE); }
                        if (!fCat.isEmpty())   { txtCategory.setText(fCat); txtCategory.setVisibility(View.VISIBLE); }
                        imgTypeBadge.setImageResource(fIsVeg == 1 ? R.drawable.ic_veg : R.drawable.ic_nonveg);
                        if (fPrep > 0)         { txtPrepTime.setText(fPrep + " min"); layoutPrep.setVisibility(View.VISIBLE); }
                        if (!fRN.isEmpty()) txtRestName.setText(fRN);
                        if (!fRA.isEmpty()) txtRestAddr.setText(fRA);
                        if (!fRR.isEmpty()) txtRating.setText(fRR);
                        if (!fRT.isEmpty()) txtDelivery.setText(fRT);
                        if (!fRI.isEmpty()) Glide.with(getActivity()).load(APIClient.baseUrl + fRI)
                                .centerCrop().placeholder(R.drawable.restaurent_image).into(imgRest);

                        MenuitemDataItem cartItem = new MenuitemDataItem();
                        cartItem.setId(String.valueOf(itemId));
                        cartItem.setTitle(fName);
                        try { cartItem.setPrice(Double.parseDouble(fPrice)); } catch (Exception ignored) {}
                        cartItem.setItemImg(fImg);
                        cartItem.setIsVeg(fIsVeg);
                        cartItem.setIsCustomize(fIsCust);
                        cartItem.setCdesc(fDesc);
                        cartItem.setRid(String.valueOf(fRId));
                        cartItem.setRtitel(fRN);

                        Runnable refreshCart = () -> {
                            if (getActivity() == null) return;
                            MyHelper helper = new MyHelper(getActivity());
                            List<MenuitemDataItem> items = helper.getCData();
                            if (items == null || items.isEmpty()) { lvlViewCart.setVisibility(View.GONE); return; }
                            double total = 0; int count = 0;
                            for (MenuitemDataItem ci : items) {
                                if (ci == null || ci.getQty() <= 0) continue;
                                total += ci.getPrice() * ci.getQty(); count += ci.getQty();
                            }
                            if (count <= 0) { lvlViewCart.setVisibility(View.GONE); return; }
                            SessionManager sm2 = new SessionManager(getActivity());
                            String s = sm2.getStringData(SessionManager.currency);
                            if (s == null || s.isEmpty()) s = "₹";
                            final String sf=s; final int cf=count; final double tf=total;
                            txtItemCount.setText(cf + (cf == 1 ? " item" : " items"));
                            txtCartTotal.setText(sf + String.format(java.util.Locale.US, "%.0f", tf));
                            View.OnClickListener openCart = v -> {
                                startActivity(new Intent(getActivity(), CartActivity.class));
                                sheet.dismiss();
                            };
                            lvlViewCart.setOnClickListener(openCart);
                            txtViewCartBtn.setOnClickListener(openCart);
                            lvlViewCart.setVisibility(View.VISIBLE);
                        };

                        Product.setJoinPlayrList(layoutCart, cartItem, getActivity(), refreshCart);
                        refreshCart.run();
                        loadingOverlay.stopShimmer();
                        loadingOverlay.animate().alpha(0f).setDuration(250)
                                .withEndAction(() -> loadingOverlay.setVisibility(View.GONE)).start();
                    });
                } catch (Exception e) {
                    Log.e(TAG, "parse error: " + e.getMessage());
                    getActivity().runOnUiThread(() -> { loadingOverlay.stopShimmer(); loadingOverlay.setVisibility(View.GONE); });
                }
            }
            @Override
            public void onFailure(Call<JsonObject> call, Throwable t) {
                if (getActivity() != null)
                    getActivity().runOnUiThread(() -> { loadingOverlay.stopShimmer(); loadingOverlay.setVisibility(View.GONE); });
            }
        });
    }

    private static String g(JsonObject obj, String key) {
        return (obj.has(key) && !obj.get(key).isJsonNull()) ? obj.get(key).getAsString() : "";
    }

    // ─── recent searches ────────────────────────────────────────────────────

    private void showRecentSearches() {
        lvlRecentSearches.setVisibility(recentSearches.isEmpty() ? View.GONE : View.VISIBLE);
        recyclerResults.setVisibility(View.GONE);
        lvlNotFound.setVisibility(View.GONE);
    }

    private void onRecentClick(String query) {
        edSearch.setText(query);
        edSearch.setSelection(query.length());
        btnClear.setVisibility(View.VISIBLE);
        expandSheet();
        scheduleSearch(query);
    }

    private void loadRecentSearches() {
        SharedPreferences prefs = requireContext().getSharedPreferences(PREFS_NAME, android.content.Context.MODE_PRIVATE);
        String json = prefs.getString(KEY_RECENT, null);
        if (json != null) {
            Type type = new TypeToken<List<String>>() {}.getType();
            List<String> loaded = new Gson().fromJson(json, type);
            if (loaded != null) recentSearches = loaded;
        }
    }

    private void saveRecentSearch(String query) {
        if (query == null || query.trim().isEmpty()) return;
        query = query.trim();
        recentSearches.remove(query);
        recentSearches.add(0, query);
        if (recentSearches.size() > MAX_RECENT) recentSearches = recentSearches.subList(0, MAX_RECENT);
        SharedPreferences prefs = requireContext().getSharedPreferences(PREFS_NAME, android.content.Context.MODE_PRIVATE);
        prefs.edit().putString(KEY_RECENT, new Gson().toJson(recentSearches)).apply();
        if (recentAdapter != null) recentAdapter.updateData(recentSearches);
    }

    // ─── voice search ───────────────────────────────────────────────────────

    private void startVoiceRecognition() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (requireActivity().checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(requireActivity(), new String[]{Manifest.permission.RECORD_AUDIO}, 102);
                return;
            }
        }
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault());
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Say something to search...");
        try {
            startActivityForResult(intent, VOICE_REQUEST_CODE);
        } catch (Exception e) {
            Toast.makeText(requireContext(), "Voice recognition not supported", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == VOICE_REQUEST_CODE && resultCode == android.app.Activity.RESULT_OK && data != null) {
            ArrayList<String> results = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (results != null && !results.isEmpty()) {
                String voice = results.get(0);
                edSearch.setText(voice);
                edSearch.setSelection(voice.length());
                btnClear.setVisibility(View.VISIBLE);
                expandSheet();
                scheduleSearch(voice);
                saveRecentSearch(voice);
            }
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        cancelPending();
    }

    // ─── recent chip adapter ────────────────────────────────────────────────

    interface OnChipClick { void onClick(String query); }

    static class RecentChipAdapter extends RecyclerView.Adapter<RecentChipAdapter.VH> {
        private List<String> data;
        private final OnChipClick listener;

        RecentChipAdapter(List<String> data, OnChipClick listener) {
            this.data = data; this.listener = listener;
        }

        void updateData(List<String> newData) { this.data = newData; notifyDataSetChanged(); }

        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_recent_search, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            String q = data.get(position);
            holder.txt.setText(q);
            holder.itemView.setOnClickListener(v -> { if (listener != null) listener.onClick(q); });
        }

        @Override public int getItemCount() { return data.size(); }

        static class VH extends RecyclerView.ViewHolder {
            TextView txt;
            VH(View v) { super(v); txt = v.findViewById(R.id.txt_search_query); }
        }
    }
}

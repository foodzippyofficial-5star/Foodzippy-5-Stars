package com.cscodetech.foodzippy.activity;

import static com.cscodetech.foodzippy.utiles.SessionManager.restid;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.animation.Animation;
import android.view.animation.ScaleAnimation;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ListPopupWindow;
import android.widget.TextView;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.viewpager2.widget.ViewPager2;

import com.bumptech.glide.Glide;
import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.adepter.CouponAdp;
import com.cscodetech.foodzippy.adepter.OfferCarouselAdapter;
import com.cscodetech.foodzippy.adepter.ProductMainAdapter;
import com.cscodetech.foodzippy.adepter.ReviewAdp;
import com.cscodetech.foodzippy.databinding.ActivityRestorentBinding;
import com.cscodetech.foodzippy.model.CouponItem;
import com.cscodetech.foodzippy.model.MenuitemDataItem;
import com.cscodetech.foodzippy.model.MyAddress;
import com.cscodetech.foodzippy.model.RestResponse;
import com.cscodetech.foodzippy.model.Restorent;
import com.cscodetech.foodzippy.model.RestuarantDataItem;
import com.cscodetech.foodzippy.model.User;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.retrofit.GetResult;
import com.cscodetech.foodzippy.utiles.CustPrograssbar;
import com.cscodetech.foodzippy.utiles.MyHelper;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.google.android.material.appbar.AppBarLayout;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import android.widget.ImageView;

import org.json.JSONObject;

import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.HashMap;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;

public class RestaurantsActivity extends AppCompatActivity implements ProductMainAdapter.RecyclerTouchListener, CouponAdp.RecyclerTouchListener, GetResult.MyListener {

    private ActivityRestorentBinding binding;
    SessionManager sessionManager;
    MyAddress myAddress;
    CustPrograssbar custPrograssbar;
    User user;
    MyHelper myHelper;
    public static RestaurantsActivity activity;
    ProductMainAdapter productMainAdapter;
    int swichveg = 0;
    String rID;
    int isPreorderFromIntent = 0;
    Restorent restorent;
    BottomSheetDialog mBottomSheetDialog;
    BottomSheetDialog offerBottomSheet;
    int counter = 0;
    int progressCount = 0;
    private int isOrderingEnabled = 1;
    private final List<com.cscodetech.foodzippy.model.ProductDataItem> currentProductCategories = new ArrayList<>();
    private final Map<com.cscodetech.foodzippy.model.ProductDataItem, List<com.cscodetech.foodzippy.model.MenuitemDataItem>> originalCategoryItems = new HashMap<>();
    private boolean filterVegOnly = false;
    private boolean filterNonVegOnly = false;
    private boolean filterUnder199 = false;

    // Offer carousel
    private Handler offerAutoScrollHandler;
    private Runnable offerAutoScrollRunnable;
    private static final long OFFER_SCROLL_INTERVAL = 5000L;

    // Restaurant offer bottom sheet
    private BottomSheetDialog restaurantOfferBottomSheet;
    private boolean offerShownThisVisit = false;

    public static RestaurantsActivity getInstance() {
        return activity;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRestorentBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Make status bar transparent so dark header extends to notch
        setupEdgeToEdge();
        setupViewCartResponsivePosition();

        myHelper = new MyHelper(this);
        custPrograssbar = new CustPrograssbar();
        sessionManager = new SessionManager(this);
        user = sessionManager.getUserDetails("");
        myAddress = sessionManager.getAddress();
        activity = this;

        rID = getIntent().getStringExtra("rid");
        isPreorderFromIntent = getIntent().getIntExtra("is_preorder", 0);
        sessionManager.setStringData(restid, rID);

        binding.recyclerProductMain.setLayoutManager(new LinearLayoutManager(this));
        binding.recyclerProductMain.setItemAnimator(new DefaultItemAnimator());

        binding.recyclerReview.setLayoutManager(new LinearLayoutManager(this));
        binding.recyclerReview.setItemAnimator(new DefaultItemAnimator());

        binding.recyclerCoupon.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        binding.recyclerCoupon.setItemAnimator(new DefaultItemAnimator());

        getRestorent(rID);
        fetchRestaurantOffer(rID);

        update();

        View.OnClickListener openCartClickListener = v ->
            startActivity(new Intent(this, CartActivity.class).putExtra("is_preorder", isPreorderFromIntent));
        binding.lvlViewcart.setOnClickListener(openCartClickListener);
        binding.txtViewcart.setOnClickListener(openCartClickListener);
        binding.imgSearch.setOnClickListener(v ->  startActivity(new Intent(RestaurantsActivity.this, SearchProductActivity.class).putExtra("rid", rID)));
        binding.imgBack.setOnClickListener(v -> finish());
        binding.txtMenu.setOnClickListener(v -> setPopUpWindow(binding.txtMenu));
        binding.lvlMenu.setOnClickListener(v -> setPopUpWindow(binding.txtMenu));
        binding.imgFavrit.setOnClickListener(v -> toggleFavorite());

        // Offer carousel is shown inline in the header card — no bottom sheet needed

        binding.imgCall.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    if (restorent == null || restorent.getResultData() == null) return;
                    List<RestuarantDataItem> rList = restorent.getResultData().getRestuarantData();
                    if (rList == null || rList.isEmpty()) return;
                    Intent intent = new Intent(Intent.ACTION_CALL);
                    intent.setData(Uri.parse("tel:" + rList.get(0).getMobile()));
                    startActivity(intent);
                } catch (Exception e) {
                    Log.e("imgCall", "" + e.getMessage());
                }
            }
        });
        binding.txtFulladdress.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    String geoUri = "http://maps.google.com/maps?q=loc:" + restorent.getResultData().getRestuarantData().get(0).getRestLats() + "," + restorent.getResultData().getRestuarantData().get(0).getRestLongs() + " ()";
                    Intent intent1 = new Intent(Intent.ACTION_VIEW, Uri.parse(geoUri));
                    startActivity(intent1);
                } catch (Exception e) {
                    Log.e("Erorro",""+e.getMessage());
                }
            }
        });
        setupFilterChips();
    }

    private void setupFilterChips() {
        binding.lvlVegnoveg.setOnClickListener(v -> {
            filterVegOnly = !filterVegOnly;
            if (filterVegOnly) {
                filterNonVegOnly = false;
            }
            applyMenuFilters();
            updateFilterChipState();
        });

        binding.chipFilterNonveg.setOnClickListener(v -> {
            filterNonVegOnly = !filterNonVegOnly;
            if (filterNonVegOnly) {
                filterVegOnly = false;
            }
            applyMenuFilters();
            updateFilterChipState();
        });

        binding.chipFilterPrice.setOnClickListener(v -> {
            filterUnder199 = !filterUnder199;
            applyMenuFilters();
            updateFilterChipState();
        });

        binding.chipFilterReset.setOnClickListener(v -> {
            filterVegOnly = false;
            filterNonVegOnly = false;
            filterUnder199 = false;
            applyMenuFilters();
            updateFilterChipState();
        });

        updateFilterChipState();
    }

    private void updateFilterChipState() {
        setChipState(binding.lvlVegnoveg, filterVegOnly);
        setChipState(binding.chipFilterNonveg, filterNonVegOnly);
        setChipState(binding.chipFilterPrice, filterUnder199);

        boolean hasAnyFilter = filterVegOnly || filterNonVegOnly || filterUnder199;
        setChipState(binding.chipFilterReset, hasAnyFilter);
    }

    private void setChipState(LinearLayout chip, boolean isSelected) {
        if (chip == null) {
            return;
        }
        chip.setBackgroundResource(isSelected ? R.drawable.filter_chip_selected_bg : R.drawable.filter_chip_unselected_bg);
    }

    private void cacheOriginalCategoryItems(List<com.cscodetech.foodzippy.model.ProductDataItem> categories) {
        currentProductCategories.clear();
        originalCategoryItems.clear();

        if (categories == null) {
            return;
        }

        currentProductCategories.addAll(categories);
        for (com.cscodetech.foodzippy.model.ProductDataItem category : currentProductCategories) {
            List<com.cscodetech.foodzippy.model.MenuitemDataItem> source = category.getMenuitemData();
            if (source == null) {
                source = new ArrayList<>();
            }
            originalCategoryItems.put(category, new ArrayList<>(source));
        }
    }

    private void applyMenuFilters() {
        if (currentProductCategories.isEmpty()) {
            return;
        }

        int totalVisibleItems = 0;
        for (com.cscodetech.foodzippy.model.ProductDataItem category : currentProductCategories) {
            List<com.cscodetech.foodzippy.model.MenuitemDataItem> original = originalCategoryItems.get(category);
            if (original == null) {
                original = new ArrayList<>();
            }

            List<com.cscodetech.foodzippy.model.MenuitemDataItem> filtered = new ArrayList<>();
            for (com.cscodetech.foodzippy.model.MenuitemDataItem item : original) {
                if (filterVegOnly && item.getIsVeg() != 1) {
                    continue;
                }
                if (filterNonVegOnly && item.getIsVeg() == 1) {
                    continue;
                }
                if (filterUnder199 && item.getPrice() > 199) {
                    continue;
                }
                filtered.add(item);
            }

            totalVisibleItems += filtered.size();
            category.setMenuitemData(filtered);
        }

        if (productMainAdapter == null) {
            productMainAdapter = new ProductMainAdapter(this, currentProductCategories, isOrderingEnabled);
            binding.recyclerProductMain.setAdapter(productMainAdapter);
        } else {
            productMainAdapter.notifyDataSetChanged();
        }

        binding.imgNotfound.setVisibility(totalVisibleItems == 0 ? View.VISIBLE : View.GONE);
    }

    /** Transparent status bar so the #1E1E1E header fills up to the notch */
    private void setupEdgeToEdge() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            getWindow().setDecorFitsSystemWindows(false);
        } else {
            WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        }
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            getWindow().setStatusBarContrastEnforced(false);
        }
        WindowInsetsControllerCompat ctrl =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        if (ctrl != null) ctrl.setAppearanceLightStatusBars(false);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            WindowManager.LayoutParams lp = getWindow().getAttributes();
            lp.layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            getWindow().setAttributes(lp);
        }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
    }

    private void setupViewCartResponsivePosition() {
        if (binding == null || binding.getRoot() == null || binding.lvlViewcart == null) {
            return;
        }

        final int baseBottomMargin = dpToPx(10);
        final int minSafeGap = dpToPx(12);

        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (view, windowInsets) -> {
            int navBarInset = windowInsets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom;
            int imeInset = windowInsets.getInsets(WindowInsetsCompat.Type.ime()).bottom;
            int bottomInset = Math.max(navBarInset, imeInset);

            int smallScreenLift = isSmallScreenDevice() ? dpToPx(8) : 0;
            int targetBottomMargin = baseBottomMargin + Math.max(bottomInset, minSafeGap) + smallScreenLift;

            ViewGroup.LayoutParams rawParams = binding.lvlViewcart.getLayoutParams();
            if (rawParams instanceof ViewGroup.MarginLayoutParams) {
                ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) rawParams;
                if (params.bottomMargin != targetBottomMargin) {
                    params.bottomMargin = targetBottomMargin;
                    binding.lvlViewcart.setLayoutParams(params);
                }
            }
            return windowInsets;
        });

        ViewCompat.requestApplyInsets(binding.getRoot());
    }

    private boolean isSmallScreenDevice() {
        float screenHeightDp = getResources().getDisplayMetrics().heightPixels
                / getResources().getDisplayMetrics().density;
        return screenHeightDp < 680f;
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }

    private void updatePreorderHeaderLayout(boolean showPreorder) {
        if (binding == null) {
            return;
        }

        if (binding.imgPreorder != null) {
            binding.imgPreorder.setVisibility(showPreorder ? View.VISIBLE : View.GONE);
        }

        if (binding.lvlRestInfoContent != null) {
            int topPadding = dpToPx(showPreorder ? 56 : 16);
            if (binding.lvlRestInfoContent.getPaddingTop() != topPadding) {
                binding.lvlRestInfoContent.setPaddingRelative(
                        binding.lvlRestInfoContent.getPaddingStart(),
                        topPadding,
                        binding.lvlRestInfoContent.getPaddingEnd(),
                        binding.lvlRestInfoContent.getPaddingBottom()
                );
            }
        }

        if (binding.crdRestInfo != null) {
            ViewGroup.LayoutParams rawParams = binding.crdRestInfo.getLayoutParams();
            if (rawParams instanceof ViewGroup.MarginLayoutParams) {
                ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) rawParams;
                int targetTopMargin = dpToPx(showPreorder ? 24 : 0);
                if (params.topMargin != targetTopMargin) {
                    params.topMargin = targetTopMargin;
                    binding.crdRestInfo.setLayoutParams(params);
                }
            }
        }
    }

    private void getRestorentFevrit(String rid) {

        custPrograssbar.prograssCreate(this);
        JSONObject jsonObject = new JSONObject();
        try {
            String userId = (user != null && user.getId() != null) ? user.getId() : "0";
            jsonObject.put("uid", userId);
            jsonObject.put("rid", rid);

        } catch (Exception e) {
            e.printStackTrace();
        }
        RequestBody bodyRequest = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
        Call<JsonObject> call = APIClient.getInterface().getRestorentFavrit(bodyRequest);
        GetResult getResult = new GetResult();
        getResult.setMyListener(this);
        getResult.callForLogin(call, "2");
    }

    private void toggleFavorite() {
        if (restorent != null && restorent.getResultData() != null 
            && restorent.getResultData().getRestuarantData() != null 
            && restorent.getResultData().getRestuarantData().size() > 0) {
            if (restorent.getResultData().getRestuarantData().get(0).getIsfavourite() == 0) {
                binding.imgFavrit.setImageResource(R.drawable.ic_favorite);
            } else {
                binding.imgFavrit.setImageResource(R.drawable.ic_favorite_profile);
            }
            getRestorentFevrit(rID);
        }
    }

    private String getTruncatedAddress(String fullAddress) {
        if (fullAddress == null || fullAddress.isEmpty()) {
            return "";
        }
        String[] words = fullAddress.trim().split("\\s+");
        if (words.length <= 4) {
            return fullAddress;
        }
        // Get last 4 words
        StringBuilder sb = new StringBuilder();
        for (int i = words.length - 4; i < words.length; i++) {
            if (sb.length() > 0) {
                sb.append(" ");
            }
            sb.append(words[i]);
        }
        return sb.toString();
    }

    private void getRestorent(String rid) {
        showRestaurantLoading();
        JSONObject jsonObject = new JSONObject();
        try {
            String userId = (user != null && user.getId() != null) ? user.getId() : "0";
            String latitude = (myAddress != null && myAddress.getLatMap() != null) ? myAddress.getLatMap() : "0";
            String longitude = (myAddress != null && myAddress.getLongMap() != null) ? myAddress.getLongMap() : "0";
            
            jsonObject.put("uid", userId);
            jsonObject.put("rid", rid);
            jsonObject.put("fid", swichveg);
            jsonObject.put("lats", latitude);
            jsonObject.put("longs", longitude);
        } catch (Exception e) {
            e.printStackTrace();
        }
        RequestBody bodyRequest = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
        Call<JsonObject> call = APIClient.getInterface().getRestorent(bodyRequest);
        GetResult getResult = new GetResult();
        getResult.setMyListener(this);
        getResult.callForLogin(call, "1");
    }

    private void showRestaurantLoading() {
        try {
            if (binding.shimmerRestorent != null) {
                binding.shimmerRestorent.setVisibility(View.VISIBLE);
            }
            if (binding.imgLoaderGif != null) {
                Glide.with(this)
                        .asGif()
                        .load(R.drawable.comp_1)
                        .into(binding.imgLoaderGif);
            }

            binding.appbar.setVisibility(View.GONE);
            binding.nestedScrollView.setVisibility(View.GONE);
            binding.lvlMenu.setVisibility(View.GONE);
            binding.lvlViewcart.setVisibility(View.GONE);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void hideRestaurantLoading() {
        try {
            if (binding.imgLoaderGif != null) {
                Glide.with(this).clear(binding.imgLoaderGif);
            }
            if (binding.shimmerRestorent != null) {
                binding.shimmerRestorent.setVisibility(View.GONE);
            }

            binding.appbar.setVisibility(View.VISIBLE);
            binding.nestedScrollView.setVisibility(View.VISIBLE);
            binding.lvlMenu.setVisibility(View.VISIBLE);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void adepterUpdate() {
        if (productMainAdapter != null) {
            productMainAdapter.notifyDataSetChanged();
        }
    }

    private void setPopUpWindow(View v) {

        ListPopupWindow popupWindow;
        popupWindow = new ListPopupWindow(this);

        StableArrayAdapter adapter = new StableArrayAdapter(this, R.layout.item_menu);
        popupWindow.setAnchorView(v);
        popupWindow.setAdapter(adapter);
        popupWindow.setWidth(650);
        popupWindow.setHeight(ListPopupWindow.WRAP_CONTENT);
        popupWindow.setModal(true);
        popupWindow.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {

                binding.recyclerProductMain.post(() -> {

                    float y = binding.recyclerProductMain.getY() + binding.recyclerProductMain.getChildAt(position).getY();
                    binding.nestedScrollView.smoothScrollTo(0, (int) y);

                });

                popupWindow.dismiss();
            }
        });
        popupWindow.show();


    }

    public class StableArrayAdapter extends ArrayAdapter<String> {


        LayoutInflater lInflater;


        public StableArrayAdapter(@NonNull Context context, int resource) {
            super(context, resource);
        }


        // пункт списка
        @Override
        public View getView(final int position, View convertView, final ViewGroup parent) {
            lInflater = getLayoutInflater();
            View view = lInflater.inflate(R.layout.item_menu, null);

            if (restorent != null && restorent.getResultData() != null
                    && restorent.getResultData().getProductData() != null) {
                ((TextView) view.findViewById(R.id.shoe_select_text)).setText(
                        "" + restorent.getResultData().getProductData().get(position).getTitle());
                ((TextView) view.findViewById(R.id.size)).setText(
                        "" + restorent.getResultData().getProductData().get(position).getMenuitemData().size());
            }

            return view;
        }

        @Override
        public long getItemId(int position) {
            if (restorent != null && restorent.getResultData() != null
                    && restorent.getResultData().getProductData() != null) {
                return restorent.getResultData().getProductData().size();
            }
            return 0;
        }

        @Override
        public boolean hasStableIds() {
            return true;
        }

        @Override
        public int getCount() {
            if (restorent != null && restorent.getResultData() != null
                    && restorent.getResultData().getProductData() != null) {
                return restorent.getResultData().getProductData().size();
            }
            return 0;
        }

    }


    public void update() {
        List<MenuitemDataItem> itemList = myHelper.getCData();
        if (itemList.size() == 0) {
            binding.lvlViewcart.setVisibility(View.GONE);
            // Keep product cards in sync with cart state so stale "+/- qty" is not shown
            // when View Cart is hidden after order placement/clear-cart.
            adepterUpdate();
        } else {
            binding.lvlViewcart.setVisibility(View.VISIBLE);
            double total = 0;
            double aprice;
            for (MenuitemDataItem item : itemList) {
                aprice = 0;
                if (item.getAddonPrice() != null) {
                    String[] separated = item.getAddonPrice().split(",");
                    for (String price : separated) {
                        try {
                            aprice += Double.parseDouble(price);
                        } catch (NumberFormatException e) {
                            e.printStackTrace();
                        }
                    }
                }
                double temptotal = aprice + item.getPrice();
                total += (temptotal * item.getQty());
            }
            binding.txtTotal.setText(sessionManager.getStringData(SessionManager.currency) + total);
            binding.txtItem.setText(itemList.size() + " " + getString(R.string.item) + " ");
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Re-sync cart bar and all product cells when coming back from cart/order flow.
        update();
        adepterUpdate();
    }

    @Override
    public void callback(JsonObject result, String callNo) {
        try {
            if (callNo.equalsIgnoreCase("1")) {
                hideRestaurantLoading();
                Gson gson = new Gson();
                restorent = gson.fromJson(result.toString(), Restorent.class);
                if (restorent.getResult().equalsIgnoreCase("true")) {
                    RestuarantDataItem restuarantDataItem = restorent.getResultData().getRestuarantData().get(0);

                    binding.appbar.addOnOffsetChangedListener(new AppBarLayout.OnOffsetChangedListener() {
                        boolean isShow = false;
                        int scrollRange = -1;

                        @Override
                        public void onOffsetChanged(AppBarLayout appBarLayout, int verticalOffset) {
                            if (scrollRange == -1) {
                                scrollRange = appBarLayout.getTotalScrollRange();
                            }
                            if (scrollRange + verticalOffset == 0) {
                                binding.toolbarTitle.setText(restuarantDataItem.getRestTitle());
                                isShow = true;
                            } else if (isShow) {
                                binding.toolbarTitle.setText(" ");
                                isShow = false;
                            }
                        }
                    });

                    binding.txtName.setText(restuarantDataItem.getRestTitle());
                    binding.txtDistance.setText(restuarantDataItem.getRestDistance());
                    binding.txtRating.setText(restuarantDataItem.getRestRating());
                    binding.txtTime.setText(restuarantDataItem.getRestDeliverytime() + " " + getString(R.string.mins));
                    binding.txtCost.setText(sessionManager.getStringData(SessionManager.currency) + restuarantDataItem.getRestCostfortwo() + " ");
                    
                    // Show truncated address (last 4 words)
                    String truncatedAddress = getTruncatedAddress(restuarantDataItem.getRestFullAddress());
                    binding.txtFulladdress.setText(truncatedAddress);
                    
                    binding.txtServes.setText(restuarantDataItem.getRestSdesc());

                    // Hide gallery image section in new design
                    binding.crdImge.setVisibility(View.GONE);

                    if (restuarantDataItem.getRestIsVeg() == 1) {
                        binding.lvlPureveg.setVisibility(View.VISIBLE);
                        binding.lvlVegnoveg.setVisibility(View.GONE);
                    } else {
                        binding.lvlPureveg.setVisibility(View.GONE);
                        binding.lvlVegnoveg.setVisibility(View.VISIBLE);
                    }

                    if (restuarantDataItem.getRestLicence() != null && !restuarantDataItem.getRestLicence().isEmpty()) {
                        binding.txtFssai.setText(getString(R.string.lincense) + restuarantDataItem.getRestLicence());
                    } else {
                        binding.imgFas.setVisibility(View.GONE);
                    }

                    binding.txtNameresto.setText(restuarantDataItem.getRestTitle());
                    binding.txtFulladdres.setText(restuarantDataItem.getRestFullAddress());

                    java.util.List<com.cscodetech.foodzippy.model.ProductDataItem> productData =
                            restorent.getResultData().getProductData();
                    if (productData != null) {
                        boolean isFlash = getIntent().getBooleanExtra("is_flash", false);
                        if (isFlash) {
                            java.util.List<com.cscodetech.foodzippy.model.ProductDataItem> filteredData = new java.util.ArrayList<>();
                            for (com.cscodetech.foodzippy.model.ProductDataItem category : productData) {
                                if (category.getMenuitemData() == null) continue;
                                java.util.List<com.cscodetech.foodzippy.model.MenuitemDataItem> filteredItems = new java.util.ArrayList<>();
                                for (com.cscodetech.foodzippy.model.MenuitemDataItem item : category.getMenuitemData()) {
                                    if (item.getPrice() <= 99) filteredItems.add(item);
                                }
                                if (!filteredItems.isEmpty()) {
                                    category.setMenuitemData(filteredItems);
                                    filteredData.add(category);
                                }
                            }
                            isOrderingEnabled = (restuarantDataItem.getRestIsopen() == 1 || restuarantDataItem.getIsPreorder() == 1 || isPreorderFromIntent == 1) ? 1 : 0;
                            cacheOriginalCategoryItems(filteredData);
                        } else {
                            isOrderingEnabled = (restuarantDataItem.getRestIsopen() == 1 || restuarantDataItem.getIsPreorder() == 1 || isPreorderFromIntent == 1) ? 1 : 0;
                            cacheOriginalCategoryItems(productData);
                        }
                        applyMenuFilters();
                    }

                    java.util.List<com.cscodetech.foodzippy.model.CouponItem> coupons =
                            restorent.getResultData().getCoupon();
                    int couponCount = (coupons != null) ? coupons.size() : 0;
                    binding.txtOffer.setText(getString(R.string.offers) + "(" + couponCount + ")");

                    // ---- Offer carousel ----
                    if (coupons != null && !coupons.isEmpty()) {
                        binding.viewpagerOffers.setVisibility(View.VISIBLE);
                        OfferCarouselAdapter offerAdapter = new OfferCarouselAdapter(coupons);
                        binding.viewpagerOffers.setAdapter(offerAdapter);
                        binding.viewpagerOffers.setOrientation(ViewPager2.ORIENTATION_VERTICAL);
                        startOfferAutoScroll(binding.viewpagerOffers, coupons.size());
                    } else {
                        // No coupons from API – hide the carousel cleanly
                        binding.viewpagerOffers.setVisibility(View.GONE);
                    }

                    java.util.List<com.cscodetech.foodzippy.model.ReviewDatum> reviews =
                            restorent.getResultData().getReviewData();
                    if (reviews != null && reviews.size() != 0) {
                        binding.imgNotfound.setVisibility(View.GONE);
                        binding.recyclerReview.setVisibility(View.VISIBLE);
                        binding.recyclerReview.setAdapter(new ReviewAdp(reviews));
                    } else {
                        binding.imgNotfound.setVisibility(View.VISIBLE);
                        binding.recyclerReview.setVisibility(View.GONE);
                    }

                    if (restuarantDataItem.getIsfavourite() == 0) {
                        binding.imgFavrit.setImageResource(R.drawable.ic_favorite_profile);
                    } else {
                        binding.imgFavrit.setImageResource(R.drawable.ic_favorite);
                    }

                    boolean shouldShowPreorder = restuarantDataItem.getIsPreorder() == 1 || isPreorderFromIntent == 1;
                    updatePreorderHeaderLayout(shouldShowPreorder);

                    if (shouldShowPreorder) {
                        // Pre-order restaurant: show badge, allow ordering, show "Pre Order" label
                        if (restuarantDataItem.getRestIsopen() == 0) {
                            binding.txtTime.setText("Pre Order");
                            binding.txtTime.setTextColor(getResources().getColor(R.color.orange));
                        }
                    } else if (restuarantDataItem.getRestIsopen() == 0) {
                        binding.txtTime.setText(getString(R.string.close));
                        binding.txtTime.setTextColor(getResources().getColor(R.color.red));
                        binding.txtDtimesss.setText(getString(R.string.atthemoment));
                    }
                }
            } else if (callNo.equalsIgnoreCase("2")) {
                custPrograssbar.closePrograssBar();
                Gson gson = new Gson();
                RestResponse restResponse = gson.fromJson(result.toString(), RestResponse.class);

                if (restResponse.getResult().equalsIgnoreCase("true")) {
                    if (restorent.getResultData().getRestuarantData().get(0).getIsfavourite() == 1) {
                        restorent.getResultData().getRestuarantData().get(0).setIsfavourite(0);
                    } else {
                        restorent.getResultData().getRestuarantData().get(0).setIsfavourite(1);
                    }
                }
            }
        } catch (Exception e) {
            Log.e("Error-->", e.toString());
        }
    }

    @Override
    public void onCouponItem(String titel, CouponItem couponItem) {
        // Handle coupon item click
    }

    @Override
    public void onClickCategoryItem(String item, int position) {
        // Handle category item click
    }

    /**
     * Show the offer bottom sheet dialog automatically
     * Similar to Swiggy's offer presentation
     */
    private void showOfferBottomSheet() {
        try {
            // Create BottomSheetDialog
            offerBottomSheet = new BottomSheetDialog(this, com.google.android.material.R.style.Theme_Design_BottomSheetDialog);
            
            // Inflate custom layout
            View bottomSheetView = LayoutInflater.from(this)
                    .inflate(R.layout.bottomsheet_offer, null);
            
            // Set the content view
            offerBottomSheet.setContentView(bottomSheetView);
            
            // Setup close button
            ImageView btnClose = bottomSheetView.findViewById(R.id.btn_close);
            if (btnClose != null) {
                btnClose.setOnClickListener(v -> {
                    if (offerBottomSheet != null && offerBottomSheet.isShowing()) {
                        offerBottomSheet.dismiss();
                    }
                });
            }
            
            // Configure bottom sheet behavior - must be done after setContentView
            offerBottomSheet.setOnShowListener(dialogInterface -> {
                BottomSheetDialog dialog = (BottomSheetDialog) dialogInterface;
                View bottomSheet = dialog.findViewById(com.google.android.material.R.id.design_bottom_sheet);
                
                if (bottomSheet != null) {
                    BottomSheetBehavior<View> behavior = BottomSheetBehavior.from(bottomSheet);
                    
                    // Set peek height to 45% of screen height (reduced from 70%)
                    int displayHeight = getResources().getDisplayMetrics().heightPixels;
                    int peekHeight = (int) (displayHeight * 0.45);
                    behavior.setPeekHeight(peekHeight);
                    
                    // Set initial state to expanded
                    behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
                    
                    // Make it expandable and smooth
                    behavior.setSkipCollapsed(false);
                    behavior.setHideable(true);
                    behavior.setDraggable(true);
                    
                    // Set max height to 60% of screen (reduced from 90%)
                    ViewGroup.LayoutParams layoutParams = bottomSheet.getLayoutParams();
                    layoutParams.height = (int) (displayHeight * 0.6);
                    bottomSheet.setLayoutParams(layoutParams);
                }
            });
            
            // Add smooth dimming effect
            if (offerBottomSheet.getWindow() != null) {
                offerBottomSheet.getWindow().setDimAmount(0.5f);
            }
            
            // Show the bottom sheet
            offerBottomSheet.show();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopOfferAutoScroll();
        // Clean up bottom sheets
        if (offerBottomSheet != null && offerBottomSheet.isShowing()) {
            offerBottomSheet.dismiss();
        }
        if (restaurantOfferBottomSheet != null && restaurantOfferBottomSheet.isShowing()) {
            restaurantOfferBottomSheet.dismiss();
        }
    }

    private void startOfferAutoScroll(ViewPager2 vp, int totalItems) {
        stopOfferAutoScroll();
        if (totalItems <= 1) return;
        offerAutoScrollHandler = new Handler(Looper.getMainLooper());
        offerAutoScrollRunnable = new Runnable() {
            @Override
            public void run() {
                int next = (vp.getCurrentItem() + 1) % totalItems;
                vp.setCurrentItem(next, true);
                offerAutoScrollHandler.postDelayed(this, OFFER_SCROLL_INTERVAL);
            }
        };
        offerAutoScrollHandler.postDelayed(offerAutoScrollRunnable, OFFER_SCROLL_INTERVAL);
    }

    private void stopOfferAutoScroll() {
        if (offerAutoScrollHandler != null && offerAutoScrollRunnable != null) {
            offerAutoScrollHandler.removeCallbacks(offerAutoScrollRunnable);
        }
    }

    private void fetchRestaurantOffer(String restId) {
        if (restId == null || restId.isEmpty()) return;
        APIClient.getInterface().getRestaurantOffer(restId).enqueue(new retrofit2.Callback<JsonObject>() {
            @Override
            public void onResponse(retrofit2.Call<JsonObject> call, retrofit2.Response<JsonObject> response) {
                try {
                    if (!response.isSuccessful() || response.body() == null) return;
                    JsonObject body = response.body();
                    String code = body.has("ResponseCode") ? body.get("ResponseCode").getAsString() : "";
                    String result = body.has("Result") ? body.get("Result").getAsString() : "";
                    if (!"200".equals(code) || !"true".equalsIgnoreCase(result)) return;
                    if (!body.has("offer_data") || body.get("offer_data").isJsonNull()) return;

                    com.google.gson.JsonArray offerArray = body.getAsJsonArray("offer_data");
                    if (offerArray == null || offerArray.size() == 0) return;

                    JsonObject offerObj = offerArray.get(0).getAsJsonObject();
                    String imageRelative = offerObj.has("image") ? offerObj.get("image").getAsString() : "";
                    if (imageRelative.isEmpty()) return;

                    // Build full image URL using the same base URL as the API
                    String imageUrl = APIClient.baseUrl + imageRelative;

                    if (!offerShownThisVisit && !isFinishing()) {
                        offerShownThisVisit = true;
                        showRestaurantOfferBottomSheet(imageUrl);
                    }
                } catch (Exception e) {
                    Log.e("RestOffer", "Error parsing offer: " + e.getMessage());
                }
            }

            @Override
            public void onFailure(retrofit2.Call<JsonObject> call, Throwable t) {
                Log.e("RestOffer", "Fetch failed: " + t.getMessage());
            }
        });
    }

    private void showRestaurantOfferBottomSheet(String imageUrl) {
        try {
            Log.d("RestOffer", "Showing bottom sheet with URL: " + imageUrl);

            restaurantOfferBottomSheet = new BottomSheetDialog(this, com.google.android.material.R.style.Theme_Design_BottomSheetDialog);

            View sheetView = LayoutInflater.from(this)
                    .inflate(R.layout.bottomsheet_restaurant_offer, null);

            ImageView imgOffer = sheetView.findViewById(R.id.img_offer);
            ImageView btnClose = sheetView.findViewById(R.id.btn_close_offer);

            btnClose.setOnClickListener(v -> {
                if (restaurantOfferBottomSheet != null && restaurantOfferBottomSheet.isShowing()) {
                    restaurantOfferBottomSheet.dismiss();
                }
            });

            restaurantOfferBottomSheet.setContentView(sheetView);

            restaurantOfferBottomSheet.setOnShowListener(dialogInterface -> {
                BottomSheetDialog dialog = (BottomSheetDialog) dialogInterface;
                View bottomSheet = dialog.findViewById(com.google.android.material.R.id.design_bottom_sheet);
                if (bottomSheet != null) {
                    BottomSheetBehavior<View> behavior = BottomSheetBehavior.from(bottomSheet);
                    behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
                    behavior.setSkipCollapsed(true);
                    behavior.setHideable(true);
                    behavior.setDraggable(true);
                    ViewGroup.LayoutParams lp = bottomSheet.getLayoutParams();
                    lp.height = ViewGroup.LayoutParams.WRAP_CONTENT;
                    bottomSheet.setLayoutParams(lp);
                }

                // Use imgOffer.post() so Glide runs after the view is fully
                // laid out and measured — guarantees non-zero width/height target.
                imgOffer.post(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    Glide.with(RestaurantsActivity.this)
                            .load(imageUrl)
                            .placeholder(R.color.colorgrey)
                            .error(R.color.colorgrey)
                            .into(imgOffer);
                });
            });

            if (restaurantOfferBottomSheet.getWindow() != null) {
                restaurantOfferBottomSheet.getWindow().setDimAmount(0.6f);
            }

            restaurantOfferBottomSheet.show();
        } catch (Exception e) {
            Log.e("RestOffer", "Show bottom sheet error: " + e.getMessage());
        }
    }
}

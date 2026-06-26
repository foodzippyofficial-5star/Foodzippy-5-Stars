package com.cscodetech.foodzippy.fragment;

import static com.cscodetech.foodzippy.utiles.Utility.changeAddress;

import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;

import android.widget.ArrayAdapter;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.VideoView;

import androidx.appcompat.app.AlertDialog;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.PopupMenu;
import androidx.core.view.ViewCompat;
import androidx.core.widget.TextViewCompat;
import android.content.res.ColorStateList;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.PagerSnapHelper;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;
import com.cscodetech.foodzippy.adapter.BannerSliderAdapter;
import com.cscodetech.foodzippy.adapter.CashbackBannerSliderAdapter;
import com.cscodetech.foodzippy.adapter.UrlBannerSliderAdapter;

import com.cscodetech.foodzippy.R;
import com.bumptech.glide.Glide;
import com.facebook.shimmer.ShimmerFrameLayout;
import com.cscodetech.foodzippy.activity.CartActivity;
import com.cscodetech.foodzippy.activity.CorporateRewardsActivity;
import com.cscodetech.foodzippy.activity.DeliveryLocationActivity;
import com.cscodetech.foodzippy.activity.HomeActivity;
import com.cscodetech.foodzippy.activity.OffersActivity;
import com.cscodetech.foodzippy.activity.PlusBenefitsActivity;
import com.cscodetech.foodzippy.activity.ProfileActivity;
import com.cscodetech.foodzippy.activity.RestaurantsActivity;
import com.cscodetech.foodzippy.activity.RestorentListActivity;
import com.cscodetech.foodzippy.activity.StudentRewardsActivity;
import com.cscodetech.foodzippy.adepter.BannerAdp;
import com.cscodetech.foodzippy.adepter.CategoryAdp;
import com.cscodetech.foodzippy.adepter.CuisineAdp;
import com.cscodetech.foodzippy.adepter.PendingOrderBottomAdapter;
import com.cscodetech.foodzippy.adepter.PopularRestaurantsAdp;
import com.cscodetech.foodzippy.adepter.RestaurantsAdp;
import com.cscodetech.foodzippy.adepter.RestaurantWithProductsAdapter;
import com.cscodetech.foodzippy.adepter.ZippyCafeAdapter;
import com.cscodetech.foodzippy.adepter.ZippyTabProductsAdapter;
import com.cscodetech.foodzippy.databinding.FragmentHomeBinding;
import com.cscodetech.foodzippy.model.BannerItem;
import com.cscodetech.foodzippy.model.Home;
import com.cscodetech.foodzippy.model.CashbackBannerResponse;
import com.cscodetech.foodzippy.model.MenuitemDataItem;
import com.cscodetech.foodzippy.model.MyAddress;
import com.cscodetech.foodzippy.model.OfferPopup;
import com.cscodetech.foodzippy.model.Order;
import com.cscodetech.foodzippy.model.OrderHistoryItem;
import com.cscodetech.foodzippy.model.ProductDataItem;
import com.cscodetech.foodzippy.model.Restorent;
import com.cscodetech.foodzippy.model.RestuarantDataItem;
import com.cscodetech.foodzippy.model.AdsBannerResponse;
import com.cscodetech.foodzippy.model.BannerModel;
import com.cscodetech.foodzippy.model.ServicesBannerDatum;
import com.cscodetech.foodzippy.model.User;
import com.cscodetech.foodzippy.model.ZippyCafeItem; 
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.retrofit.GetResult;
import com.cscodetech.foodzippy.map.OrderTrackerActivity;
import com.cscodetech.foodzippy.utiles.BannerHelper;
import com.cscodetech.foodzippy.utiles.CustPrograssbar;
import com.cscodetech.foodzippy.utiles.MyHelper;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.cscodetech.foodzippy.utiles.Utility;
import com.foodzippy.customer.cart.CartManager;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import org.json.JSONObject;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.graphics.drawable.GradientDrawable;
import android.view.animation.LinearInterpolator;
import android.os.Handler;
import android.os.Looper;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class HomeFragment extends Fragment implements CategoryAdp.RecyclerTouchListener, BannerAdp.RecyclerTouchListener, RestaurantsAdp.RecyclerTouchListener, GetResult.MyListener, PopularRestaurantsAdp.RecyclerTouchListener, RestaurantWithProductsAdapter.RecyclerTouchListener, CuisineAdp.CuisineClickListener {

    private static HomeFragment instance;
    
    private FragmentHomeBinding binding;
    SessionManager sessionManager;
    MyAddress myAddress;
    CustPrograssbar custPrograssbar;
    User user;
    RestaurantsAdp restaurantsAdp;
    RestaurantWithProductsAdapter restaurantWithProductsAdapter;
    PopularRestaurantsAdp popularRestaurantsAdp;
    CuisineAdp cuisineAdp;
    private VideoView videoBanner;
    private FrameLayout bannerContainer;
    private BannerHelper bannerHelper;
    private static final String TAG = "HomeFragment";

    // Home offers variables
    private RecyclerView recyclerHomeOffers;
    private com.cscodetech.foodzippy.adepter.HomeOfferAdapter homeOfferAdapter;
    private List<com.cscodetech.foodzippy.model.HomeOffer> homeOfferList = new ArrayList<>();

    // ViewPager2 Banner Slider variables
    private ViewPager2 bannerSliderPager;
    private BannerSliderAdapter bannerSliderAdapter;
    private UrlBannerSliderAdapter urlBannerSliderAdapter;
    private List<Integer> staticBannerList = new ArrayList<>();
    private List<Integer> zippyCafeBannerList = new ArrayList<>();
    private List<String> zippyCafeApiUrls = new ArrayList<>();
    private ServicesBannerDatum originalFoodDeliveryBanner;
    private ServicesBannerDatum zippyCafeApiBanner;
    // Ads banner (img_ad_banner) above "More on Foodzippy"
    private String adsBannerNormalUrl;
    private String adsBannerZippyCafeUrl;
    private static final int AUTO_SCROLL_DELAY = 4000; // used by more-banner slider
    // Banner progress indicator
    private LinearLayout bannerIndicatorsLayout;
    private final List<View> bannerIndicatorProgressViews = new ArrayList<>();
    private ValueAnimator bannerIndicatorAnimator;
    private int currentBannerPage = 0;
    private boolean bannerAutoScrollEnabled = false;
    private static final long BANNER_PAGE_DURATION_MS = 4000L;

    // More on Foodzippy banner slider variables
    private ViewPager2 moreBannerSliderPager;
    private CashbackBannerSliderAdapter moreBannerSliderAdapter;
    private List<CashbackBannerResponse.CashbackBannerItem> moreBannerList = new ArrayList<>();
    // More banner progress indicators
    private LinearLayout moreBannerIndicatorsLayout;
    private final List<View> moreBannerIndicatorProgressViews = new ArrayList<>();
    private ValueAnimator moreBannerIndicatorAnimator;
    private int currentMoreBannerPage = 0;
    private static final long MORE_BANNER_PAGE_DURATION_MS = 4000L;

    // Banner slider variables
    private BannerAdp bannerAdp;
    private List<BannerItem> bannerList = new ArrayList<>();
    private Handler bannerHandler;
    private Runnable bannerRunnable;
    private int currentBannerPosition = 0;
    private static final int BANNER_SCROLL_DELAY = 3000; // 3 seconds
    // API banner progress indicators
    private LinearLayout apiBannerIndicatorsLayout;
    private final List<View> apiBannerIndicatorProgressViews = new ArrayList<>();
    private ValueAnimator apiBannerIndicatorAnimator;
    private int currentApiBannerPage = 0;
    private static final long API_BANNER_PAGE_DURATION_MS = 3000L;
    
    // Search hint rotation
    private Handler hintHandler;
    private Runnable hintRunnable;
    private String[] searchHints = new String[]{"restaurants near you", "top rated restaurants", "fast delivery restaurants"};
    private int hintIndex = 0;
    private static final int HINT_UPDATE_DELAY = 3000; // 3 seconds
    
    public static HomeFragment getInstance() {
        return instance;
    }
    
    // Store original lists for tab filtering
    private List<RestuarantDataItem> allPopularRestaurants;
    private List<RestuarantDataItem> fastDeliveryRestaurants;
    private static final int TAB_TOP_RATED = 0;
    private static final int TAB_FOOD_10_MINS = 1;
    private static final int TAB_ZIPPY_CAFE = 2;
    private static final int SORT_BY_RELEVANCE = 0;
    private static final int SORT_BY_RATING = 1;
    private static final int SORT_BY_DELIVERY_TIME = 2;
    private int selectedHomeTab = TAB_TOP_RATED;
    
    // Cuisine selection
    private String selectedCatId = null;
    private Home currentHomeData = null;
    private boolean isHomeRequestInProgress = false;

    // Cursor pagination
    private String nextCursor = null;
    private boolean isLoadingMore = false;
    private boolean hasMoreData = true;
    private static final int PAGE_LIMIT = 7;
    
    // Cart UI elements
    private LinearLayout lvl_viewcart;
    private TextView txt_item;
    private TextView txt_total;
    private TextView txt_viewcart;
    private MyHelper myHelper;
    private CartManager.CartChangeListener cartChangeListener;
    
    // Veg/Non-Veg filter
    private boolean isVegFilterEnabled = false;
    private List<RestuarantDataItem> allRestaurants = new ArrayList<>();
    private boolean isOpenNowFilterEnabled = false;
    private boolean isNinetyNineStoreFilterEnabled = false;
    private boolean isOffersFilterEnabled = false;
    private boolean isVegOnlyFilterEnabled = false;
    private boolean isRating45PlusFilterEnabled = false;
    private boolean isFastDeliveryFilterEnabled = false;
    private boolean isPremiumFilterEnabled = false;
    private boolean isNewRestaurantFilterEnabled = false;
    private int allRestaurantSortMode = SORT_BY_RELEVANCE;
    
    // ImportantRestaurant (99 store) variables
    private RestuarantDataItem importantRestaurant;
    private List<MenuitemDataItem> importantRestaurantMenuItems = new ArrayList<>();

    // Chatbot Q&A data
    private static final String[] CHATBOT_QUESTIONS = {
        "What are the delivery charges?",
        "Can I track my order?",
        "Do you offer vegetarian options?",
        "What is the minimum order value?",
        "How long is the delivery time?",
        "Can I cancel my order?",
        "Do you have daily offers?"
    };

    private static final String[] CHATBOT_ANSWERS = {
        "Delivery charges depend on your location and restaurant. Typically, it ranges from ₹20 to ₹100. Check during checkout for exact charges.",
        "Yes! You can track your order in real-time. Go to 'Your Orders' and tap on the order to see live location tracking.",
        "We have thousands of vegetarian restaurants and dishes. You can filter by 'Veg' in the restaurant list.",
        "The minimum order value varies by restaurant, usually between ₹100-₹200. You'll see this during checkout.",
        "Most restaurants deliver within 30-45 minutes. You can see the estimated time before placing your order.",
        "You can cancel your order within 1 minute of placing it. After that, contact the restaurant directly.",
        "Yes! Check out the 'Offers' section to see daily deals and discounts from your favorite restaurants."
    };
    
    // ZippyCafe variables
    private RestuarantDataItem zippyCafeRestaurant;
    private List<MenuitemDataItem> zippyCafeMenuItems = new ArrayList<>();
    private PagerSnapHelper zippyPagerSnapHelper;

    // Pending orders tray variables
    private final List<OrderHistoryItem> pendingOrderList = new ArrayList<>();
    private PendingOrderBottomAdapter pendingOrderBottomAdapter;
    private boolean isPendingOrdersExpanded = false;
    private boolean isPendingBarHiddenByScroll = false;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        instance = this;
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        custPrograssbar = new CustPrograssbar();
        sessionManager = new SessionManager(getActivity());
        user = sessionManager.getUserDetails("");
        myHelper = new MyHelper(getActivity());

        setupRecyclerViews();

        myAddress = sessionManager.getAddress();
        updateAddressUI();
        
        // Initialize banner helper (will fetch after home data loads)
        bannerHelper = new BannerHelper(getActivity());
        
        // Setup back to top button
        setupBackToTopButton();
        
        // Setup tabs
        setupTabs();
        
        // Setup cart view
        setupCartView();

        // Setup pending orders tray
        setupPendingOrdersTray();
        
        // Setup veg/non-veg toggle
        setupVegToggle();
        setupAllRestaurantFilterChips();
        
        // Fetch and show offer popup from API only
        fetchOfferPopup();
        
        // Setup window insets for banner to extend into status bar
        setupWindowInsets();

        // Setup banner slider with static banners
        setupBannerSlider();

        // Setup the banner slider above More on Foodzippy
        setupMoreBannerSlider();
        fetchCashbackBanners();
        fetchAdsBanner(0);

        // Render a safe banner immediately so first-open/restart never shows a blank grey hero area.
        showStaticBannerFallback();

        getHome();
        fetchPendingOrders();

        binding.txtAddress.setOnClickListener(v -> startActivity(new Intent(getActivity(), DeliveryLocationActivity.class)));
        
        binding.imgProfile.setOnClickListener(v -> startActivity(new Intent(getActivity(), ProfileActivity.class)));

        if (binding.imgBuyPlus != null) {
            binding.imgBuyPlus.setOnClickListener(v ->
                startActivity(new Intent(getActivity(), PlusBenefitsActivity.class)));
        }

        // Search bar and container click to open SearchBottomSheet
        View.OnClickListener searchClickListener = v -> {
            if (getActivity() == null || getActivity().isFinishing()) return;
            SearchBottomSheet sheet = new SearchBottomSheet();
            sheet.show(getParentFragmentManager(), "search_sheet");
        };
        
        if (binding.searchBar != null) {
            binding.searchBar.setOnClickListener(searchClickListener);
        }
        
        // Also make the parent container clickable
        View searchBarContainer = binding.getRoot().findViewById(R.id.search_bar_container);
        if (searchBarContainer != null) {
            searchBarContainer.setOnClickListener(searchClickListener);
        }

        // Removed old scroll listener that was causing ClassCastException with new adapter

        // Start rotating search hints
        startSearchHintRotation();

        // Keep Zippy sections hidden until API data is available.
        resetZippyCafeSectionsForLoading();

        // Setup More on Foodzippy section click handlers
        setupMoreOnFoodzippySection();

        // Setup chatbot click listener
        setupChatbot();

        return binding.getRoot();
    }

    private void resetZippyCafeSectionsForLoading() {
        if (binding == null) {
            return;
        }

        hidePrimaryZippySection();
        hideSecondaryZippySection();
    }

    private void hidePrimaryZippySection() {
        if (binding == null) {
            return;
        }

        if (binding.zippyCafeSection != null) {
            binding.zippyCafeSection.setVisibility(View.GONE);
        }

        if (binding.recyclerZippyCafe != null) {
            binding.recyclerZippyCafe.setAdapter(null);
        }
    }

    private void hideSecondaryZippySection() {
        if (binding == null) {
            return;
        }

        View zippySection2 = binding.getRoot().findViewById(R.id.zippy_cafe_section_2); 
        if (zippySection2 != null) {
            zippySection2.setVisibility(View.GONE);
        }

        RecyclerView recyclerZippyCafe2 = binding.getRoot().findViewById(R.id.recycler_zippy_cafe_2);
        if (recyclerZippyCafe2 != null) {
            recyclerZippyCafe2.setAdapter(null);
        }
    }

    private void setupRecyclerViews() {
        // Setup banner container and video banner - initially hidden, will be shown when API data loads
        bannerContainer = binding.bannerContainer;
        videoBanner = binding.videoBanner;

        binding.recyclerRestorent.setLayoutManager(new LinearLayoutManager(getActivity(), LinearLayoutManager.VERTICAL, false));
        binding.recyclerRestorent.setItemAnimator(new DefaultItemAnimator());

        // recycler_restorent is inside NestedScrollView — listen on NestedScrollView
        binding.nestedScrollView.setOnScrollChangeListener(
            (androidx.core.widget.NestedScrollView.OnScrollChangeListener)
            (v, scrollX, scrollY, oldScrollX, oldScrollY) -> {
                if (scrollY > oldScrollY) { // scrolling down only
                    int totalContentHeight = v.getChildAt(0).getMeasuredHeight();
                    int visibleHeight = v.getMeasuredHeight();
                    // trigger when within 300px of the bottom
                    if (scrollY >= totalContentHeight - visibleHeight - 300) {
                        loadMoreRestaurants();
                    }
                }
            });

        // Setup popular restaurants recycler with horizontal layout
        if (binding.recyclerPopular != null) {
            binding.recyclerPopular.setLayoutManager(new LinearLayoutManager(getActivity(), LinearLayoutManager.HORIZONTAL, false));
            binding.recyclerPopular.setItemAnimator(new DefaultItemAnimator());
        }

        // Setup cuisines recycler with horizontal layout
        if (binding.recyclerCuisines != null) {
            binding.recyclerCuisines.setLayoutManager(new LinearLayoutManager(getActivity(), LinearLayoutManager.HORIZONTAL, false));
            binding.recyclerCuisines.setItemAnimator(new DefaultItemAnimator());
        }
        
        // Setup banner slider with horizontal layout + paged snapping
        if (binding.recyclerBannerSlider != null) {
            binding.recyclerBannerSlider.setLayoutManager(new LinearLayoutManager(getActivity(), LinearLayoutManager.HORIZONTAL, false));
            binding.recyclerBannerSlider.setItemAnimator(new DefaultItemAnimator());
            new PagerSnapHelper().attachToRecyclerView(binding.recyclerBannerSlider);
        }
        
        // Setup ZippyCafe recycler with horizontal layout
        if (binding.recyclerZippyCafe != null) {
            binding.recyclerZippyCafe.setLayoutManager(new LinearLayoutManager(getActivity(), LinearLayoutManager.HORIZONTAL, false));
            binding.recyclerZippyCafe.setItemAnimator(new DefaultItemAnimator());
        }
        
        // Setup home offers recycler with horizontal layout
        if (binding.recyclerHomeOffers != null) {
            binding.recyclerHomeOffers.setLayoutManager(new LinearLayoutManager(getActivity(), LinearLayoutManager.HORIZONTAL, false));
            binding.recyclerHomeOffers.setItemAnimator(new DefaultItemAnimator());
        }
    }
    
    private void setupOfferDots(int count) {
        if (binding.homeOffersIndicators == null) return;
        binding.homeOffersIndicators.removeAllViews();
        for (int i = 0; i < count; i++) {
            android.view.View dot = new android.view.View(getContext());
            int size = (int) (6 * getResources().getDisplayMetrics().density);
            int margin = (int) (3 * getResources().getDisplayMetrics().density);
            android.widget.LinearLayout.LayoutParams lp =
                    new android.widget.LinearLayout.LayoutParams(size, size);
            lp.setMargins(margin, 0, margin, 0);
            dot.setLayoutParams(lp);
            android.graphics.drawable.GradientDrawable shape = new android.graphics.drawable.GradientDrawable();
            shape.setShape(android.graphics.drawable.GradientDrawable.OVAL);
            shape.setColor(i == 0 ? 0xFFFFFFFF : 0x66FFFFFF);
            dot.setBackground(shape);
            binding.homeOffersIndicators.addView(dot);
        }
        // Highlight dot on scroll
        binding.recyclerHomeOffers.addOnScrollListener(new androidx.recyclerview.widget.RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@androidx.annotation.NonNull androidx.recyclerview.widget.RecyclerView rv, int dx, int dy) {
                androidx.recyclerview.widget.LinearLayoutManager lm =
                        (androidx.recyclerview.widget.LinearLayoutManager) rv.getLayoutManager();
                if (lm == null) return;
                int pos = lm.findFirstVisibleItemPosition();
                for (int i = 0; i < binding.homeOffersIndicators.getChildCount(); i++) {
                    android.graphics.drawable.GradientDrawable d = new android.graphics.drawable.GradientDrawable();
                    d.setShape(android.graphics.drawable.GradientDrawable.OVAL);
                    d.setColor(i == pos ? 0xFFFFFFFF : 0x66FFFFFF);
                    binding.homeOffersIndicators.getChildAt(i).setBackground(d);
                }
            }
        });
    }

    private void fetchFoodDeliveryBanner() {
        Log.d(TAG, "Fetching Food Delivery banner...");
        bannerHelper.fetchBanner("Food Delivery", "Main", new BannerHelper.BannerLoadCallback() {
            @Override
            public void onBannerLoaded(ServicesBannerDatum banner) {
                if (getActivity() == null || binding == null) {
                    Log.e(TAG, "Activity/binding is null, cannot display banner");
                    return;
                }
                Log.d(TAG, "Food Delivery Banner loaded: " + banner.getImg());
                Log.d(TAG, "Banner type: " + banner.getType());
                Log.d(TAG, "Banner status: " + banner.getStatus());

                originalFoodDeliveryBanner = banner;
                // Display the banner - supports mp4, gif, png, jpg
                BannerHelper.displayBanner(getActivity(), banner,
                    binding.imgBanner, binding.videoBanner);

                // Show banner container with animation
                showBannerWithAnimation();
            }

            @Override
            public void onBannerFailed(String error) {
                if (getActivity() == null || binding == null) {
                    Log.e(TAG, "Activity/binding is null, cannot set fallback banner");
                    return;
                }
                Log.e(TAG, "Food Delivery Banner failed: " + error);
                showStaticBannerFallback();
            }
        });
    }

    private void refreshTopHomeVisuals() {
        fetchFoodDeliveryBanner();
        fetchBannerSlider();
        fetchHomeOffers();
    }

    private void showStaticBannerFallback() {
        if (binding == null) {
            return;
        }

        if (binding.videoBanner != null) {
            try {
                binding.videoBanner.stopPlayback();
            } catch (Exception ignored) {
                // Ignore and continue with static image fallback.
            }
            binding.videoBanner.setVisibility(View.GONE);
        }

        if (binding.imgBanner != null) {
            binding.imgBanner.setImageResource(R.drawable.placeholder);
            binding.imgBanner.setVisibility(View.VISIBLE);
        }

        showBannerWithAnimation();
    }
    
    /**
     * Fetch banner slider from API
     */
    private void fetchBannerSlider() {
        Log.d(TAG, "Fetching banner slider...");
        
        Call<JsonObject> call = APIClient.getInterface().getHomeBanners();
        call.enqueue(new retrofit2.Callback<JsonObject>() {
            @Override
            public void onResponse(Call<JsonObject> call, retrofit2.Response<JsonObject> response) {
                if (getActivity() == null || binding == null) return;
                
                try {
                    if (response.body() != null) {
                        Log.d(TAG, "Banner Slider API Response: " + response.body().toString());
                        JsonObject responseObj = response.body();
                        
                        if (responseObj.has("Result") && 
                            responseObj.get("Result").getAsString().equalsIgnoreCase("true") &&
                            responseObj.has("BannerData")) {
                            
                            com.google.gson.JsonArray bannersArray = responseObj.getAsJsonArray("BannerData");
                            if (bannersArray != null && bannersArray.size() > 0) {
                                bannerList.clear();
                                
                                for (int i = 0; i < bannersArray.size(); i++) {
                                    JsonObject bannerObj = bannersArray.get(i).getAsJsonObject();
                                    BannerItem item = new Gson().fromJson(bannerObj, BannerItem.class);
                                    bannerList.add(item);
                                }
                                
                                // Setup adapter
                                bannerAdp = new BannerAdp(getActivity(), bannerList, HomeFragment.this);
                                binding.recyclerBannerSlider.setAdapter(bannerAdp);
                                binding.bannerSliderApiContainer.setVisibility(View.VISIBLE);
                                // Setup progress indicators and start auto-advance
                                currentApiBannerPage = 0;
                                apiBannerIndicatorsLayout = binding.getRoot().findViewById(R.id.api_banner_indicators);
                                buildApiBannerIndicators(bannerList.size());
                                binding.recyclerBannerSlider.clearOnScrollListeners();
                                binding.recyclerBannerSlider.addOnScrollListener(new RecyclerView.OnScrollListener() {
                                    @Override
                                    public void onScrollStateChanged(RecyclerView recyclerView, int newState) {
                                        if (newState != RecyclerView.SCROLL_STATE_IDLE) return;
                                        LinearLayoutManager lm = (LinearLayoutManager) recyclerView.getLayoutManager();
                                        if (lm == null) return;
                                        int pos = lm.findFirstCompletelyVisibleItemPosition();
                                        if (pos < 0) pos = lm.findFirstVisibleItemPosition();
                                        if (pos >= 0 && pos != currentApiBannerPage) {
                                            currentApiBannerPage = pos;
                                            cancelApiBannerAnimation();
                                            updateApiBannerIndicatorStates(pos);
                                            startApiBannerIndicatorProgress(pos);
                                        }
                                    }
                                });
                                if (bannerList.size() > 1) {
                                    startApiBannerIndicatorProgress(0);
                                }
                                Log.d(TAG, "Banner slider loaded: " + bannerList.size() + " banners");
                            }
                        }
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error parsing banner slider: " + e.getMessage());
                }
            }
            
            @Override
            public void onFailure(Call<JsonObject> call, Throwable t) {
                Log.e(TAG, "Banner slider API failed: " + t.getMessage());
            }
        });
    }
    
    /**
     * Start auto-scroll for banner slider
     */
    private void startBannerAutoScroll() {
        bannerHandler = new Handler(Looper.getMainLooper());
        bannerRunnable = new Runnable() {
            @Override
            public void run() {
                if (binding != null && binding.recyclerBannerSlider != null && bannerList != null && bannerList.size() > 0) {
                    currentBannerPosition++;
                    if (currentBannerPosition >= bannerList.size()) {
                        currentBannerPosition = 0;
                    }
                    binding.recyclerBannerSlider.smoothScrollToPosition(currentBannerPosition);
                    bannerHandler.postDelayed(this, BANNER_SCROLL_DELAY);
                }
            }
        };
        bannerHandler.postDelayed(bannerRunnable, BANNER_SCROLL_DELAY);
    }
    
    /**
     * Stop auto-scroll for banner slider
     */
    private void stopBannerAutoScroll() {
        if (bannerHandler != null && bannerRunnable != null) {
            bannerHandler.removeCallbacks(bannerRunnable);
        }
        cancelApiBannerAnimation();
        cancelMoreBannerAnimation();
    }

    private void cancelApiBannerAnimation() {
        if (apiBannerIndicatorAnimator != null) {
            apiBannerIndicatorAnimator.cancel();
            apiBannerIndicatorAnimator = null;
        }
    }

    private void buildApiBannerIndicators(int count) {
        if (apiBannerIndicatorsLayout == null) return;
        apiBannerIndicatorsLayout.removeAllViews();
        apiBannerIndicatorProgressViews.clear();
        if (count <= 1) {
            apiBannerIndicatorsLayout.setVisibility(View.GONE);
            return;
        }
        apiBannerIndicatorsLayout.setVisibility(View.VISIBLE);
        int inactiveW = dpToPx(12);
        int activeW = dpToPx(36);
        int h = dpToPx(5);
        int margin = dpToPx(4);
        for (int i = 0; i < count; i++) {
            FrameLayout dot = new FrameLayout(getContext());
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    i == currentApiBannerPage ? activeW : inactiveW, h);
            lp.setMargins(margin, 0, margin, 0);
            dot.setLayoutParams(lp);
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(Color.parseColor("#33000000"));
            bg.setCornerRadius(dpToPx(5));
            dot.setBackground(bg);
            View pv = new View(getContext());
            FrameLayout.LayoutParams fp = new FrameLayout.LayoutParams(
                    i < currentApiBannerPage ? activeW : 0, ViewGroup.LayoutParams.MATCH_PARENT);
            pv.setLayoutParams(fp);
            GradientDrawable pgd = new GradientDrawable();
            pgd.setColor(Color.BLACK);
            pgd.setCornerRadius(dpToPx(5));
            pv.setBackground(pgd);
            dot.addView(pv);
            apiBannerIndicatorsLayout.addView(dot);
            apiBannerIndicatorProgressViews.add(pv);
        }
    }

    private void startApiBannerIndicatorProgress(int index) {
        cancelApiBannerAnimation();
        if (apiBannerIndicatorsLayout == null || bannerList == null || bannerList.size() <= 1
                || index >= apiBannerIndicatorProgressViews.size()) return;
        View progressView = apiBannerIndicatorProgressViews.get(index);
        int targetW = dpToPx(36);
        apiBannerIndicatorAnimator = ValueAnimator.ofInt(0, targetW);
        apiBannerIndicatorAnimator.setDuration(API_BANNER_PAGE_DURATION_MS);
        apiBannerIndicatorAnimator.setInterpolator(new LinearInterpolator());
        apiBannerIndicatorAnimator.addUpdateListener(anim -> {
            int w = (int) anim.getAnimatedValue();
            ViewGroup.LayoutParams p = progressView.getLayoutParams();
            p.width = w;
            progressView.requestLayout();
        });
        final boolean[] wasCancelled = {false};
        apiBannerIndicatorAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationCancel(Animator animation) {
                wasCancelled[0] = true;
            }
            @Override
            public void onAnimationEnd(Animator animation) {
                if (wasCancelled[0] || binding == null
                        || binding.recyclerBannerSlider == null || bannerList == null) return;
                int next = (index + 1) % bannerList.size();
                binding.recyclerBannerSlider.smoothScrollToPosition(next);
                // scroll listener will detect SCROLL_STATE_IDLE and advance indicators
            }
        });
        apiBannerIndicatorAnimator.start();
    }

    private void updateApiBannerIndicatorStates(int activeIndex) {
        if (apiBannerIndicatorsLayout == null || apiBannerIndicatorProgressViews.isEmpty()) return;
        int inactiveW = dpToPx(12);
        int activeW = dpToPx(36);
        for (int i = 0; i < apiBannerIndicatorsLayout.getChildCount()
                && i < apiBannerIndicatorProgressViews.size(); i++) {
            View dot = apiBannerIndicatorsLayout.getChildAt(i);
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) dot.getLayoutParams();
            View pv = apiBannerIndicatorProgressViews.get(i);
            ViewGroup.LayoutParams fp = pv.getLayoutParams();
            if (i == activeIndex) {
                lp.width = activeW;
                fp.width = 0;
            } else if (i < activeIndex) {
                lp.width = inactiveW;
                fp.width = inactiveW;
            } else {
                lp.width = inactiveW;
                fp.width = 0;
            }
            dot.setLayoutParams(lp);
            pv.requestLayout();
        }
    }

    /**
     * Fetch important items from API and display in the offer cards section
     */
    private void fetchHomeOffers() {
        Log.d(TAG, "Fetching important items...");

        Call<JsonObject> call = APIClient.getInterface().getImportantItems();
        call.enqueue(new retrofit2.Callback<JsonObject>() {
            @Override
            public void onResponse(Call<JsonObject> call, retrofit2.Response<JsonObject> response) {
                if (getActivity() == null || binding == null) return;

                try {
                    if (response.body() == null) return;
                    JsonObject responseObj = response.body();
                    Log.d(TAG, "Important items response: " + responseObj.toString());

                    if (responseObj.has("ResponseCode") &&
                            responseObj.get("ResponseCode").getAsString().equals("200") &&
                            responseObj.has("ImportantItemsData")) {

                        com.google.gson.JsonArray itemsArray = responseObj.getAsJsonArray("ImportantItemsData");
                        if (itemsArray == null || itemsArray.size() == 0) return;

                        List<com.cscodetech.foodzippy.model.ImportantItem> importantItems = new java.util.ArrayList<>();
                        for (int i = 0; i < itemsArray.size(); i++) {
                            com.cscodetech.foodzippy.model.ImportantItem item =
                                    new Gson().fromJson(itemsArray.get(i), com.cscodetech.foodzippy.model.ImportantItem.class);
                            importantItems.add(item);
                        }

                        com.cscodetech.foodzippy.adepter.ImportantItemsAdapter adapter =
                                new com.cscodetech.foodzippy.adepter.ImportantItemsAdapter(getActivity(), importantItems);

                        adapter.setOnItemClickListener(item -> {
                            showItemDetailSheet(item.getItemId());
                        });

                        binding.recyclerHomeOffers.setAdapter(adapter);
                        binding.layoutHomeOffers.setVisibility(View.VISIBLE);
                        setupOfferDots(importantItems.size());

                        Log.d(TAG, "Important items loaded: " + importantItems.size());
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error parsing important items: " + e.getMessage());
                    e.printStackTrace();
                }
            }

            @Override
            public void onFailure(Call<JsonObject> call, Throwable t) {
                Log.e(TAG, "Important items API failed: " + t.getMessage());
            }
        });
    }

    // Start rotating the search EditText hint every HINT_UPDATE_DELAY milliseconds
    private void startSearchHintRotation() {
        try {
            if (hintHandler == null) hintHandler = new Handler(Looper.getMainLooper());
            hintRunnable = new Runnable() {
                @Override
                public void run() {
                    if (binding != null && binding.searchBar != null) {
                        String hint = "Search for '" + searchHints[hintIndex] + "'";
                        binding.searchBar.setHint(hint);
                        hintIndex = (hintIndex + 1) % searchHints.length;
                        hintHandler.postDelayed(this, HINT_UPDATE_DELAY);
                    }
                }
            };
            hintHandler.post(hintRunnable);
        } catch (Exception e) {
            Log.e(TAG, "startSearchHintRotation error: " + e.getMessage());
        }
    }

    private void stopSearchHintRotation() {
        try {
            if (hintHandler != null && hintRunnable != null) {
                hintHandler.removeCallbacks(hintRunnable);
            }
        } catch (Exception e) {
            Log.e(TAG, "stopSearchHintRotation error: " + e.getMessage());
        } finally {
            hintHandler = null;
            hintRunnable = null;
        }
    }

    private void updateSearchHintsFromRestaurants(List<RestuarantDataItem> restaurants) {
        if (restaurants == null || restaurants.isEmpty()) return;
        List<String> names = new ArrayList<>();
        for (RestuarantDataItem r : restaurants) {
            String name = r.getRestTitle();
            if (name != null && !name.trim().isEmpty()) {
                names.add(name.trim());
            }
        }
        if (!names.isEmpty()) {
            searchHints = names.toArray(new String[0]);
            hintIndex = 0;
        }
    }

    /**
     * Setup window insets to make banner extend behind status bar/notch
     * This prevents white gap at top by extending banner height instead of using padding
     */
    private void setupWindowInsets() {
        View bannerView = binding.bannerContainer;
        View overlayContent = binding.bannerOverlay;

        ViewCompat.setOnApplyWindowInsetsListener(bannerView, (v, insets) -> {
            int statusBarHeight = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top;

            if (statusBarHeight > 0) {
                // ✅ INCREASE banner height by statusBarHeight (fills behind notch - NO white gap)
                ViewGroup.LayoutParams bannerParams = bannerView.getLayoutParams();
                int originalHeight = dpToPx(380); // 380dp from XML
                bannerParams.height = originalHeight + statusBarHeight;
                bannerView.setLayoutParams(bannerParams);

                // ✅ Push overlay content down by statusBarHeight (prevents overlap with status bar)
                overlayContent.setPadding(
                        overlayContent.getPaddingLeft(),
                        statusBarHeight + dpToPx(16), // Status bar height + 16dp base padding
                        overlayContent.getPaddingRight(),
                        overlayContent.getPaddingBottom()
                );

                Log.d(TAG, "Window insets applied - Status bar height: " + statusBarHeight + "px, Banner height: " + (originalHeight + statusBarHeight) + "px");
            }

            return WindowInsetsCompat.CONSUMED;
        });

        // ✅ Request insets to be dispatched immediately
        ViewCompat.requestApplyInsets(bannerView);
    }

    /**
     * Convert dp to pixels
     */
    private int dpToPx(int dp) {
        return (int) (dp * getResources().getDisplayMetrics().density);
    }

    private void setupBannerSlider() {
        bannerSliderPager = binding.getRoot().findViewById(R.id.banner_slider_pager);
        bannerIndicatorsLayout = binding.getRoot().findViewById(R.id.banner_indicators);

        if (bannerSliderPager == null) {
            Log.e(TAG, "banner_slider_pager not found in layout");
            return;
        }

        bannerSliderPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                currentBannerPage = position;
                cancelIndicatorAnimation();
                updateIndicatorStates(position);
                if (bannerAutoScrollEnabled) {
                    startIndicatorProgress(position);
                }
            }
        });

        bannerSliderPager.setPageTransformer(new ZoomOutPageTransformer());

        // Add static banners
        staticBannerList.clear();
        staticBannerList.add(R.drawable.flat_banner_2);

        zippyCafeBannerList.clear();
        zippyCafeBannerList.add(R.drawable.zippy_cafe_banner);

        applyBannerSliderList(staticBannerList, true);

        Log.d(TAG, "Banner slider initialized with " + staticBannerList.size() + " banners");
    }

    private void applyBannerSliderList(List<Integer> banners, boolean enableAutoScroll) {
        if (bannerSliderPager == null || banners == null || banners.isEmpty()) {
            return;
        }

        if (bannerSliderAdapter == null) {
            bannerSliderAdapter = new BannerSliderAdapter(getActivity(), banners);
            bannerSliderPager.setAdapter(bannerSliderAdapter);
        } else {
            bannerSliderAdapter.updateList(banners);
        }

        bannerSliderPager.setCurrentItem(0, false);
        restartBannerSliderAutoScroll(enableAutoScroll && banners.size() > 1);
    }

    private void restartBannerSliderAutoScroll(boolean enableAutoScroll) {
        cancelIndicatorAnimation();
        bannerAutoScrollEnabled = enableAutoScroll;
        currentBannerPage = 0;
        if (bannerSliderPager != null) {
            bannerSliderPager.setCurrentItem(0, false);
        }
        buildBannerIndicators();
        if (enableAutoScroll && bannerSliderAdapter != null && bannerSliderAdapter.getItemCount() > 1) {
            startIndicatorProgress(0);
        }
    }

    private void setupMoreBannerSlider() {
        if (binding == null) {
            return;
        }

        moreBannerSliderPager = binding.getRoot().findViewById(R.id.more_banner_slider_pager);
        moreBannerIndicatorsLayout = binding.getRoot().findViewById(R.id.more_banner_indicators);
        if (moreBannerSliderPager == null) {
            Log.e(TAG, "more_banner_slider_pager not found in layout");
            return;
        }

        moreBannerList.clear();
        moreBannerList.add(new CashbackBannerResponse.CashbackBannerItem());

        moreBannerSliderAdapter = new CashbackBannerSliderAdapter(getActivity(), moreBannerList, bannerItem -> {
            if (getActivity() == null || bannerItem == null) {
                return;
            }

            String cashbackType = bannerItem.getCashbackType();
            if (cashbackType != null && cashbackType.equalsIgnoreCase("Corporate")) {
                startActivity(new Intent(getActivity(), CorporateRewardsActivity.class));
            } else if (cashbackType != null && cashbackType.equalsIgnoreCase("Student")) {
                startActivity(new Intent(getActivity(), StudentRewardsActivity.class));
            }
        });
        moreBannerSliderPager.setAdapter(moreBannerSliderAdapter);

        moreBannerSliderPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                currentMoreBannerPage = position;
                cancelMoreBannerAnimation();
                updateMoreBannerIndicatorStates(position);
                startMoreBannerIndicatorProgress(position);
            }
        });

        Log.d(TAG, "More banner slider initialized with " + moreBannerList.size() + " banners");
    }

    private void fetchCashbackBanners() {
        try {
            APIClient.getInterface().getCashbackBanners().enqueue(new retrofit2.Callback<JsonObject>() {
                @Override
                public void onResponse(@NonNull retrofit2.Call<JsonObject> call, @NonNull retrofit2.Response<JsonObject> response) {
                    if (!response.isSuccessful() || response.body() == null || binding == null) {
                        return;
                    }

                    try {
                        CashbackBannerResponse bannerResponse = new Gson().fromJson(response.body().toString(), CashbackBannerResponse.class);
                        if (bannerResponse == null
                                || (!"true".equalsIgnoreCase(bannerResponse.getResult()) && !"200".equalsIgnoreCase(bannerResponse.getResponseCode()))) {
                            return;
                        }

                        List<CashbackBannerResponse.CashbackBannerItem> banners = bannerResponse != null ? bannerResponse.getBanners() : null;

                        if (banners == null || banners.isEmpty()) {
                            return;
                        }

                        moreBannerList.clear();
                        for (CashbackBannerResponse.CashbackBannerItem item : banners) {
                            if (item != null && item.getStatus() == 1) {
                                moreBannerList.add(item);
                            }
                        }

                        if (moreBannerSliderAdapter != null) {
                            moreBannerSliderAdapter.updateList(moreBannerList);
                            currentMoreBannerPage = 0;
                            if (moreBannerSliderPager != null) {
                                moreBannerSliderPager.setCurrentItem(0, false);
                            }
                            buildMoreBannerIndicators(moreBannerList.size());
                            startMoreBannerIndicatorProgress(0);
                        }
                    } catch (Exception parseException) {
                        Log.e(TAG, "Failed to parse cashback banners", parseException);
                    }
                }

                @Override
                public void onFailure(@NonNull retrofit2.Call<JsonObject> call, @NonNull Throwable throwable) {
                    Log.w(TAG, "Cashback banner API failed", throwable);
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "Unable to fetch cashback banners", e);
        }
    }

    private void cancelMoreBannerAnimation() {
        if (moreBannerIndicatorAnimator != null) {
            moreBannerIndicatorAnimator.cancel();
            moreBannerIndicatorAnimator = null;
        }
    }

    private void buildMoreBannerIndicators(int count) {
        if (moreBannerIndicatorsLayout == null) return;
        moreBannerIndicatorsLayout.removeAllViews();
        moreBannerIndicatorProgressViews.clear();
        if (count <= 1) {
            moreBannerIndicatorsLayout.setVisibility(View.GONE);
            return;
        }
        moreBannerIndicatorsLayout.setVisibility(View.VISIBLE);
        int inactiveW = dpToPx(12);
        int activeW = dpToPx(36);
        int h = dpToPx(5);
        int margin = dpToPx(4);
        for (int i = 0; i < count; i++) {
            FrameLayout dot = new FrameLayout(getContext());
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    i == currentMoreBannerPage ? activeW : inactiveW, h);
            lp.setMargins(margin, 0, margin, 0);
            dot.setLayoutParams(lp);
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(Color.parseColor("#33000000"));
            bg.setCornerRadius(dpToPx(5));
            dot.setBackground(bg);
            View pv = new View(getContext());
            FrameLayout.LayoutParams fp = new FrameLayout.LayoutParams(
                    i < currentMoreBannerPage ? activeW : 0, ViewGroup.LayoutParams.MATCH_PARENT);
            pv.setLayoutParams(fp);
            GradientDrawable pgd = new GradientDrawable();
            pgd.setColor(Color.BLACK);
            pgd.setCornerRadius(dpToPx(5));
            pv.setBackground(pgd);
            dot.addView(pv);
            moreBannerIndicatorsLayout.addView(dot);
            moreBannerIndicatorProgressViews.add(pv);
        }
    }

    private void startMoreBannerIndicatorProgress(int index) {
        cancelMoreBannerAnimation();
        if (moreBannerIndicatorsLayout == null || moreBannerSliderAdapter == null
                || moreBannerSliderAdapter.getItemCount() <= 1
                || index >= moreBannerIndicatorProgressViews.size()) return;
        View progressView = moreBannerIndicatorProgressViews.get(index);
        int targetW = dpToPx(36);
        moreBannerIndicatorAnimator = ValueAnimator.ofInt(0, targetW);
        moreBannerIndicatorAnimator.setDuration(MORE_BANNER_PAGE_DURATION_MS);
        moreBannerIndicatorAnimator.setInterpolator(new LinearInterpolator());
        moreBannerIndicatorAnimator.addUpdateListener(anim -> {
            int w = (int) anim.getAnimatedValue();
            ViewGroup.LayoutParams p = progressView.getLayoutParams();
            p.width = w;
            progressView.requestLayout();
        });
        final boolean[] wasCancelled = {false};
        moreBannerIndicatorAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationCancel(Animator animation) {
                wasCancelled[0] = true;
            }

            @Override
            public void onAnimationEnd(Animator animation) {
                if (wasCancelled[0] || binding == null || moreBannerSliderPager == null
                        || moreBannerSliderAdapter == null) return;
                int next = (index + 1) % moreBannerSliderAdapter.getItemCount();
                moreBannerSliderPager.setCurrentItem(next, true);
            }
        });
        moreBannerIndicatorAnimator.start();
    }

    private void updateMoreBannerIndicatorStates(int activeIndex) {
        if (moreBannerIndicatorsLayout == null || moreBannerIndicatorProgressViews.isEmpty()) return;
        int inactiveW = dpToPx(12);
        int activeW = dpToPx(36);
        for (int i = 0; i < moreBannerIndicatorsLayout.getChildCount()
                && i < moreBannerIndicatorProgressViews.size(); i++) {
            View dot = moreBannerIndicatorsLayout.getChildAt(i);
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) dot.getLayoutParams();
            View pv = moreBannerIndicatorProgressViews.get(i);
            ViewGroup.LayoutParams fp = pv.getLayoutParams();
            if (i == activeIndex) {
                lp.width = activeW;
                fp.width = 0;
            } else if (i < activeIndex) {
                lp.width = inactiveW;
                fp.width = inactiveW;
            } else {
                lp.width = inactiveW;
                fp.width = 0;
            }
            dot.setLayoutParams(lp);
            pv.requestLayout();
        }
    }

    private void cancelIndicatorAnimation() {
        if (bannerIndicatorAnimator != null) {
            bannerIndicatorAnimator.cancel();
            bannerIndicatorAnimator = null;
        }
    }

    private void buildBannerIndicators() {
        if (bannerIndicatorsLayout == null || bannerSliderAdapter == null) return;
        bannerIndicatorsLayout.removeAllViews();
        bannerIndicatorProgressViews.clear();
        int count = bannerSliderAdapter.getItemCount();
        if (count <= 1) {
            bannerIndicatorsLayout.setVisibility(View.GONE);
            return;
        }
        bannerIndicatorsLayout.setVisibility(View.VISIBLE);
        int inactiveW = dpToPx(6);
        int activeW = dpToPx(20);
        int h = dpToPx(4);
        int margin = dpToPx(3);
        for (int i = 0; i < count; i++) {
            FrameLayout dot = new FrameLayout(getContext());
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    i == currentBannerPage ? activeW : inactiveW, h);
            lp.setMargins(margin, 0, margin, 0);
            dot.setLayoutParams(lp);
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(Color.parseColor("#66FFFFFF"));
            bg.setCornerRadius(dpToPx(4));
            dot.setBackground(bg);
            View progressView = new View(getContext());
            FrameLayout.LayoutParams fp = new FrameLayout.LayoutParams(
                    i < currentBannerPage ? activeW : 0, ViewGroup.LayoutParams.MATCH_PARENT);
            progressView.setLayoutParams(fp);
            GradientDrawable pgd = new GradientDrawable();
            pgd.setColor(Color.WHITE);
            pgd.setCornerRadius(dpToPx(4));
            progressView.setBackground(pgd);
            dot.addView(progressView);
            bannerIndicatorsLayout.addView(dot);
            bannerIndicatorProgressViews.add(progressView);
        }
    }

    private void startIndicatorProgress(int index) {
        cancelIndicatorAnimation();
        if (bannerIndicatorsLayout == null || !bannerAutoScrollEnabled
                || bannerSliderAdapter == null || bannerSliderAdapter.getItemCount() <= 1
                || index >= bannerIndicatorProgressViews.size()) return;
        View progressView = bannerIndicatorProgressViews.get(index);
        int targetW = dpToPx(20);
        bannerIndicatorAnimator = ValueAnimator.ofInt(0, targetW);
        bannerIndicatorAnimator.setDuration(BANNER_PAGE_DURATION_MS);
        bannerIndicatorAnimator.setInterpolator(new LinearInterpolator());
        bannerIndicatorAnimator.addUpdateListener(anim -> {
            int w = (int) anim.getAnimatedValue();
            ViewGroup.LayoutParams p = progressView.getLayoutParams();
            p.width = w;
            progressView.requestLayout();
        });
        final boolean[] cancelled = {false};
        bannerIndicatorAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationCancel(Animator animation) {
                cancelled[0] = true;
            }

            @Override
            public void onAnimationEnd(Animator animation) {
                if (cancelled[0] || !bannerAutoScrollEnabled) return;
                if (bannerSliderPager != null && bannerSliderAdapter != null) {
                    int next = (index + 1) % bannerSliderAdapter.getItemCount();
                    bannerSliderPager.setCurrentItem(next, true);
                }
            }
        });
        bannerIndicatorAnimator.start();
    }

    private void updateIndicatorStates(int activeIndex) {
        if (bannerIndicatorsLayout == null || bannerIndicatorProgressViews.isEmpty()) return;
        int inactiveW = dpToPx(6);
        int activeW = dpToPx(20);
        for (int i = 0; i < bannerIndicatorsLayout.getChildCount()
                && i < bannerIndicatorProgressViews.size(); i++) {
            View dot = bannerIndicatorsLayout.getChildAt(i);
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) dot.getLayoutParams();
            View pv = bannerIndicatorProgressViews.get(i);
            ViewGroup.LayoutParams fp = pv.getLayoutParams();
            if (i == activeIndex) {
                lp.width = activeW;
                fp.width = 0;
            } else if (i < activeIndex) {
                lp.width = inactiveW;
                fp.width = inactiveW;
            } else {
                lp.width = inactiveW;
                fp.width = 0;
            }
            dot.setLayoutParams(lp);
            pv.requestLayout();
        }
    }



    private void updateAddressUI() {
        if (myAddress != null) {
            if (myAddress.getType() != null) {
                binding.txtType.setVisibility(View.VISIBLE);
                binding.txtType.setText(myAddress.getType());
            } else {
                binding.txtType.setVisibility(View.GONE);
            }
            binding.txtAddress.setText(myAddress.getAddress());
        } else {
            binding.txtType.setVisibility(View.GONE);
            binding.txtAddress.setText("Select Address");
        }
    }

    public void refreshAddressFromSession() {
        if (sessionManager == null || binding == null || !isAdded()) {
            return;
        }

        myAddress = sessionManager.getAddress();
        updateAddressUI();
        getHome();
    }

    private void updateAllRestaurantsHeaderCount(int count) {
        if (binding == null || binding.txtAllRestaurantsTitle == null) {
            return;
        }

        int safeCount = Math.max(count, 0);
        String baseTitle = getString(R.string.all_restaurants);
        binding.txtAllRestaurantsTitle.setText(baseTitle + " (" + safeCount + ")");
    }

    private void getHome() {
        nextCursor = null;
        hasMoreData = true;
        isLoadingMore = false;
        zippyCafeApiUrls.clear();
        zippyCafeApiBanner = null;
        adsBannerNormalUrl = null;
        adsBannerZippyCafeUrl = null;
        getHomeWithCategory(null);
    }
    
    private void getHomeWithCategory(String catId) {
        Log.d(TAG, "Starting getHome API call with catId: " + catId);
        isHomeRequestInProgress = true;
        
        // Show shimmer for restaurants and hide recyclerview
        if (binding.shimmerRestaurantsContainer != null) {
            binding.shimmerRestaurantsContainer.startShimmer();
            binding.shimmerRestaurantsContainer.setVisibility(View.VISIBLE);
        }
        if (binding.recyclerRestorent != null) {
            binding.recyclerRestorent.setVisibility(View.GONE);
        }
        
        JSONObject jsonObject = new JSONObject();
        try {
            // Handle guest users with null user/address
            String userId = (user != null && user.getId() != null) ? user.getId() : "0";
            String latitude = (myAddress != null && myAddress.getLatMap() != null) ? myAddress.getLatMap() : "0";
            String longitude = (myAddress != null && myAddress.getLongMap() != null) ? myAddress.getLongMap() : "0";
            
            jsonObject.put("uid", userId);
            jsonObject.put("lats", latitude);
            jsonObject.put("longs", longitude);
            jsonObject.put("service_type", "Food Delivery");
            jsonObject.put("delivery_type", "food");
            jsonObject.put("limit", PAGE_LIMIT);

            // Add catid if cuisine is selected
            if (catId != null && !catId.isEmpty()) {
                jsonObject.put("catid", catId);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        RequestBody bodyRequest = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
        Call<JsonObject> call = APIClient.getInterface().getHome(bodyRequest);
        GetResult getResult = new GetResult();
        getResult.setMyListener(this);
        // Use catId parameter directly to determine callNo
        getResult.callForLogin(call, (catId != null && !catId.isEmpty()) ? "2" : "1");
    }

    private void loadMoreRestaurants() {
        if (isLoadingMore || !hasMoreData || nextCursor == null || nextCursor.isEmpty()) return;
        isLoadingMore = true;
        JSONObject jsonObject = new JSONObject();
        try {
            String userId = (user != null && user.getId() != null) ? user.getId() : "0";
            String latitude = (myAddress != null && myAddress.getLatMap() != null) ? myAddress.getLatMap() : "0";
            String longitude = (myAddress != null && myAddress.getLongMap() != null) ? myAddress.getLongMap() : "0";
            jsonObject.put("uid", userId);
            jsonObject.put("lats", latitude);
            jsonObject.put("longs", longitude);
            jsonObject.put("service_type", "Food Delivery");
            jsonObject.put("delivery_type", "food");
            jsonObject.put("limit", PAGE_LIMIT);
            jsonObject.put("cursor", nextCursor);
            if (selectedCatId != null && !selectedCatId.isEmpty()) {
                jsonObject.put("catid", selectedCatId);
            }
        } catch (Exception e) {
            isLoadingMore = false;
            return;
        }
        RequestBody bodyRequest = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
        Call<JsonObject> call = APIClient.getInterface().getHome(bodyRequest);
        GetResult getResult = new GetResult();
        getResult.setMyListener(this);
        getResult.callForLogin(call, "5");
    }

    private void updatePaginationState(Home home) {
        if (home == null || home.getResultData() == null) {
            hasMoreData = false;
            nextCursor = null;
            return;
        }
        com.cscodetech.foodzippy.model.Pagination pag = home.getResultData().getPagination();
        if (pag == null) {
            hasMoreData = false;
            nextCursor = null;
            return;
        }
        hasMoreData = pag.isHasMore();
        nextCursor = pag.getNextCursor();
        Log.d(TAG, "Pagination — offset=" + pag.getCurrentOffset()
                + " total=" + pag.getTotalRestaurants()
                + " hasMore=" + hasMoreData
                + " cursor=" + nextCursor);
    }

    @Override
    public void callback(JsonObject result, String callNo) {
        try {
            Log.d(TAG, "Callback received for callNo: " + callNo);
            custPrograssbar.closePrograssBar();

            if ("1".equalsIgnoreCase(callNo) || "2".equalsIgnoreCase(callNo)) {
                isHomeRequestInProgress = false;
            }

            // Guard: fragment may have been destroyed before response arrived
            if (binding == null) return;
            // Guard: network failure delivers null result
            if (result == null) {
                if (binding.shimmerRestaurantsContainer != null) {
                    binding.shimmerRestaurantsContainer.stopShimmer();
                    binding.shimmerRestaurantsContainer.setVisibility(View.GONE);
                }
                if (binding.recyclerRestorent != null) {
                    binding.recyclerRestorent.setVisibility(View.VISIBLE);
                }
                showStaticBannerFallback();
                return;
            }

            // Stop and hide shimmer
            if (binding.shimmerRestaurantsContainer != null) {
                binding.shimmerRestaurantsContainer.stopShimmer();
                binding.shimmerRestaurantsContainer.setVisibility(View.GONE);
            }
            if (binding.recyclerRestorent != null) {
                binding.recyclerRestorent.setVisibility(View.VISIBLE);
            }

            if (callNo.equalsIgnoreCase("1")) {
                Log.d(TAG, "Processing home API response");
                Home home = new Gson().fromJson(result.toString(), Home.class);
                refreshTopHomeVisuals();

                if (home == null || home.getResult() == null) {
                    allPopularRestaurants = new ArrayList<>();
                    fastDeliveryRestaurants = new ArrayList<>();
                    allRestaurants = new ArrayList<>();
                    syncTopSectionsWithLocationScope();
                    restaurantWithProductsAdapter = new RestaurantWithProductsAdapter(getActivity(), allRestaurants, this);
                    restaurantWithProductsAdapter.setBannerUrl(adsBannerNormalUrl);
                    binding.recyclerRestorent.setAdapter(restaurantWithProductsAdapter);
                    applyAllRestaurantFilters();
                    showStaticBannerFallback();
                    return;
                }

                if (home.getResult().equalsIgnoreCase("true")) {
                    currentHomeData = home;
                    
                    sessionManager.setIntData(SessionManager.istip, home.getResultData().getMainData().getIsTip());
                    sessionManager.setStringData(SessionManager.tips, home.getResultData().getMainData().getTip());
                    sessionManager.setIntData(SessionManager.istax, home.getResultData().getMainData().getIsTax());
                    sessionManager.setStringData(SessionManager.taxs, home.getResultData().getMainData().getTax());
                    sessionManager.setStringData(SessionManager.walletname, home.getResultData().getMainData().getWname());
                    sessionManager.setStringData(SessionManager.currency, home.getResultData().getMainData().getCurrency());

                    // Banner video is already set up in setupRecyclerViews()

                    // Store source lists from API.
                    allPopularRestaurants = home.getResultData().getPopularRestuarant();
                    allRestaurants = home.getResultData().getRestuarantData();
                    updatePaginationState(home);
                    syncTopSectionsWithLocationScope();

                    // Set Cuisines Adapter with click listener
                    try {
                        if (binding.recyclerCuisines != null && home.getResultData().getCatlist() != null) {
                            cuisineAdp = new CuisineAdp(getActivity(), home.getResultData().getCatlist(), this);
                            binding.recyclerCuisines.setAdapter(cuisineAdp);
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }

                    // Set All Restaurants Adapter with new design (horizontal products)
                    // Store original list for veg filter
                    updateSearchHintsFromRestaurants(allRestaurants);
                    restaurantWithProductsAdapter = new RestaurantWithProductsAdapter(getActivity(), allRestaurants, this);
                    restaurantWithProductsAdapter.setBannerUrl(adsBannerNormalUrl);
                    binding.recyclerRestorent.setAdapter(restaurantWithProductsAdapter);

                    // Apply veg filter if enabled
                    if (isVegFilterEnabled) {
                        filterRestaurantsByVegType();
                    } else {
                        applyAllRestaurantFilters();
                    }

                    if (selectedHomeTab == TAB_ZIPPY_CAFE) {
                        showZippyCafeProductsInMainSection();
                    }

                    // Note section removed from UI
                    // if (home.getResultData().getMainData().getSnote().equalsIgnoreCase("1")) {
                    //     binding.lvlNote.setVisibility(View.VISIBLE);
                    //     binding.txtSnote.setText(home.getResultData().getMainData().getNote());
                    // } else {
                    //     binding.lvlNote.setVisibility(View.GONE);
                    // }

                    if (home.getResultData().getMainData().getIsDmode().equalsIgnoreCase("1")) {
                        HomeActivity.getInstance().isDevlopermode();
                    }
                    
                    // Check if ImportantRestaurant exists and fetch its menu
                    if (home.getResultData().getImportantRestaurant() != null) {
                        importantRestaurant = home.getResultData().getImportantRestaurant();
                        Log.d(TAG, "ImportantRestaurant found: " + importantRestaurant.getRestTitle());
                        fetchImportantRestaurantMenu(importantRestaurant.getRestId());
                    } else {
                        // No ImportantRestaurant from API: keep section hidden
                        Log.d(TAG, "No ImportantRestaurant in API response, hiding 99 store section");
                        hidePrimaryZippySection();
                    }
                    
                    // Check if ZippyCafe exists and fetch its menu
                    if (home.getResultData().getZippyCafe() != null) {
                        zippyCafeRestaurant = home.getResultData().getZippyCafe();
                        Log.d(TAG, "ZippyCafe found: " + zippyCafeRestaurant.getRestTitle());
                        fetchZippyCafeMenu(zippyCafeRestaurant.getRestId());
                    } else {
                        // No ZippyCafe from API: keep section hidden
                        Log.d(TAG, "No ZippyCafe in API response, hiding Zippy Cafe section");
                        hideSecondaryZippySection();
                    }
                } else {
                    allPopularRestaurants = new ArrayList<>();
                    fastDeliveryRestaurants = new ArrayList<>();
                    allRestaurants = new ArrayList<>();
                    syncTopSectionsWithLocationScope();
                    restaurantWithProductsAdapter = new RestaurantWithProductsAdapter(getActivity(), allRestaurants, this);
                    restaurantWithProductsAdapter.setBannerUrl(adsBannerNormalUrl);
                    binding.recyclerRestorent.setAdapter(restaurantWithProductsAdapter);
                    applyAllRestaurantFilters();
                }
            } else if (callNo.equalsIgnoreCase("2")) {
                // Cuisine filtered API response - only update restaurants
                Log.d(TAG, "Processing cuisine filtered API response");
                Home home = new Gson().fromJson(result.toString(), Home.class);
                if (home.getResult().equalsIgnoreCase("true")) {
                    // Update only All Restaurants section
                    // Check if restaurant data is null or empty
                    if (home.getResultData() != null && home.getResultData().getRestuarantData() != null) {
                        // Store original list for veg filter
                        allRestaurants = home.getResultData().getRestuarantData();
                        updatePaginationState(home);
                        syncTopSectionsWithLocationScope();
                        restaurantWithProductsAdapter = new RestaurantWithProductsAdapter(getActivity(), allRestaurants, this);
                        restaurantWithProductsAdapter.setBannerUrl(adsBannerNormalUrl);
                        binding.recyclerRestorent.setAdapter(restaurantWithProductsAdapter);

                        // Apply veg filter if enabled
                        if (isVegFilterEnabled) {
                            filterRestaurantsByVegType();
                        } else {
                            applyAllRestaurantFilters();
                        }

                        if (selectedHomeTab == TAB_ZIPPY_CAFE) {
                            showZippyCafeProductsInMainSection();
                        }
                        
                        Log.d(TAG, "Restaurants updated: " + allRestaurants.size() + " items");
                    } else {
                        // No restaurants found for this category - show empty list
                        allRestaurants = new ArrayList<>();
                        syncTopSectionsWithLocationScope();
                        restaurantWithProductsAdapter = new RestaurantWithProductsAdapter(getActivity(), allRestaurants, this);
                        restaurantWithProductsAdapter.setBannerUrl(adsBannerNormalUrl);
                        binding.recyclerRestorent.setAdapter(restaurantWithProductsAdapter);
                        applyAllRestaurantFilters();
                        if (selectedHomeTab == TAB_ZIPPY_CAFE) {
                            showZippyCafeProductsInMainSection();
                        }
                        Log.d(TAG, "No restaurants found for selected category");
                    }
                } else {
                    // API returned false - no restaurants available for this category
                    Log.d(TAG, "API returned false - no restaurants for selected category");
                    allRestaurants = new ArrayList<>();
                    syncTopSectionsWithLocationScope();
                    restaurantWithProductsAdapter = new RestaurantWithProductsAdapter(getActivity(), allRestaurants, this);
                    restaurantWithProductsAdapter.setBannerUrl(adsBannerNormalUrl);
                    binding.recyclerRestorent.setAdapter(restaurantWithProductsAdapter);
                    applyAllRestaurantFilters();
                    if (selectedHomeTab == TAB_ZIPPY_CAFE) {
                        showZippyCafeProductsInMainSection();
                    }
                }
            } else if (callNo.equalsIgnoreCase("3")) {
                // ImportantRestaurant menu API response
                Log.d(TAG, "Processing ImportantRestaurant menu API response");
                Restorent restorent = new Gson().fromJson(result.toString(), Restorent.class);
                if (restorent.getResult().equalsIgnoreCase("true")) {
                    importantRestaurantMenuItems.clear();
                    
                    // Extract all menu items from all categories
                    if (restorent.getResultData() != null && restorent.getResultData().getProductData() != null) {
                        for (ProductDataItem category : restorent.getResultData().getProductData()) {
                            if (category.getMenuitemData() != null) {
                                importantRestaurantMenuItems.addAll(category.getMenuitemData());
                            }
                        }
                        Log.d(TAG, "Fetched " + importantRestaurantMenuItems.size() + " menu items from ImportantRestaurant");
                    }
                    
                    // Update 99 store section with fetched data
                    setupZippyCafeSectionWithApiData();
                } else {
                    Log.d(TAG, "Failed to fetch ImportantRestaurant menu, hiding section");
                    hidePrimaryZippySection();
                }
            } else if (callNo.equalsIgnoreCase("4")) {
                // ZippyCafe menu API response
                Log.d(TAG, "Processing ZippyCafe menu API response");
                Restorent restorent = new Gson().fromJson(result.toString(), Restorent.class);
                if (restorent.getResult().equalsIgnoreCase("true")) {
                    zippyCafeMenuItems.clear();
                    
                    // Extract all menu items from all categories
                    if (restorent.getResultData() != null && restorent.getResultData().getProductData() != null) {
                        for (ProductDataItem category : restorent.getResultData().getProductData()) {
                            if (category.getMenuitemData() != null) {
                                zippyCafeMenuItems.addAll(category.getMenuitemData());
                            }
                        }
                        Log.d(TAG, "Fetched " + zippyCafeMenuItems.size() + " menu items from ZippyCafe");
                    }
                    
                    // Update Zippy Cafe section 2 with fetched data
                    setupZippyCafeSection2WithApiData();
                    if (selectedHomeTab == TAB_ZIPPY_CAFE) {
                        showZippyCafeProductsInMainSection();
                    }
                } else {
                    Log.d(TAG, "Failed to fetch ZippyCafe menu, hiding section");
                    hideSecondaryZippySection();
                    if (selectedHomeTab == TAB_ZIPPY_CAFE) {
                        showZippyCafeProductsInMainSection();
                    }
                }
            } else if (callNo.equalsIgnoreCase("5")) {
                // Load more restaurants (cursor pagination)
                isLoadingMore = false;
                if (result == null) {
                    hasMoreData = false;
                    return;
                }
                Home home = new Gson().fromJson(result.toString(), Home.class);
                if (home != null && "true".equalsIgnoreCase(home.getResult())
                        && home.getResultData() != null
                        && home.getResultData().getRestuarantData() != null
                        && !home.getResultData().getRestuarantData().isEmpty()) {
                    List<RestuarantDataItem> moreRestaurants = home.getResultData().getRestuarantData();
                    allRestaurants.addAll(moreRestaurants);
                    updatePaginationState(home);
                    if (restaurantWithProductsAdapter != null) {
                        restaurantWithProductsAdapter.appendRestaurants(moreRestaurants);
                    }
                    Log.d(TAG, "Loaded " + moreRestaurants.size() + " more restaurants. hasMore=" + hasMoreData);
                } else {
                    hasMoreData = false;
                    Log.d(TAG, "No more restaurants to load.");
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Error in callback: " + e.getMessage());
            e.printStackTrace();
            custPrograssbar.closePrograssBar();
            isHomeRequestInProgress = false;
            isLoadingMore = false;

            // Stop shimmer on error - binding null check prevents crash if fragment is destroyed
            if (binding != null) {
                if (binding.shimmerRestaurantsContainer != null) {
                    binding.shimmerRestaurantsContainer.stopShimmer();
                    binding.shimmerRestaurantsContainer.setVisibility(View.GONE);
                }
                if (binding.recyclerRestorent != null) {
                    binding.recyclerRestorent.setVisibility(View.VISIBLE);
                }
                showStaticBannerFallback();
            }
        }
    }
    
    // CuisineAdp.CuisineClickListener implementation
    @Override
    public void onCuisineSelected(String catId, String title, int position) {
        Log.d(TAG, "Cuisine selected: " + title + " (catId: " + catId + ")");
        selectedCatId = catId;
        
        // Hide banner slider, 99 Store section, and More on Foodzippy section
        if (binding.bannerSliderApiContainer != null) {
            binding.bannerSliderApiContainer.setVisibility(View.GONE);
            cancelApiBannerAnimation();
        }
        if (binding.zippyCafeSection != null) {
            binding.zippyCafeSection.setVisibility(View.GONE);
        }
        if (binding.txtMoreOnFoodzippyTitle != null) {
            binding.txtMoreOnFoodzippyTitle.setVisibility(View.GONE);
        }
        if (binding.layoutMoreOnFoodzippy != null) {
            binding.layoutMoreOnFoodzippy.setVisibility(View.GONE);
        }

        nextCursor = null;
        hasMoreData = true;
        isLoadingMore = false;
        getHomeWithCategory(catId);
    }

    @Override
    public void onCuisineDeselected() {
        Log.d(TAG, "Cuisine deselected, loading all restaurants");
        selectedCatId = null;
        
        // Show banner slider, 99 Store section, and More on Foodzippy section
        if (binding.bannerSliderApiContainer != null && bannerList != null && !bannerList.isEmpty()) {
            binding.bannerSliderApiContainer.setVisibility(View.VISIBLE);
            if (bannerList.size() > 1) startApiBannerIndicatorProgress(currentApiBannerPage);
        }
        if (binding.zippyCafeSection != null) {
            binding.zippyCafeSection.setVisibility(View.VISIBLE);
        }
        if (binding.txtMoreOnFoodzippyTitle != null) {
            binding.txtMoreOnFoodzippyTitle.setVisibility(View.VISIBLE);
        }
        if (binding.layoutMoreOnFoodzippy != null) {
            binding.layoutMoreOnFoodzippy.setVisibility(View.VISIBLE);
        }

        nextCursor = null;
        hasMoreData = true;
        isLoadingMore = false;
        getHomeWithCategory(null);
    }

    @Override
    public void onCategoryItem(String cid, String title, String image) {
        startActivity(new Intent(getActivity(), RestorentListActivity.class).putExtra("cid", cid).putExtra("title", title).putExtra("image", image));
    }

    @Override
    public void onBannerItem(BannerItem item, int position) {
        if (item.getRid() != null && !item.getRid().equalsIgnoreCase("0")) {
            startActivity(new Intent(getActivity(), RestaurantsActivity.class).putExtra("rid", item.getRid()));
        }
    }

    @Override
    public void onRestaurantsItem(String rid, int position) {
        startActivity(new Intent(getActivity(), RestaurantsActivity.class).putExtra("rid", rid));
    }

    @Override
    public void onPopularRestaurantsItem(String rid, int position) {
        startActivity(new Intent(getActivity(), RestaurantsActivity.class).putExtra("rid", rid));
    }

    // RestaurantWithProductsAdapter interface methods
    @Override
    public void onRestaurantClick(String rid, int position, int isPreorder) {
        startActivity(new Intent(getActivity(), RestaurantsActivity.class)
                .putExtra("rid", rid)
                .putExtra("is_preorder", isPreorder));
    }

    @Override
    public void onViewItemsClick(String rid, int position) {
        startActivity(new Intent(getActivity(), RestaurantsActivity.class).putExtra("rid", rid));
    }

    @Override
    public void onCartUpdated() {
        // Update cart view when items are added/removed
        update();
    }

    @Override
    public void onResume() {
        super.onResume();

        if (binding != null
                && binding.imgBanner != null
                && binding.videoBanner != null
                && binding.imgBanner.getVisibility() != View.VISIBLE
                && binding.videoBanner.getVisibility() != View.VISIBLE) {
            showStaticBannerFallback();
        }

        // Resume video playback when fragment becomes visible
        if (videoBanner != null && !videoBanner.isPlaying()) {
            videoBanner.start();
        }
        
        // Resume banner auto-scroll
        if (bannerHandler != null && bannerRunnable != null && bannerList != null && bannerList.size() > 0) {
            bannerHandler.postDelayed(bannerRunnable, BANNER_SCROLL_DELAY);
        }
        if (bannerAutoScrollEnabled && bannerSliderAdapter != null && bannerSliderAdapter.getItemCount() > 1) {
            startIndicatorProgress(currentBannerPage);
        }
        if (apiBannerIndicatorAnimator == null && bannerList != null && bannerList.size() > 1
                && apiBannerIndicatorsLayout != null) {
            startApiBannerIndicatorProgress(currentApiBannerPage);
        }
        
        if (changeAddress && custPrograssbar != null && sessionManager != null) {
            changeAddress = false;
            refreshAddressFromSession();
        } else if (currentHomeData == null && !isHomeRequestInProgress && selectedCatId == null) {
            getHome();
        }
        
        // Update cart view when returning to fragment
        update();
        fetchPendingOrders();
    }

    private void setupBackToTopButton() {
        // Initially hide the button
        binding.fabBackToTop.setVisibility(View.GONE);
        refreshBackToTopPosition();
        
        // Add scroll listener to NestedScrollView
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            binding.nestedScrollView.setOnScrollChangeListener((View.OnScrollChangeListener) (v, scrollX, scrollY, oldScrollX, oldScrollY) -> {
                // Keep the floating CTA visible only when the user has meaningfully scrolled.
                boolean shouldShowBackToTop = scrollY > 500 && !isPendingOrdersExpanded;
                setBackToTopVisibility(shouldShowBackToTop);

                int scrollDelta = scrollY - oldScrollY;
                handlePendingOrdersOnScroll(scrollY, scrollDelta);
            });
        }
        
        // Handle click to scroll to top
        binding.fabBackToTop.setOnClickListener(v -> {
            binding.nestedScrollView.smoothScrollTo(0, 0);
        });
    }

    private void setBackToTopVisibility(boolean shouldShow) {
        if (binding == null || binding.fabBackToTop == null) {
            return;
        }

        if (shouldShow) {
            if (binding.fabBackToTop.getVisibility() == View.VISIBLE) {
                return;
            }

            binding.fabBackToTop.animate().cancel();
            binding.fabBackToTop.setVisibility(View.VISIBLE);
            binding.fabBackToTop.setAlpha(0f);
            binding.fabBackToTop.setScaleX(0.92f);
            binding.fabBackToTop.setScaleY(0.92f);
            binding.fabBackToTop.animate()
                    .alpha(1f)
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(180)
                    .start();
            refreshBackToTopPosition();
            return;
        }

        if (binding.fabBackToTop.getVisibility() != View.VISIBLE) {
            return;
        }

        binding.fabBackToTop.animate().cancel();
        binding.fabBackToTop.animate()
                .alpha(0f)
                .scaleX(0.92f)
                .scaleY(0.92f)
                .setDuration(140)
                .withEndAction(() -> {
                    if (binding == null || binding.fabBackToTop == null) {
                        return;
                    }
                    binding.fabBackToTop.setVisibility(View.GONE);
                    binding.fabBackToTop.setAlpha(1f);
                    binding.fabBackToTop.setScaleX(1f);
                    binding.fabBackToTop.setScaleY(1f);
                    refreshBackToTopPosition();
                })
                .start();
    }

    private void handlePendingOrdersOnScroll(int scrollY, int scrollDelta) {
        if (binding == null || binding.lvlPendingOrdersBar == null || pendingOrderList.isEmpty()) {
            return;
        }

        int thresholdPx = dpToPx(4);
        if (scrollY < dpToPx(120)) {
            showPendingOrdersBarOnScroll();
            return;
        }

        if (scrollDelta > thresholdPx) {
            hidePendingOrdersBarOnScroll();
        } else if (scrollDelta < -thresholdPx) {
            showPendingOrdersBarOnScroll();
        }
    }

    private void hidePendingOrdersBarOnScroll() {
        if (binding == null || binding.lvlPendingOrdersBar == null) {
            return;
        }
        if (binding.lvlPendingOrdersBar.getVisibility() != View.VISIBLE || isPendingBarHiddenByScroll) {
            return;
        }

        if (isPendingOrdersExpanded) {
            collapsePendingOrdersSheet();
        }

        isPendingBarHiddenByScroll = true;
        binding.lvlPendingOrdersBar.animate().cancel();
        binding.lvlPendingOrdersBar.animate()
                .translationY(binding.lvlPendingOrdersBar.getHeight() + dpToPx(24))
                .alpha(0f)
                .setDuration(180)
                .withEndAction(() -> {
                    if (binding != null && binding.lvlPendingOrdersBar != null) {
                        binding.lvlPendingOrdersBar.setVisibility(View.INVISIBLE);
                    }
                    refreshBackToTopPosition();
                })
                .start();
    }

    private void showPendingOrdersBarOnScroll() {
        if (binding == null || binding.lvlPendingOrdersBar == null || pendingOrderList.isEmpty()) {
            return;
        }
        if (!isPendingBarHiddenByScroll) {
            return;
        }

        isPendingBarHiddenByScroll = false;
        binding.lvlPendingOrdersBar.animate().cancel();
        binding.lvlPendingOrdersBar.setVisibility(View.VISIBLE);
        binding.lvlPendingOrdersBar.setAlpha(0f);
        binding.lvlPendingOrdersBar.setTranslationY(dpToPx(24));
        binding.lvlPendingOrdersBar.animate()
                .translationY(0f)
                .alpha(1f)
                .setDuration(220)
                .withEndAction(this::refreshBackToTopPosition)
                .start();
    }

    /**
     * Keep Back to Top button above all bottom overlays (cart/pending tray/sheet).
     */
    private void refreshBackToTopPosition() {
        if (binding == null || binding.fabBackToTop == null) {
            return;
        }

        int targetMarginDp = 16;
        boolean cartVisible = binding.lvlViewcart != null && binding.lvlViewcart.getVisibility() == View.VISIBLE;
        boolean pendingVisible = binding.lvlPendingOrdersBar != null
                && binding.lvlPendingOrdersBar.getVisibility() == View.VISIBLE
                && !isPendingBarHiddenByScroll;
        boolean backToTopVisible = binding.fabBackToTop.getVisibility() == View.VISIBLE;

        if (pendingVisible) {
            // Pending bar sits at 14dp or 78dp from bottom with 60dp height.
            int pendingBarTopDp = (cartVisible ? 78 : 14) + 60;
            targetMarginDp = pendingBarTopDp + 12;
        } else if (cartVisible) {
            // View cart is 60dp height with 10dp bottom margin.
            targetMarginDp = 10 + 60 + 12;
        }

        adjustBackToTopMargin(targetMarginDp);

        int bottomInsetDp = 12;
        if (cartVisible) {
            bottomInsetDp = Math.max(bottomInsetDp, 10 + 60 + 12);
        }
        if (pendingVisible) {
            bottomInsetDp = Math.max(bottomInsetDp, (cartVisible ? 78 : 14) + 60 + 12);
        }
        if (backToTopVisible) {
            bottomInsetDp = Math.max(bottomInsetDp, targetMarginDp + 48 + 8);
        }
        adjustRecyclerViewPadding(bottomInsetDp);
    }
    
    /**
     * Adjust Back to Top button margin from bottom
     */
    private void adjustBackToTopMargin(int marginDp) {
        if (binding.fabBackToTop != null) {
            android.widget.FrameLayout.LayoutParams params = 
                (android.widget.FrameLayout.LayoutParams) binding.fabBackToTop.getLayoutParams();
            
            // Convert dp to pixels
            float scale = getResources().getDisplayMetrics().density;
            int marginPx = (int) (marginDp * scale + 0.5f);
            
            params.bottomMargin = marginPx;
            binding.fabBackToTop.setLayoutParams(params);
        }
    }
    
    /**
     * Adjust RecyclerView bottom padding dynamically
     */
    private void adjustRecyclerViewPadding(int paddingDp) {
        if (binding.recyclerRestorent != null) {
            // Convert dp to pixels
            float scale = getResources().getDisplayMetrics().density;
            int paddingPx = (int) (paddingDp * scale + 0.5f);
            
            binding.recyclerRestorent.setPadding(
                binding.recyclerRestorent.getPaddingLeft(),
                binding.recyclerRestorent.getPaddingTop(),
                binding.recyclerRestorent.getPaddingRight(),
                paddingPx
            );
        }
    }
    
    private void setupTabs() {
        binding.tabTopRated.setOnClickListener(v -> selectHomeTab(TAB_TOP_RATED));
        binding.tabFoodIn10Mins.setOnClickListener(v -> selectHomeTab(TAB_FOOD_10_MINS));
        binding.tabZippyCafe.setOnClickListener(v -> selectHomeTab(TAB_ZIPPY_CAFE));
        updateTabSelectionUI();
    }

    private void selectHomeTab(int tab) {
        boolean isSameTab = selectedHomeTab == tab;

        if (isSameTab && tab != TAB_ZIPPY_CAFE) {
            return;
        }

        selectedHomeTab = tab;
        updateTabSelectionUI();
        updateTopBannerForTab(selectedHomeTab);
        if (tab == TAB_ZIPPY_CAFE) {
            showCafe99PopperAnimation();
        }

        if (selectedHomeTab == TAB_TOP_RATED) {
            if (allPopularRestaurants != null && popularRestaurantsAdp != null) {
                animateRestaurantListChange(() -> popularRestaurantsAdp.updateList(allPopularRestaurants));
            }
            showRestaurantsListInMainSection();
        } else if (selectedHomeTab == TAB_FOOD_10_MINS) {
            if (fastDeliveryRestaurants != null && popularRestaurantsAdp != null) {
                animateRestaurantListChange(() -> popularRestaurantsAdp.updateList(fastDeliveryRestaurants));
            }
            showRestaurantsListInMainSection();
        } else {
            if ((zippyCafeMenuItems == null || zippyCafeMenuItems.isEmpty())
                    && zippyCafeRestaurant != null
                    && zippyCafeRestaurant.getRestId() != null
                    && !zippyCafeRestaurant.getRestId().isEmpty()) {
                fetchZippyCafeMenu(zippyCafeRestaurant.getRestId());
            }
            showZippyCafeProductsInMainSection();
        }
    }

    private void updateTopBannerForTab(int tab) {
        if (tab == TAB_ZIPPY_CAFE) {
            applyBannerSliderList(zippyCafeBannerList, false);
            if (zippyCafeApiBanner != null) {
                animateTopBannerChange(zippyCafeApiBanner);
            } else {
                fetchZippyCafeBannerFromApi();
            }
            // Switch ads banner to zippy cafe version
            if (adsBannerZippyCafeUrl == null) {
                fetchAdsBanner(1);
            } else if (adsBannerZippyCafeUrl.isEmpty()) {
                hideAdsBannerView();
            } else {
                animateAdsBannerChange(adsBannerZippyCafeUrl);
            }
        } else {
            applyBannerSliderList(staticBannerList, true);
            restoreOriginalTopBanner();
            // Restore normal ads banner
            if (adsBannerNormalUrl == null) {
                fetchAdsBanner(0);
            } else if (adsBannerNormalUrl.isEmpty()) {
                hideAdsBannerView();
            } else {
                animateAdsBannerChange(adsBannerNormalUrl);
            }
        }
    }

    private void animateTopBannerChange(ServicesBannerDatum banner) {
        if (binding == null || banner == null) return;
        binding.imgBanner.animate()
                .alpha(0f)
                .scaleX(1.06f)
                .scaleY(1.06f)
                .setDuration(280)
                .withEndAction(() -> {
                    if (binding == null || getActivity() == null) return;
                    BannerHelper.displayBanner(getActivity(), banner,
                            binding.imgBanner, binding.videoBanner);
                    binding.imgBanner.setAlpha(0f);
                    binding.imgBanner.setScaleX(1.06f);
                    binding.imgBanner.setScaleY(1.06f);
                    binding.imgBanner.animate()
                            .alpha(1f)
                            .scaleX(1f)
                            .scaleY(1f)
                            .setDuration(450)
                            .setInterpolator(new android.view.animation.DecelerateInterpolator())
                            .start();
                })
                .start();
    }

    private void restoreOriginalTopBanner() {
        if (originalFoodDeliveryBanner != null) {
            animateTopBannerChange(originalFoodDeliveryBanner);
        } else {
            fetchFoodDeliveryBanner();
        }
    }

    private void fetchAdsBanner(int isZippyCafe) {
        APIClient.getInterface().getAdsBanners(isZippyCafe).enqueue(new retrofit2.Callback<JsonObject>() {
            @Override
            public void onResponse(@NonNull retrofit2.Call<JsonObject> call,
                                   @NonNull retrofit2.Response<JsonObject> response) {
                if (binding == null) return;
                try {
                    AdsBannerResponse.AdsBannerItem item = null;
                    if (response.isSuccessful() && response.body() != null) {
                        AdsBannerResponse res = new Gson().fromJson(
                                response.body().toString(), AdsBannerResponse.class);
                        if (res != null && res.getAdsBannerData() != null) {
                            for (AdsBannerResponse.AdsBannerItem b : res.getAdsBannerData()) {
                                if (b != null && b.getStatus() == 1
                                        && b.getBannerImg() != null && !b.getBannerImg().isEmpty()) {
                                    item = b;
                                    break;
                                }
                            }
                        }
                    }
                    if (isZippyCafe == 1) {
                        if (item != null) {
                            adsBannerZippyCafeUrl = APIClient.baseUrl + item.getBannerImg();
                            if (selectedHomeTab == TAB_ZIPPY_CAFE) {
                                animateAdsBannerChange(adsBannerZippyCafeUrl);
                            }
                        } else {
                            adsBannerZippyCafeUrl = "";
                            if (selectedHomeTab == TAB_ZIPPY_CAFE) {
                                hideAdsBannerView();
                            }
                        }
                    } else {
                        if (item != null) {
                            adsBannerNormalUrl = APIClient.baseUrl + item.getBannerImg();
                            if (selectedHomeTab != TAB_ZIPPY_CAFE) {
                                animateAdsBannerChange(adsBannerNormalUrl);
                            }
                            if (restaurantWithProductsAdapter != null) {
                                restaurantWithProductsAdapter.setBannerUrl(adsBannerNormalUrl);
                            }
                        } else {
                            adsBannerNormalUrl = "";
                            if (selectedHomeTab != TAB_ZIPPY_CAFE) {
                                hideAdsBannerView();
                            }
                            if (restaurantWithProductsAdapter != null) {
                                restaurantWithProductsAdapter.setBannerUrl(null);
                            }
                        }
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Failed to parse ads banner", e);
                }
            }

            @Override
            public void onFailure(@NonNull retrofit2.Call<JsonObject> call,
                                  @NonNull Throwable throwable) {
                Log.w(TAG, "Ads banner API failed", throwable);
            }
        });
    }

    private void animateAdsBannerChange(String url) {
        if (binding == null || binding.imgAdBanner == null || url == null || url.isEmpty()) return;
        if (binding.cardAdBanner.getVisibility() != View.VISIBLE) {
            // Card is hidden — load image first, then reveal
            Glide.with(requireActivity())
                    .load(url)
                    .centerCrop()
                    .into(binding.imgAdBanner);
            binding.cardAdBanner.setAlpha(0f);
            binding.cardAdBanner.setVisibility(View.VISIBLE);
            binding.cardAdBanner.animate()
                    .alpha(1f)
                    .setDuration(350)
                    .setInterpolator(new android.view.animation.DecelerateInterpolator())
                    .start();
        } else {
            // Card visible — crossfade between images
            binding.imgAdBanner.animate()
                    .alpha(0f)
                    .scaleX(0.96f)
                    .scaleY(0.96f)
                    .setDuration(220)
                    .withEndAction(() -> {
                        if (binding == null || getActivity() == null) return;
                        Glide.with(getActivity())
                                .load(url)
                                .centerCrop()
                                .into(binding.imgAdBanner);
                        binding.imgAdBanner.setAlpha(0f);
                        binding.imgAdBanner.setScaleX(0.96f);
                        binding.imgAdBanner.setScaleY(0.96f);
                        binding.imgAdBanner.animate()
                                .alpha(1f)
                                .scaleX(1f)
                                .scaleY(1f)
                                .setDuration(380)
                                .setInterpolator(new android.view.animation.DecelerateInterpolator())
                                .start();
                    })
                    .start();
        }
    }

    private void hideAdsBannerView() {
        if (binding == null || binding.cardAdBanner == null
                || binding.cardAdBanner.getVisibility() != View.VISIBLE) return;
        binding.cardAdBanner.animate()
                .alpha(0f)
                .setDuration(250)
                .withEndAction(() -> {
                    if (binding != null && binding.cardAdBanner != null) {
                        binding.cardAdBanner.setVisibility(View.GONE);
                        binding.cardAdBanner.setAlpha(1f);
                    }
                })
                .start();
    }

    private void fetchZippyCafeBannerFromApi() {
        APIClient.getInterface().getZippyCafeBanners(1).enqueue(new retrofit2.Callback<JsonObject>() {
            @Override
            public void onResponse(@NonNull retrofit2.Call<JsonObject> call, @NonNull retrofit2.Response<JsonObject> response) {
                if (binding == null || !response.isSuccessful() || response.body() == null) return;
                try {
                    BannerModel model = new Gson().fromJson(response.body().toString(), BannerModel.class);
                    if (model == null || model.getServicesBannerData() == null) return;
                    ServicesBannerDatum matched = null;
                    for (ServicesBannerDatum item : model.getServicesBannerData()) {
                        if (item != null && "1".equals(item.getStatus())
                                && "Food Delivery".equalsIgnoreCase(item.getServiceType())
                                && item.getImg() != null && !item.getImg().isEmpty()) {
                            matched = item;
                            break;
                        }
                    }
                    if (matched != null && selectedHomeTab == TAB_ZIPPY_CAFE) {
                        zippyCafeApiBanner = matched;
                        animateTopBannerChange(zippyCafeApiBanner);
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Failed to parse zippy cafe banner", e);
                }
            }

            @Override
            public void onFailure(@NonNull retrofit2.Call<JsonObject> call, @NonNull Throwable throwable) {
                Log.w(TAG, "Zippy cafe banner API failed", throwable);
            }
        });
    }

    private void applyUrlBannerSliderList(List<String> urls) {
        if (bannerSliderPager == null || urls == null || urls.isEmpty()) return;
        cancelIndicatorAnimation();
        bannerAutoScrollEnabled = false;
        currentBannerPage = 0;
        if (urlBannerSliderAdapter == null) {
            urlBannerSliderAdapter = new UrlBannerSliderAdapter(getActivity(), urls);
            bannerSliderPager.setAdapter(urlBannerSliderAdapter);
        } else {
            if (!(bannerSliderPager.getAdapter() instanceof UrlBannerSliderAdapter)) {
                bannerSliderPager.setAdapter(urlBannerSliderAdapter);
            }
            urlBannerSliderAdapter.updateList(urls);
        }
        bannerSliderPager.setCurrentItem(0, false);
        bannerSliderAdapter = null;
    }

    private void switchToStaticBannerAdapter() {
        if (bannerSliderPager == null) return;
        urlBannerSliderAdapter = null;
        bannerSliderAdapter = null;
    }

    private static class ZoomOutPageTransformer implements ViewPager2.PageTransformer {
        private static final float MIN_SCALE = 0.88f;
        private static final float MIN_ALPHA = 0.6f;

        @Override
        public void transformPage(@NonNull View page, float position) {
            if (position < -1 || position > 1) {
                page.setAlpha(0f);
            } else {
                float scaleFactor = Math.max(MIN_SCALE, 1 - Math.abs(position));
                float vMargin = page.getHeight() * (1 - scaleFactor) / 2;
                float hMargin = page.getWidth() * (1 - scaleFactor) / 2;
                page.setTranslationX(position < 0 ? hMargin - vMargin / 2 : -hMargin + vMargin / 2);
                page.setScaleX(scaleFactor);
                page.setScaleY(scaleFactor);
                page.setAlpha(MIN_ALPHA + (scaleFactor - MIN_SCALE) / (1 - MIN_SCALE) * (1 - MIN_ALPHA));
            }
        }
    }

    private void updateTabSelectionUI() {
        if (binding == null) {
            return;
        }

        styleTab(binding.tabTopRated, selectedHomeTab == TAB_TOP_RATED);
        styleTab(binding.tabFoodIn10Mins, selectedHomeTab == TAB_FOOD_10_MINS);
        styleTab(binding.tabZippyCafe, selectedHomeTab == TAB_ZIPPY_CAFE);
    }

    private void styleTab(TextView tabView, boolean selected) {
        if (tabView == null) {
            return;
        }

        if (selected) {
            tabView.setBackgroundResource(R.drawable.tab_selected_grey_bg);
            tabView.setTextColor(Color.parseColor("#E23744"));
        } else {
            tabView.setBackgroundResource(R.drawable.tab_ripple_bg);
            tabView.setTextColor(Color.parseColor("#666666"));
        }
    }

    private void showCafe99PopperAnimation() {
        if (binding == null || getActivity() == null) return;
        View tabView = binding.tabZippyCafe;
        int[] loc = new int[2];
        tabView.getLocationOnScreen(loc);
        float cx = loc[0] + tabView.getWidth() / 2f;
        float cy = loc[1] + tabView.getHeight() / 2f;

        ViewGroup overlay = (ViewGroup) getActivity().getWindow().getDecorView();

        int[] colors = {
            Color.parseColor("#FF3B30"),
            Color.parseColor("#FF9500"),
            Color.parseColor("#FFCC00"),
            Color.parseColor("#34C759"),
            Color.parseColor("#007AFF"),
            Color.parseColor("#AF52DE"),
            Color.parseColor("#FF2D92"),
            Color.parseColor("#5AC8FA"),
        };

        int count = 36;
        for (int i = 0; i < count; i++) {
            int sz = dpToPx((int)(Math.random() * 5) + 4);
            View p = new View(getContext());
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(sz, sz);
            p.setLayoutParams(lp);
            GradientDrawable gd = new GradientDrawable();
            gd.setColor(colors[i % colors.length]);
            gd.setCornerRadius(Math.random() > 0.5 ? sz / 2f : dpToPx(1));
            p.setBackground(gd);
            p.setX(cx - sz / 2f);
            p.setY(cy - sz / 2f);
            overlay.addView(p);

            double angle = Math.random() * 2 * Math.PI;
            float dist = dpToPx((int)(Math.random() * 120) + 70);
            float endX = cx + (float)(Math.cos(angle) * dist);
            // upward bias — subtract extra dp so particles burst UP from the tab
            float endY = cy + (float)(Math.sin(angle) * dist) - dpToPx(80);
            long dur = 750 + (long)(Math.random() * 500);
            long delay = (long)(Math.random() * 80);

            ObjectAnimator ax = ObjectAnimator.ofFloat(p, View.X, cx - sz / 2f, endX);
            ObjectAnimator ay = ObjectAnimator.ofFloat(p, View.Y, cy - sz / 2f, endY + dpToPx(90));
            ay.setInterpolator(new android.view.animation.AccelerateInterpolator(1.4f));
            ObjectAnimator aa = ObjectAnimator.ofFloat(p, View.ALPHA, 1f, 0f);
            aa.setInterpolator(new android.view.animation.AccelerateInterpolator(1.6f));
            ObjectAnimator ar = ObjectAnimator.ofFloat(p, View.ROTATION,
                    0f, (float)(Math.random() * 800 - 400));

            AnimatorSet set = new AnimatorSet();
            set.playTogether(ax, ay, aa, ar);
            set.setDuration(dur);
            set.setStartDelay(delay);
            final View fp = p;
            set.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    overlay.removeView(fp);
                }
            });
            set.start();
        }
    }

    private void showRestaurantsListInMainSection() {
        if (binding == null || binding.recyclerPopular == null) {
            return;
        }

        if (zippyPagerSnapHelper != null) {
            zippyPagerSnapHelper.attachToRecyclerView(null);
        }

        RecyclerView.LayoutManager layoutManager = binding.recyclerPopular.getLayoutManager();
        boolean needsHorizontal = !(layoutManager instanceof LinearLayoutManager)
                || ((LinearLayoutManager) layoutManager).getOrientation() != LinearLayoutManager.HORIZONTAL;
        if (needsHorizontal) {
            binding.recyclerPopular.setLayoutManager(new LinearLayoutManager(getActivity(), LinearLayoutManager.HORIZONTAL, false));
        }

        if (popularRestaurantsAdp != null) {
            binding.recyclerPopular.setAdapter(popularRestaurantsAdp);
            if (selectedHomeTab == TAB_FOOD_10_MINS && fastDeliveryRestaurants != null) {
                popularRestaurantsAdp.updateList(fastDeliveryRestaurants);
            } else if (allPopularRestaurants != null) {
                popularRestaurantsAdp.updateList(allPopularRestaurants);
            }
        }
    }

    private void showZippyCafeProductsInMainSection() {
        if (binding == null || binding.recyclerPopular == null || getActivity() == null) {
            return;
        }

        List<MenuitemDataItem> source = zippyCafeMenuItems != null ? new ArrayList<>(zippyCafeMenuItems) : new ArrayList<>();

        if (source.isEmpty() && zippyCafeRestaurant != null && zippyCafeRestaurant.getRestId() != null && !zippyCafeRestaurant.getRestId().isEmpty()) {
            fetchZippyCafeMenu(zippyCafeRestaurant.getRestId());
        }

        if (source.isEmpty()) {
            binding.recyclerPopular.setAdapter(null);
            return;
        }

        binding.recyclerPopular.setLayoutManager(new LinearLayoutManager(getActivity(), LinearLayoutManager.HORIZONTAL, false));

        if (zippyPagerSnapHelper == null) {
            zippyPagerSnapHelper = new PagerSnapHelper();
        }
        zippyPagerSnapHelper.attachToRecyclerView(binding.recyclerPopular);

        String rid = zippyCafeRestaurant != null ? zippyCafeRestaurant.getRestId() : "0";
        String title = zippyCafeRestaurant != null ? zippyCafeRestaurant.getRestTitle() : "ZippyCafe";
        String address = zippyCafeRestaurant != null ? zippyCafeRestaurant.getRestFullAddress() : "";
        String image = zippyCafeRestaurant != null ? zippyCafeRestaurant.getRestImg() : "";

        ZippyTabProductsAdapter adapter = new ZippyTabProductsAdapter(
                getActivity(),
                source,
                myHelper,
                () -> {
                    update();
                    if (HomeActivity.getInstance() != null) {
                        HomeActivity.getInstance().cartCounter();
                    }
                },
                rid,
                title,
                address,
                image
        );
            binding.recyclerPopular.setAdapter(adapter);
    }

    private List<MenuitemDataItem> getFallbackZippyMenuItems() {
        List<MenuitemDataItem> fallback = new ArrayList<>();

        MenuitemDataItem item1 = new MenuitemDataItem();
        item1.setId("zippy_fallback_1");
        item1.setTitle("Zippy Special Burger");
        item1.setPrice(149);
        item1.setItemImg("");
        fallback.add(item1);

        MenuitemDataItem item2 = new MenuitemDataItem();
        item2.setId("zippy_fallback_2");
        item2.setTitle("Zippy Cheese Pizza");
        item2.setPrice(199);
        item2.setItemImg("");
        fallback.add(item2);

        MenuitemDataItem item3 = new MenuitemDataItem();
        item3.setId("zippy_fallback_3");
        item3.setTitle("Zippy Cold Coffee");
        item3.setPrice(99);
        item3.setItemImg("");
        fallback.add(item3);

        return fallback;
    }
    
    /**
     * Animate tab selection with scale and fade effect
     */
    private void animateTabSelection(TextView selectedTab, TextView deselectedTab) {
        // Scale up selected tab
        selectedTab.animate()
            .scaleX(1.05f)
            .scaleY(1.05f)
            .setDuration(200)
            .withEndAction(() -> {
                selectedTab.animate()
                    .scaleX(1.0f)
                    .scaleY(1.0f)
                    .setDuration(100)
                    .start();
            })
            .start();
        
        // Fade effect on deselected tab
        deselectedTab.animate()
            .alpha(0.7f)
            .setDuration(150)
            .withEndAction(() -> {
                deselectedTab.animate()
                    .alpha(1.0f)
                    .setDuration(150)
                    .start();
            })
            .start();
    }
    
    /**
     * Animate restaurant list change with fade effect
     */
    private void animateRestaurantListChange(Runnable updateAction) {
        if (binding.recyclerPopular != null) {
            // Fade out
            binding.recyclerPopular.animate()
                .alpha(0.0f)
                .setDuration(150)
                .withEndAction(() -> {
                    // Update list
                    updateAction.run();
                    
                    // Fade in
                    binding.recyclerPopular.animate()
                        .alpha(1.0f)
                        .setDuration(200)
                        .start();
                })
                .start();
        } else {
            // No animation, just update
            updateAction.run();
        }
    }
    
    private void filterFastDeliveryRestaurants() {
        fastDeliveryRestaurants = new ArrayList<>();
        if (allPopularRestaurants != null) {
            for (RestuarantDataItem restaurant : allPopularRestaurants) {
                try {
                    String deliveryTime = restaurant.getRestDeliverytime();
                    if (deliveryTime != null && !deliveryTime.isEmpty()) {
                        // Parse delivery time (assuming format like "10 mins" or "10")
                        String timeStr = deliveryTime.replaceAll("[^0-9]", "");
                        if (!timeStr.isEmpty()) {
                            int time = Integer.parseInt(timeStr);
                            if (time <= 10) {
                                fastDeliveryRestaurants.add(restaurant);
                            }
                        }
                    }
                } catch (NumberFormatException e) {
                    Log.e(TAG, "Error parsing delivery time: " + e.getMessage());
                }
            }
        }
    }

    private void syncTopSectionsWithLocationScope() {
        allPopularRestaurants = getLocationScopedTopRestaurants(allPopularRestaurants, allRestaurants);
        filterFastDeliveryRestaurants();
        refreshPopularSectionAdapter();
    }

    private List<RestuarantDataItem> getLocationScopedTopRestaurants(List<RestuarantDataItem> sourceTopList,
                                                                      List<RestuarantDataItem> sourceLocationList) {
        List<RestuarantDataItem> scoped = new ArrayList<>();
        if (sourceTopList == null || sourceTopList.isEmpty() || sourceLocationList == null || sourceLocationList.isEmpty()) {
            return scoped;
        }

        List<String> allowedIds = new ArrayList<>();
        List<String> allowedSignatures = new ArrayList<>();
        for (RestuarantDataItem item : sourceLocationList) {
            if (item == null) {
                continue;
            }

            String id = normalizeValue(item.getRestId());
            if (!id.isEmpty()) {
                allowedIds.add(id);
            }

            String signature = buildRestaurantSignature(item);
            if (!signature.isEmpty()) {
                allowedSignatures.add(signature);
            }
        }

        for (RestuarantDataItem item : sourceTopList) {
            if (item == null) {
                continue;
            }

            String id = normalizeValue(item.getRestId());
            boolean idMatch = !id.isEmpty() && allowedIds.contains(id);

            String signature = buildRestaurantSignature(item);
            boolean signatureMatch = !signature.isEmpty() && allowedSignatures.contains(signature);

            if (idMatch || signatureMatch) {
                scoped.add(item);
            }
        }

        return scoped;
    }

    private String buildRestaurantSignature(RestuarantDataItem item) {
        if (item == null) {
            return "";
        }

        String name = normalizeValue(item.getRestTitle());
        String address = normalizeValue(item.getRestFullAddress());

        if (name.isEmpty() && address.isEmpty()) {
            return "";
        }

        return name + "|" + address;
    }

    private String normalizeValue(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.trim().toLowerCase(Locale.US);
    }

    private void refreshPopularSectionAdapter() {
        if (binding == null || binding.recyclerPopular == null || getActivity() == null) {
            return;
        }

        List<RestuarantDataItem> initialList = selectedHomeTab == TAB_FOOD_10_MINS
                ? (fastDeliveryRestaurants != null ? fastDeliveryRestaurants : new ArrayList<>())
                : (allPopularRestaurants != null ? allPopularRestaurants : new ArrayList<>());

        if (popularRestaurantsAdp == null) {
            popularRestaurantsAdp = new PopularRestaurantsAdp(getActivity(), initialList, this);
            binding.recyclerPopular.setAdapter(popularRestaurantsAdp);
            return;
        }

        if (selectedHomeTab == TAB_FOOD_10_MINS) {
            popularRestaurantsAdp.updateList(fastDeliveryRestaurants != null ? fastDeliveryRestaurants : new ArrayList<>());
        } else {
            popularRestaurantsAdp.updateList(allPopularRestaurants != null ? allPopularRestaurants : new ArrayList<>());
        }
    }

    private void showBannerWithAnimation() {
        if (bannerContainer != null) {
            bannerContainer.setVisibility(View.VISIBLE);
        }
    }
    @Override
    public void onPause() {
        super.onPause();
        // Pause video when fragment is not visible
        if (videoBanner != null && videoBanner.isPlaying()) {
            videoBanner.pause();
        }
        
        // Pause banner auto-scroll
        stopBannerAutoScroll();
        cancelIndicatorAnimation();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        instance = null;
        // Unregister CartManager listener
        if (cartChangeListener != null) {
            CartManager.getInstance().removeCartChangeListener(cartChangeListener);
            cartChangeListener = null;
        }
        // Stop banner auto-scroll
        stopBannerAutoScroll();
        // Stop banner indicator animations
        cancelIndicatorAnimation();
        cancelApiBannerAnimation();
        cancelMoreBannerAnimation();
        // Stop search hint rotation to avoid handler leaks
        stopSearchHintRotation();
        // Stop and release video resources
        if (videoBanner != null) {
            videoBanner.stopPlayback();
            videoBanner = null;
        }
        binding = null;
    }
    
    private void setupCartView() {
        lvl_viewcart = binding.lvlViewcart;
        txt_item = binding.txtItem;
        txt_total = binding.txtTotal;
        txt_viewcart = binding.txtViewcart;
        
        // Handle View Cart click
        if (txt_viewcart != null) {
            txt_viewcart.setOnClickListener(v -> {
                startActivity(new Intent(getActivity(), CartActivity.class));
            });
        }
        
        // Register CartManager listener to update cart UI
        cartChangeListener = () -> {
            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    update(); // Use existing MyHelper-based update method
                    updateCartUI(); // Also update CartManager UI
                });
            }
        };
        CartManager.getInstance().addCartChangeListener(cartChangeListener);
        
        // Initial update
        update();
    }

    private void setupPendingOrdersTray() {
        if (binding.recyclerPendingOrders != null) {
            binding.recyclerPendingOrders.setLayoutManager(new LinearLayoutManager(getActivity(), LinearLayoutManager.VERTICAL, false));
            pendingOrderBottomAdapter = new PendingOrderBottomAdapter(getActivity(), pendingOrderList, order -> {
                if (getActivity() == null || order == null) {
                    return;
                }
                Intent intent = new Intent(getActivity(), OrderTrackerActivity.class);
                intent.putExtra("oid", order.getOrderId());
                startActivity(intent);
            });
            binding.recyclerPendingOrders.setAdapter(pendingOrderBottomAdapter);
        }

        if (binding.lvlPendingOrdersBar != null) {
            binding.lvlPendingOrdersBar.setOnClickListener(v -> togglePendingOrdersSheet());
        }
    }

    private void togglePendingOrdersSheet() {
        if (binding == null || binding.cardPendingOrdersSheet == null) {
            return;
        }

        if (isPendingOrdersExpanded) {
            collapsePendingOrdersSheet();
        } else {
            expandPendingOrdersSheet();
        }
    }

    private void expandPendingOrdersSheet() {
        if (binding == null || binding.cardPendingOrdersSheet == null) {
            return;
        }
        binding.cardPendingOrdersSheet.setVisibility(View.VISIBLE);
        setBackToTopVisibility(false);
        binding.cardPendingOrdersSheet.setAlpha(0f);
        binding.cardPendingOrdersSheet.setTranslationY(dpToPx(40));
        binding.cardPendingOrdersSheet.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(220)
                .start();
        if (binding.imgPendingExpand != null) {
            binding.imgPendingExpand.animate().rotation(180f).setDuration(220).start();
        }
        isPendingOrdersExpanded = true;
    }

    private void collapsePendingOrdersSheet() {
        if (binding == null || binding.cardPendingOrdersSheet == null) {
            return;
        }
        binding.cardPendingOrdersSheet.animate()
                .alpha(0f)
                .translationY(dpToPx(40))
                .setDuration(180)
                .withEndAction(() -> {
                    if (binding != null && binding.cardPendingOrdersSheet != null) {
                        binding.cardPendingOrdersSheet.setVisibility(View.GONE);
                    }
                })
                .start();
        if (binding.imgPendingExpand != null) {
            binding.imgPendingExpand.animate().rotation(0f).setDuration(180).start();
        }

        if (binding.fabBackToTop != null && binding.nestedScrollView != null) {
            int currentY = binding.nestedScrollView.getScrollY();
            setBackToTopVisibility(currentY > 500);
        }
        isPendingOrdersExpanded = false;
    }

    private void fetchPendingOrders() {
        if (getActivity() == null || sessionManager == null) {
            return;
        }

        User sessionUser = sessionManager.getUserDetails(SessionManager.user);
        if (sessionUser == null || sessionUser.getId() == null || sessionUser.getId().isEmpty()) {
            hidePendingOrdersUI();
            return;
        }

        try {
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("uid", sessionUser.getId());
            jsonObject.put("page", "1");

            RequestBody requestBody = RequestBody.create(
                    MediaType.parse("application/json; charset=utf-8"),
                    jsonObject.toString());

            Call<JsonObject> call = APIClient.getInterface().getOrderHistry(requestBody);
            call.enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    if (!isAdded() || binding == null) {
                        return;
                    }

                    if (response.isSuccessful() && response.body() != null) {
                        Order order = new Gson().fromJson(response.body(), Order.class);
                        List<OrderHistoryItem> filteredPending = filterPendingOrders(order);
                        updatePendingOrdersUI(filteredPending);
                    } else {
                        hidePendingOrdersUI();
                    }
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    if (!isAdded() || binding == null) {
                        return;
                    }
                    Log.e(TAG, "Pending orders API failed: " + t.getMessage());
                    hidePendingOrdersUI();
                }
            });
        } catch (JSONException e) {
            Log.e(TAG, "Pending orders request error: " + e.getMessage());
            hidePendingOrdersUI();
        }
    }

    private List<OrderHistoryItem> filterPendingOrders(Order order) {
        List<OrderHistoryItem> list = new ArrayList<>();
        if (order == null || order.getResult() == null || !order.getResult().equalsIgnoreCase("true") || order.getOrderHistory() == null) {
            return list;
        }

        for (OrderHistoryItem item : order.getOrderHistory()) {
            if (item != null && isPendingStatus(item.getOStatus())) {
                list.add(item);
            }
        }
        return list;
    }

    private boolean isPendingStatus(String status) {
        if (status == null) {
            return false;
        }
        String s = status.trim().toLowerCase();
        return !(s.contains("complete")
                || s.contains("completed")
                || s.contains("deliver")
                || s.contains("cancel")
                || s.contains("reject"));
    }

    private void updatePendingOrdersUI(List<OrderHistoryItem> pendingOrders) {
        if (binding == null || binding.lvlPendingOrdersBar == null || binding.txtPendingOrdersCount == null) {
            return;
        }

        pendingOrderList.clear();
        if (pendingOrders != null) {
            pendingOrderList.addAll(pendingOrders);
        }

        if (pendingOrderBottomAdapter != null) {
            pendingOrderBottomAdapter.notifyDataSetChanged();
        }

        if (pendingOrderList.isEmpty()) {
            hidePendingOrdersUI();
            return;
        }

        binding.lvlPendingOrdersBar.setVisibility(View.VISIBLE);
        binding.lvlPendingOrdersBar.setAlpha(1f);
        binding.lvlPendingOrdersBar.setTranslationY(0f);
        isPendingBarHiddenByScroll = false;
        binding.txtPendingOrdersCount.setText(pendingOrderList.size() == 1 ? "1 order" : pendingOrderList.size() + " orders");

        if (binding.txtPendingOrdersTitle != null) {
            // Use a consistent, user-friendly label for the pending orders bar
            binding.txtPendingOrdersTitle.setText("Pending Orders");
        }

        refreshBackToTopPosition();
    }

    private void hidePendingOrdersUI() {
        if (binding == null) {
            return;
        }
        pendingOrderList.clear();
        if (pendingOrderBottomAdapter != null) {
            pendingOrderBottomAdapter.notifyDataSetChanged();
        }
        if (binding.lvlPendingOrdersBar != null) {
            binding.lvlPendingOrdersBar.setVisibility(View.GONE);
            binding.lvlPendingOrdersBar.setAlpha(1f);
            binding.lvlPendingOrdersBar.setTranslationY(0f);
        }
        if (binding.cardPendingOrdersSheet != null) {
            binding.cardPendingOrdersSheet.setVisibility(View.GONE);
        }
        if (binding.imgPendingExpand != null) {
            binding.imgPendingExpand.setRotation(0f);
        }
        isPendingBarHiddenByScroll = false;
        isPendingOrdersExpanded = false;
        refreshBackToTopPosition();
    }

    private void updatePendingTrayMargins(boolean cartVisible) {
        if (binding == null || binding.lvlPendingOrdersBar == null || binding.cardPendingOrdersSheet == null) {
            return;
        }

        int barMargin = cartVisible ? 78 : 14;
        int sheetMargin = cartVisible ? 138 : 74;

        FrameLayout.LayoutParams barParams = (FrameLayout.LayoutParams) binding.lvlPendingOrdersBar.getLayoutParams();
        barParams.bottomMargin = dpToPx(barMargin);
        binding.lvlPendingOrdersBar.setLayoutParams(barParams);

        FrameLayout.LayoutParams sheetParams = (FrameLayout.LayoutParams) binding.cardPendingOrdersSheet.getLayoutParams();
        sheetParams.bottomMargin = dpToPx(sheetMargin);
        binding.cardPendingOrdersSheet.setLayoutParams(sheetParams);

        refreshBackToTopPosition();
    }
    
    private void setupVegToggle() {
        if (binding.switchVeg != null) {
            binding.switchVeg.setOnCheckedChangeListener((buttonView, isChecked) -> {
                isVegFilterEnabled = isChecked;
                filterRestaurantsByVegType();
            });
        }
    }

    private void setupAllRestaurantFilterChips() {
        if (binding == null) {
            return;
        }

        if (binding.chipAllFilter != null) {
            binding.chipAllFilter.setOnClickListener(v -> {
                isOpenNowFilterEnabled = !isOpenNowFilterEnabled;
                applyAllRestaurantFilters();
                updateAllRestaurantFilterChipsUI();
            });
        }

        if (binding.chipAllSort != null) {
            binding.chipAllSort.setOnClickListener(this::showAllRestaurantSortMenu);
        }

        if (binding.chipAllFlash != null) {
            binding.chipAllFlash.setOnClickListener(v -> navigateToFlashTab());
        }

        if (binding.chipAll99Store != null) {
            binding.chipAll99Store.setOnClickListener(v -> {
                isNinetyNineStoreFilterEnabled = !isNinetyNineStoreFilterEnabled;
                applyAllRestaurantFilters();
                updateAllRestaurantFilterChipsUI();
            });
        }

        if (binding.chipAllOffers != null) {
            binding.chipAllOffers.setOnClickListener(v -> {
                isOffersFilterEnabled = !isOffersFilterEnabled;
                applyAllRestaurantFilters();
                updateAllRestaurantFilterChipsUI();
            });
        }

        if (binding.chipAllVeg != null) {
            binding.chipAllVeg.setOnClickListener(v -> {
                isVegOnlyFilterEnabled = !isVegOnlyFilterEnabled;
                applyAllRestaurantFilters();
                updateAllRestaurantFilterChipsUI();
            });
        }

        if (binding.chipAllRating != null) {
            binding.chipAllRating.setOnClickListener(v -> {
                isRating45PlusFilterEnabled = !isRating45PlusFilterEnabled;
                applyAllRestaurantFilters();
                updateAllRestaurantFilterChipsUI();
            });
        }

        if (binding.chipAllFastDelivery != null) {
            binding.chipAllFastDelivery.setOnClickListener(v -> {
                isFastDeliveryFilterEnabled = !isFastDeliveryFilterEnabled;
                applyAllRestaurantFilters();
                updateAllRestaurantFilterChipsUI();
            });
        }

        if (binding.chipAllPremium != null) {
            binding.chipAllPremium.setOnClickListener(v -> {
                isPremiumFilterEnabled = !isPremiumFilterEnabled;
                applyAllRestaurantFilters();
                updateAllRestaurantFilterChipsUI();
            });
        }

        if (binding.chipAllNew != null) {
            binding.chipAllNew.setOnClickListener(v -> {
                isNewRestaurantFilterEnabled = !isNewRestaurantFilterEnabled;
                applyAllRestaurantFilters();
                updateAllRestaurantFilterChipsUI();
            });
        }

        updateAllRestaurantFilterChipsUI();
    }

    private void updateAllRestaurantFilterChipsUI() {
        if (binding == null) {
            return;
        }

        if (binding.chipAllFilter != null) {
            binding.chipAllFilter.setText(isOpenNowFilterEnabled ? "Filter: Open" : "Filter");
            setFilterChipState(binding.chipAllFilter, isOpenNowFilterEnabled);
        }

        if (binding.chipAllSort != null) {
            binding.chipAllSort.setText(getAllRestaurantSortChipText());
            setFilterChipState(binding.chipAllSort, allRestaurantSortMode != SORT_BY_RELEVANCE);
        }

        if (binding.chipAll99Store != null) {
            setFilterChipState(binding.chipAll99Store, isNinetyNineStoreFilterEnabled);
        }

        if (binding.chipAllOffers != null) {
            setFilterChipState(binding.chipAllOffers, isOffersFilterEnabled);
        }

        if (binding.chipAllVeg != null) {
            setFilterChipState(binding.chipAllVeg, isVegOnlyFilterEnabled);
        }

        if (binding.chipAllRating != null) {
            setFilterChipState(binding.chipAllRating, isRating45PlusFilterEnabled);
        }

        if (binding.chipAllFastDelivery != null) {
            setFilterChipState(binding.chipAllFastDelivery, isFastDeliveryFilterEnabled);
        }

        if (binding.chipAllPremium != null) {
            setFilterChipState(binding.chipAllPremium, isPremiumFilterEnabled);
        }

        if (binding.chipAllNew != null) {
            setFilterChipState(binding.chipAllNew, isNewRestaurantFilterEnabled);
        }
    }

    private String getAllRestaurantSortChipText() {
        if (allRestaurantSortMode == SORT_BY_RATING) {
            return "Sort: Rating";
        }
        if (allRestaurantSortMode == SORT_BY_DELIVERY_TIME) {
            return "Sort: Time";
        }
        return "Sort by";
    }

    private void setFilterChipState(TextView chip, boolean selected) {
        if (chip == null) {
            return;
        }

        if (selected) {
            chip.setBackgroundResource(R.drawable.filter_chip_selected_bg);
            chip.setTextColor(Color.parseColor("#1D2433"));
        } else {
            chip.setBackgroundResource(R.drawable.filter_chip_unselected_bg);
            chip.setTextColor(Color.parseColor("#222222"));
        }
    }

    private void showAllRestaurantSortMenu(View anchor) {
        if (getContext() == null || anchor == null) {
            return;
        }

        PopupMenu popupMenu = new PopupMenu(getContext(), anchor);
        popupMenu.getMenu().add(0, SORT_BY_RELEVANCE, 0, "Default");
        popupMenu.getMenu().add(0, SORT_BY_RATING, 1, "Rating");
        popupMenu.getMenu().add(0, SORT_BY_DELIVERY_TIME, 2, "Time");

        popupMenu.setOnMenuItemClickListener(item -> {
            allRestaurantSortMode = item.getItemId();
            applyAllRestaurantFilters();
            updateAllRestaurantFilterChipsUI();
            return true;
        });

        popupMenu.show();
    }

    private void navigateToFlashTab() {
        if (!(getActivity() instanceof HomeActivity)) {
            return;
        }

        HomeActivity homeActivity = (HomeActivity) getActivity();
        com.google.android.material.bottomnavigation.BottomNavigationView bottomNav =
            homeActivity.findViewById(R.id.bottom_navigation);
        if (bottomNav != null) {
            bottomNav.setSelectedItemId(R.id.menu_flash);
        }
    }

    private void applyAllRestaurantFilters() {
        if (restaurantWithProductsAdapter == null) {
            return;
        }

        List<RestuarantDataItem> filteredList = new ArrayList<>();

        if (allRestaurants != null) {
            for (RestuarantDataItem restaurant : allRestaurants) {
                if (restaurant == null) {
                    continue;
                }

                if (isVegFilterEnabled && restaurant.getRestIsVeg() != 1) {
                    continue;
                }

                if (isOpenNowFilterEnabled && restaurant.getRestIsopen() != 1) {
                    continue;
                }

                if (isNinetyNineStoreFilterEnabled && !isNinetyNineStoreMatch(restaurant)) {
                    continue;
                }

                if (isOffersFilterEnabled && !hasRestaurantOffer(restaurant)) {
                    continue;
                }

                if (isVegOnlyFilterEnabled && restaurant.getRestIsVeg() != 1) {
                    continue;
                }

                if (isRating45PlusFilterEnabled) {
                    double rating = parseRatingValue(restaurant);
                    if (rating < 4.5) {
                        continue;
                    }
                }

                if (isFastDeliveryFilterEnabled) {
                    String deliveryTime = restaurant.getRestDeliverytime();
                    if (!isFastDeliveryRestaurant(deliveryTime)) {
                        continue;
                    }
                }

                if (isPremiumFilterEnabled && !isPremiumRestaurant(restaurant)) {
                    continue;
                }

                if (isNewRestaurantFilterEnabled && !isNewRestaurant(restaurant)) {
                    continue;
                }

                filteredList.add(restaurant);
            }
        }

        applyAllRestaurantSort(filteredList);

        animateAllRestaurantsListChange(() -> {
            restaurantWithProductsAdapter.updateList(filteredList);
            updateAllRestaurantsHeaderCount(filteredList.size());
        });
    }

    private void animateAllRestaurantsListChange(Runnable updateAction) {
        if (binding == null || binding.recyclerRestorent == null) {
            updateAction.run();
            return;
        }

        RecyclerView listView = binding.recyclerRestorent;
        listView.animate().cancel();

        if (listView.getVisibility() != View.VISIBLE || listView.getAlpha() < 0.01f) {
            updateAction.run();
            listView.setAlpha(1f);
            listView.setTranslationY(0f);
            return;
        }

        listView.animate()
                .alpha(0f)
                .translationY(dpToPx(6))
                .setDuration(110)
                .withEndAction(() -> {
                    updateAction.run();
                    listView.scheduleLayoutAnimation();
                    listView.animate()
                            .alpha(1f)
                            .translationY(0f)
                            .setDuration(180)
                            .start();
                })
                .start();
    }

    private void applyAllRestaurantSort(List<RestuarantDataItem> list) {
        if (list == null || list.size() < 2 || allRestaurantSortMode == SORT_BY_RELEVANCE) {
            return;
        }

        if (allRestaurantSortMode == SORT_BY_RATING) {
            Collections.sort(list, (a, b) -> Double.compare(parseRatingValue(b), parseRatingValue(a)));
            return;
        }

        Collections.sort(list, Comparator.comparingInt(this::parseDeliveryMinutes));
    }

    private double parseRatingValue(RestuarantDataItem restaurant) {
        if (restaurant == null || restaurant.getRestRating() == null) {
            return 0;
        }

        try {
            return Double.parseDouble(restaurant.getRestRating().trim());
        } catch (Exception e) {
            return 0;
        }
    }

    private int parseDeliveryMinutes(RestuarantDataItem restaurant) {
        if (restaurant == null || restaurant.getRestDeliverytime() == null) {
            return Integer.MAX_VALUE;
        }

        String raw = restaurant.getRestDeliverytime().trim();
        if (raw.isEmpty()) {
            return Integer.MAX_VALUE;
        }

        try {
            String clean = raw.toLowerCase(Locale.US).replaceAll("[^0-9-]", "");
            if (clean.isEmpty()) {
                return Integer.MAX_VALUE;
            }
            String first = clean.split("-")[0];
            return Integer.parseInt(first);
        } catch (Exception e) {
            return Integer.MAX_VALUE;
        }
    }

    private boolean hasRestaurantOffer(RestuarantDataItem restaurant) {
        if (restaurant == null) {
            return false;
        }

        String title = restaurant.getCouTitle();
        String subtitle = restaurant.getCouSubtitle();

        return (title != null && !title.trim().isEmpty())
                || (subtitle != null && !subtitle.trim().isEmpty());
    }

    private boolean isNinetyNineStoreMatch(RestuarantDataItem restaurant) {
        if (restaurant == null) {
            return false;
        }

        int minOrder = parseAmountToInt(restaurant.getRestMorder());
        if (minOrder > 0 && minOrder <= 99) {
            return true;
        }

        int costForTwo = parseAmountToInt(restaurant.getRestCostfortwo());
        if (costForTwo > 0 && costForTwo <= 199) {
            return true;
        }

        String offer = restaurant.getCouTitle();
        return offer != null && offer.contains("99");
    }

    private int parseAmountToInt(String rawAmount) {
        if (rawAmount == null) {
            return -1;
        }

        try {
            String clean = rawAmount.replaceAll("[^0-9]", "");
            if (clean.isEmpty()) {
                return -1;
            }
            return Integer.parseInt(clean);
        } catch (Exception e) {
            return -1;
        }
    }

    private boolean isFastDeliveryRestaurant(String deliveryTime) {
        if (deliveryTime == null || deliveryTime.trim().isEmpty()) {
            return false;
        }
        try {
            String clean = deliveryTime.replaceAll("[^0-9]", "");
            if (clean.isEmpty()) {
                return false;
            }
            int minutes = Integer.parseInt(clean);
            return minutes <= 30;
        } catch (Exception e) {
            return false;
        }
    }

    private boolean isPremiumRestaurant(RestuarantDataItem restaurant) {
        if (restaurant == null) {
            return false;
        }
        String title = restaurant.getRestTitle();
        if (title != null && (title.toLowerCase().contains("premium") || title.toLowerCase().contains("plus"))) {
            return true;
        }
        double rating = parseRatingValue(restaurant);
        return rating >= 4.7;
    }

    private boolean isNewRestaurant(RestuarantDataItem restaurant) {
        if (restaurant == null) {
            return false;
        }
        String description = restaurant.getRestSdesc();
        return description != null && (description.toLowerCase().contains("new") || description.toLowerCase().contains("newly"));
    }

    private void filterRestaurantsByVegType() {
        applyAllRestaurantFilters();
    }
    
    public void update() {
        // Ensure myHelper is initialized
        if (myHelper == null && getActivity() != null) {
            myHelper = new MyHelper(getActivity());
        }
        
        // Check if all required views are available
        if (myHelper == null || lvl_viewcart == null || txt_item == null || txt_total == null) {
            return;
        }
        
        try {
            List<MenuitemDataItem> itemList = myHelper.getCData();
            if (itemList == null || itemList.size() == 0) {
                lvl_viewcart.setVisibility(View.GONE);
                updatePendingTrayMargins(false);
            } else {
                lvl_viewcart.setVisibility(View.VISIBLE);
                updatePendingTrayMargins(true);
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
                txt_total.setText(sessionManager.getStringData(SessionManager.currency) + total);
                txt_item.setText(itemList.size() + " " + getString(R.string.item) + " ");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    /**
     * Update cart UI using CartManager for 99 store items
     * NOTE: This method no longer overrides view visibility to avoid conflict with MyHelper-based update().
     * CartActivity reads from MyHelper (SQLite), so View Cart visibility must be based on MyHelper.
     */
    private void updateCartUI() {
        // Don't override visibility - let update() (MyHelper-based) control it
        // This prevents showing View Cart when CartManager has items but MyHelper doesn't
        // Just call update() to ensure consistency
        update();
    }
    
    private void showOfferPopupIfFirstTime() {
        try {
            // Check if popup has been shown before
            android.content.SharedPreferences prefs = getActivity().getSharedPreferences("AppPrefs", android.content.Context.MODE_PRIVATE);
            boolean hasShownPopup = prefs.getBoolean("has_shown_offer_popup", false);
            
            if (!hasShownPopup) {
                // Create bottom sheet dialog
                com.google.android.material.bottomsheet.BottomSheetDialog bottomSheetDialog = 
                    new com.google.android.material.bottomsheet.BottomSheetDialog(getActivity());
                
                View view = LayoutInflater.from(getActivity()).inflate(R.layout.dialog_offer_popup, null);
                bottomSheetDialog.setContentView(view);
                
                // Setup close button
                android.widget.ImageView btnClose = view.findViewById(R.id.btn_close);
                if (btnClose != null) btnClose.setOnClickListener(v -> bottomSheetDialog.dismiss());

                bottomSheetDialog.show();
                
                // Mark popup as shown
                prefs.edit().putBoolean("has_shown_offer_popup", true).apply();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    /**
     * Show ZippyCafe cashback pozpup every time home screen opens
     */
    private void showCashbackPopup() {
        try {
            // Create bottom sheet dialog
            com.google.android.material.bottomsheet.BottomSheetDialog bottomSheetDialog = 
                new com.google.android.material.bottomsheet.BottomSheetDialog(getActivity());
            
            View view = LayoutInflater.from(getActivity()).inflate(R.layout.bottom_sheet_cashback, null);
            bottomSheetDialog.setContentView(view);
            
            // Load lightweight local banner image
            android.widget.ImageView imgCashbackBanner = view.findViewById(R.id.img_cashback_banner);
            Glide.with(getActivity())
                .load(R.drawable.banner_offer)
                .into(imgCashbackBanner);
            
            // Setup close button
            android.widget.ImageView imgClose = view.findViewById(R.id.img_close);
            imgClose.setOnClickListener(v -> bottomSheetDialog.dismiss());
            
            bottomSheetDialog.show();
        } catch (Exception e) {
            e.printStackTrace();
            Log.e(TAG, "Error showing cashback popup: " + e.getMessage());
        }
    }
    
    /**
     * Fetch and show offer popup banner from API
     */
    private void fetchOfferPopup() {
        try {
            Log.d(TAG, "Fetching offer popup...");

            // Create request body with user ID
            JSONObject jsonObject = new JSONObject();
            String userId = (user != null && user.getId() != null) ? user.getId() : "0";
            jsonObject.put("uid", userId);
            
            RequestBody requestBody = RequestBody.create(
                MediaType.parse("application/json"),
                jsonObject.toString()
            );
            
            // Call API
            Call<JsonObject> call = APIClient.getInterface().getOfferPopup(requestBody);
            call.enqueue(new retrofit2.Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, retrofit2.Response<JsonObject> response) {
                    if (getActivity() == null || getActivity().isFinishing() || binding == null) return;
                    
                    try {
                        if (response.body() != null) {
                            Log.d(TAG, "Offer Popup API Response: " + response.body().toString());
                            
                            Gson gson = new Gson();
                            OfferPopup offerPopup = gson.fromJson(response.body(), OfferPopup.class);
                            
                            if (offerPopup != null && 
                                offerPopup.getResult() != null && 
                                offerPopup.getResult().equalsIgnoreCase("true") &&
                                offerPopup.getOfferData() != null) {
                                
                                // Show popup with offer data
                                showOfferPopupDialog(offerPopup.getOfferData());
                            } else {
                                Log.d(TAG, "No offer popup available");
                            }
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Error parsing offer popup: " + e.getMessage());
                        e.printStackTrace();
                    }
                }
                
                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    Log.e(TAG, "Offer popup API failed: " + t.getMessage());
                }
            });
            
        } catch (Exception e) {
            Log.e(TAG, "Error fetching offer popup: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * Show offer popup bottom sheet dialog
     */
    private void showOfferPopupDialog(OfferPopup.OfferData offerData) {
        try {
            if (getActivity() == null || getActivity().isFinishing() || offerData == null) return;

            Log.d(TAG, "Showing offer popup: " + offerData.getBannerTitle());

            com.google.android.material.bottomsheet.BottomSheetDialog bottomSheetDialog =
                new com.google.android.material.bottomsheet.BottomSheetDialog(getActivity());

            View view = LayoutInflater.from(getActivity()).inflate(R.layout.dialog_offer_popup, null);
            bottomSheetDialog.setContentView(view);

            android.widget.ImageView imgBanner = view.findViewById(R.id.img_banner);
            android.widget.ImageView btnClose = view.findViewById(R.id.btn_close);

            // Load banner_img — full area, no text
            if (imgBanner != null && offerData.getBannerImg() != null && !offerData.getBannerImg().isEmpty()) {
                String imageUrl = offerData.getBannerImg();
                if (!imageUrl.startsWith("http")) {
                    imageUrl = APIClient.baseUrl + imageUrl;
                }
                Log.d(TAG, "Loading offer banner image: " + imageUrl);
                Glide.with(getActivity())
                    .load(imageUrl)
                    .placeholder(R.drawable.ic_offers_profile)
                    .error(R.drawable.ic_offers_profile)
                    .into(imgBanner);
            }

            // Tapping the banner navigates to the restaurant
            if (imgBanner != null && offerData.getRestaurantId() != null && !offerData.getRestaurantId().isEmpty()) {
                imgBanner.setOnClickListener(v -> {
                    trackOfferClick(offerData.getOfferId());
                    bottomSheetDialog.dismiss();
                    Intent intent = new Intent(getActivity(), RestaurantsActivity.class);
                    intent.putExtra("rid", offerData.getRestaurantId());
                    intent.putExtra("title", offerData.getRestaurantName());
                    startActivity(intent);
                    Log.d(TAG, "Navigating to restaurant: " + offerData.getRestaurantName());
                });
            }

            // Close button dismisses the dialog
            if (btnClose != null) {
                btnClose.setOnClickListener(v -> {
                    trackOfferClick(offerData.getOfferId());
                    bottomSheetDialog.dismiss();
                });
            }

            bottomSheetDialog.setOnShowListener(dialog -> {
                android.view.View bottomSheet = bottomSheetDialog.findViewById(
                    com.google.android.material.R.id.design_bottom_sheet);
                if (bottomSheet != null) {
                    com.google.android.material.bottomsheet.BottomSheetBehavior behavior =
                        com.google.android.material.bottomsheet.BottomSheetBehavior.from(bottomSheet);
                    behavior.setSkipCollapsed(true);
                    behavior.setState(com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_EXPANDED);
                }
            });

            bottomSheetDialog.show();

        } catch (Exception e) {
            Log.e(TAG, "Error showing offer popup dialog: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * Track offer click when user clicks on popup
     */
    private void trackOfferClick(String offerId) {
        try {
            if (offerId == null || offerId.isEmpty()) {
                Log.w(TAG, "Offer ID is null or empty, cannot track click");
                return;
            }
            
            Log.d(TAG, "Tracking offer click for offer ID: " + offerId);
            
            // Create request body with user ID and offer ID
            JSONObject jsonObject = new JSONObject();
            String userId = (user != null && user.getId() != null) ? user.getId() : "0";
            jsonObject.put("uid", userId);
            jsonObject.put("offer_id", offerId);
            
            RequestBody requestBody = RequestBody.create(
                MediaType.parse("application/json"), 
                jsonObject.toString()
            );
            
            // Call API
            Call<JsonObject> call = APIClient.getInterface().trackOfferClick(requestBody);
            call.enqueue(new retrofit2.Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, retrofit2.Response<JsonObject> response) {
                    try {
                        if (response.body() != null) {
                            Log.d(TAG, "Track offer click API Response: " + response.body().toString());
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Error parsing track offer click response: " + e.getMessage());
                    }
                }
                
                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    Log.e(TAG, "Track offer click API failed: " + t.getMessage());
                }
            });
            
        } catch (Exception e) {
            Log.e(TAG, "Error tracking offer click: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * Setup ZippyCafe 99 Store section with sample data
     * Similar to Swiggy's 99 Store UI
     */
    private void setupZippyCafeSection() {
        if (binding == null || binding.recyclerZippyCafe == null) return;
        
        // Show default restaurant name
        if (binding.txtImportantRestaurantName != null) {
            binding.txtImportantRestaurantName.setText("The Pankh Restaurant and Cafe & Banquet Hall");
            binding.txtImportantRestaurantName.setVisibility(View.VISIBLE);
        }
        
        // Set default rating
        TextView txtRating = binding.getRoot().findViewById(R.id.txt_zippy_rating);
        if (txtRating != null) {
            txtRating.setText("3");
        }
        
        // Set default delivery time
        TextView txtTime = binding.getRoot().findViewById(R.id.txt_zippy_time);
        if (txtTime != null) {
            txtTime.setText("12 mins");
        }
        
        // Create sample data for ZippyCafe items
        List<ZippyCafeItem> zippyCafeItems = new ArrayList<>();
        
        // Sample items (similar to Swiggy 99 Store)
        zippyCafeItems.add(new ZippyCafeItem(
            "1", "Masala dosa", "food_mixed_vegetables.jpg", "199", "89", "3.9", "162", "The Madras Kitchen", "1", "1"
        ));
        zippyCafeItems.add(new ZippyCafeItem(
            "2", "Muradabadi Chicken Biryani", "food_mixed_vegetables.jpg", "120", "39", "4.4", "298", "Pratap Chicken", "2", "0"
        ));
        zippyCafeItems.add(new ZippyCafeItem(
            "3", "Cheesy Vegetable Grilled Sandwich", "food_mixed_vegetables.jpg", "120", "89", "4.2", "7", "Bean There Cafe", "3", "1"
        ));
        zippyCafeItems.add(new ZippyCafeItem(
            "4", "Paneer Butter Masala", "food_mixed_vegetables.jpg", "180", "99", "4.5", "120", "Punjab Kitchen", "4", "1"
        ));
        zippyCafeItems.add(new ZippyCafeItem(
            "5", "Chicken Momos", "food_mixed_vegetables.jpg", "150", "79", "4.1", "85", "Momo Express", "5", "0"
        ));
        
        // Setup adapter
        ZippyCafeAdapter adapter = new ZippyCafeAdapter(getActivity(), zippyCafeItems, null, new ZippyCafeAdapter.ZippyCafeClickListener() {
            @Override
            public void onZippyCafeItemClick(ZippyCafeItem item, int position) {
                // Navigate to restaurant when card is clicked
                if (item.getRestaurantId() != null && !item.getRestaurantId().isEmpty()) {
                    Intent intent = new Intent(getActivity(), RestaurantsActivity.class);
                    intent.putExtra("rid", item.getRestaurantId());
                    intent.putExtra("title", item.getRestaurantName());
                    startActivity(intent);
                }
            }

            @Override
            public void onZippyCafeAddClick(ZippyCafeItem item, int position) {
                // Add to cart functionality
                // TODO: Implement add to cart logic
                android.widget.Toast.makeText(getActivity(), item.getFoodName() + " added to cart", android.widget.Toast.LENGTH_SHORT).show();
            }
        }, null);
        
        binding.recyclerZippyCafe.setAdapter(adapter);
        
        // Setup See All click
        if (binding.txtZippySeeAll != null) {
            binding.txtZippySeeAll.setOnClickListener(v -> {
                // Navigate to full ZippyCafe list
                android.widget.Toast.makeText(getActivity(), "See All ZippyCafe items", android.widget.Toast.LENGTH_SHORT).show();
            });
        }
    }
    
    /**
     * Fetch menu items for ImportantRestaurant (99 store)
     * @param restaurantId The restaurant ID to fetch menu from
     */
    private void fetchImportantRestaurantMenu(String restaurantId) {
        Log.d(TAG, "Fetching menu for ImportantRestaurant ID: " + restaurantId);
        
        JSONObject jsonObject = new JSONObject();
        try {
            String userId = (user != null && user.getId() != null) ? user.getId() : "0";
            String latitude = (myAddress != null && myAddress.getLatMap() != null) ? myAddress.getLatMap() : "0";
            String longitude = (myAddress != null && myAddress.getLongMap() != null) ? myAddress.getLongMap() : "0";
            
            jsonObject.put("uid", userId);
            jsonObject.put("rid", restaurantId);
            jsonObject.put("fid", "0"); // 0 = all items, 1 = veg only
            jsonObject.put("lats", latitude);
            jsonObject.put("longs", longitude);
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        RequestBody bodyRequest = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
        Call<JsonObject> call = APIClient.getInterface().getRestorent(bodyRequest);
        GetResult getResult = new GetResult();
        getResult.setMyListener(this);
        getResult.callForLogin(call, "3"); // callNo "3" for ImportantRestaurant menu
    }
    
    /**
     * Fetch menu items for ZippyCafe
     * @param restaurantId The restaurant ID to fetch menu from
     */
    private void fetchZippyCafeMenu(String restaurantId) {
        Log.d(TAG, "Fetching menu for ZippyCafe ID: " + restaurantId);
        
        JSONObject jsonObject = new JSONObject();
        try {
            String userId = (user != null && user.getId() != null) ? user.getId() : "0";
            String latitude = (myAddress != null && myAddress.getLatMap() != null) ? myAddress.getLatMap() : "0";
            String longitude = (myAddress != null && myAddress.getLongMap() != null) ? myAddress.getLongMap() : "0";
            
            jsonObject.put("uid", userId);
            jsonObject.put("rid", restaurantId);
            jsonObject.put("fid", "0"); // 0 = all items, 1 = veg only
            jsonObject.put("lats", latitude);
            jsonObject.put("longs", longitude);
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        RequestBody bodyRequest = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
        Call<JsonObject> call = APIClient.getInterface().getRestorent(bodyRequest);
        GetResult getResult = new GetResult();
        getResult.setMyListener(this);
        getResult.callForLogin(call, "4"); // callNo "4" for ZippyCafe menu
    }
    
    /**
     * Setup ZippyCafe 99 Store section with real API data from ImportantRestaurant
     */
    private void setupZippyCafeSectionWithApiData() {
        if (binding == null || binding.recyclerZippyCafe == null) return;
        if (importantRestaurant == null || importantRestaurantMenuItems.isEmpty()) {
            hidePrimaryZippySection();
            return;
        }

        if (binding.zippyCafeSection != null) {
            binding.zippyCafeSection.setVisibility(View.VISIBLE);
        }
        
        Log.d(TAG, "Setting up 99 store section with " + importantRestaurantMenuItems.size() + " items from " + importantRestaurant.getRestTitle());
        
        // Show restaurant name in the section header
        if (binding.txtImportantRestaurantName != null) {
            binding.txtImportantRestaurantName.setText(Utility.sanitizeDisplayText(importantRestaurant.getRestTitle()));
            binding.txtImportantRestaurantName.setVisibility(View.VISIBLE);
        }
        
        // Update rating
        TextView txtRating = binding.getRoot().findViewById(R.id.txt_zippy_rating);
        if (txtRating != null) {
            txtRating.setText(Utility.sanitizeDisplayText(importantRestaurant.getRestRating()));
        }
        
        // Update delivery time
        TextView txtTime = binding.getRoot().findViewById(R.id.txt_zippy_time);
        if (txtTime != null) {
            txtTime.setText(importantRestaurant.getRestDeliverytime() + " mins");
        }
        
        // Convert MenuitemDataItem to ZippyCafeItem (limit to 5-10 items for display)
        List<ZippyCafeItem> zippyCafeItems = new ArrayList<>();
        int itemCount = Math.min(importantRestaurantMenuItems.size(), 10); // Show max 10 items
        
        for (int i = 0; i < itemCount; i++) {
            MenuitemDataItem menuItem = importantRestaurantMenuItems.get(i);
            
            // Log the image URL for debugging
            Log.d(TAG, "Menu Item " + i + ": " + menuItem.getTitle() + " | Image: " + menuItem.getItemImg());
            
            // Create ZippyCafeItem from MenuitemDataItem
            double originalPriceVal = menuItem.getPrice();
            String originalRaw = menuItem.getOriginalPrice();
            if (!TextUtils.isEmpty(originalRaw)) {
                try {
                    originalPriceVal = Double.parseDouble(originalRaw.trim());
                } catch (Exception ignored) {
                }
            }

            double finalPriceVal = 0;
            String finalRaw = menuItem.getFinalPrice();
            if (!TextUtils.isEmpty(finalRaw)) {
                try {
                    finalPriceVal = Double.parseDouble(finalRaw.trim());
                } catch (Exception ignored) {
                }
            }

            boolean hasDiscount = finalPriceVal > 0 && finalPriceVal < originalPriceVal;
            String oldPrice1 = hasDiscount ? String.valueOf((int) originalPriceVal) : "";
            String newPrice1 = String.valueOf((int) (hasDiscount ? finalPriceVal : originalPriceVal));
            ZippyCafeItem zippyItem = new ZippyCafeItem(
                menuItem.getId(),
                menuItem.getTitle(),
                menuItem.getItemImg(),
                oldPrice1, // oldPrice (MRP / strikethrough price)
                newPrice1, // newPrice
                Utility.sanitizeDisplayText(importantRestaurant.getRestRating() != null ? importantRestaurant.getRestRating() : "4.0"), // rating from restaurant
                "100+", // reviews - hardcoded as not available in menu item
                Utility.sanitizeDisplayText(importantRestaurant.getRestTitle()),
                importantRestaurant.getRestId(),
                String.valueOf(menuItem.getIsVeg())
            );
            zippyCafeItems.add(zippyItem);
        }
        
        // Setup adapter
        ZippyCafeAdapter adapter = new ZippyCafeAdapter(getActivity(), zippyCafeItems, importantRestaurantMenuItems, new ZippyCafeAdapter.ZippyCafeClickListener() {
            @Override
            public void onZippyCafeItemClick(ZippyCafeItem item, int position) {
                // Navigate to restaurant when card is clicked
                if (importantRestaurant != null) {
                    Intent intent = new Intent(getActivity(), RestaurantsActivity.class);
                    intent.putExtra("rid", importantRestaurant.getRestId());
                    intent.putExtra("title", importantRestaurant.getRestTitle());
                    startActivity(intent);
                }
            }

            @Override
            public void onZippyCafeAddClick(ZippyCafeItem item, int position) {
                // Find the corresponding MenuitemDataItem by ID (not by position)
                MenuitemDataItem menuItem = null;
                for (MenuitemDataItem m : importantRestaurantMenuItems) {
                    if (m.getId().equals(item.getId())) {
                        menuItem = m;
                        break;
                    }
                }
                
                if (menuItem == null) {
                    Log.e(TAG, "Menu item not found for ID: " + item.getId());
                    android.widget.Toast.makeText(getActivity(), 
                        "Error adding item to cart", 
                        android.widget.Toast.LENGTH_SHORT).show();
                    return;
                }
                
                Log.d(TAG, "=== Adding item to cart from ImportantRestaurant ===");
                Log.d(TAG, "Restaurant ID: " + importantRestaurant.getRestId());
                Log.d(TAG, "Restaurant Title: " + importantRestaurant.getRestTitle());
                Log.d(TAG, "Item Title: " + menuItem.getTitle());
                Log.d(TAG, "Item ID: " + menuItem.getId());
                
                // Add to cart - similar to how it's done in RestaurantsActivity
                menuItem.setRid(importantRestaurant.getRestId());
                menuItem.setRtitel(importantRestaurant.getRestTitle());
                menuItem.setRlocation(importantRestaurant.getRestFullAddress());
                menuItem.setRimage(importantRestaurant.getRestImg());
                
                Log.d(TAG, "After setting - RID: " + menuItem.getRid());
                
                // Check if item can be customized
                if (menuItem.getIsCustomize() == 1) {
                    // Show customization dialog - for now just show toast
                    android.widget.Toast.makeText(getActivity(), 
                        "Customization available for " + menuItem.getTitle(), 
                        android.widget.Toast.LENGTH_SHORT).show();
                    // In real implementation, you'd show a customization dialog here
                } else {
                    // Direct add to cart
                    menuItem.setQty(1);
                    menuItem.setAddonID("");
                    menuItem.setAddonTitel("");
                    menuItem.setAddonPrice("");
                    
                    myHelper.insertData(menuItem);
                    
                    // Update cart UI
                    update();
                    
                    HomeActivity.getInstance().cartCounter();
                    android.widget.Toast.makeText(getActivity(), 
                        menuItem.getTitle() + " added to cart", 
                        android.widget.Toast.LENGTH_SHORT).show();
                }
            }
        }, myHelper);
        
        // Set restaurant data on adapter for proper cart operations
        adapter.setRestaurantData(
            importantRestaurant.getRestId(),
            importantRestaurant.getRestTitle(),
            importantRestaurant.getRestFullAddress(),
            importantRestaurant.getRestImg()
        );
        
        binding.recyclerZippyCafe.setAdapter(adapter);
        
        // Setup See All click - navigate to the restaurant
        if (binding.txtZippySeeAll != null) {
            binding.txtZippySeeAll.setOnClickListener(v -> {
                if (importantRestaurant != null) {
                    Intent intent = new Intent(getActivity(), RestaurantsActivity.class);
                    intent.putExtra("rid", importantRestaurant.getRestId());
                    intent.putExtra("title", importantRestaurant.getRestTitle());
                    startActivity(intent);
                }
            });
        }
    }
    
    /**
     * Setup second Zippy Cafe section with dynamic data from ZippyCafe API
     */
    private void setupZippyCafeSection2WithApiData() {
        if (binding == null || binding.getRoot().findViewById(R.id.recycler_zippy_cafe_2) == null) return;
        if (zippyCafeRestaurant == null || zippyCafeMenuItems.isEmpty()) {
            hideSecondaryZippySection();
            return;
        }

        View zippySection2 = binding.getRoot().findViewById(R.id.zippy_cafe_section_2);
        if (zippySection2 != null) {
            zippySection2.setVisibility(View.VISIBLE);
        }
        
        Log.d(TAG, "Setting up Zippy Cafe section 2 with " + zippyCafeMenuItems.size() + " items from " + zippyCafeRestaurant.getRestTitle());
        
        RecyclerView recyclerZippyCafe2 = binding.getRoot().findViewById(R.id.recycler_zippy_cafe_2);
        
        // Update restaurant name
        TextView txtZippyCafeName2 = binding.getRoot().findViewById(R.id.txt_zippy_cafe_name_2);
        if (txtZippyCafeName2 != null) {
            txtZippyCafeName2.setText(Utility.sanitizeDisplayText(zippyCafeRestaurant.getRestTitle()));
        }
        
        // Update rating
        TextView txtRating2 = binding.getRoot().findViewById(R.id.txt_zippy_rating_2);
        if (txtRating2 != null) {
            txtRating2.setText(Utility.sanitizeDisplayText(zippyCafeRestaurant.getRestRating()));
        }
        
        // Update price for two (if there's a TextView for it)
        TextView txtSubtitle2 = binding.getRoot().findViewById(R.id.txt_zippy_subtitle_2);
        if (txtSubtitle2 != null) {
            String priceText = sessionManager.getStringData(SessionManager.currency) +
                    Utility.sanitizeDisplayText(zippyCafeRestaurant.getRestCostfortwo()) + " for two";
            txtSubtitle2.setText(priceText);
        }
        
        // Convert MenuitemDataItem to ZippyCafeItem (limit to 5-10 items for display)
        List<ZippyCafeItem> zippyCafeItems = new ArrayList<>();
        int itemCount = Math.min(zippyCafeMenuItems.size(), 10); // Show max 10 items
        
        for (int i = 0; i < itemCount; i++) {
            MenuitemDataItem menuItem = zippyCafeMenuItems.get(i);
            
            // Create ZippyCafeItem from MenuitemDataItem
            String oldPrice2 = (menuItem.getOriginalPrice() != null && !menuItem.getOriginalPrice().isEmpty())
                ? menuItem.getOriginalPrice()
                : "";
            ZippyCafeItem zippyItem = new ZippyCafeItem(
                menuItem.getId(),
                menuItem.getTitle(),
                menuItem.getItemImg(),
                oldPrice2, // oldPrice (MRP / strikethrough price)
                String.valueOf((int) menuItem.getPrice()), // Current price
                Utility.sanitizeDisplayText(zippyCafeRestaurant.getRestRating() != null ? zippyCafeRestaurant.getRestRating() : "4.0"),
                "100+", // Reviews count
                Utility.sanitizeDisplayText(zippyCafeRestaurant.getRestTitle()),
                zippyCafeRestaurant.getRestId(),
                String.valueOf(menuItem.getIsVeg())
            );
            zippyCafeItems.add(zippyItem);
        }
        
        // Setup adapter
        ZippyCafeAdapter adapter = new ZippyCafeAdapter(getActivity(), zippyCafeItems, zippyCafeMenuItems, new ZippyCafeAdapter.ZippyCafeClickListener() {
            @Override
            public void onZippyCafeItemClick(ZippyCafeItem item, int position) {
                // Navigate to ZippyCafe restaurant
                if (zippyCafeRestaurant != null) {
                    Intent intent = new Intent(getActivity(), RestaurantsActivity.class);
                    intent.putExtra("rid", zippyCafeRestaurant.getRestId());
                    startActivity(intent);
                }
            }

            @Override
            public void onZippyCafeAddClick(ZippyCafeItem item, int position) {
                // Find the corresponding MenuitemDataItem by ID (not by position)
                MenuitemDataItem menuItem = null;
                for (MenuitemDataItem m : zippyCafeMenuItems) {
                    if (m.getId().equals(item.getId())) {
                        menuItem = m;
                        break;
                    }
                }
                
                if (menuItem == null) {
                    Log.e(TAG, "Menu item not found for ID: " + item.getId());
                    android.widget.Toast.makeText(getActivity(), 
                        "Error adding item to cart", 
                        android.widget.Toast.LENGTH_SHORT).show();
                    return;
                }
                
                Log.d(TAG, "=== Adding item to cart from ZippyCafe ===");
                Log.d(TAG, "Restaurant ID: " + zippyCafeRestaurant.getRestId());
                Log.d(TAG, "Restaurant Title: " + zippyCafeRestaurant.getRestTitle());
                Log.d(TAG, "Item Title: " + menuItem.getTitle());
                Log.d(TAG, "Item ID: " + menuItem.getId());
                
                // Add to cart - similar to how it's done in RestaurantsActivity
                menuItem.setRid(zippyCafeRestaurant.getRestId());
                menuItem.setRtitel(zippyCafeRestaurant.getRestTitle());
                menuItem.setRlocation(zippyCafeRestaurant.getRestFullAddress());
                menuItem.setRimage(zippyCafeRestaurant.getRestImg());
                
                Log.d(TAG, "After setting - RID: " + menuItem.getRid());
                
                // Check if item can be customized
                if (menuItem.getIsCustomize() == 1) {
                    // Show customization dialog
                    android.widget.Toast.makeText(getActivity(), 
                        "Customization available for " + menuItem.getTitle(), 
                        android.widget.Toast.LENGTH_SHORT).show();
                    // In real implementation, you'd show a customization dialog here
                } else {
                    // Direct add to cart
                    menuItem.setQty(1);
                    menuItem.setAddonID("");
                    menuItem.setAddonTitel("");
                    menuItem.setAddonPrice("");
                    
                    myHelper.insertData(menuItem);
                    
                    // Update cart UI
                    update();
                    
                    HomeActivity.getInstance().cartCounter();
                    android.widget.Toast.makeText(getActivity(), 
                        menuItem.getTitle() + " added to cart", 
                        android.widget.Toast.LENGTH_SHORT).show();
                }
            }
        }, myHelper);
        
        // Set restaurant data on adapter
        adapter.setRestaurantData(
            zippyCafeRestaurant.getRestId(),
            zippyCafeRestaurant.getRestTitle(),
            zippyCafeRestaurant.getRestFullAddress(),
            zippyCafeRestaurant.getRestImg()
        );
        
        recyclerZippyCafe2.setLayoutManager(new LinearLayoutManager(getActivity(), LinearLayoutManager.HORIZONTAL, false));
        recyclerZippyCafe2.setAdapter(adapter);
        
        // Setup See All click
        TextView txtZippySeeAll2 = binding.getRoot().findViewById(R.id.txt_zippy_see_all_2);
        if (txtZippySeeAll2 != null) {
            txtZippySeeAll2.setOnClickListener(v -> {
                if (zippyCafeRestaurant != null) {
                    Intent intent = new Intent(getActivity(), RestaurantsActivity.class);
                    intent.putExtra("rid", zippyCafeRestaurant.getRestId());
                    startActivity(intent);
                }
            });
        }
    }
    
    /**
     * Setup second Zippy Cafe section with static data (fallback)
     */
    private void setupZippyCafeSection2() {
        if (binding == null || binding.getRoot().findViewById(R.id.recycler_zippy_cafe_2) == null) return;
        
        RecyclerView recyclerZippyCafe2 = binding.getRoot().findViewById(R.id.recycler_zippy_cafe_2);
        
        // Create sample data for Zippy Cafe items
        List<ZippyCafeItem> zippyCafeItems = new ArrayList<>();
        
        // Sample items for Zippy Cafe
        zippyCafeItems.add(new ZippyCafeItem(
            "101", "Cappuccino", "food_mixed_vegetables.jpg", "150", "99", "4.5", "250", "Zippy Cafe", "101", "1"
        ));
        zippyCafeItems.add(new ZippyCafeItem(
            "102", "Chocolate Brownie", "food_mixed_vegetables.jpg", "180", "120", "4.6", "180", "Zippy Cafe", "101", "1"
        ));
        zippyCafeItems.add(new ZippyCafeItem(
            "103", "Veg Sandwich", "food_mixed_vegetables.jpg", "140", "89", "4.3", "95", "Zippy Cafe", "101", "1"
        ));
        zippyCafeItems.add(new ZippyCafeItem(
            "104", "Cold Coffee", "food_mixed_vegetables.jpg", "160", "110", "4.4", "210", "Zippy Cafe", "101", "1"
        ));
        zippyCafeItems.add(new ZippyCafeItem(
            "105", "Pasta Alfredo", "food_mixed_vegetables.jpg", "220", "150", "4.5", "145", "Zippy Cafe", "101", "1"
        ));
        
        // Setup adapter
        ZippyCafeAdapter adapter = new ZippyCafeAdapter(getActivity(), zippyCafeItems, null, new ZippyCafeAdapter.ZippyCafeClickListener() {
            @Override
            public void onZippyCafeItemClick(ZippyCafeItem item, int position) {
                // Navigate to Zippy Cafe restaurant (you can set appropriate restaurant ID)
                android.widget.Toast.makeText(getActivity(), "Opening " + item.getRestaurantName(), android.widget.Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onZippyCafeAddClick(ZippyCafeItem item, int position) {
                // Add to cart functionality
                android.widget.Toast.makeText(getActivity(), item.getFoodName() + " added to cart", android.widget.Toast.LENGTH_SHORT).show();
            }
        }, myHelper);
        
        recyclerZippyCafe2.setLayoutManager(new LinearLayoutManager(getActivity(), LinearLayoutManager.HORIZONTAL, false));
        recyclerZippyCafe2.setAdapter(adapter);
        
        // Setup See All click
        TextView txtZippySeeAll2 = binding.getRoot().findViewById(R.id.txt_zippy_see_all_2);
        if (txtZippySeeAll2 != null) {
            txtZippySeeAll2.setOnClickListener(v -> {
                android.widget.Toast.makeText(getActivity(), "See All Zippy Cafe items", android.widget.Toast.LENGTH_SHORT).show();
            });
        }
    }
    
    /**
     * Setup More on Foodzippy section click handlers
     * Navigates to respective bottom navigation tabs
     */
    private void setupMoreOnFoodzippySection() {
        if (binding == null) return;
        
        // Flash card - Navigate to Flash tab
        if (binding.cardFlash != null) {
            binding.cardFlash.setOnClickListener(v -> {
                navigateToFlashTab();
            });
        }
        
        // High Protein card - Navigate to High Protein tab
        if (binding.cardHighProtein != null) {
            binding.cardHighProtein.setOnClickListener(v -> {
                if (getActivity() instanceof HomeActivity) {
                    HomeActivity homeActivity = (HomeActivity) getActivity();
                    com.google.android.material.bottomnavigation.BottomNavigationView bottomNav = 
                        homeActivity.findViewById(R.id.bottom_navigation);
                    if (bottomNav != null) {
                        bottomNav.setSelectedItemId(R.id.menu_high_protein);
                    }
                }
            });
        }
        
        // Reorder card - Navigate to Reorder tab
        if (binding.cardReorder != null) {
            binding.cardReorder.setOnClickListener(v -> {
                if (getActivity() instanceof HomeActivity) {
                    HomeActivity homeActivity = (HomeActivity) getActivity();
                    com.google.android.material.bottomnavigation.BottomNavigationView bottomNav = 
                        homeActivity.findViewById(R.id.bottom_navigation);
                    if (bottomNav != null) {
                        bottomNav.setSelectedItemId(R.id.menu_reorder);
                    }
                }
            });
        }
    }

    private void setupChatbot() {
        if (binding.btnChatbot == null) return;

        binding.btnChatbot.setOnTouchListener(new View.OnTouchListener() {
            private float dX, dY;
            private float downRawX, downRawY;
            private boolean isDragging;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        dX = v.getX() - event.getRawX();
                        dY = v.getY() - event.getRawY();
                        downRawX = event.getRawX();
                        downRawY = event.getRawY();
                        isDragging = false;
                        return true;

                    case MotionEvent.ACTION_MOVE:
                        float moveX = Math.abs(event.getRawX() - downRawX);
                        float moveY = Math.abs(event.getRawY() - downRawY);
                        if (moveX > 10 || moveY > 10) {
                            isDragging = true;
                        }
                        if (isDragging) {
                            View parent = (View) v.getParent();
                            float newX = event.getRawX() + dX;
                            float newY = event.getRawY() + dY;
                            newX = Math.max(0, Math.min(newX, parent.getWidth() - v.getWidth()));
                            newY = Math.max(0, Math.min(newY, parent.getHeight() - v.getHeight()));
                            v.setX(newX);
                            v.setY(newY);
                        }
                        return true;

                    case MotionEvent.ACTION_UP:
                        if (!isDragging) {
                            openChatActivity();
                        }
                        return true;
                }
                return false;
            }
        });
    }

    private void openChatActivity() {
        if (getActivity() == null) return;
        Intent intent = new Intent(getActivity(), com.cscodetech.foodzippy.activity.ChatActivity.class);
        startActivity(intent);
    }

    private void showItemDetailSheet(int itemId) {
        if (getActivity() == null || getActivity().isFinishing()) return;

        com.google.android.material.bottomsheet.BottomSheetDialog sheet =
                new com.google.android.material.bottomsheet.BottomSheetDialog(getActivity());
        View sheetView = LayoutInflater.from(getActivity())
                .inflate(R.layout.bottom_sheet_item_detail, null);
        sheet.setContentView(sheetView);
        sheet.setCancelable(true);

        ImageView imgItem      = sheetView.findViewById(R.id.img_item_detail);
        ImageView imgTypeBadge = sheetView.findViewById(R.id.img_item_type_badge);
        LinearLayout layoutPrepTime = sheetView.findViewById(R.id.layout_prep_time);
        TextView txtPrepTime   = sheetView.findViewById(R.id.txt_prep_time);
        ImageView btnClose     = sheetView.findViewById(R.id.btn_item_detail_close);
        TextView txtName       = sheetView.findViewById(R.id.txt_detail_item_name);
        TextView txtPrice      = sheetView.findViewById(R.id.txt_detail_item_price);
        TextView txtCategory   = sheetView.findViewById(R.id.txt_detail_category);
        TextView txtDesc       = sheetView.findViewById(R.id.txt_detail_description);
        ImageView imgRestaurant = sheetView.findViewById(R.id.img_detail_restaurant);
        TextView txtRestName   = sheetView.findViewById(R.id.txt_detail_rest_name);
        TextView txtRestAddr   = sheetView.findViewById(R.id.txt_detail_rest_address);
        TextView txtRating     = sheetView.findViewById(R.id.txt_detail_rest_rating);
        TextView txtDelivery   = sheetView.findViewById(R.id.txt_detail_delivery_time);
        LinearLayout layoutCartAction = sheetView.findViewById(R.id.layout_cart_action);
        com.facebook.shimmer.ShimmerFrameLayout loadingOverlay =
                sheetView.findViewById(R.id.layout_item_detail_loading);
        loadingOverlay.startShimmer();
        LinearLayout lvlDetailViewCart = sheetView.findViewById(R.id.lvl_detail_view_cart);
        TextView txtDetailItemCount    = sheetView.findViewById(R.id.txt_detail_item_count);
        TextView txtDetailCartTotal    = sheetView.findViewById(R.id.txt_detail_cart_total);
        TextView txtDetailViewCartBtn  = sheetView.findViewById(R.id.txt_detail_view_cart_btn);

        btnClose.setOnClickListener(v -> sheet.dismiss());

        sheet.setOnShowListener(dialog -> {
            android.widget.FrameLayout bottomSheet = sheet.findViewById(
                    com.google.android.material.R.id.design_bottom_sheet);
            if (bottomSheet != null) {
                int sheetHeight = (int) (getResources().getDisplayMetrics().heightPixels * 0.92f);
                bottomSheet.getLayoutParams().height = sheetHeight;
                bottomSheet.requestLayout();
                com.google.android.material.bottomsheet.BottomSheetBehavior<android.widget.FrameLayout> behavior =
                        com.google.android.material.bottomsheet.BottomSheetBehavior.from(bottomSheet);
                behavior.setSkipCollapsed(true);
                behavior.setState(com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_EXPANDED);
            }
        });

        sheet.show();

        Call<JsonObject> call = APIClient.getInterface().getItemDetails(itemId);
        call.enqueue(new retrofit2.Callback<JsonObject>() {
            @Override
            public void onResponse(Call<JsonObject> call, retrofit2.Response<JsonObject> response) {
                if (getActivity() == null || !sheet.isShowing()) return;
                if (!response.isSuccessful() || response.body() == null) return;
                try {
                    JsonObject json = response.body();
                    if (!"200".equals(json.has("ResponseCode") ? json.get("ResponseCode").getAsString() : "")) return;
                    JsonObject data = json.getAsJsonObject("ItemData");
                    if (data == null) return;

                    String name  = data.has("item_name") && !data.get("item_name").isJsonNull() ? data.get("item_name").getAsString() : "";
                    String image = data.has("image") && !data.get("image").isJsonNull() ? data.get("image").getAsString() : "";
                    String price = data.has("price") && !data.get("price").isJsonNull() ? data.get("price").getAsString() : "0";
                    String desc  = data.has("description") && !data.get("description").isJsonNull() ? data.get("description").getAsString() : "";
                    int isVeg    = data.has("is_veg") && !data.get("is_veg").isJsonNull() ? data.get("is_veg").getAsInt() : 0;
                    int isCust   = data.has("is_customize") && !data.get("is_customize").isJsonNull() ? data.get("is_customize").getAsInt() : 0;
                    int prepTime = data.has("preparation_time") && !data.get("preparation_time").isJsonNull() ? data.get("preparation_time").getAsInt() : 0;

                    String catName = "";
                    if (data.has("category") && !data.get("category").isJsonNull()) {
                        JsonObject cat = data.getAsJsonObject("category");
                        if (cat.has("category_name") && !cat.get("category_name").isJsonNull())
                            catName = cat.get("category_name").getAsString();
                    }

                    String restName = "", restAddr = "", restImage = "", restRating = "", deliveryTime = "";
                    int restId = 0;
                    if (data.has("restaurant") && !data.get("restaurant").isJsonNull()) {
                        JsonObject rest = data.getAsJsonObject("restaurant");
                        if (rest.has("restaurant_id") && !rest.get("restaurant_id").isJsonNull())
                            restId = rest.get("restaurant_id").getAsInt();
                        if (rest.has("restaurant_name") && !rest.get("restaurant_name").isJsonNull())
                            restName = rest.get("restaurant_name").getAsString();
                        if (rest.has("restaurant_address") && !rest.get("restaurant_address").isJsonNull())
                            restAddr = rest.get("restaurant_address").getAsString();
                        if (rest.has("restaurant_image") && !rest.get("restaurant_image").isJsonNull())
                            restImage = rest.get("restaurant_image").getAsString();
                        if (rest.has("restaurant_rating") && !rest.get("restaurant_rating").isJsonNull())
                            restRating = rest.get("restaurant_rating").getAsString();
                        if (rest.has("delivery_time") && !rest.get("delivery_time").isJsonNull())
                            deliveryTime = rest.get("delivery_time").getAsString() + " mins";
                    }

                    final String finalRestName = restName;
                    final String finalRestAddr = restAddr;
                    final int finalRestId = restId;
                    final String finalImage = image;
                    final String finalPrice = price;
                    final String finalDesc = desc;
                    final String finalCatName = catName;
                    final String finalRestImage = restImage;
                    final String finalRestRating = restRating;
                    final String finalDeliveryTime = deliveryTime;
                    final int finalPrepTime = prepTime;
                    final int finalIsVeg = isVeg;
                    final int finalIsCust = isCust;

                    getActivity().runOnUiThread(() -> {
                        if (getActivity() == null || !sheet.isShowing()) return;

                        String imageUrl = APIClient.baseUrl + finalImage;
                        Glide.with(getActivity())
                                .load(imageUrl)
                                .centerCrop()
                                .placeholder(R.drawable.restaurent_image)
                                .error(R.drawable.restaurent_image)
                                .into(imgItem);

                        txtName.setText(name);

                        SessionManager sm = new SessionManager(getActivity());
                        String symbol = sm.getStringData(SessionManager.currency);
                        if (symbol == null || symbol.isEmpty()) symbol = "₹";
                        txtPrice.setText(symbol + finalPrice);

                        if (!finalDesc.isEmpty()) {
                            txtDesc.setText(finalDesc);
                            txtDesc.setVisibility(View.VISIBLE);
                        }

                        if (!finalCatName.isEmpty()) {
                            txtCategory.setText(finalCatName);
                            txtCategory.setVisibility(View.VISIBLE);
                        }

                        if (finalIsVeg == 1) {
                            imgTypeBadge.setImageResource(R.drawable.ic_veg);
                        } else {
                            imgTypeBadge.setImageResource(R.drawable.ic_nonveg);
                        }

                        if (finalPrepTime > 0) {
                            txtPrepTime.setText(finalPrepTime + " min");
                            layoutPrepTime.setVisibility(View.VISIBLE);
                        }

                        if (!finalRestName.isEmpty()) txtRestName.setText(finalRestName);
                        if (!finalRestAddr.isEmpty()) txtRestAddr.setText(finalRestAddr);
                        if (!finalRestRating.isEmpty()) txtRating.setText(finalRestRating);
                        if (!finalDeliveryTime.isEmpty()) txtDelivery.setText(finalDeliveryTime);

                        if (!finalRestImage.isEmpty()) {
                            Glide.with(getActivity())
                                    .load(APIClient.baseUrl + finalRestImage)
                                    .centerCrop()
                                    .placeholder(R.drawable.restaurent_image)
                                    .into(imgRestaurant);
                        }

                        MenuitemDataItem cartItem = new MenuitemDataItem();
                        cartItem.setId(String.valueOf(itemId));
                        cartItem.setTitle(name);
                        try { cartItem.setPrice(Double.parseDouble(finalPrice)); } catch (Exception ignored) {}
                        cartItem.setItemImg(finalImage);
                        cartItem.setIsVeg(finalIsVeg);
                        cartItem.setIsCustomize(finalIsCust);
                        cartItem.setCdesc(finalDesc);
                        cartItem.setRid(String.valueOf(finalRestId));
                        cartItem.setRtitel(finalRestName);

                        Runnable refreshViewCart = () -> {
                            if (getActivity() == null) return;
                            com.cscodetech.foodzippy.utiles.MyHelper helper =
                                    new com.cscodetech.foodzippy.utiles.MyHelper(getActivity());
                            java.util.List<com.cscodetech.foodzippy.model.MenuitemDataItem> cartItems =
                                    helper.getCData();
                            if (cartItems == null || cartItems.isEmpty()) {
                                lvlDetailViewCart.setVisibility(View.GONE);
                                return;
                            }
                            double total = 0;
                            int count = 0;
                            for (com.cscodetech.foodzippy.model.MenuitemDataItem ci : cartItems) {
                                if (ci == null || ci.getQty() <= 0) continue;
                                total += ci.getPrice() * ci.getQty();
                                count += ci.getQty();
                            }
                            if (count <= 0) {
                                lvlDetailViewCart.setVisibility(View.GONE);
                                return;
                            }
                            SessionManager sm2 = new SessionManager(getActivity());
                            String sym = sm2.getStringData(SessionManager.currency);
                            if (sym == null || sym.isEmpty()) sym = "₹";
                            final String symF = sym;
                            final int countF = count;
                            final double totalF = total;
                            txtDetailItemCount.setText(countF + " " + (countF == 1 ? "item" : "items"));
                            txtDetailCartTotal.setText(symF + String.format(java.util.Locale.US, "%.0f", totalF));
                            android.view.View.OnClickListener openCart = v -> {
                                android.content.Intent cartIntent = new android.content.Intent(
                                        getActivity(), com.cscodetech.foodzippy.activity.CartActivity.class);
                                startActivity(cartIntent);
                                sheet.dismiss();
                            };
                            lvlDetailViewCart.setOnClickListener(openCart);
                            txtDetailViewCartBtn.setOnClickListener(openCart);
                            lvlDetailViewCart.setVisibility(View.VISIBLE);
                        };

                        com.cscodetech.foodzippy.utiles.Product.setJoinPlayrList(
                                layoutCartAction, cartItem, getActivity(), refreshViewCart);
                        refreshViewCart.run();

                        loadingOverlay.stopShimmer();
                        loadingOverlay.animate()
                                .alpha(0f)
                                .setDuration(250)
                                .withEndAction(() -> loadingOverlay.setVisibility(View.GONE))
                                .start();
                    });
                } catch (Exception e) {
                    Log.e(TAG, "Item detail parse error: " + e.getMessage());
                    getActivity().runOnUiThread(() -> {
                        loadingOverlay.stopShimmer();
                        loadingOverlay.setVisibility(View.GONE);
                    });
                }
            }

            @Override
            public void onFailure(Call<JsonObject> call, Throwable t) {
                Log.e(TAG, "Item detail fetch failed: " + t.getMessage());
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        loadingOverlay.stopShimmer();
                        loadingOverlay.setVisibility(View.GONE);
                    });
                }
            }
        });
    }
}

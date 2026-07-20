package com.cscodetech.foodzippy.activity;

import static com.cscodetech.foodzippy.utiles.SessionManager.coupon;
import static com.cscodetech.foodzippy.utiles.SessionManager.couponid;
import static com.cscodetech.foodzippy.utiles.SessionManager.currency;
import static com.cscodetech.foodzippy.utiles.SessionManager.istax;
import static com.cscodetech.foodzippy.utiles.SessionManager.istip;
import static com.cscodetech.foodzippy.utiles.SessionManager.login;
import static com.cscodetech.foodzippy.utiles.SessionManager.taxs;
import static com.cscodetech.foodzippy.utiles.SessionManager.tips;
import static com.cscodetech.foodzippy.utiles.SessionManager.wallet;
import static com.cscodetech.foodzippy.utiles.SessionManager.walletname;
import static com.cscodetech.foodzippy.utiles.Utility.newAddress;
import static com.cscodetech.foodzippy.utiles.Utility.paymentId;
import static com.cscodetech.foodzippy.utiles.Utility.paymentsucsses; // Fixed typo
import static com.cscodetech.foodzippy.utiles.Utility.tragectionID; // Fixed typo

import android.Manifest;
import android.app.DatePickerDialog;
import android.app.Dialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.AsyncTask;
import android.os.Build;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.databinding.ActivityCartBinding;
import com.cscodetech.foodzippy.databinding.CustAddressSelectBinding;
import com.cscodetech.foodzippy.databinding.AddresssItem1Binding;
import com.cscodetech.foodzippy.databinding.CustomePaymentBinding;
import com.cscodetech.foodzippy.databinding.CustomePaymentitemBinding;
import com.cscodetech.foodzippy.databinding.ItemTipsBinding;
import com.cscodetech.foodzippy.adepter.CartAdp;
import com.cscodetech.foodzippy.map.OrderTrackerActivity;
import com.cscodetech.foodzippy.model.Address;
import com.cscodetech.foodzippy.model.Cart;
import com.cscodetech.foodzippy.model.RazorpayOfferItem;
import com.google.gson.JsonArray;
import com.cscodetech.foodzippy.model.MenuitemDataItem;
import com.cscodetech.foodzippy.model.MenuitemDatum;
import com.cscodetech.foodzippy.model.MyAddress;
import com.cscodetech.foodzippy.model.PaymentItem;
import com.cscodetech.foodzippy.model.ProductDatum;
import com.cscodetech.foodzippy.model.RESTData;
import com.cscodetech.foodzippy.model.RestaurentDetailModel;
import com.cscodetech.foodzippy.model.RestResponse;
import com.cscodetech.foodzippy.model.RestuarantDataItem;
import com.cscodetech.foodzippy.model.Surcharge;
import com.cscodetech.foodzippy.model.Tips;
import com.cscodetech.foodzippy.model.User;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.retrofit.GetResult;
import com.cscodetech.foodzippy.utiles.CustPrograssbar;
import com.cscodetech.foodzippy.utiles.MyHelper;
import com.cscodetech.foodzippy.utiles.NotificationHelper;
import com.cscodetech.foodzippy.utiles.Product;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;

public class CartActivity extends BaseActivity implements CartAdp.RecyclerTouchListener, GetResult.MyListener {

    private static final double MAX_DELIVERY_DISTANCE_KM = 12.0;
    private static final String LOCATION_TOO_FAR_MESSAGE = "Location is too far for delivery";

    private ActivityCartBinding binding;
    private MyHelper myHelper;
    private CartAdp adapter;
    private MyAddress myAddress;
    private User user;
    private SessionManager sessionManager;
    private static CartActivity activity;
    private CustPrograssbar custPrograssbar;
    private List<PaymentItem> paymentList = new ArrayList<>();
    private List<MenuitemDataItem> itemList;
    private String rid;
    private String razorpayOfferId = null;
    private boolean isRazorpayOfferApplicable = false;
    private Cart cart;
    private double total = 0;
    private double surchargeTotal = 0;
    private double redeemedCashback = 0;
    private boolean isCashbackRedeemed = false;
    private double itemtotal = 0;
    private List<Tips> tipsList;
    private double tempWallet = 0;
    private double lastDeliveryChargeAmount = 0;
    private double lastStoreChargeAmount = 0;
    private double lastTaxChargeAmount = 0;
    private BottomSheetDialog mBottomSheetDialog;
    private int pposition = 0;
    private String orderType = "delivery"; // Default order type
    private String takeawayTime = "30 minutes"; // Default takeaway time
    private double selectedTipAmount = 0; // Track user selected tip amount
    
    // Schedule / Pre Order variables
    private boolean isScheduledOrder = false;
    private String scheduledDate = ""; // e.g. "Sun, 12th Nov"
    private String scheduledTime = ""; // e.g. "06:30 PM"
    private String scheduledDateRaw = ""; // e.g. "2026-02-25" for API
    private String scheduledTimeRaw = ""; // e.g. "18:30" for API
    private int scheduleYear, scheduleMonth, scheduleDay, scheduleHour, scheduleMinute;
    
    // Pre-order flag from intent (fallback when Cart API doesn't return is_preorder)
    private int isPreorderFromIntent = 0;

    // Payment persistence
    private String savedPaymentId = null;
    private String savedPaymentName = null;

    // Currently selected payment method (shown in the "PAY USING" bottom bar section)
    private PaymentItem selectedPayment = null;
    private static final int REQ_PAYMENT_METHOD = 4101;
    
    // Membership variables
    private boolean hasMembership = false;
    private boolean freeDelivery = false;
    private double minOrderAmount = 0;
    private double membershipDiscountPercentage = 0;
    private double maxMembershipDiscount = 0;
    private Dialog foodPopupDialog;
    private String lastShownCouponPopupSignature = "";
    private final android.os.Handler popupHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private Runnable showFoodPopupRunnable;
    private boolean isLocationTooFarForDelivery = false;
    private boolean forceDistanceRecalc = false;
    private boolean billDetailsExpanded = true;

    // Complete your meal variables
    private final List<MenuitemDataItem> allCompleteMealItems = new ArrayList<>();
    private final List<MenuitemDataItem> filteredCompleteMealItems = new ArrayList<>();
    private CompleteMealAdapter completeMealAdapter;
    private String currentRestaurantTitle = "";
    private String currentRestaurantAddress = "";
    private String currentRestaurantImage = "";
    private boolean isCutleryNeeded = false;
    private boolean isAvoidDoorbell = false;

    public static CartActivity getInstance() {
        return activity;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCartBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Extend AppBar behind status bar / notch - transparent so AppBarLayout paints behind it
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            getWindow().setStatusBarColor(android.graphics.Color.TRANSPARENT);
        }

        activity = this;
        custPrograssbar = new CustPrograssbar();
        sessionManager = new SessionManager(this);

        // Create notification channel and request permission (Android 13+)
        NotificationHelper.createNotificationChannel(this);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1002);
            }
        }
        myAddress = sessionManager.getAddress();
        user = sessionManager.getUserDetails("");

        myHelper = new MyHelper(this);
        
        // Get order type from intent
        if (getIntent().hasExtra("order_type")) {
            String incomingOrderType = getIntent().getStringExtra("order_type");
            if (incomingOrderType != null && !incomingOrderType.trim().isEmpty()) {
                orderType = incomingOrderType;
            }
        }
        if (getIntent().hasExtra("takeaway_time")) {
            takeawayTime = getIntent().getStringExtra("takeaway_time");
        }
        if (getIntent().hasExtra("is_preorder")) {
            isPreorderFromIntent = getIntent().getIntExtra("is_preorder", 0);
        }
        
        LinearLayoutManager mLayoutManager = new LinearLayoutManager(this, LinearLayoutManager.VERTICAL, false);
        binding.recyclerCart.setLayoutManager(mLayoutManager);
        LinearLayoutManager mLayoutManager1 = new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false);
        binding.recyclerTips.setLayoutManager(mLayoutManager1);

        LinearLayoutManager completeMealLayoutManager = new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false);
        binding.recyclerCompleteMeal.setLayoutManager(completeMealLayoutManager);
        binding.recyclerCompleteMeal.setItemAnimator(new DefaultItemAnimator());
        completeMealAdapter = new CompleteMealAdapter(filteredCompleteMealItems);
        binding.recyclerCompleteMeal.setAdapter(completeMealAdapter);

        itemList = getSafeCartItems();
        adapter = new CartAdp(this, itemList);
        binding.recyclerCart.setItemAnimator(new DefaultItemAnimator());
        binding.recyclerCart.setAdapter(adapter);

        if (!itemList.isEmpty()) {
            // Show loading animation when cart screen opens (same as restaurant detail screen)
            custPrograssbar.prograssCreate(this);

            showCartContentState();
            rid = itemList.get(0).getRid();
            
            Log.d("CartActivity", "=== onCreate - Cart has items ===");
            Log.d("CartActivity", "Total items: " + itemList.size());
            Log.d("CartActivity", "Restaurant ID from first item: " + rid);
            Log.d("CartActivity", "First item title: " + itemList.get(0).getTitle());
            
            if (sessionManager.getIntData(istip) == 1) {
                tipsList = buildTipsListSafely(sessionManager.getStringData(tips));
                if (tipsList != null && !tipsList.isEmpty()) {
                    binding.recyclerTips.setAdapter(new TipsAdp(this));
                } else {
                    binding.lvlDtipview.setVisibility(View.GONE);
                }
            } else {
                binding.lvlDtipview.setVisibility(View.GONE);
            }
            if (myAddress != null && myAddress.getType() != null) {
                binding.txtType.setText(myAddress.getType());
                binding.txtAddress.setText(myAddress.getHno() + "," + myAddress.getLandmark() + "," + myAddress.getAddress());
            } else {
                // No saved address — show user's current GPS location
                showCurrentLocationInCart();
                if (!sessionManager.getBooleanData(login)) {
                    binding.lvlNotlogin.setVisibility(View.VISIBLE);
                }
            }
            // Check user membership status first
            if (sessionManager.getBooleanData(login) && user != null) {
                checkUserMembership();
                fetchCashbackPreview();
            }
            getHome(rid);
            getCompleteMealData(rid);
            applyTrainOrderUiIfActive();
            fetchRazorpayOffers();
        } else {
            showEmptyCartState();
            hideCompleteMealSection();
        }

        if (sessionManager.getIntData(wallet) != 0) {
            binding.txtWalletname.setText(sessionManager.getStringData(walletname));
            binding.chWallet.setText("Add");
            binding.txtWalletBalanceDisplay.setText(sessionManager.getStringData(currency) + sessionManager.getIntData(wallet));
            binding.lvlWallet.setVisibility(View.VISIBLE);
        }

        binding.chWallet.setOnCheckedChangeListener((buttonView, isChecked) -> updateCartData());

        // Set click listeners
        binding.imgBack.setOnClickListener(v -> finish());
        binding.btnAddaddres.setOnClickListener(v -> {
            newAddress = 1;
            startActivity(new Intent(this, MapActivity.class));
        });
        binding.txtChange.setOnClickListener(v -> getAddress());
        binding.lvlTaxs.setOnClickListener(v -> showGstOtherChargesPopup());
        binding.lvlScharge.setOnClickListener(v -> showGstOtherChargesPopup());
        binding.lvlBillHeader.setOnClickListener(v -> toggleBillDetails());
        binding.lvlPlaceOrder.setOnClickListener(v -> onPlaceOrderClicked());
        binding.lvlPayUsing.setOnClickListener(v -> openPaymentMethodScreen());
        binding.lvlStoreclose.setOnClickListener(v -> finish());
        binding.txtViewll.setOnClickListener(v -> binding.srcollview.fullScroll(View.FOCUS_DOWN));
        binding.btnLogin.setOnClickListener(v -> startActivity(new Intent(this, LoginActivity.class)));
        
        // Tab click listeners
        binding.tabDeliveryType.setOnClickListener(v -> selectTab("delivery"));
        binding.tabTip.setOnClickListener(v -> selectTab("tip"));
        binding.tabPreOrder.setOnClickListener(v -> selectTab("preorder"));
        selectTab("delivery");
        
        // Add Tip button in Tip tab
        binding.btnAddTipTab.setOnClickListener(v -> showTipSelectionDialog());
        
        // Pre Order / Schedule buttons
        binding.btnScheduleOrder.setOnClickListener(v -> openSchedulePickers());
        binding.txtChangeSchedule.setOnClickListener(v -> toggleSchedulePickers());
        binding.btnScheduleUpdate.setOnClickListener(v -> confirmSchedule());
        binding.btnScheduleCancel.setOnClickListener(v -> cancelScheduleEdit());
        binding.btnRemoveSchedule.setOnClickListener(v -> removeSchedule());
        binding.btnPickDate.setOnClickListener(v -> showDatePicker());
        binding.btnPickTime.setOnClickListener(v -> showTimePicker());

        binding.txtCookingRequestsLabel.setOnClickListener(v -> {
            binding.edNote.requestFocus();
            binding.edNote.setSelection(binding.edNote.getText() != null ? binding.edNote.getText().length() : 0);
        });
        binding.lvlCutleryNeeded.setOnClickListener(v -> toggleCutleryNeeded());
        if (binding.lvlAvoidDoorbell != null) {
            binding.lvlAvoidDoorbell.setOnClickListener(v -> toggleAvoidDoorbell());
        }
        updateCutleryNeededUi();
        updateAvoidDoorbellUi();
        
        // Set initial order type text based on order type
        updateOrderTypeText();
        
        // Apply Coupon click - both on image and parent layout
        View.OnClickListener couponClickListener = v -> {
            if (sessionManager.getIntData(coupon) != 0) {
                binding.imgCoopncode.setImageResource(R.drawable.ic_cancel_coupon);
                sessionManager.setIntData(coupon, 0);
                updateCartData();
            } else {
                int temp = getCouponAmountFromCartTotal();
                Log.d("CartActivity", "Opening coupon with amount: " + temp + ", rid: " + rid);
                startActivity(new Intent(this, CoupunActivity.class).putExtra("rid", rid).putExtra("amount", temp));
            }
        };
        
        binding.imgCoopncode.setOnClickListener(couponClickListener);
        try {
            binding.lvlCoupon.setOnClickListener(couponClickListener);
        } catch (Exception e) {
            Log.e("CartActivity", "Error setting coupon listener: " + e.getMessage());
        }

        // Redeem Cashback click — toggle remove if already redeemed, else fetch info
        binding.lvlRedeemCashback.setOnClickListener(v -> {
            if (isCashbackRedeemed) {
                removeCashbackRedemption();
            } else {
                fetchCashbackInfo();
            }
        });

        // Show coupon popup instantly when eligible.
        scheduleFoodPopup();
    }

    private void showEmptyCartState() {
        binding.appbar.setVisibility(View.GONE);
        binding.lvlBottom.setVisibility(View.GONE);
        binding.lvlMain.setVisibility(View.GONE);
        binding.lvlNotfound.setVisibility(View.VISIBLE);
        loadEmptyCartGif();
    }

    private void showCartContentState() {
        binding.appbar.setVisibility(View.VISIBLE);
        binding.lvlBottom.setVisibility(View.VISIBLE);
        binding.lvlMain.setVisibility(View.VISIBLE);
        binding.lvlNotfound.setVisibility(View.GONE);
    }

    private void loadEmptyCartGif() {
        try {
            Glide.with(this)
                    .asGif()
                    .load(R.drawable.empty_cart)
                    .into(binding.imgEmptyCartGif);
        } catch (Exception e) {
            Log.e("CartActivity", "Unable to load empty cart gif: " + e.getMessage());
            binding.imgEmptyCartGif.setImageResource(R.drawable.empty_cart);
        }
    }

    private void scheduleFoodPopup() {
        if (showFoodPopupRunnable != null) {
            popupHandler.removeCallbacks(showFoodPopupRunnable);
        }
        showFoodPopupRunnable = () -> showCouponPopupIfEligible(false);
        popupHandler.post(showFoodPopupRunnable);
    }

    private void showCouponPopupIfEligible(boolean forceShow) {
        if (isFinishing() || (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1 && isDestroyed())) {
            return;
        }

        RestuarantDataItem restaurant = getCurrentRestaurantData();
        if (restaurant == null) {
            return;
        }

        String couponCode = getCouponCodeFromRestaurant(restaurant);
        String couponSubtitle = safeText(restaurant.getCouSubtitle());
        int couponSavings = Math.max(0, sessionManager.getIntData(coupon));

        // Popup should always show when coupon is applied in cart.
        if (couponSavings <= 0) {
            return;
        }

        // Some APIs may not return cou_title/cou_subtitle in cart response even after valid apply.
        if (couponCode.isEmpty()) {
            couponCode = "COUPON";
        }

        String popupSignature = safeText(restaurant.getRestId()) + "|" + couponCode + "|" + couponSavings;
        if (!forceShow && popupSignature.equals(lastShownCouponPopupSignature)) {
            return;
        }
        lastShownCouponPopupSignature = popupSignature;
        showCouponAppliedDialog(couponCode, couponSubtitle, couponSavings);
    }

    private RestuarantDataItem getCurrentRestaurantData() {
        if (cart == null || cart.getRestuarantData() == null || cart.getRestuarantData().isEmpty()) {
            return null;
        }

        RestuarantDataItem restaurant = cart.getRestuarantData().get(0);
        if (restaurant == null) {
            return null;
        }

        if (rid == null || rid.trim().isEmpty()) {
            return restaurant;
        }

        String restId = safeText(restaurant.getRestId());
        if (restId.isEmpty() || rid.equals(restId)) {
            return restaurant;
        }
        return null;
    }

    private void showCouponAppliedDialog(String couponCode, String subtitle, int savingsAmount) {
        try {
            if (foodPopupDialog != null && foodPopupDialog.isShowing()) {
                foodPopupDialog.dismiss();
            }

            foodPopupDialog = new Dialog(this);
            View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_cart_coupon_applied, null);

            TextView titleView = dialogView.findViewById(R.id.txt_coupon_applied_title);
            TextView savingsView = dialogView.findViewById(R.id.txt_coupon_savings);
            TextView subtitleView = dialogView.findViewById(R.id.txt_coupon_subtitle);
            TextView closeButton = dialogView.findViewById(R.id.btn_coupon_close);
            TextView yayButton = dialogView.findViewById(R.id.btn_coupon_yay);

            String displayCode = couponCode.isEmpty() ? "COUPON" : couponCode;
            titleView.setText("'" + displayCode + "' applied");

            String currencySymbol = safeText(sessionManager.getStringData(currency));
            if (currencySymbol.isEmpty()) {
                currencySymbol = "Rs.";
            }
            savingsView.setText(currencySymbol + savingsAmount + " savings with this coupon.");
            subtitleView.setText(!subtitle.isEmpty() ? subtitle : (displayCode + " and save every time you order"));

            View.OnClickListener dismissListener = v -> {
                if (foodPopupDialog != null && foodPopupDialog.isShowing()) {
                    foodPopupDialog.dismiss();
                }
            };
            closeButton.setOnClickListener(dismissListener);
            yayButton.setOnClickListener(dismissListener);

            foodPopupDialog.setContentView(dialogView);
            foodPopupDialog.setCancelable(true);
            foodPopupDialog.setCanceledOnTouchOutside(true);
            if (foodPopupDialog.getWindow() != null) {
                foodPopupDialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
                foodPopupDialog.getWindow().setLayout(
                        (int) (getResources().getDisplayMetrics().widthPixels * 0.92f),
                        WindowManager.LayoutParams.WRAP_CONTENT
                );
            }
            foodPopupDialog.show();
        } catch (Exception e) {
            Log.e("CartActivity", "Unable to show coupon popup: " + e.getMessage());
        }
    }

    private String getCouponCodeFromRestaurant(RestuarantDataItem restaurant) {
        String rawTitle = safeText(restaurant.getCouTitle());
        if (rawTitle.isEmpty()) {
            return "";
        }

        String[] parts = rawTitle.replace('-', ' ').split(" ");
        for (String part : parts) {
            String token = safeText(part).toUpperCase(Locale.US).replaceAll("[^A-Z0-9]", "");
            if (token.length() >= 3) {
                return token;
            }
        }
        return rawTitle;
    }

    private String safeText(String value) {
        return value == null ? "" : value.trim();
    }

    private int getCouponAmountFromCartTotal() {
        if (total > 0) {
            return (int) Math.round(total);
        }

        if (itemtotal > 0) {
            return (int) Math.round(itemtotal);
        }

        List<MenuitemDataItem> currentItems = getSafeCartItems();
        if (currentItems == null || currentItems.isEmpty()) {
            return 0;
        }

        double manualTotal = 0;
        for (MenuitemDataItem item : currentItems) {
            manualTotal += (item.getPrice() * item.getQty());
        }
        return (int) Math.round(manualTotal);
    }

    /**
     * Called when user clicks "Browse Restaurants" button in empty cart view
     * This method navigates user back to home screen to browse restaurants
     */
    public void onClickback(View view) {
        Intent intent = new Intent(this, HomeActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }

    private void selectTab(String tabName) {
        // Reset all tabs to default style
        resetTabStyle(binding.tabDeliveryType);
        resetTabStyle(binding.tabTip);
        resetTabStyle(binding.tabPreOrder);
        
        // Hide all content areas
        binding.contentDeliveryType.setVisibility(View.GONE);
        binding.contentTip.setVisibility(View.GONE);
        binding.contentPreOrder.setVisibility(View.GONE);
        
        // Show selected tab and content
        switch (tabName) {
            case "delivery":
                setActiveTab(binding.tabDeliveryType);
                binding.contentDeliveryType.setVisibility(View.VISIBLE);
                break;
            case "tip":
                setActiveTab(binding.tabTip);
                binding.contentTip.setVisibility(View.VISIBLE);
                // Open tip dialog automatically when tip tab is selected
                showTipSelectionDialog();
                break;
            case "preorder":
                setActiveTab(binding.tabPreOrder);
                binding.contentPreOrder.setVisibility(View.VISIBLE);
                break;
        }
    }

    private void resetTabStyle(TextView tabView) {
        int grey = ContextCompat.getColor(this, R.color.black1);
        tabView.setTextColor(grey);
        tabView.setTypeface(null, android.graphics.Typeface.NORMAL);
        tabView.setBackgroundResource(R.drawable.bg_cart_tab_unselected);
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            tabView.setCompoundDrawableTintList(android.content.res.ColorStateList.valueOf(grey));
        }
    }

    private void setActiveTab(TextView tabView) {
        int red = ContextCompat.getColor(this, R.color.colorPrimaryclick);
        tabView.setTextColor(red);
        tabView.setTypeface(null, android.graphics.Typeface.BOLD);
        tabView.setBackgroundResource(R.drawable.bg_cart_tab_selected);
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            tabView.setCompoundDrawableTintList(android.content.res.ColorStateList.valueOf(red));
        }
    }
    
    private void updateOrderTypeText() {
        String title;
        String time;
        String subtitle;
        switch (getNormalizedOrderType()) {
            case "takeaway":
                title = getString(R.string.cart_takeaway_title);
                time = getString(R.string.cart_takeaway_time);
                subtitle = getString(R.string.cart_takeaway_subtitle);
                break;
            case "drive-thru":
                title = getString(R.string.cart_drive_thru_title);
                time = getString(R.string.cart_drive_thru_time);
                subtitle = getString(R.string.cart_drive_thru_subtitle);
                break;
            default:
                title = getString(R.string.cart_flash_delivery_title);
                time = getString(R.string.cart_flash_delivery_time);
                subtitle = getString(R.string.cart_flash_delivery_subtitle);
                break;
        }
        binding.txtOrderTypeTitle.setText(title);
        binding.txtOrderTypeTime.setText(time);
        binding.txtOrderTypeSubtitle.setText(subtitle);
    }

    private String getNormalizedOrderType() {
        String type = orderType != null ? orderType.trim().toLowerCase(Locale.ROOT) : "";
        if ("takeaway".equals(type) || "take away".equals(type) || "take-away".equals(type)) {
            return "takeaway";
        }
        if ("drive-thru".equals(type) || "drive thru".equals(type) || "drivethru".equals(type)) {
            return "drive-thru";
        }
        return "delivery";
    }

    private boolean isPickupOrderType() {
        String normalizedType = getNormalizedOrderType();
        return "takeaway".equals(normalizedType) || "drive-thru".equals(normalizedType);
    }

    private void showTipSelectionDialog() {
        BottomSheetDialog tipDialog = new BottomSheetDialog(this);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_tip_selection, null);
        
        // Get references to tip buttons
        View tip10 = dialogView.findViewById(R.id.btn_tip_10);
        View tip20 = dialogView.findViewById(R.id.btn_tip_20);
        View tip30 = dialogView.findViewById(R.id.btn_tip_30);
        View tipCustom = dialogView.findViewById(R.id.btn_tip_custom);
        View btnRemoveTip = dialogView.findViewById(R.id.btn_remove_tip);
        
        // Set click listeners for predefined tips
        tip10.setOnClickListener(v -> {
            selectedTipAmount = 10;
            updateCartData();
            updateTipDisplay();
            tipDialog.dismiss();
        });
        
        tip20.setOnClickListener(v -> {
            selectedTipAmount = 20;
            updateCartData();
            updateTipDisplay();
            tipDialog.dismiss();
        });
        
        tip30.setOnClickListener(v -> {
            selectedTipAmount = 30;
            updateCartData();
            updateTipDisplay();
            tipDialog.dismiss();
        });
        
        // Custom tip - show input dialog
        tipCustom.setOnClickListener(v -> {
            tipDialog.dismiss();
            showCustomTipDialog();
        });
        
        // Remove tip button
        btnRemoveTip.setOnClickListener(v -> {
            selectedTipAmount = 0;
            updateCartData();
            updateTipDisplay();
            tipDialog.dismiss();
        });
        
        tipDialog.setContentView(dialogView);
        tipDialog.show();
    }
    
    private void showCustomTipDialog() {
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(this);
        builder.setTitle("Enter Custom Tip Amount");
        
        final android.widget.EditText input = new android.widget.EditText(this);
        input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        input.setHint("Enter amount");
        builder.setView(input);
        
        builder.setPositiveButton("Add", (dialog, which) -> {
            String amountStr = input.getText().toString().trim();
            if (!amountStr.isEmpty()) {
                try {
                    selectedTipAmount = Double.parseDouble(amountStr);
                    if (selectedTipAmount > 0) {
                        updateCartData();
                        updateTipDisplay();
                    } else {
                        Toast.makeText(this, "Please enter a valid amount", Toast.LENGTH_SHORT).show();
                    }
                } catch (NumberFormatException e) {
                    Toast.makeText(this, "Invalid amount", Toast.LENGTH_SHORT).show();
                }
            }
        });
        
        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());
        builder.show();
    }
    
    private void updateTipDisplay() {
        if (selectedTipAmount > 0) {
            String currencySymbol = sessionManager.getStringData(currency);
            if (currencySymbol == null) {
                currencySymbol = "";
            }
            binding.txtSelectedTip.setText(getString(R.string.cart_tip_added_message, currencySymbol, selectedTipAmount));
            binding.txtSelectedTip.setTextColor(getResources().getColor(R.color.colorgreen));
            binding.btnAddTipTab.setText(R.string.cart_tip_change);
        } else {
            binding.txtSelectedTip.setText(R.string.cart_tip_default_message);
            binding.txtSelectedTip.setTextColor(getResources().getColor(R.color.gray));
            binding.btnAddTipTab.setText(R.string.cart_tip_add);
        }
    }

    private void toggleCutleryNeeded() {
        isCutleryNeeded = !isCutleryNeeded;
        updateCutleryNeededUi();
    }

    private void toggleAvoidDoorbell() {
        isAvoidDoorbell = !isAvoidDoorbell;
        updateAvoidDoorbellUi();
    }

    private void updateCutleryNeededUi() {
        if (binding == null) {
            return;
        }
        binding.chkCutleryNeeded.setChecked(isCutleryNeeded);
        binding.txtCutleryNeeded.setTextColor(ContextCompat.getColor(this,
                isCutleryNeeded ? R.color.colorgreen : R.color.black1));
    }

    private void updateAvoidDoorbellUi() {
        if (binding == null || binding.chkAvoidDoorbell == null || binding.txtAvoidDoorbell == null) {
            return;
        }
        binding.chkAvoidDoorbell.setChecked(isAvoidDoorbell);
        binding.txtAvoidDoorbell.setTextColor(ContextCompat.getColor(this,
                isAvoidDoorbell ? R.color.colorgreen : R.color.black1));
    }

    private String getAdditionalNoteForOrder() {
        String userNote = "";
        if (binding != null && binding.edNote != null && binding.edNote.getText() != null) {
            userNote = binding.edNote.getText().toString().trim();
        }

        if (!isCutleryNeeded) {
            return userNote;
        }

        String normalizedNote = userNote.toLowerCase(Locale.US);
        boolean hasCutleryNote = normalizedNote.contains("cutlery");

        List<String> additions = new ArrayList<>();
        if (isCutleryNeeded && !hasCutleryNote) {
            additions.add("Cutlery Needed");
        }

        if (additions.isEmpty()) {
            return userNote;
        }

        StringBuilder suffix = new StringBuilder();
        for (int i = 0; i < additions.size(); i++) {
            if (i > 0) {
                suffix.append(" | ");
            }
            suffix.append(additions.get(i));
        }

        if (userNote.isEmpty()) {
            return suffix.toString();
        }

        return userNote + " | " + suffix;
    }

    private String getDeliveryNoteForOrder() {
        String deliveryNote = "";
        if (binding != null && binding.edDeliveryNote != null && binding.edDeliveryNote.getText() != null) {
            deliveryNote = binding.edDeliveryNote.getText().toString().trim();
        }
        return deliveryNote;
    }

    // =================== Pre Order / Schedule Methods ===================
    
    private void openSchedulePickers() {
        // Show date and time pickers area
        binding.lvlSchedulePickers.setVisibility(View.VISIBLE);
        binding.lvlScheduleButtons.setVisibility(View.VISIBLE);
        binding.btnScheduleOrder.setVisibility(View.GONE);
        
        // Default to tomorrow if no date selected yet
        if (scheduledDate.isEmpty()) {
            Calendar cal = Calendar.getInstance();
            cal.add(Calendar.DAY_OF_MONTH, 1);
            scheduleYear = cal.get(Calendar.YEAR);
            scheduleMonth = cal.get(Calendar.MONTH);
            scheduleDay = cal.get(Calendar.DAY_OF_MONTH);
            scheduleHour = 12;
            scheduleMinute = 0;
            updateDateDisplay();
            updateTimeDisplay();
        }
        
        showDatePicker();
    }
    
    private void toggleSchedulePickers() {
        if (binding.lvlSchedulePickers.getVisibility() == View.VISIBLE) {
            binding.lvlSchedulePickers.setVisibility(View.GONE);
            binding.lvlScheduleButtons.setVisibility(View.GONE);
        } else {
            binding.lvlSchedulePickers.setVisibility(View.VISIBLE);
            binding.lvlScheduleButtons.setVisibility(View.VISIBLE);
        }
    }
    
    private void showDatePicker() {
        Calendar cal = Calendar.getInstance();
        int year = scheduleYear > 0 ? scheduleYear : cal.get(Calendar.YEAR);
        int month = scheduleYear > 0 ? scheduleMonth : cal.get(Calendar.MONTH);
        int day = scheduleYear > 0 ? scheduleDay : cal.get(Calendar.DAY_OF_MONTH);
        
        DatePickerDialog datePickerDialog = new DatePickerDialog(this, (view, selectedYear, selectedMonth, selectedDay) -> {
            scheduleYear = selectedYear;
            scheduleMonth = selectedMonth;
            scheduleDay = selectedDay;
            updateDateDisplay();
        }, year, month, day);
        
        // Set minimum date to today
        datePickerDialog.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
        // Set maximum date to 7 days from now
        datePickerDialog.getDatePicker().setMaxDate(System.currentTimeMillis() + (7L * 24 * 60 * 60 * 1000));
        datePickerDialog.show();
    }
    
    private void showTimePicker() {
        Calendar cal = Calendar.getInstance();
        int hour = scheduleHour > 0 ? scheduleHour : cal.get(Calendar.HOUR_OF_DAY);
        int minute = scheduleMinute > 0 ? scheduleMinute : cal.get(Calendar.MINUTE);
        
        TimePickerDialog timePickerDialog = new TimePickerDialog(this, (view, selectedHour, selectedMinute) -> {
            if (!isValidScheduleTimeSelection(selectedHour, selectedMinute)) {
                Toast.makeText(this, "Please select a time after current time", Toast.LENGTH_SHORT).show();
                return;
            }
            scheduleHour = selectedHour;
            scheduleMinute = selectedMinute;
            updateTimeDisplay();
        }, hour, minute, false);
        timePickerDialog.show();
    }
    
    private void updateDateDisplay() {
        Calendar cal = Calendar.getInstance();
        cal.set(scheduleYear, scheduleMonth, scheduleDay);
        
        String[] dayNames = {"Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"};
        String[] monthNames = {"Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"};
        
        String dayName = dayNames[cal.get(Calendar.DAY_OF_WEEK) - 1];
        String daySuffix = getDaySuffix(scheduleDay);
        scheduledDate = dayName + ", " + scheduleDay + daySuffix + " " + monthNames[scheduleMonth];
        scheduledDateRaw = String.format(Locale.US, "%04d-%02d-%02d", scheduleYear, scheduleMonth + 1, scheduleDay);
        
        binding.txtSelectedDate.setText(scheduledDate);
    }
    
    private void updateTimeDisplay() {
        String amPm = scheduleHour >= 12 ? "PM" : "AM";
        int displayHour = scheduleHour % 12;
        if (displayHour == 0) displayHour = 12;
        scheduledTime = String.format(Locale.US, "%02d:%02d %s", displayHour, scheduleMinute, amPm);
        scheduledTimeRaw = String.format(Locale.US, "%02d:%02d", scheduleHour, scheduleMinute);
        
        binding.txtSelectedTime.setText(scheduledTime);
    }
    
    private String getDaySuffix(int day) {
        if (day >= 11 && day <= 13) return "th";
        switch (day % 10) {
            case 1: return "st";
            case 2: return "nd";
            case 3: return "rd";
            default: return "th";
        }
    }
    
    private void confirmSchedule() {
        if (scheduledDate.isEmpty() || scheduledTime.isEmpty()) {
            Toast.makeText(this, "Please select both date and time", Toast.LENGTH_SHORT).show();
            return;
        }

        // Validate that selected schedule is strictly in the future.
        if (!isSelectedScheduleInFuture()) {
            Toast.makeText(this, "Please select a future date and time", Toast.LENGTH_SHORT).show();
            return;
        }
        
        isScheduledOrder = true;
        
        // Show scheduled status
        binding.lvlScheduleStatus.setVisibility(View.VISIBLE);
        binding.txtScheduleStatus.setText(R.string.cart_schedule_status);
        binding.txtScheduleInfo.setText(getString(R.string.cart_schedule_success_message, scheduledTime, scheduledDate));
        binding.txtChangeSchedule.setVisibility(View.VISIBLE);
        
        // Hide pickers and buttons
        binding.lvlSchedulePickers.setVisibility(View.GONE);
        binding.lvlScheduleButtons.setVisibility(View.GONE);
        binding.btnScheduleOrder.setVisibility(View.GONE);
        binding.btnRemoveSchedule.setVisibility(View.VISIBLE);
        
        Toast.makeText(this, "Order scheduled for " + scheduledDate + " at " + scheduledTime, Toast.LENGTH_SHORT).show();
        Log.d("CartActivity", "Order scheduled: " + scheduledDate + " " + scheduledTime);
    }

    private boolean isValidScheduleTimeSelection(int selectedHour, int selectedMinute) {
        Calendar selectedCal = buildSelectedScheduleCalendar(selectedHour, selectedMinute);
        if (selectedCal == null) {
            return false;
        }

        Calendar now = Calendar.getInstance();
        return selectedCal.after(now);
    }

    private boolean isSelectedScheduleInFuture() {
        Calendar selectedCal = buildSelectedScheduleCalendar(scheduleHour, scheduleMinute);
        if (selectedCal == null) {
            return false;
        }

        Calendar now = Calendar.getInstance();
        return selectedCal.after(now);
    }

    private Calendar buildSelectedScheduleCalendar(int hour, int minute) {
        if (scheduleYear <= 0) {
            return null;
        }

        Calendar selectedCal = Calendar.getInstance();
        selectedCal.set(Calendar.YEAR, scheduleYear);
        selectedCal.set(Calendar.MONTH, scheduleMonth);
        selectedCal.set(Calendar.DAY_OF_MONTH, scheduleDay);
        selectedCal.set(Calendar.HOUR_OF_DAY, hour);
        selectedCal.set(Calendar.MINUTE, minute);
        selectedCal.set(Calendar.SECOND, 0);
        selectedCal.set(Calendar.MILLISECOND, 0);
        return selectedCal;
    }
    
    private void cancelScheduleEdit() {
        if (isScheduledOrder) {
            // Already scheduled, just hide pickers
            binding.lvlSchedulePickers.setVisibility(View.GONE);
            binding.lvlScheduleButtons.setVisibility(View.GONE);
        } else {
            // Not scheduled yet, reset everything
            binding.lvlSchedulePickers.setVisibility(View.GONE);
            binding.lvlScheduleButtons.setVisibility(View.GONE);
            binding.btnScheduleOrder.setVisibility(View.VISIBLE);
        }
    }
    
    private void removeSchedule() {
        isScheduledOrder = false;
        scheduledDate = "";
        scheduledTime = "";
        scheduledDateRaw = "";
        scheduledTimeRaw = "";
        
        // Reset UI
        binding.lvlScheduleStatus.setVisibility(View.GONE);
        binding.txtScheduleInfo.setText(R.string.cart_schedule_default_message);
        binding.txtChangeSchedule.setVisibility(View.VISIBLE);
        binding.lvlSchedulePickers.setVisibility(View.GONE);
        binding.lvlScheduleButtons.setVisibility(View.GONE);
        binding.btnScheduleOrder.setVisibility(View.VISIBLE);
        binding.btnRemoveSchedule.setVisibility(View.GONE);
        binding.txtSelectedDate.setText(R.string.cart_schedule_select_date);
        binding.txtSelectedTime.setText(R.string.cart_schedule_select_time);
        
        Toast.makeText(this, "Schedule removed", Toast.LENGTH_SHORT).show();
    }

    private void checkUserMembership() {
        JSONObject jsonObject = new JSONObject();
        try {
            jsonObject.put("user_id", user.getId());
            Log.d("CartActivity", "Checking membership for user_id: " + user.getId());
            RequestBody bodyRequest = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
            Call<JsonObject> call = APIClient.getInterface().checkUserMembership(bodyRequest);
            GetResult getResult = new GetResult();
            getResult.setMyListener(this);
            getResult.callForLogin(call, "4");
        } catch (JSONException e) {
            e.printStackTrace();
            Log.e("CartActivity", "Error checking membership: " + e.getMessage());
        }
    }

    private void getHome(String rid) {
        if (rid == null || rid.isEmpty()) {
            Log.e("CartActivity", "getHome called with null or empty RID!");
            Toast.makeText(this, "Invalid restaurant ID", Toast.LENGTH_SHORT).show();
            return;
        }
        
        Log.d("CartActivity", "=== getHome API call ===" );
        Log.d("CartActivity", "RID: " + rid);
        
        JSONObject jsonObject = new JSONObject();
        try {
            String latitude = (myAddress != null && myAddress.getLatMap() != null) ? myAddress.getLatMap() : "0";
            String longitude = (myAddress != null && myAddress.getLongMap() != null) ? myAddress.getLongMap() : "0";
            
            jsonObject.put("rid", rid);
            jsonObject.put("lats", latitude);
            jsonObject.put("longs", longitude);
            
            Log.d("CartActivity", "API Request: " + jsonObject.toString());
            
            RequestBody bodyRequest = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
            Call<JsonObject> call = APIClient.getInterface().getcartData(bodyRequest);
            GetResult getResult = new GetResult();
            getResult.setMyListener(this);
            getResult.callForLogin(call, "1");
        } catch (JSONException e) {
            e.printStackTrace();
            custPrograssbar.closePrograssBar();
        }
    }

    private void getCompleteMealData(String rid) {
        if (rid == null || rid.isEmpty()) {
            hideCompleteMealSection();
            return;
        }

        JSONObject jsonObject = new JSONObject();
        try {
            String latitude = (myAddress != null && myAddress.getLatMap() != null) ? myAddress.getLatMap() : "0";
            String longitude = (myAddress != null && myAddress.getLongMap() != null) ? myAddress.getLongMap() : "0";
            String uid = (user != null && user.getId() != null) ? user.getId() : "0";

            jsonObject.put("rid", rid);
            jsonObject.put("lats", latitude);
            jsonObject.put("longs", longitude);
            jsonObject.put("fid", "0");
            jsonObject.put("uid", uid);

            RequestBody bodyRequest = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
            Call<JsonObject> call = APIClient.getInterface().getRestorent(bodyRequest);
            GetResult getResult = new GetResult();
            getResult.setMyListener(this);
            getResult.callForLogin(call, "5");
        } catch (JSONException e) {
            e.printStackTrace();
            hideCompleteMealSection();
        }
    }



    private void applyCompleteMealFilter() {
        filteredCompleteMealItems.clear();

        for (MenuitemDataItem item : allCompleteMealItems) {
            if (item != null) {
                filteredCompleteMealItems.add(item);
            }
        }

        if (completeMealAdapter != null) {
            completeMealAdapter.notifyDataSetChanged();
        }

        if (allCompleteMealItems.isEmpty()) {
            hideCompleteMealSection();
        } else {
            binding.lvlCompleteMealSection.setVisibility(View.VISIBLE);
            binding.txtNoCompleteMeal.setVisibility(filteredCompleteMealItems.isEmpty() ? View.VISIBLE : View.GONE);
            binding.recyclerCompleteMeal.setVisibility(filteredCompleteMealItems.isEmpty() ? View.GONE : View.VISIBLE);
        }
    }

    private boolean isBeverage(MenuitemDataItem item) {
        String text = getMealItemSearchText(item);
        return text.contains("beverage")
                || text.contains("drink")
                || text.contains("shake")
                || text.contains("coffee")
                || text.contains("tea")
                || text.contains("juice")
                || text.contains("frappe")
                || text.contains("mojito")
                || text.contains("lassi")
                || text.contains("cold")
                || text.contains("soda");
    }

    private boolean isSide(MenuitemDataItem item) {
        String text = getMealItemSearchText(item);
        return text.contains("side")
                || text.contains("fries")
                || text.contains("nugget")
                || text.contains("wings")
                || text.contains("dip")
                || text.contains("bread")
                || text.contains("salad")
                || text.contains("snack")
                || text.contains("starter");
    }

    private String getMealItemSearchText(MenuitemDataItem item) {
        String title = item.getTitle() != null ? item.getTitle() : "";
        String desc = item.getCdesc() != null ? item.getCdesc() : "";
        return (title + " " + desc).toLowerCase(Locale.ROOT);
    }

    private void hideCompleteMealSection() {
        allCompleteMealItems.clear();
        filteredCompleteMealItems.clear();
        if (completeMealAdapter != null) {
            completeMealAdapter.notifyDataSetChanged();
        }
        binding.lvlCompleteMealSection.setVisibility(View.GONE);
    }

    private void updateMealItemRestaurantMeta(MenuitemDataItem item) {
        if (item == null) {
            return;
        }
        item.setRid(rid);
        item.setRtitel(currentRestaurantTitle);
        item.setRlocation(currentRestaurantAddress);
        item.setRimage(currentRestaurantImage);
    }

    private void bindCompleteMealFromDetails(RestaurentDetailModel detailModel) {
        if (detailModel == null || detailModel.getRESTData() == null) {
            hideCompleteMealSection();
            return;
        }

        RESTData restData = detailModel.getRESTData();
        List<MenuitemDataItem> mappedItems = new ArrayList<>();
        List<String> idsAlreadyInCart = new ArrayList<>();
        for (MenuitemDataItem cartItem : myHelper.getCData()) {
            if (cartItem != null && cartItem.getId() != null) {
                idsAlreadyInCart.add(cartItem.getId());
            }
        }

        if (restData.getProductData() != null && !restData.getProductData().isEmpty()) {
            for (ProductDatum productDatum : restData.getProductData()) {
                if (productDatum == null || productDatum.getMenuitemData() == null) {
                    continue;
                }
                for (MenuitemDatum menuitemDatum : productDatum.getMenuitemData()) {
                    MenuitemDataItem mapped = mapMenuitemDatum(menuitemDatum);
                    if (mapped != null && mapped.getId() != null && !idsAlreadyInCart.contains(mapped.getId())) {
                        updateMealItemRestaurantMeta(mapped);
                        mappedItems.add(mapped);
                    }
                }
            }
        }

        if (mappedItems.isEmpty() && restData.getMenuitemData() != null && !restData.getMenuitemData().isEmpty()) {
            for (MenuitemDatum menuitemDatum : restData.getMenuitemData()) {
                MenuitemDataItem mapped = mapMenuitemDatum(menuitemDatum);
                if (mapped != null && mapped.getId() != null && !idsAlreadyInCart.contains(mapped.getId())) {
                    updateMealItemRestaurantMeta(mapped);
                    mappedItems.add(mapped);
                }
            }
        }

        allCompleteMealItems.clear();
        allCompleteMealItems.addAll(mappedItems);
        applyCompleteMealFilter();
    }

    private MenuitemDataItem mapMenuitemDatum(MenuitemDatum source) {
        if (source == null || source.getID() == null || source.getID().trim().isEmpty()) {
            return null;
        }

        MenuitemDataItem item = new MenuitemDataItem();
        item.setId(source.getID());
        item.setTitle(source.getTitle() != null ? source.getTitle() : "Item");
        item.setItemImg(source.getItemImg());
        item.setCdesc(source.getCdesc());
        item.setQty(1);

        try {
            item.setPrice(Double.parseDouble(source.getPrice() != null ? source.getPrice() : "0"));
        } catch (Exception e) {
            item.setPrice(0);
        }

        try {
            item.setIsVeg(Integer.parseInt(source.getIsVeg() != null ? source.getIsVeg() : "1"));
        } catch (Exception e) {
            item.setIsVeg(1);
        }

        try {
            item.setIsCustomize(Integer.parseInt(source.getIsCustomize() != null ? source.getIsCustomize() : "0"));
        } catch (Exception e) {
            item.setIsCustomize(0);
        }

        if (source.getRequiredStep() != null) {
            item.setRequiredStep(source.getRequiredStep().intValue());
        }

        return item;
    }

    private void getAddress() {
        if (user == null || user.getId() == null) {
            custPrograssbar.closePrograssBar();
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show();
            return;
        }
        custPrograssbar.prograssCreate(this);
        JSONObject jsonObject = new JSONObject();
        try {
            jsonObject.put("uid", user.getId());
            RequestBody bodyRequest = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
            Call<JsonObject> call = APIClient.getInterface().addressList(bodyRequest);
            GetResult getResult = new GetResult();
            getResult.setMyListener(this);
            getResult.callForLogin(call, "3");
        } catch (JSONException e) {
            e.printStackTrace();
            custPrograssbar.closePrograssBar();
        }
    }

    /** Show the user's current GPS location in the cart address bar when no saved address exists. */
    @android.annotation.SuppressLint("MissingPermission")
    private void showCurrentLocationInCart() {
        binding.txtType.setText("Current Location");
        binding.txtAddress.setText("Fetching location...");
        binding.lvlBottom.setVisibility(View.VISIBLE);

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            FusedLocationProviderClient fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
            fusedLocationClient.getLastLocation()
                    .addOnSuccessListener(this, location -> {
                        if (location != null) {
                            geocodeAndDisplayLocation(location.getLatitude(), location.getLongitude());
                        } else {
                            binding.txtAddress.setText("Enable GPS for location");
                        }
                    })
                    .addOnFailureListener(e -> binding.txtAddress.setText("Enable GPS for location"));
        } else {
            binding.txtAddress.setText("Enable location permission");
        }
    }

    private void geocodeAndDisplayLocation(double latitude, double longitude) {
        try {
            android.location.Geocoder geocoder = new android.location.Geocoder(this, Locale.getDefault());
            List<android.location.Address> addresses = geocoder.getFromLocation(latitude, longitude, 1);
            if (addresses != null && !addresses.isEmpty()) {
                android.location.Address addr = addresses.get(0);
                StringBuilder sb = new StringBuilder();
                if (addr.getSubLocality() != null) sb.append(addr.getSubLocality());
                if (addr.getLocality() != null) {
                    if (sb.length() > 0) sb.append(", ");
                    sb.append(addr.getLocality());
                }
                if (addr.getAdminArea() != null) {
                    if (sb.length() > 0) sb.append(", ");
                    sb.append(addr.getAdminArea());
                }
                String addressText = sb.length() > 0 ? sb.toString() : "Current Location";
                binding.txtAddress.setText(addressText);
            } else {
                binding.txtAddress.setText("Current Location");
            }
        } catch (IOException e) {
            binding.txtAddress.setText("Current Location");
        }
    }

    private List<MenuitemDataItem> getSafeCartItems() {
        List<MenuitemDataItem> data = myHelper != null ? myHelper.getCData() : null;
        return data != null ? data : new ArrayList<>();
    }

    private List<Tips> buildTipsListSafely(String rawTips) {
        List<Tips> parsedTips = new ArrayList<>();
        if (rawTips == null || rawTips.trim().isEmpty()) {
            return parsedTips;
        }

        String[] separated = rawTips.split(",");
        for (String price : separated) {
            if (price == null || price.trim().isEmpty()) {
                continue;
            }
            int tipPrice = (int) parseAmountSafely(price, -1d);
            if (tipPrice < 0) {
                continue;
            }
            Tips tip = new Tips();
            tip.setPrice(tipPrice);
            tip.setSelect(false);
            parsedTips.add(tip);
        }
        return parsedTips;
    }

    private double parseAmountSafely(String rawValue, double fallback) {
        if (rawValue == null || rawValue.trim().isEmpty()) {
            return fallback;
        }

        String normalized = rawValue.trim().replaceAll("[^0-9.]", "");
        if (normalized.isEmpty()) {
            return fallback;
        }

        try {
            double value = Double.parseDouble(normalized);
            return (Double.isNaN(value) || Double.isInfinite(value)) ? fallback : value;
        } catch (Exception e) {
            return fallback;
        }
    }

    private String formatCurrencyAmount(double amount) {
        String currencySymbol = sessionManager != null ? sessionManager.getStringData(currency) : "";
        if (currencySymbol == null) {
            currencySymbol = "";
        }
        return currencySymbol + String.format(Locale.US, "%.2f", Math.max(0d, amount));
    }

    private double roundCurrency(double amount) {
        if (Double.isNaN(amount) || Double.isInfinite(amount)) {
            return 0d;
        }
        return Math.round(Math.max(0d, amount) * 100d) / 100d;
    }

    private void stylePlatformNote(TextView textView) {
        if (textView == null) {
            return;
        }

        String fullText = getString(R.string.platform_fee_note);
        String highlightedText = "Inclusive of GST";
        SpannableString spannable = new SpannableString(fullText);
        int start = fullText.indexOf(highlightedText);
        if (start >= 0) {
            int end = start + highlightedText.length();
            spannable.setSpan(
                    new ForegroundColorSpan(Color.parseColor("#17A87B")),
                    start,
                    end,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            );
        }
        textView.setText(spannable);
    }

    private void showGstOtherChargesPopup() {
        double otherChargesTotal = roundCurrency(lastStoreChargeAmount);
        double taxChargeTotal = roundCurrency(lastTaxChargeAmount);
        double deliveryCharge = roundCurrency(lastDeliveryChargeAmount);

        if (otherChargesTotal <= 0d && taxChargeTotal <= 0d) {
            Toast.makeText(this, getString(R.string.gst_other_charges_empty), Toast.LENGTH_SHORT).show();
            return;
        }

        double restaurantPackaging = 0d;
        double platformFee = 0d;
        if (otherChargesTotal > 0d) {
            restaurantPackaging = roundCurrency(otherChargesTotal * 0.46d);
            platformFee = roundCurrency(otherChargesTotal - restaurantPackaging);

            if (restaurantPackaging <= 0d && otherChargesTotal > 0d) {
                restaurantPackaging = roundCurrency(otherChargesTotal);
                platformFee = 0d;
            }
        }

        double gstOnDeliveryFee = 0d;
        double restaurantGst = 0d;
        if (taxChargeTotal > 0d) {
            if (deliveryCharge > 0d && (deliveryCharge + otherChargesTotal) > 0d) {
                double deliveryRatio = deliveryCharge / (deliveryCharge + otherChargesTotal);
                gstOnDeliveryFee = roundCurrency(taxChargeTotal * deliveryRatio);
                if (gstOnDeliveryFee > taxChargeTotal) {
                    gstOnDeliveryFee = taxChargeTotal;
                }
            }
            restaurantGst = roundCurrency(taxChargeTotal - gstOnDeliveryFee);
        }

        Dialog gstDialog = new Dialog(this);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_gst_other_charges, null);

        View rowRestaurantPackaging = dialogView.findViewById(R.id.row_restaurant_packaging);
        TextView txtRestaurantPackagingAmount = dialogView.findViewById(R.id.txt_restaurant_packaging_amount);

        View rowPlatformFee = dialogView.findViewById(R.id.row_platform_fee);
        TextView txtPlatformFeeAmount = dialogView.findViewById(R.id.txt_platform_fee_amount);
        TextView txtPlatformNote = dialogView.findViewById(R.id.txt_platform_note);

        View rowRestaurantGst = dialogView.findViewById(R.id.row_restaurant_gst);
        TextView txtRestaurantGstAmount = dialogView.findViewById(R.id.txt_restaurant_gst_amount);
        TextView txtRestaurantGstNote = dialogView.findViewById(R.id.txt_restaurant_gst_note);

        View rowDeliveryGst = dialogView.findViewById(R.id.row_delivery_gst);
        TextView txtDeliveryGstAmount = dialogView.findViewById(R.id.txt_delivery_gst_amount);

        if (restaurantPackaging > 0d) {
            rowRestaurantPackaging.setVisibility(View.VISIBLE);
            txtRestaurantPackagingAmount.setText(formatCurrencyAmount(restaurantPackaging));
        } else {
            rowRestaurantPackaging.setVisibility(View.GONE);
        }

        if (platformFee > 0d) {
            rowPlatformFee.setVisibility(View.VISIBLE);
            txtPlatformFeeAmount.setText(formatCurrencyAmount(platformFee));
            txtPlatformNote.setVisibility(View.VISIBLE);
            stylePlatformNote(txtPlatformNote);
        } else {
            rowPlatformFee.setVisibility(View.GONE);
            txtPlatformNote.setVisibility(View.GONE);
        }

        if (restaurantGst > 0d) {
            rowRestaurantGst.setVisibility(View.VISIBLE);
            txtRestaurantGstAmount.setText(formatCurrencyAmount(restaurantGst));
            txtRestaurantGstNote.setVisibility(View.VISIBLE);
        } else {
            rowRestaurantGst.setVisibility(View.GONE);
            txtRestaurantGstNote.setVisibility(View.GONE);
        }

        if (gstOnDeliveryFee > 0d) {
            rowDeliveryGst.setVisibility(View.VISIBLE);
            txtDeliveryGstAmount.setText(formatCurrencyAmount(gstOnDeliveryFee));
        } else {
            rowDeliveryGst.setVisibility(View.GONE);
        }

        gstDialog.setContentView(dialogView);
        gstDialog.setCancelable(true);
        gstDialog.setCanceledOnTouchOutside(true);
        gstDialog.show();

        if (gstDialog.getWindow() != null) {
            gstDialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int width = (int) (getResources().getDisplayMetrics().widthPixels * 0.9f);
            gstDialog.getWindow().setLayout(width, WindowManager.LayoutParams.WRAP_CONTENT);
        }
    }

    public void updateCount() {
        itemList = getSafeCartItems();
        
        Log.d("CartActivity", "=== updateCount called ===");
        Log.d("CartActivity", "Items in cart: " + itemList.size());
        
        // Update existing adapter data instead of creating new one to avoid blank screen flicker
        if (adapter != null) {
            adapter.updateData(itemList);
        } else {
            adapter = new CartAdp(this, itemList);
            binding.recyclerCart.setAdapter(adapter);
        }
        
        // Check if we have items and cart data
        if (!itemList.isEmpty()) {
            showCartContentState();
            
            // If cart is null or rid changed, fetch new cart data
            String currentRid = itemList.get(0).getRid();
            Log.d("CartActivity", "Current RID from first item: " + currentRid);
            Log.d("CartActivity", "Previous RID: " + rid);
            Log.d("CartActivity", "Cart is null: " + (cart == null));
            
            // Always fetch if cart is null OR if rid changed
            if (cart == null || rid == null || !currentRid.equals(rid)) {
                rid = currentRid;
                Log.d("CartActivity", "Fetching cart data for rid: " + rid);
                getHome(rid);
                getCompleteMealData(rid);
            }
            
            // Always update bill details with whatever data we have
            updateCartData();
        } else {
            // No items in cart
            showEmptyCartState();
            hideCompleteMealSection();
        }
    }

    public void selectLocation(Context context, List<MyAddress> list) {
        mBottomSheetDialog = new BottomSheetDialog(this);
        CustAddressSelectBinding sheetBinding = CustAddressSelectBinding.inflate(getLayoutInflater());
        LinearLayoutManager layoutManager = new LinearLayoutManager(this, LinearLayoutManager.VERTICAL, false);
        sheetBinding.rvList.setLayoutManager(layoutManager);
        sheetBinding.rvList.setAdapter(new AdapterAddress(this, list));
        sheetBinding.txtAddaddress.setOnClickListener(v -> {
            newAddress = 1;
            mBottomSheetDialog.cancel();
            startActivity(new Intent(this, MapActivity.class));
        });
        sheetBinding.imgClose.setOnClickListener(v -> {
            mBottomSheetDialog.dismiss();
        });
        mBottomSheetDialog.setContentView(sheetBinding.getRoot());
        mBottomSheetDialog.setCancelable(false);
        mBottomSheetDialog.show();
    }

    public void updateCartData() {
        total = 0;
        itemtotal = 0;
        surchargeTotal = 0;
        double aprice = 0;
        double tipAmountForBilling = 0;
        lastDeliveryChargeAmount = 0;
        lastStoreChargeAmount = 0;
        lastTaxChargeAmount = 0;
        List<MenuitemDataItem> itemList = getSafeCartItems();
        if (sessionManager.getIntData(coupon) <= 0) {
            lastShownCouponPopupSignature = "";
        }
        
        boolean hasCartApiData = (cart != null && cart.getRestuarantData() != null && !cart.getRestuarantData().isEmpty());
        
        if (!hasCartApiData) {
            Log.w("CartActivity", "Cart API data not available, showing bill from local data");
        }
        
        if (!itemList.isEmpty()) {
            showCartContentState();

            isLocationTooFarForDelivery = hasCartApiData && !isPickupOrderType() && isSelectedLocationTooFar();
            updateProceedButtonState();

            for (MenuitemDataItem item : itemList) {
                aprice = 0;
                if (item.getAddonPrice() != null && !item.getAddonPrice().isEmpty()) {
                    try {
                        String[] separated = item.getAddonPrice().split(",");
                        for (String price : separated) {
                            if (!price.trim().isEmpty()) {
                                aprice += Integer.parseInt(price.trim());
                            }
                        }
                    } catch (NumberFormatException e) {
                        Log.e("CartActivity", "Error parsing addon price: " + e.getMessage());
                    }
                }
                double temptotal = aprice + item.getPrice();
                itemtotal += (temptotal * item.getQty());
            }
            binding.txtItemtotal.setText(sessionManager.getStringData(currency) + itemtotal);
            
            // Calculate delivery charge
            double deliveryCharge = 0;
            double serviceCharge = 0;
            
            if (hasCartApiData) {
                try {
                    deliveryCharge = Double.parseDouble(cart.getRestuarantData().get(0).getRestDcharge());
                } catch (Exception e) {
                    deliveryCharge = 0;
                }
                
                // Apply free delivery if membership is active and conditions met
                if (hasMembership && freeDelivery && itemtotal >= minOrderAmount) {
                    deliveryCharge = 0;
                    Log.d("CartActivity", "Free delivery applied! Item total: " + itemtotal + ", Min order: " + minOrderAmount);
                }
                
                try {
                    serviceCharge = Double.parseDouble(cart.getRestuarantData().get(0).getRestCharge());
                } catch (Exception e) {
                    serviceCharge = 0;
                }
            }

            if (isPickupOrderType()) {
                deliveryCharge = 0;
                serviceCharge = 0;
            }


            lastDeliveryChargeAmount = Math.max(0d, deliveryCharge);
            lastStoreChargeAmount = Math.max(0d, serviceCharge);

            double membershipDiscount = calculateMembershipDiscount(itemtotal);
            double couponDiscount = Math.max(0, sessionManager.getIntData(coupon));
            double totalDiscount = membershipDiscount + couponDiscount;
            
            total = itemtotal + deliveryCharge;
            if (sessionManager.getIntData(coupon) != 0) {
                binding.imgCoopncode.setImageResource(R.drawable.ic_coupon_close);
            } else {
                binding.imgCoopncode.setImageResource(R.drawable.ic_coupon_arrow);
            }
            binding.txtDcharge.setText(sessionManager.getStringData(currency) + deliveryCharge);

            String deliveryFeeLabel = getString(R.string.delivery_fee);
            Double displayDistanceKm = getDeliveryDistanceKmForDisplay();
            if (displayDistanceKm != null && displayDistanceKm > 0) {
                deliveryFeeLabel += String.format(Locale.US, " | %.1f kms", displayDistanceKm);
            }
            binding.txtDeliveryFeeLabel.setText(deliveryFeeLabel);
            binding.txtDeliveryFeeNote.setVisibility(deliveryCharge > 0 ? View.VISIBLE : View.GONE);

            // Store charge is now part of GST & Other Charges breakdown popup.
            binding.lvlScharge.setVisibility(View.GONE);
            binding.txtScharge.setText("");

            if (totalDiscount <= 0) {
                binding.lvlDiscount.setVisibility(View.GONE);
            } else {
                binding.lvlDiscount.setVisibility(View.VISIBLE);
                binding.txtDiscount.setText(sessionManager.getStringData(currency)
                        + String.format(Locale.US, "%.2f", totalDiscount));
            }

            total += serviceCharge;
            total -= totalDiscount;
            if (total < 0) {
                total = 0;
            }
            
            // Add selected tip amount to total
            if (selectedTipAmount > 0) {
                tipAmountForBilling = selectedTipAmount;
                total += tipAmountForBilling;
            } else if (tipsList != null && pposition < tipsList.size() && tipsList.get(pposition).isSelect()) {
                // Fall back to old tip system if available
                tipAmountForBilling = tipsList.get(pposition).getPrice();
                total += tipAmountForBilling;
            }

            if (tipAmountForBilling > 0) {
                binding.lvlTip.setVisibility(View.VISIBLE);
                binding.txtTip.setText(sessionManager.getStringData(currency) + String.format(Locale.US, "%.2f", tipAmountForBilling));
            } else {
                binding.lvlTip.setVisibility(View.GONE);
                binding.txtTip.setText("");
            }
            
            double taxAmount = 0;
            if (sessionManager.getIntData(istax) == 1) {
                taxAmount = parseAmountSafely(sessionManager.getStringData(taxs), 0d);
                if (taxAmount > 0) {
                    total += taxAmount;
                }
            }
            lastTaxChargeAmount = Math.max(0d, taxAmount);

            double gstOtherChargesTotal = lastStoreChargeAmount + lastTaxChargeAmount;
            if (gstOtherChargesTotal > 0) {
                binding.lvlTaxs.setVisibility(View.VISIBLE);
                binding.txtTax.setText(formatCurrencyAmount(gstOtherChargesTotal));
            } else {
                binding.lvlTaxs.setVisibility(View.GONE);
                binding.txtTax.setText("");
            }
            // Surcharges from API
            surchargeTotal = 0;
            binding.lvlSurchargeContainer.removeAllViews();
            List<Surcharge> surchargeList = (cart != null) ? cart.getSurcharge() : null;
            binding.viewSurchargeDivider.setVisibility(
                    (surchargeList != null && !surchargeList.isEmpty()) ? View.VISIBLE : View.GONE);
            if (surchargeList != null && !surchargeList.isEmpty()) {
                String curr = sessionManager.getStringData(currency);
                float density = getResources().getDisplayMetrics().density;
                int px8  = (int) (8  * density);
                int px10 = (int) (10 * density);
                int px3  = (int) (3  * density);
                for (Surcharge sc : surchargeList) {
                    if (sc == null || sc.getAmount() == null || sc.getTitle() == null) continue;
                    try {
                        double scAmount = Double.parseDouble(sc.getAmount().trim());
                        surchargeTotal += scAmount;

                        LinearLayout row = new LinearLayout(this);
                        row.setLayoutParams(new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT,
                                LinearLayout.LayoutParams.WRAP_CONTENT));
                        row.setOrientation(LinearLayout.HORIZONTAL);
                        row.setPadding(px8, px3, px10, px3);

                        TextView titleView = new TextView(this);
                        titleView.setLayoutParams(new LinearLayout.LayoutParams(
                                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                        titleView.setText(sc.getTitle());
                        titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
                        titleView.setTextColor(ContextCompat.getColor(this, R.color.black1));

                        TextView amountView = new TextView(this);
                        amountView.setLayoutParams(new LinearLayout.LayoutParams(
                                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                        amountView.setText(curr + String.format(Locale.US, "%.2f", scAmount));
                        amountView.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
                        amountView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
                        amountView.setTextColor(ContextCompat.getColor(this, R.color.black1));

                        row.addView(titleView);
                        row.addView(amountView);
                        binding.lvlSurchargeContainer.addView(row);
                    } catch (Exception ignored) {}
                }
                if (surchargeTotal > 0) {
                    total += surchargeTotal;
                }
            }

            // Cashback redemption deduction
            if (isCashbackRedeemed && redeemedCashback > 0) {
                double actualDeduction = Math.min(redeemedCashback, total);
                total -= actualDeduction;
                if (total < 0) total = 0;
                binding.lvlCashbackRow.setVisibility(View.VISIBLE);
                binding.txtCashbackRedeemAmount.setText("- " + sessionManager.getStringData(currency)
                        + String.format(Locale.US, "%.2f", actualDeduction));
            } else {
                binding.lvlCashbackRow.setVisibility(View.GONE);
                binding.txtCashbackRedeemAmount.setText("");
            }

            if (binding.chWallet.isChecked() && sessionManager.getIntData(wallet) > 0) {
                double walletBalance = sessionManager.getIntData(wallet);
                
                // Calculate actual amount to use from wallet
                if (walletBalance >= total) {
                    // Wallet has enough - use entire order total
                    tempWallet = total;
                    total = 0;
                } else {
                    // Wallet insufficient - use entire wallet balance
                    tempWallet = walletBalance;
                    total -= tempWallet;
                }
                
                // Display wallet deduction in bill details
                binding.lvlTwal.setVisibility(View.VISIBLE);
                String walletUsedText = String.format(Locale.US, "%.2f", tempWallet);
                binding.chWallet.setText("Added");
                binding.txtWalletBalanceDisplay.setText(sessionManager.getStringData(currency) + walletUsedText + " used");
                binding.txtWaltea.setText("-" + sessionManager.getStringData(currency) + walletUsedText);

                Log.d("CartActivity", "Wallet Deduction - Amount used: " + tempWallet +
                      ", Remaining to pay: " + total + ", Wallet balance: " + walletBalance);
            } else {
                binding.lvlTwal.setVisibility(View.GONE);
                tempWallet = 0;
                binding.txtWaltea.setText("");
                binding.chWallet.setText("Add");
                binding.txtWalletBalanceDisplay.setText(sessionManager.getStringData(currency) + sessionManager.getIntData(wallet));
            }

            binding.txtTopay.setText(sessionManager.getStringData(currency) + total);
            binding.txtTotal.setText(sessionManager.getStringData(currency) + total);
            binding.txtTopayHeader.setText(getString(R.string.to_pay) + " " + sessionManager.getStringData(currency) + total);
            
            Log.d("CartActivity", "Bill updated - ItemTotal: " + itemtotal
                    + ", Delivery: " + deliveryCharge
                    + ", Service: " + serviceCharge
                    + ", MembershipDiscount: " + membershipDiscount
                    + ", CouponDiscount: " + couponDiscount
                    + ", Total: " + total);
            showCouponPopupIfEligible(false);
        } else {
            isLocationTooFarForDelivery = false;
            updateProceedButtonState();
            showEmptyCartState();
        }
    }

    private double calculateMembershipDiscount(double baseAmount) {
        if (!hasMembership || baseAmount <= 0) {
            return 0;
        }

        if (minOrderAmount > 0 && baseAmount < minOrderAmount) {
            return 0;
        }

        double computedDiscount;
        if (membershipDiscountPercentage > 0) {
            // Apply full percentage discount on item total (no forced 100 cap).
            computedDiscount = (baseAmount * membershipDiscountPercentage) / 100.0;
        } else {
            // Fallback for APIs that return a flat discount value only.
            computedDiscount = maxMembershipDiscount;
        }

        if (Double.isNaN(computedDiscount) || Double.isInfinite(computedDiscount) || computedDiscount < 0) {
            return 0;
        }
        return Math.min(computedDiscount, baseAmount);
    }

    private boolean getJsonBooleanFlexible(JsonObject object, String key, boolean fallback) {
        try {
            if (object == null || key == null || !object.has(key) || object.get(key).isJsonNull()) {
                return fallback;
            }

            String raw = object.get(key).getAsString();
            if (raw == null) {
                return fallback;
            }
            String normalized = raw.trim().toLowerCase(Locale.ROOT);
            if ("1".equals(normalized) || "true".equals(normalized) || "yes".equals(normalized)) {
                return true;
            }
            if ("0".equals(normalized) || "false".equals(normalized) || "no".equals(normalized)) {
                return false;
            }
            return fallback;
        } catch (Exception e) {
            return fallback;
        }
    }

    private double getJsonDoubleFlexible(JsonObject object, String key, double fallback) {
        try {
            if (object == null || key == null || !object.has(key) || object.get(key).isJsonNull()) {
                return fallback;
            }
            String raw = object.get(key).getAsString();
            return parseAmountSafely(raw, fallback);
        } catch (Exception e) {
            return fallback;
        }
    }

    private void updateProceedButtonState() {
        if (binding == null || binding.lvlPlaceOrder == null) {
            return;
        }

        if (isLocationTooFarForDelivery) {
            binding.lvlPlaceOrder.setEnabled(false);
            binding.lvlPlaceOrder.setClickable(false);
            binding.lvlPlaceOrder.setBackgroundResource(R.drawable.bg_button_disabled);
            binding.txtProcess.setText(getString(R.string.place_order));
            binding.txtProcess.setTextColor(Color.parseColor("#444444"));
            return;
        }

        binding.lvlPlaceOrder.setEnabled(true);
        binding.lvlPlaceOrder.setClickable(true);
        binding.lvlPlaceOrder.setBackgroundResource(R.drawable.rounded_botome_cart);
        binding.txtProcess.setText(getString(R.string.place_order));
        binding.txtProcess.setTextColor(getResources().getColor(R.color.white));
    }

    private void toggleBillDetails() {
        billDetailsExpanded = !billDetailsExpanded;
        binding.lvlBillDetailsContent.setVisibility(billDetailsExpanded ? View.VISIBLE : View.GONE);
        binding.imgBillToggle.animate().rotation(billDetailsExpanded ? 180f : 0f).setDuration(200).start();
    }

    private Double getDeliveryDistanceKmForDisplay() {
        if (cart == null || cart.getRestuarantData() == null || cart.getRestuarantData().isEmpty()) {
            return null;
        }

        RestuarantDataItem restaurant = cart.getRestuarantData().get(0);

        Double apiDistanceKm = parseDistanceKm(restaurant.getRestDistance());
        if (apiDistanceKm != null && apiDistanceKm > 0d) {
            return apiDistanceKm;
        }

        Double userLat = parseCoordinate(myAddress != null ? myAddress.getLatMap() : null);
        Double userLng = parseCoordinate(myAddress != null ? myAddress.getLongMap() : null);
        Double restLat = parseCoordinate(restaurant.getRestLats());
        Double restLng = parseCoordinate(restaurant.getRestLongs());

        if (userLat == null || userLng == null || restLat == null || restLng == null) {
            return null;
        }

        return calculateDistanceKm(userLat, userLng, restLat, restLng);
    }

    private boolean isSelectedLocationTooFar() {
        if (cart == null || cart.getRestuarantData() == null || cart.getRestuarantData().isEmpty()) {
            return false;
        }

        RestuarantDataItem restaurant = cart.getRestuarantData().get(0);

        // Prefer API-calculated distance when available (unless address just changed).
        Double apiDistanceKm = null;
        if (!forceDistanceRecalc) {
            apiDistanceKm = parseDistanceKm(restaurant.getRestDistance());
            if (apiDistanceKm != null && apiDistanceKm > 0d) {
                return apiDistanceKm > MAX_DELIVERY_DISTANCE_KM;
            }
        }

        // Fallback to coordinate-based distance.
        Double userLat = parseCoordinate(myAddress != null ? myAddress.getLatMap() : null);
        Double userLng = parseCoordinate(myAddress != null ? myAddress.getLongMap() : null);
        Double restLat = parseCoordinate(restaurant.getRestLats());
        Double restLng = parseCoordinate(restaurant.getRestLongs());

        if (userLat == null || userLng == null || restLat == null || restLng == null) {
            return apiDistanceKm != null && apiDistanceKm > MAX_DELIVERY_DISTANCE_KM;
        }

        double distanceKm = calculateDistanceKm(userLat, userLng, restLat, restLng);
        return distanceKm > MAX_DELIVERY_DISTANCE_KM;
    }

    private Double parseDistanceKm(String rawDistance) {
        if (rawDistance == null || rawDistance.trim().isEmpty()) {
            return null;
        }

        String normalized = rawDistance.toLowerCase(Locale.US).trim();
        String numeric = normalized.replaceAll("[^0-9.]", "");
        if (numeric.isEmpty()) {
            return null;
        }

        try {
            double value = Double.parseDouble(numeric);
            if (normalized.contains("m") && !normalized.contains("km")) {
                return value / 1000d;
            }
            return value;
        } catch (Exception e) {
            return null;
        }
    }

    private Double parseCoordinate(String rawValue) {
        if (rawValue == null || rawValue.trim().isEmpty()) {
            return null;
        }

        try {
            double value = Double.parseDouble(rawValue.trim());
            return Double.isNaN(value) || Double.isInfinite(value) ? null : value;
        } catch (Exception e) {
            return null;
        }
    }

    private double calculateDistanceKm(double lat1, double lon1, double lat2, double lon2) {
        final double earthRadiusKm = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return earthRadiusKm * c;
    }

    @Override
    public void onCartItem(String title, int position) {
        // Empty implementation
    }

    /**
     * Triggered by the green "Place Order" button. Validates the cart and then
     * processes the order with the currently selected payment method (chosen in
     * the PAY USING section / payment-method screen).
     */
    private void onPlaceOrderClicked() {
        if (isLocationTooFarForDelivery) {
            Toast.makeText(this, LOCATION_TOO_FAR_MESSAGE, Toast.LENGTH_SHORT).show();
            return;
        }

        if (cart == null || cart.getRestuarantData() == null || cart.getRestuarantData().isEmpty()) {
            Toast.makeText(this, "Cart details are loading, please try again", Toast.LENGTH_SHORT).show();
            return;
        }

        double minimumOrderAmount = parseAmountSafely(cart.getRestuarantData().get(0).getRestMorder(), 0d);
        if (minimumOrderAmount > itemtotal) {
            Toast.makeText(this, "Minimum order amount " + cart.getRestuarantData().get(0).getRestMorder(), Toast.LENGTH_LONG).show();
            return;
        }

        // Free order — no payment gateway needed.
        if (total == 0) {
            paymentId = "5";
            tragectionID = "";
            isRazorpayOfferApplicable = false;
            new AsyncTaskRunner().execute("0");
            return;
        }

        // Make sure we have a selected payment method.
        if (selectedPayment == null) {
            loadSavedPaymentMethod();
            initSelectedPaymentFromList();
        }
        if (selectedPayment == null) {
            // Nothing selected yet — let the user pick one.
            openPaymentMethodScreen();
            return;
        }

        paymentId = selectedPayment.getmId();
        savePaymentMethod(selectedPayment.getmId(), selectedPayment.getmTitle());
        processSavedPayment(selectedPayment);
    }

    /**
     * Initializes the selected payment method after the payment list arrives from
     * the API and refreshes the PAY USING UI.
     */
    private void initSelectedPayment() {
        loadSavedPaymentMethod();
        initSelectedPaymentFromList();
        updatePayUsingUi();
    }

    private void initSelectedPaymentFromList() {
        if (paymentList == null || paymentList.isEmpty()) {
            selectedPayment = null;
            return;
        }

        // Prefer the previously saved method.
        if (savedPaymentId != null && !savedPaymentId.isEmpty()) {
            for (PaymentItem item : paymentList) {
                if (item.getmId() != null && item.getmId().equals(savedPaymentId)) {
                    selectedPayment = item;
                    return;
                }
            }
        }

        // Keep the current selection if it's still valid.
        if (selectedPayment != null && selectedPayment.getmId() != null) {
            for (PaymentItem item : paymentList) {
                if (selectedPayment.getmId().equals(item.getmId())) {
                    return;
                }
            }
        }

        // Default to the first available method.
        selectedPayment = paymentList.get(0);
    }

    private void updatePayUsingUi() {
        if (binding == null || binding.txtPaymentMethodName == null) {
            return;
        }

        if (selectedPayment == null) {
            binding.txtPaymentMethodName.setText(getString(R.string.select_payment_method));
            binding.imgPaymentMethod.setImageResource(R.drawable.ic_cart);
            return;
        }

        binding.txtPaymentMethodName.setText(selectedPayment.getmTitle());

        String img = selectedPayment.getmImg();
        if (img != null && !img.trim().isEmpty()) {
            String url = img.startsWith("http") ? img : APIClient.baseUrl + "/" + img;
            Glide.with(this)
                    .load(url)
                    .placeholder(R.drawable.ic_cart)
                    .error(R.drawable.ic_cart)
                    .into(binding.imgPaymentMethod);
        } else {
            binding.imgPaymentMethod.setImageResource(R.drawable.ic_cart);
        }
    }

    private void openPaymentMethodScreen() {
        if (paymentList == null || paymentList.isEmpty()) {
            Toast.makeText(this, "No payment methods available. Please contact support.", Toast.LENGTH_LONG).show();
            return;
        }

        Intent intent = new Intent(this, PaymentMethodActivity.class);
        intent.putExtra(PaymentMethodActivity.EXTRA_PAYMENTS, new ArrayList<>(paymentList));
        intent.putExtra(PaymentMethodActivity.EXTRA_TOTAL, total);
        intent.putExtra(PaymentMethodActivity.EXTRA_CURRENCY, sessionManager.getStringData(currency));
        intent.putExtra(PaymentMethodActivity.EXTRA_SELECTED_ID,
                selectedPayment != null ? selectedPayment.getmId() : "");
        startActivityForResult(intent, REQ_PAYMENT_METHOD);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_PAYMENT_METHOD && resultCode == RESULT_OK && data != null) {
            try {
                PaymentItem selected = (PaymentItem) data.getSerializableExtra(PaymentMethodActivity.EXTRA_SELECTED);
                if (selected != null) {
                    selectedPayment = selected;
                    savePaymentMethod(selected.getmId(), selected.getmTitle());
                    updatePayUsingUi();
                }
            } catch (Exception e) {
                Log.e("CartActivity", "Error reading selected payment: " + e.getMessage());
            }
        }
    }

    public void bottomPaymentList() {
        Log.d("CartActivity", "bottomPaymentList called - Total payment methods: " + paymentList.size());
        
        if (paymentList == null || paymentList.isEmpty()) {
            Toast.makeText(this, "No payment methods available. Please contact support.", Toast.LENGTH_LONG).show();
            Log.e("CartActivity", "Payment list is empty!");
            return;
        }
        
        mBottomSheetDialog = new BottomSheetDialog(this);
        CustomePaymentBinding sheetBinding = CustomePaymentBinding.inflate(getLayoutInflater());
        sheetBinding.txtTotal.setText(getString(R.string.itmetoal) + " " + sessionManager.getStringData(currency) + total);
        
        for (int i = 0; i < paymentList.size(); i++) {
            PaymentItem paymentItem = paymentList.get(i);
            Log.d("CartActivity", "Adding payment option: " + paymentItem.getmTitle());
            
            CustomePaymentitemBinding itemBinding = CustomePaymentitemBinding.inflate(getLayoutInflater());
            itemBinding.txtTitle.setText(paymentItem.getmTitle());
            itemBinding.txtSubtitel.setText(paymentItem.getSubtitle());
            Glide.with(this)
                    .load(APIClient.baseUrl + "/" + paymentItem.getmImg())
                    .thumbnail(Glide.with(this).load(R.drawable.animationbg))
                    .into(itemBinding.imgIcon);
            int finalI = i;
            itemBinding.getRoot().setOnClickListener(v -> {
                PaymentItem selectedPayment = paymentList.get(finalI);
                mBottomSheetDialog.dismiss();
                
                // Show confirmation dialog
                showPaymentConfirmationDialog(selectedPayment);
            });
            sheetBinding.lvlList.addView(itemBinding.getRoot());
        }
        mBottomSheetDialog.setContentView(sheetBinding.getRoot());
        mBottomSheetDialog.show();
    }
    
    private void showPaymentConfirmationDialog(PaymentItem paymentItem) {
        BottomSheetDialog confirmDialog = new BottomSheetDialog(this);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_payment_confirmation, null);
        
        android.widget.ImageView imgPaymentIcon = dialogView.findViewById(R.id.img_payment_method_icon);
        android.widget.TextView txtPaymentName = dialogView.findViewById(R.id.txt_payment_method_name);
        android.widget.TextView txtPaymentSubtitle = dialogView.findViewById(R.id.txt_payment_subtitle);
        android.widget.TextView txtTotalAmount = dialogView.findViewById(R.id.txt_total_amount);
        android.widget.TextView btnCancel = dialogView.findViewById(R.id.btn_cancel);
        android.widget.TextView btnConfirm = dialogView.findViewById(R.id.btn_confirm);
        
        // Set payment details
        txtPaymentName.setText(paymentItem.getmTitle());
        txtPaymentSubtitle.setText(paymentItem.getSubtitle() != null ? paymentItem.getSubtitle() : "");
        txtTotalAmount.setText(sessionManager.getStringData(currency) + total);
        
        // Load payment icon
        Glide.with(this)
                .load(APIClient.baseUrl + "/" + paymentItem.getmImg())
                .placeholder(R.drawable.ic_check)
                .into(imgPaymentIcon);
        
        btnCancel.setOnClickListener(v -> {
            confirmDialog.dismiss();
            // Reopen payment list
            bottomPaymentList();
        });
        
        btnConfirm.setOnClickListener(v -> {
            confirmDialog.dismiss();
            
            // Save selected payment method
            paymentId = paymentItem.getmId();
            String paymentTitle = paymentItem.getmTitle();
            savePaymentMethod(paymentId, paymentTitle);

            // Razorpay discount only applies when the order is actually paid via Razorpay.
            isRazorpayOfferApplicable = paymentTitle.equalsIgnoreCase("Razorpay")
                    || paymentTitle.equalsIgnoreCase("GPay")
                    || paymentTitle.equalsIgnoreCase("Google Pay");

            Log.d("CartActivity", "Payment confirmed: " + paymentTitle + ", ID: " + paymentId);

            try {
                // Check for COD variations
                if (paymentTitle.toLowerCase().contains("cash") || paymentTitle.toLowerCase().contains("cod")) {
                    // COD Payment - run AsyncTaskRunner which builds product data and calls orderPlace
                    tragectionID = ""; // Empty transaction ID for COD
                    new AsyncTaskRunner().execute("0");
                } else if (paymentTitle.equalsIgnoreCase("Razorpay") || paymentTitle.equalsIgnoreCase("GPay") || paymentTitle.equalsIgnoreCase("Google Pay")) {
                    confirmDialog.dismiss();
                    createRazorpayOrderAndLaunch(paymentItem);
                } else if (paymentTitle.equals("Paypal")) {
                    startActivity(new Intent(this, PaypalActivity.class)
                            .putExtra("amount", total)
                            .putExtra("detail", paymentItem));
                } else if (paymentTitle.equals("Stripe")) {
                    startActivity(new Intent(this, StripPaymentActivity.class)
                            .putExtra("amount", total)
                            .putExtra("detail", paymentItem));
                } else if (paymentTitle.equals("FlutterWave")) {
                    startActivity(new Intent(this, FlutterwaveActivity.class)
                            .putExtra("amount", total));
                } else if (paymentTitle.equals("Paytm")) {
                    startActivity(new Intent(this, PaytmActivity.class)
                            .putExtra("amount", total));
                } else if (paymentTitle.equals("SenangPay")) {
                    startActivity(new Intent(this, SenangpayActivity.class)
                            .putExtra("amount", total)
                            .putExtra("detail", paymentItem));
                } else {
                    Log.w("CartActivity", "Unknown payment method: " + paymentTitle);
                    Toast.makeText(this, "Payment method not supported", Toast.LENGTH_SHORT).show();
                }
            } catch (Exception e) {
                e.printStackTrace();
                Toast.makeText(this, "Error processing payment", Toast.LENGTH_SHORT).show();
            }
        });

        confirmDialog.setContentView(dialogView);
        confirmDialog.setCancelable(false);
        confirmDialog.show();
    }

    private void createRazorpayOrderAndLaunch(PaymentItem paymentItem) {
        custPrograssbar.prograssCreate(this);
        try {
            JSONObject body = new JSONObject();
            body.put("amount", total);
            if (razorpayOfferId != null && !razorpayOfferId.isEmpty()) {
                body.put("offer_id", razorpayOfferId);
            }
            RequestBody requestBody = RequestBody.create(MediaType.parse("application/json"), body.toString());
            Call<JsonObject> call = APIClient.getInterface().createRazorpayOrder(requestBody);
            call.enqueue(new retrofit2.Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, retrofit2.Response<JsonObject> response) {
                    custPrograssbar.closePrograssBar();
                    try {
                        if (response.isSuccessful() && response.body() != null) {
                            JsonObject res = response.body();
                            if (res.has("status") && res.get("status").getAsBoolean()
                                    && res.has("order_id") && res.has("amount")) {
                                String orderId = res.get("order_id").getAsString();
                                int amountPaise = res.get("amount").getAsInt();
                                startActivity(new Intent(CartActivity.this, RazerpayActivity.class)
                                        .putExtra("amount", total)
                                        .putExtra("detail", paymentItem)
                                        .putExtra("offer_id", razorpayOfferId != null ? razorpayOfferId : "")
                                        .putExtra("razorpay_order_id", orderId)
                                        .putExtra("razorpay_amount", amountPaise));
                                return;
                            }
                        }
                    } catch (Exception e) {
                        Log.e("CartActivity", "Razorpay order parse error: " + e.getMessage());
                    }
                    // Fallback: launch Razorpay directly without pre-created order
                    launchRazorpayDirectly(paymentItem);
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    custPrograssbar.closePrograssBar();
                    Log.e("CartActivity", "Razorpay order API failed: " + t.getMessage());
                    launchRazorpayDirectly(paymentItem);
                }
            });
        } catch (JSONException e) {
            custPrograssbar.closePrograssBar();
            Log.e("CartActivity", "Razorpay order JSON error: " + e.getMessage());
            launchRazorpayDirectly(paymentItem);
        }
    }

    private void launchRazorpayDirectly(PaymentItem paymentItem) {
        startActivity(new Intent(CartActivity.this, RazerpayActivity.class)
                .putExtra("amount", total)
                .putExtra("detail", paymentItem)
                .putExtra("offer_id", "")
                .putExtra("razorpay_order_id", "")
                .putExtra("razorpay_amount", 0));
    }

    private void fetchRazorpayOffers() {
        Call<JsonObject> call = APIClient.getInterface().getRazorpayOffers();
        call.enqueue(new retrofit2.Callback<JsonObject>() {
            @Override
            public void onResponse(Call<JsonObject> call, retrofit2.Response<JsonObject> response) {
                if (!response.isSuccessful() || response.body() == null) return;
                try {
                    JsonObject body = response.body();
                    if (!body.has("status") || !body.get("status").getAsBoolean()) return;
                    if (!body.has("data")) return;
                    JsonArray data = body.getAsJsonArray("data");
                    if (data == null || data.size() == 0) return;
                    RazorpayOfferItem offer = new Gson().fromJson(data.get(0), RazorpayOfferItem.class);
                    if (offer == null) return;
                    String currency = sessionManager.getStringData(SessionManager.currency);
                    if (currency == null || currency.isEmpty()) currency = "₹";
                    razorpayOfferId = offer.getOfferId();
                    String text = offer.getDiscount() + "% off up to " + currency + offer.getMaxDiscount()
                            + " with Razorpay " + (offer.getPaymentMethod() != null ? offer.getPaymentMethod() : "");
                    binding.txtRazorpayOffer.setText(text.trim());
                    binding.lvlRazorpayOffer.setVisibility(View.VISIBLE);
                } catch (Exception e) {
                    Log.e("CartActivity", "Razorpay offer parse failed: " + e.getMessage());
                }
            }

            @Override
            public void onFailure(Call<JsonObject> call, Throwable t) {
                // Keep strip hidden on failure
            }
        });
    }

    private class AsyncTaskRunner extends AsyncTask<String, String, JSONArray> {
        @Override
        protected JSONArray doInBackground(String... params) {
            JSONArray jsonArray = new JSONArray();
            Cursor res = myHelper.getAllData();
            while (res.moveToNext()) {
                JSONObject jsonObject = new JSONObject();
                try {
                    int aprice = 0;
                    String temp = res.getString(13);
                    if (temp != null && !temp.isEmpty()) {
                        String[] separated = temp.split(",");
                        for (String price : separated) {
                            try {
                                aprice += Integer.parseInt(price.trim());
                            } catch (NumberFormatException e) {
                                // Skip invalid price
                            }
                        }
                    }
                    try {
                        aprice += Integer.parseInt(res.getString(6));
                    } catch (NumberFormatException e) {
                        // Skip if price is invalid
                    }
                    
                    // Convert is_veg int to "veg" or "nonveg" string
                    String type = "veg";
                    try {
                        int isVeg = res.getInt(10);
                        type = (isVeg == 1) ? "veg" : "nonveg";
                    } catch (Exception e) {
                        // Default to veg
                    }
                    
                    jsonObject.put("pid", res.getString(2));
                    jsonObject.put("title", res.getString(3));
                    jsonObject.put("cost", String.valueOf(aprice));
                    jsonObject.put("qty", res.getInt(7));
                    jsonObject.put("addon", res.getString(12) != null ? res.getString(12) : "");
                    jsonObject.put("type", type);
                    jsonArray.put(jsonObject);
                } catch (JSONException e) {
                    e.printStackTrace();
                }
            }
            return jsonArray;
        }

        @Override
        protected void onPostExecute(JSONArray jsonArray) {
            orderPlace(jsonArray);
        }
    }

    public void orderPlace(JSONArray jsonArray) {
        custPrograssbar.prograssCreate(this);
        JSONObject jsonObject = new JSONObject();
        try {
            String userId = (user != null && user.getId() != null) ? user.getId() : "0";
            String fullAddress = "";
            String addressType = "";
            String latitude = "0";
            String longitude = "0";
            
            if (myAddress != null) {
                fullAddress = (myAddress.getHno() != null ? myAddress.getHno() + ", " : "") + 
                            (myAddress.getLandmark() != null ? myAddress.getLandmark() + ", " : "") + 
                            (myAddress.getAddress() != null ? myAddress.getAddress() : "");
                addressType = myAddress.getType() != null ? myAddress.getType() : "";
                latitude = myAddress.getLatMap() != null ? myAddress.getLatMap() : "0";
                longitude = myAddress.getLongMap() != null ? myAddress.getLongMap() : "0";
            }
            
            // Get delivery charge safely
            String dCharge = "0";
            String restCharge = "0";
            double deliveryChargeValue = 0;
            try {
                if (cart != null && cart.getRestuarantData() != null && !cart.getRestuarantData().isEmpty()) {
                    deliveryChargeValue = parseAmountSafely(cart.getRestuarantData().get(0).getRestDcharge(), 0d);
                    restCharge = cart.getRestuarantData().get(0).getRestCharge() != null ? 
                                 cart.getRestuarantData().get(0).getRestCharge() : "0";
                }
            } catch (Exception e) {
                Log.e("CartActivity", "Error getting restaurant data: " + e.getMessage());
            }

            // Keep payload delivery charge exactly aligned with billing logic.
            if (isPickupOrderType() || (hasMembership && freeDelivery && itemtotal >= minOrderAmount)) {
                deliveryChargeValue = 0;
            }
            dCharge = String.format(Locale.US, "%.2f", deliveryChargeValue);

            if (isPickupOrderType()) {
                restCharge = "0";
            }

            double membershipDiscountForOrder = calculateMembershipDiscount(itemtotal);
            double couponDiscountForOrder = Math.max(0, sessionManager.getIntData(coupon));
            double totalDiscountForOrder = membershipDiscountForOrder + couponDiscountForOrder;
            if (Double.isNaN(totalDiscountForOrder) || Double.isInfinite(totalDiscountForOrder) || totalDiscountForOrder < 0) {
                totalDiscountForOrder = 0;
            }
            
            jsonObject.put("uid", userId);
            jsonObject.put("rest_id", rid);
            jsonObject.put("offer_id", (isRazorpayOfferApplicable && razorpayOfferId != null) ? razorpayOfferId : "");
            jsonObject.put("order_type", orderType);
            jsonObject.put("takeaway_time", takeawayTime);
            jsonObject.put("p_method_id", paymentId);
            jsonObject.put("full_address", fullAddress);
            jsonObject.put("d_charge", dCharge);
            jsonObject.put("cou_id", String.valueOf(sessionManager.getIntData(couponid)));
            jsonObject.put("cou_amt", String.valueOf(sessionManager.getIntData(coupon)));
            jsonObject.put("product_total", String.format("%.2f", total));
            jsonObject.put("product_subtotal", String.format("%.2f", itemtotal));
            jsonObject.put("transaction_id", tragectionID != null ? tragectionID : "");
            jsonObject.put("cashback_amount", String.format(Locale.US, "%.2f", isCashbackRedeemed ? redeemedCashback : 0));
            jsonObject.put("wall_amt", String.format("%.2f", tempWallet));
            jsonObject.put("cutlery_needed", isCutleryNeeded ? 1 : 0);
            jsonObject.put("doorbell", isAvoidDoorbell ? 0 : 1);
            jsonObject.put("delivery_boy_note", getDeliveryNoteForOrder());
            jsonObject.put("a_note", getAdditionalNoteForOrder());
            jsonObject.put("delivery_note", getDeliveryNoteForOrder());
            jsonObject.put("tax", sessionManager.getStringData(taxs));
            double tipAmountForOrder = 0;
            if (selectedTipAmount > 0) {
                tipAmountForOrder = selectedTipAmount;
            } else if (tipsList != null && !tipsList.isEmpty() && pposition < tipsList.size() && tipsList.get(pposition).isSelect()) {
                tipAmountForOrder = tipsList.get(pposition).getPrice();
            }
            jsonObject.put("tip", String.format(Locale.US, "%.2f", tipAmountForOrder));
            jsonObject.put("rest_charge", restCharge);
            jsonObject.put("total_discount", String.format(Locale.US, "%.2f", totalDiscountForOrder));
            jsonObject.put("atype", addressType);
            jsonObject.put("lats", latitude);
            jsonObject.put("longs", longitude);
            jsonObject.put("ProductData", jsonArray);
            
            // Schedule / Pre Order data
            // If restaurant is pre-order and user hasn't manually set a schedule,
            // auto-fill with today's date and open_time from the restaurant
            boolean isPreorderRestaurant = cart != null
                    && cart.getRestuarantData() != null
                    && !cart.getRestuarantData().isEmpty()
                    && cart.getRestuarantData().get(0).getIsPreorder() == 1;
            String cartOpenTime = (isPreorderRestaurant
                    && cart.getRestuarantData().get(0).getOpenTime() != null)
                    ? cart.getRestuarantData().get(0).getOpenTime() : "";

            if (!isScheduledOrder && isPreorderRestaurant) {
                Calendar today = Calendar.getInstance();
                String autoDate = String.format(Locale.US, "%04d-%02d-%02d",
                        today.get(Calendar.YEAR), today.get(Calendar.MONTH) + 1, today.get(Calendar.DAY_OF_MONTH));
                String[] dayNames = {"Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"};
                String[] monthNames = {"Jan", "Feb", "Mar", "Apr", "May", "Jun",
                        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"};
                String dayName = dayNames[today.get(Calendar.DAY_OF_WEEK) - 1];
                int dom = today.get(Calendar.DAY_OF_MONTH);
                String displayDate = dayName + ", " + dom + getDaySuffix(dom)
                        + " " + monthNames[today.get(Calendar.MONTH)];
                // Format "HH:mm" → "hh:mm AM/PM" for display
                String displayTime = cartOpenTime;
                try {
                    String[] parts = cartOpenTime.split(":");
                    if (parts.length == 2) {
                        int h = Integer.parseInt(parts[0].trim());
                        int m = Integer.parseInt(parts[1].trim());
                        String amPm = h >= 12 ? "PM" : "AM";
                        int dh = h % 12;
                        if (dh == 0) dh = 12;
                        displayTime = String.format(Locale.US, "%02d:%02d %s", dh, m, amPm);
                    }
                } catch (Exception ignored) { }
                jsonObject.put("is_scheduled", 1);
                jsonObject.put("schedule_date", autoDate);
                jsonObject.put("schedule_time", cartOpenTime);
                jsonObject.put("schedule_display_date", displayDate);
                jsonObject.put("schedule_display_time", displayTime);
            } else {
                jsonObject.put("is_scheduled", isScheduledOrder ? 1 : 0);
                jsonObject.put("schedule_date", isScheduledOrder ? scheduledDateRaw : "");
                jsonObject.put("schedule_time", isScheduledOrder ? scheduledTimeRaw : "");
                jsonObject.put("schedule_display_date", isScheduledOrder ? scheduledDate : "");
                jsonObject.put("schedule_display_time", isScheduledOrder ? scheduledTime : "");
            }
            
            // Append Order-Food-on-Train fields (and override address/lat/long with the station).
            addTrainFieldsToOrderBody(jsonObject);

            Log.d("CartActivity", "Order API Request: " + jsonObject.toString());

            RequestBody bodyRequest = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
            Call<JsonObject> call = APIClient.getInterface().getOrderNow(bodyRequest);
            GetResult getResult = new GetResult();
            getResult.setMyListener(this);
            getResult.callForLogin(call, "2");
        } catch (JSONException e) {
            e.printStackTrace();
            custPrograssbar.closePrograssBar();
        }
    }

    @Override
    public void callback(JsonObject result, String callNo) {
        try {
            custPrograssbar.closePrograssBar();
            if (result == null) {
                Log.e("CartActivity", "API callback returned null result for callNo: " + callNo);
                return;
            }
            if (callNo.equalsIgnoreCase("1")) {
                Log.d("CartActivity", "Cart API Response: " + result.toString());
                Gson gson = new Gson();
                cart = gson.fromJson(result.toString(), Cart.class);
                
                if (cart == null) {
                    Log.e("CartActivity", "Failed to parse cart data from API");
                    Toast.makeText(this, "Failed to load cart data", Toast.LENGTH_SHORT).show();
                    return;
                }
                
                if (cart.getResult() == null || !cart.getResult().equalsIgnoreCase("true")) {
                    Log.e("CartActivity", "Cart API returned false or null result");
                    String msg = cart.getResponseMsg() != null ? cart.getResponseMsg() : "Failed to fetch cart data";
                    Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
                    return;
                }
                
                // Check if restaurant data exists
                if (cart.getRestuarantData() == null || cart.getRestuarantData().isEmpty()) {
                    Log.e("CartActivity", "No restaurant data in API response");
                    Toast.makeText(this, "Restaurant data not available", Toast.LENGTH_SHORT).show();
                    return;
                }
                
                Log.d("CartActivity", "Cart data loaded successfully for: " + cart.getRestuarantData().get(0).getRestTitle());
                
                Glide.with(this)
                        .load(APIClient.baseUrl + "/" + cart.getRestuarantData().get(0).getRestImg())
                        .thumbnail(Glide.with(this).load(R.drawable.animationbg))
                        .into(binding.imgRest);
                binding.txtTitle.setText(cart.getRestuarantData().get(0).getRestTitle());
                binding.txtLocation.setText(cart.getRestuarantData().get(0).getRestFullAddress());
                currentRestaurantTitle = cart.getRestuarantData().get(0).getRestTitle() != null ? cart.getRestuarantData().get(0).getRestTitle() : "";
                currentRestaurantAddress = cart.getRestuarantData().get(0).getRestFullAddress() != null ? cart.getRestuarantData().get(0).getRestFullAddress() : "";
                currentRestaurantImage = cart.getRestuarantData().get(0).getRestImg() != null ? cart.getRestuarantData().get(0).getRestImg() : "";
                
                // Filter payment methods - only show enabled ones (status = 1)
                paymentList = new ArrayList<>();
                if (cart.getPaymentItems() != null && !cart.getPaymentItems().isEmpty()) {
                    Log.d("CartActivity", "Payment items from API: " + cart.getPaymentItems().size());
                    for (PaymentItem item : cart.getPaymentItems()) {
                        // Add all payment methods or filter by status if needed
                        if (item.getmStatus() == null || item.getmStatus().equals("1")) {
                            paymentList.add(item);
                            Log.d("CartActivity", "Added payment: " + item.getmTitle() + ", Status: " + item.getmStatus());
                        } else {
                            Log.d("CartActivity", "Skipped payment (disabled): " + item.getmTitle() + ", Status: " + item.getmStatus());
                        }
                    }
                } else {
                    Log.e("CartActivity", "No payment items in API response!");
                }
                Log.d("CartActivity", "Total enabled payment methods: " + paymentList.size());

                // Initialize the selected payment method shown in the PAY USING bar.
                initSelectedPayment();

                if (cart.getRestuarantData().get(0).getRestIsopen() == 0
                        && cart.getRestuarantData().get(0).getIsPreorder() != 1
                        && isPreorderFromIntent != 1) {
                    binding.lvlStoreclose.setVisibility(View.VISIBLE);
                    binding.lvlBottom.setVisibility(View.GONE);
                }
                // Show pre-order note when restaurant is pre-order
                if (cart.getRestuarantData().get(0).getIsPreorder() == 1) {
                    binding.lvlPreorderNote.setVisibility(View.VISIBLE);
                    String openAt = cart.getRestuarantData().get(0).getOpenTime();
                    if (openAt != null && !openAt.isEmpty()) {
                        binding.txtPreorderNote.setText(
                            "Restaurant is currently closed. Your order will be pre-scheduled and prepared at " + openAt + ".");
                    }
                }
                forceDistanceRecalc = false;
                updateCartData();
                applyTrainOrderUiIfActive();
                scheduleFoodPopup();
            } else if (callNo.equalsIgnoreCase("5")) {
                Gson gson = new Gson();
                RestaurentDetailModel detailModel = gson.fromJson(result.toString(), RestaurentDetailModel.class);
                if (detailModel != null && detailModel.getResult() != null && detailModel.getResult().equalsIgnoreCase("true")) {
                    bindCompleteMealFromDetails(detailModel);
                } else {
                    hideCompleteMealSection();
                }
            } else if (callNo.equalsIgnoreCase("2")) {
                Gson gson = new Gson();
                RestResponse restResponse = gson.fromJson(result.toString(), RestResponse.class);
                try {
                    if (restResponse.getWallet() != null) {
                        sessionManager.setIntData(wallet, Integer.parseInt(restResponse.getWallet()));
                    }
                } catch (Exception e) {
                    Log.e("CartActivity", "Error parsing wallet: " + e.getMessage());
                }
                if (restResponse.getResult().equalsIgnoreCase("true")) {
                    myHelper.deleteCard();
                    // Train order flow ends here — drop the train context so future
                    // (non-train) orders don't accidentally inherit it.
                    sessionManager.clearTrainOrderContext();
                    // Show order success message
                    if (isScheduledOrder) {
                        Toast.makeText(this, "Your order schedule successful!", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "Order placed successfully!", Toast.LENGTH_SHORT).show();
                    }

                    // Fire local notification
                    String orderId = restResponse.getOrderId();
                    Intent notifIntent = new Intent(this, OrderTrackerActivity.class);
                    if (orderId != null && !orderId.isEmpty()) {
                        notifIntent.putExtra("oid", orderId);
                    }
                    notifIntent.putExtra("is_preorder", isScheduledOrder ? 1 : 0);
                    notifIntent.putExtra("is_scheduled", isScheduledOrder ? 1 : 0);
                    
                    if (isScheduledOrder) {
                        NotificationHelper.showOrderScheduledNotification(this, orderId, scheduledDate, scheduledTime, notifIntent);
                    } else {
                        NotificationHelper.showOrderPlacedNotification(this, orderId, notifIntent);
                    }

                    // Navigate to OrderTrackerActivity with order ID
                    if (orderId != null && !orderId.isEmpty()) {
                        Intent intent = new Intent(this, OrderTrackerActivity.class);
                        intent.putExtra("oid", orderId);
                        intent.putExtra("is_preorder", isScheduledOrder ? 1 : 0);
                        intent.putExtra("is_scheduled", isScheduledOrder ? 1 : 0);
                        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(intent);
                        finish();
                    } else {
                        // Fallback to home if no order ID
                        Intent intent = new Intent(this, HomeActivity.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(intent);
                        finish();
                    }
                } else {
                    String errorMsg = restResponse.getResponseMsg() != null ? restResponse.getResponseMsg() : "Order failed";
                    Toast.makeText(this, errorMsg, Toast.LENGTH_LONG).show();
                }
            } else if (callNo.equalsIgnoreCase("3")) {
                Gson gson = new Gson();
                Address address = gson.fromJson(result.toString(), Address.class);
                if (address.getResult().equalsIgnoreCase("true")) {
                    selectLocation(this, address.getAddressList());
                } else {
                    // No saved addresses — fall back to current GPS location
                    showCurrentLocationInCart();
                }
            } else if (callNo.equalsIgnoreCase("6")) {
                // Cashback redeem info response
                if (isCashbackRedeemed) {
                    // Already redeemed — clicking again removes it
                    removeCashbackRedemption();
                    return;
                }
                String resultFlag = result.has("Result") ? result.get("Result").getAsString() : "false";
                if (!"true".equalsIgnoreCase(resultFlag)) {
                    String msg = result.has("ResponseMsg") ? result.get("ResponseMsg").getAsString() : "No cashback available";
                    Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
                    return;
                }
                if (!result.has("cashback_data") || result.get("cashback_data").isJsonNull()) {
                    Toast.makeText(this, "No cashback data found", Toast.LENGTH_SHORT).show();
                    return;
                }
                JsonObject cashbackData = result.getAsJsonObject("cashback_data");
                double earned = getJsonDoubleFlexible(cashbackData, "total_cashback_earned", 0);
                if (earned <= 0) {
                    Toast.makeText(this, "No cashback earned yet", Toast.LENGTH_SHORT).show();
                    return;
                }
                showCashbackSheet(cashbackData);
            } else if (callNo.equalsIgnoreCase("7")) {
                // Silent cashback preview — just update subtitle text, no sheet
                String previewFlag = result.has("Result") ? result.get("Result").getAsString() : "false";
                if (!"true".equalsIgnoreCase(previewFlag)) return;
                if (!result.has("cashback_data") || result.get("cashback_data").isJsonNull()) return;
                JsonObject previewData = result.getAsJsonObject("cashback_data");
                double previewBalance = getJsonDoubleFlexible(previewData, "current_cashback_balance", 0);
                double previewPct = getJsonDoubleFlexible(previewData, "cashback_percentage", 0);
                if (previewBalance > 0) {
                    double redeemable = previewBalance * previewPct / 100.0;
                    String curr = sessionManager.getStringData(currency);
                    binding.txtCashbackStatus.setText(
                            curr + String.format(Locale.US, "%.2f", previewBalance)
                            + " available · Save " + curr + String.format(Locale.US, "%.2f", redeemable));
                }
            } else if (callNo.equalsIgnoreCase("4")) {
                // Membership check response
                    try {
                    Log.d("CartActivity", "Membership API Response: " + result.toString());
                    
                    if (result.has("ResponseCode") && result.get("ResponseCode").getAsString().equals("200")) {
                        hasMembership = getJsonBooleanFlexible(result, "has_membership", false);
                        
                        if (hasMembership && result.has("membership_details") && result.get("membership_details").isJsonObject()) {
                            JsonObject membershipDetails = result.getAsJsonObject("membership_details");
                            freeDelivery = getJsonBooleanFlexible(membershipDetails, "free_delivery", false);
                            minOrderAmount = getJsonDoubleFlexible(membershipDetails, "min_order_amount", 0);
                            membershipDiscountPercentage = getJsonDoubleFlexible(membershipDetails, "discount_percentage", 0);
                            maxMembershipDiscount = getJsonDoubleFlexible(membershipDetails, "max_discount", 0);
                            
                            Log.d("CartActivity", "Membership active - Free delivery: " + freeDelivery
                                    + ", Min order: " + minOrderAmount
                                    + ", Discount%: " + membershipDiscountPercentage
                                    + ", Max discount: " + maxMembershipDiscount);
                            
                            // Show Plus membership banner
                            binding.lvlPlusMembership.setVisibility(View.VISIBLE);
                            
                            // Build benefits text
                            StringBuilder benefits = new StringBuilder();
                            if (freeDelivery) {
                                benefits.append("Free delivery");
                            }
                            if (membershipDiscountPercentage > 0) {
                                if (benefits.length() > 0) benefits.append(" • ");
                                benefits.append("Extra ").append((int)membershipDiscountPercentage).append("% off");
                            }
                            if (benefits.length() > 0) {
                                binding.txtPlusBenefits.setText(benefits.toString());
                            }
                        } else {
                            hasMembership = false;
                            freeDelivery = false;
                            minOrderAmount = 0;
                            membershipDiscountPercentage = 0;
                            maxMembershipDiscount = 0;
                            Log.d("CartActivity", "No active membership found");
                            binding.lvlPlusMembership.setVisibility(View.GONE);
                        }
                    }
                    
                    // Update cart data to reflect membership benefits
                    if (cart != null) {
                        updateCartData();
                    }
                } catch (Exception e) {
                    Log.e("CartActivity", "Error parsing membership response: " + e.getMessage());
                    e.printStackTrace();
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            custPrograssbar.closePrograssBar();
        }
    }

    private void fetchCashbackInfo() {
        if (user == null || TextUtils.isEmpty(user.getId())) {
            Toast.makeText(this, "Please login to redeem cashback", Toast.LENGTH_SHORT).show();
            return;
        }
        if (TextUtils.isEmpty(rid)) {
            Toast.makeText(this, "Restaurant info not loaded yet", Toast.LENGTH_SHORT).show();
            return;
        }
        custPrograssbar.prograssCreate(this);
        try {
            JSONObject json = new JSONObject();
            json.put("user_id", user.getId());
            json.put("rest_id", rid);
            RequestBody body = RequestBody.create(MediaType.parse("application/json"), json.toString());
            Call<JsonObject> call = APIClient.getInterface().redeemCashback(body);
            GetResult getResult = new GetResult();
            getResult.setMyListener(this);
            getResult.callForLogin(call, "6");
        } catch (Exception e) {
            custPrograssbar.closePrograssBar();
            Log.e("CartActivity", "fetchCashbackInfo error: " + e.getMessage());
        }
    }

    private void fetchCashbackPreview() {
        if (user == null || TextUtils.isEmpty(user.getId()) || TextUtils.isEmpty(rid)) return;
        try {
            JSONObject json = new JSONObject();
            json.put("user_id", user.getId());
            json.put("rest_id", rid);
            RequestBody body = RequestBody.create(MediaType.parse("application/json"), json.toString());
            Call<JsonObject> call = APIClient.getInterface().redeemCashback(body);
            GetResult getResult = new GetResult();
            getResult.setMyListener(this);
            getResult.callForLogin(call, "7");
        } catch (Exception e) {
            Log.e("CartActivity", "fetchCashbackPreview error: " + e.getMessage());
        }
    }

    private void showCashbackSheet(JsonObject cashbackData) {
        double cashbackEarned = getJsonDoubleFlexible(cashbackData, "current_cashback_balance", 0);
        double cashbackPct    = getJsonDoubleFlexible(cashbackData, "cashback_percentage", 0);
        double redeemAmount   = cashbackEarned * cashbackPct / 100.0;

        String curr = sessionManager.getStringData(currency);

        BottomSheetDialog sheet = new BottomSheetDialog(this);
        View sheetView = getLayoutInflater().inflate(R.layout.layout_cashback_redeem_sheet, null);
        sheet.setContentView(sheetView);

        TextView txtEarned   = sheetView.findViewById(R.id.txt_cashback_earned);
        TextView txtFeeLabel = sheetView.findViewById(R.id.txt_fee_label);
        TextView txtFeeAmt   = sheetView.findViewById(R.id.txt_fee_amount);
        TextView txtNet      = sheetView.findViewById(R.id.txt_net_savings);
        TextView btnRedeem   = sheetView.findViewById(R.id.btn_redeem_now);
        TextView btnCancel   = sheetView.findViewById(R.id.btn_cancel_cashback);

        txtEarned.setText(curr + String.format(Locale.US, "%.2f", cashbackEarned));
        txtFeeLabel.setText("Redeemable (" + (int) cashbackPct + "%)");
        txtFeeAmt.setText(curr + String.format(Locale.US, "%.2f", redeemAmount));
        txtFeeAmt.setTextColor(android.graphics.Color.parseColor("#4CAF50"));
        txtNet.setText(curr + String.format(Locale.US, "%.2f", redeemAmount));

        btnRedeem.setOnClickListener(v -> {
            redeemedCashback = redeemAmount;
            isCashbackRedeemed = true;
            binding.txtCashbackStatus.setText(
                    (int) cashbackPct + "% redeemed · " + curr + String.format(Locale.US, "%.2f", redeemAmount) + " saved");
            binding.imgCashbackArrow.setImageResource(R.drawable.ic_cancel_coupon);
            updateCartData();
            sheet.dismiss();
        });

        btnCancel.setOnClickListener(v -> sheet.dismiss());
        sheet.show();
    }

    private void removeCashbackRedemption() {
        redeemedCashback = 0;
        isCashbackRedeemed = false;
        binding.txtCashbackStatus.setText("Tap to check & redeem your cashback");
        binding.imgCashbackArrow.setImageResource(R.drawable.ic_coupon_arrow);
        updateCartData();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (newAddress == 1) {
            newAddress = 0;
            myAddress = sessionManager.getAddress();
            forceDistanceRecalc = true;
            if (myAddress != null && myAddress.getType() != null) {
                binding.txtType.setText(myAddress.getType());
                binding.txtAddress.setText(myAddress.getHno() + "," + myAddress.getLandmark() + "," + myAddress.getAddress());
            } else {
                // No saved address — show user's current GPS location
                showCurrentLocationInCart();
                if (!sessionManager.getBooleanData(login)) {
                    binding.lvlNotlogin.setVisibility(View.VISIBLE);
                }
            }
            if (rid != null && !rid.isEmpty()) {
                getHome(rid);
                getCompleteMealData(rid);
            }
            applyTrainOrderUiIfActive();
        }
        if (cart != null) {
            updateCartData();
        }
        applyTrainOrderUiIfActive();
        scheduleFoodPopup();
        if (paymentsucsses == 1) { // Fixed typo
            paymentsucsses = 0;
            new AsyncTaskRunner().execute("0");
        }
    }

    @Override
    protected void onDestroy() {
        if (showFoodPopupRunnable != null) {
            popupHandler.removeCallbacks(showFoodPopupRunnable);
            showFoodPopupRunnable = null;
        }
        if (foodPopupDialog != null && foodPopupDialog.isShowing()) {
            foodPopupDialog.dismiss();
        }
        foodPopupDialog = null;
        super.onDestroy();
    }

    // ------------------- Train Order (Order Food on Train) helpers -------------------

    private boolean isTrainOrderActiveForThisCart() {
        if (sessionManager == null) return false;
        if (!sessionManager.getBooleanData(SessionManager.trainIsActive)) return false;
        String trainRid = sessionManager.getStringData(SessionManager.trainRestId);
        if (trainRid == null || trainRid.isEmpty()) return false;
        if (rid == null || rid.isEmpty()) return false;
        if (!trainRid.equals(rid)) {
            // User switched to a different restaurant — drop train context.
            sessionManager.clearTrainOrderContext();
            return false;
        }
        return true;
    }

    private void applyTrainOrderUiIfActive() {
        if (!isTrainOrderActiveForThisCart()) return;

        String stationName = sessionManager.getStringData(SessionManager.trainStation);
        String platform = sessionManager.getStringData(SessionManager.trainPlatform);
        String pnr = sessionManager.getStringData(SessionManager.trainPnr);
        String trainNum = sessionManager.getStringData(SessionManager.trainNumber);
        String trainNm = sessionManager.getStringData(SessionManager.trainName);
        String coach = sessionManager.getStringData(SessionManager.trainCoach);
        String seat = sessionManager.getStringData(SessionManager.trainSeat);

        binding.txtType.setText("🚂  Train Delivery");
        binding.txtType.setTextColor(Color.parseColor("#E23744"));

        StringBuilder addr = new StringBuilder();
        if (stationName != null && !stationName.isEmpty()) addr.append(stationName);
        if (platform != null && !platform.isEmpty()) {
            if (addr.length() > 0) addr.append(", ");
            addr.append("Platform ").append(platform);
        }
        if (trainNm != null && !trainNm.isEmpty()) {
            addr.append("\n").append(trainNm);
            if (trainNum != null && !trainNum.isEmpty()) addr.append(" (#").append(trainNum).append(")");
        }
        StringBuilder seatLine = new StringBuilder();
        if (pnr != null && !pnr.isEmpty()) seatLine.append("PNR ").append(pnr);
        if (coach != null && !coach.isEmpty()) {
            if (seatLine.length() > 0) seatLine.append(" · ");
            seatLine.append("Coach ").append(coach);
        }
        if (seat != null && !seat.isEmpty()) {
            if (seatLine.length() > 0) seatLine.append(" · ");
            seatLine.append("Seat ").append(seat);
        }
        if (seatLine.length() > 0) addr.append("\n").append(seatLine);
        binding.txtAddress.setText(addr.toString());
        binding.txtAddress.setMaxLines(4);

        // Hide address-change controls — destination is locked to the train seat.
        try { binding.txtChange.setVisibility(View.GONE); } catch (Exception ignored) {}
        try { binding.btnAddaddres.setVisibility(View.GONE); } catch (Exception ignored) {}
        try { binding.lvlNotlogin.setVisibility(View.GONE); } catch (Exception ignored) {}
    }

    private void addTrainFieldsToOrderBody(JSONObject jsonObject) throws JSONException {
        if (!isTrainOrderActiveForThisCart()) {
            jsonObject.put("is_train_order", false);
            return;
        }
        jsonObject.put("is_train_order", true);
        jsonObject.put("pnr_number", sessionManager.getStringData(SessionManager.trainPnr));
        jsonObject.put("train_number", sessionManager.getStringData(SessionManager.trainNumber));
        jsonObject.put("train_name", sessionManager.getStringData(SessionManager.trainName));
        jsonObject.put("train_coach", sessionManager.getStringData(SessionManager.trainCoach));
        jsonObject.put("train_seat_no", sessionManager.getStringData(SessionManager.trainSeat));
        jsonObject.put("platform_no", sessionManager.getStringData(SessionManager.trainPlatform));
        jsonObject.put("station_name", sessionManager.getStringData(SessionManager.trainStation));

        // Override delivery address + lat/long with the station's
        String station = sessionManager.getStringData(SessionManager.trainStation);
        String platform = sessionManager.getStringData(SessionManager.trainPlatform);
        String fullAddress = station != null ? station : "";
        if (platform != null && !platform.isEmpty()) {
            fullAddress = fullAddress + (fullAddress.isEmpty() ? "" : ", ") + "Platform " + platform;
        }
        jsonObject.put("full_address", fullAddress);
        String sLat = sessionManager.getStringData(SessionManager.trainStationLat);
        String sLng = sessionManager.getStringData(SessionManager.trainStationLng);
        if (sLat != null && !sLat.isEmpty()) jsonObject.put("lats", sLat);
        if (sLng != null && !sLng.isEmpty()) jsonObject.put("longs", sLng);
    }

    public class TipsAdp extends RecyclerView.Adapter<TipsAdp.MyViewHolder> {
        private final Context mContext;
        private final String[] tipEmojis = new String[]{"😀", "😊", "😋", "😍", "🤩", "🙂", "😎"};

        public class MyViewHolder extends RecyclerView.ViewHolder {
            private final ItemTipsBinding binding;

            public MyViewHolder(ItemTipsBinding binding) {
                super(binding.getRoot());
                this.binding = binding;
            }
        }

        public TipsAdp(Context mContext) {
            this.mContext = mContext;
        }

        @NonNull
        @Override
        public MyViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            ItemTipsBinding binding = ItemTipsBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
            return new MyViewHolder(binding);
        }

        @Override
        public void onBindViewHolder(@NonNull MyViewHolder holder, int position) {
            Tips item = tipsList.get(position);
            holder.binding.txtTitle.setText(getTipEmoji(position) + " " + item.getPrice());
            if (item.isSelect()) {
                holder.binding.txtTitle.setBackground(mContext.getDrawable(R.drawable.tip1));
                holder.binding.txtTitle.setTextColor(mContext.getResources().getColor(R.color.colorPrimary));
                holder.binding.txtTitle.setCompoundDrawablesWithIntrinsicBounds(null, null, mContext.getDrawable(R.drawable.ic_tip_close), null);
            } else {
                holder.binding.txtTitle.setBackground(mContext.getDrawable(R.drawable.tip0));
                holder.binding.txtTitle.setTextColor(mContext.getResources().getColor(R.color.black));
                holder.binding.txtTitle.setCompoundDrawablesWithIntrinsicBounds(null, null, null, null);
            }
            holder.binding.txtTitle.setOnClickListener(v -> {
                if (item.isSelect()) {
                    pposition = position;
                    item.setSelect(false);
                    tipsList.set(position, item);
                    notifyDataSetChanged();
                } else {
                    Tips tips = tipsList.get(pposition);
                    tips.setSelect(false);
                    tipsList.set(pposition, tips);
                    pposition = position;
                    item.setSelect(true);
                    tipsList.set(position, item);
                    notifyDataSetChanged();
                }
                updateCartData();
            });
        }

        @Override
        public int getItemCount() {
            return tipsList.size();
        }

        private String getTipEmoji(int position) {
            if (tipEmojis.length == 0) {
                return "";
            }
            int safeIndex = Math.abs(position) % tipEmojis.length;
            return tipEmojis[safeIndex];
        }
    }
    
    // Payment method persistence methods
    private void savePaymentMethod(String paymentId, String paymentName) {
        this.savedPaymentId = paymentId;
        this.savedPaymentName = paymentName;
        sessionManager.setStringData(SessionManager.savedPaymentId, paymentId);
        sessionManager.setStringData(SessionManager.savedPaymentName, paymentName);
        Log.d("CartActivity", "Saved payment method: " + paymentName + " (ID: " + paymentId + ")");
    }
    
    private void loadSavedPaymentMethod() {
        savedPaymentId = sessionManager.getStringData(SessionManager.savedPaymentId);
        savedPaymentName = sessionManager.getStringData(SessionManager.savedPaymentName);
        
        // Validate that the saved payment method still exists in the current payment list
        if (savedPaymentId != null && !savedPaymentId.isEmpty() && paymentList != null) {
            boolean paymentExists = false;
            for (PaymentItem item : paymentList) {
                if (item.getmId().equals(savedPaymentId)) {
                    paymentExists = true;
                    break;
                }
            }
            
            // Clear saved payment if it no longer exists
            if (!paymentExists) {
                Log.d("CartActivity", "Saved payment method no longer available, clearing");
                savedPaymentId = null;
                savedPaymentName = null;
                sessionManager.setStringData(SessionManager.savedPaymentId, "");
                sessionManager.setStringData(SessionManager.savedPaymentName, "");
            }
        }
        
        Log.d("CartActivity", "Loaded saved payment: " + savedPaymentName + " (ID: " + savedPaymentId + ")");
    }
    
    private void showSavedPaymentMethodUI() {
        BottomSheetDialog savedPaymentDialog = new BottomSheetDialog(this);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_saved_payment, null);
        
        android.widget.TextView txtPaymentName = dialogView.findViewById(R.id.txt_payment_name);
        android.widget.TextView btnProceed = dialogView.findViewById(R.id.btn_proceed_payment);
        android.widget.TextView btnChange = dialogView.findViewById(R.id.btn_change_payment);
        
        txtPaymentName.setText(savedPaymentName != null ? savedPaymentName : "Selected Payment Method");
        
        btnProceed.setOnClickListener(v -> {
            savedPaymentDialog.dismiss();
            // Use the saved payment method
            paymentId = savedPaymentId;
            
            // Find the payment item and show confirmation dialog
            PaymentItem selectedPayment = null;
            for (PaymentItem item : paymentList) {
                if (item.getmId().equals(savedPaymentId)) {
                    selectedPayment = item;
                    break;
                }
            }
            
            if (selectedPayment != null) {
                // Show confirmation dialog instead of directly processing
                showPaymentConfirmationDialog(selectedPayment);
            } else {
                Toast.makeText(this, "Payment method not available", Toast.LENGTH_SHORT).show();
                bottomPaymentList();
            }
        });
        
        btnChange.setOnClickListener(v -> {
            savedPaymentDialog.dismiss();
            bottomPaymentList();
        });
        
        savedPaymentDialog.setContentView(dialogView);
        savedPaymentDialog.show();
    }
    
    private void processSavedPayment(PaymentItem paymentItem) {
        String paymentTitle = paymentItem.getmTitle();
        Log.d("CartActivity", "Processing saved payment: " + paymentTitle + ", ID: " + paymentItem.getmId());

        // Razorpay discount only applies when the order is actually paid via Razorpay.
        isRazorpayOfferApplicable = paymentTitle.equalsIgnoreCase("Razorpay")
                || paymentTitle.equalsIgnoreCase("GPay")
                || paymentTitle.equalsIgnoreCase("Google Pay");

        try {
            // Check for COD variations
            if (paymentTitle.toLowerCase().contains("cash") || paymentTitle.toLowerCase().contains("cod")) {
                tragectionID = "";
                new AsyncTaskRunner().execute("0");
            } else if (paymentTitle.equalsIgnoreCase("Razorpay") || paymentTitle.equalsIgnoreCase("GPay") || paymentTitle.equalsIgnoreCase("Google Pay")) {
                createRazorpayOrderAndLaunch(paymentItem);
            } else if (paymentTitle.equals("Paypal")) {
                startActivity(new Intent(this, PaypalActivity.class)
                        .putExtra("amount", total)
                        .putExtra("detail", paymentItem));
            } else if (paymentTitle.equals("Stripe")) {
                startActivity(new Intent(this, StripPaymentActivity.class)
                        .putExtra("amount", total)
                        .putExtra("detail", paymentItem));
            } else if (paymentTitle.equals("FlutterWave")) {
                startActivity(new Intent(this, FlutterwaveActivity.class)
                        .putExtra("amount", total));
            } else if (paymentTitle.equals("Paytm")) {
                startActivity(new Intent(this, PaytmActivity.class)
                        .putExtra("amount", total));
            } else if (paymentTitle.equals("SenangPay")) {
                startActivity(new Intent(this, SenangpayActivity.class)
                        .putExtra("amount", total)
                        .putExtra("detail", paymentItem));
            } else {
                Log.w("CartActivity", "Unknown payment method: " + paymentTitle);
                Toast.makeText(this, "Payment method not supported", Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Error processing payment", Toast.LENGTH_SHORT).show();
        }
    }

    public class AdapterAddress extends RecyclerView.Adapter<AdapterAddress.AddressHolder> {
        private final Context context;
        private final List<MyAddress> listItems;

        public AdapterAddress(Context context, List<MyAddress> listItems) {
            this.context = context;
            this.listItems = listItems;
        }

        @NonNull
        @Override
        public AddressHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            AddresssItem1Binding binding = AddresssItem1Binding.inflate(LayoutInflater.from(context), parent, false);
            return new AddressHolder(binding);
        }

        @Override
        public void onBindViewHolder(@NonNull AddressHolder holder, int position) {
            MyAddress address = listItems.get(position);
            holder.binding.txtType.setText(address.getType());
            holder.binding.txtFulladdress.setText(address.getHno() + "," + address.getLandmark() + "," + address.getAddress());
            Glide.with(context).load(APIClient.baseUrl + "/" + address.getAddressImage()).into(holder.binding.imgBanner);
            holder.binding.lvlHome.setOnClickListener(v -> {
                sessionManager.setAddress(address);
                if (mBottomSheetDialog != null) {
                    mBottomSheetDialog.cancel();
                }
                recreate();
            });
        }

        @Override
        public int getItemCount() {
            return listItems.size();
        }

        public class AddressHolder extends RecyclerView.ViewHolder {
            private final AddresssItem1Binding binding;

            public AddressHolder(AddresssItem1Binding binding) {
                super(binding.getRoot());
                this.binding = binding;
            }
        }
    }

    private class CompleteMealAdapter extends RecyclerView.Adapter<CompleteMealAdapter.CompleteMealViewHolder> {
        private final List<MenuitemDataItem> items;

        CompleteMealAdapter(List<MenuitemDataItem> items) {
            this.items = items;
        }

        @NonNull
        @Override
        public CompleteMealViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_order_tracker_product, parent, false);
            return new CompleteMealViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull CompleteMealViewHolder holder, int position) {
            MenuitemDataItem item = items.get(position);
            updateMealItemRestaurantMeta(item);

            holder.txtProductName.setText(item.getTitle() != null ? item.getTitle() : "Item");
            holder.txtProductPrice.setText(sessionManager.getStringData(SessionManager.currency) + (int) item.getPrice());

            String subTitle = item.getCdesc() != null ? item.getCdesc().trim() : "";
            holder.txtProductUnit.setText(subTitle.isEmpty() ? "Recommended" : (subTitle.length() > 16 ? subTitle.substring(0, 16) + "..." : subTitle));

            String imagePath = item.getItemImg() != null ? item.getItemImg().trim() : "";
            if (!imagePath.isEmpty()) {
                String fullUrl = imagePath.startsWith("http") ? imagePath : APIClient.baseUrl + "/" + imagePath;
                Glide.with(CartActivity.this)
                        .load(fullUrl)
                        .placeholder(R.drawable.food_icon)
                        .error(R.drawable.food_icon)
                        .into(holder.imgProduct);
            } else {
                holder.imgProduct.setImageResource(R.drawable.food_icon);
            }

            holder.imgProductType.setImageResource(item.getIsVeg() == 0 ? R.drawable.ic_nonveg : R.drawable.ic_veg);

            holder.btnPlus.setOnClickListener(v ->
                    Product.bottonProductDetails(CartActivity.this, item, CartActivity.this::updateCount)
            );
        }

        @Override
        public int getItemCount() {
            return items != null ? items.size() : 0;
        }

        class CompleteMealViewHolder extends RecyclerView.ViewHolder {
            ImageView imgProduct;
            ImageView imgProductType;
            TextView btnPlus;
            TextView txtProductUnit;
            TextView txtProductName;
            TextView txtProductPrice;

            CompleteMealViewHolder(@NonNull View itemView) {
                super(itemView);
                imgProduct = itemView.findViewById(R.id.img_product);
                imgProductType = itemView.findViewById(R.id.img_product_type);
                btnPlus = itemView.findViewById(R.id.txt_plus);
                txtProductUnit = itemView.findViewById(R.id.txt_product_unit);
                txtProductName = itemView.findViewById(R.id.txt_product_name);
                txtProductPrice = itemView.findViewById(R.id.txt_product_price);
            }
        }
    }
}
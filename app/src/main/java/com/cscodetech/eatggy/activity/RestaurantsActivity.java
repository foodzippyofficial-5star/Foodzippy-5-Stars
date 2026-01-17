package com.cscodetech.eatggy.activity;

import static com.cscodetech.eatggy.utiles.SessionManager.restid;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.ScaleAnimation;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ListPopupWindow;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.bumptech.glide.Glide;
import com.cscodetech.eatggy.R;
import com.cscodetech.eatggy.adepter.CouponAdp;
import com.cscodetech.eatggy.adepter.ProductMainAdapter;
import com.cscodetech.eatggy.adepter.ReviewAdp;
import com.cscodetech.eatggy.databinding.ActivityRestorentBinding;
import com.cscodetech.eatggy.model.CouponItem;
import com.cscodetech.eatggy.model.MenuitemDataItem;
import com.cscodetech.eatggy.model.MyAddress;
import com.cscodetech.eatggy.model.RestResponse;
import com.cscodetech.eatggy.model.Restorent;
import com.cscodetech.eatggy.model.RestuarantDataItem;
import com.cscodetech.eatggy.model.User;
import com.cscodetech.eatggy.retrofit.APIClient;
import com.cscodetech.eatggy.retrofit.GetResult;
import com.cscodetech.eatggy.utiles.CustPrograssbar;
import com.cscodetech.eatggy.utiles.MyHelper;
import com.cscodetech.eatggy.utiles.SessionManager;
import com.google.android.material.appbar.AppBarLayout;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import android.widget.ImageView;

import org.json.JSONObject;

import java.util.List;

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
    Restorent restorent;
    BottomSheetDialog mBottomSheetDialog;
    BottomSheetDialog offerBottomSheet;
    int counter = 0;
    int progressCount = 0;

    public static RestaurantsActivity getInstance() {
        return activity;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRestorentBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        myHelper = new MyHelper(this);
        custPrograssbar = new CustPrograssbar();
        sessionManager = new SessionManager(this);
        user = sessionManager.getUserDetails("");
        myAddress = sessionManager.getAddress();
        activity = this;

        rID = getIntent().getStringExtra("rid");
        sessionManager.setStringData(restid, rID);

        binding.recyclerProductMain.setLayoutManager(new LinearLayoutManager(this));
        binding.recyclerProductMain.setItemAnimator(new DefaultItemAnimator());

        binding.recyclerReview.setLayoutManager(new LinearLayoutManager(this));
        binding.recyclerReview.setItemAnimator(new DefaultItemAnimator());

        binding.recyclerCoupon.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        binding.recyclerCoupon.setItemAnimator(new DefaultItemAnimator());

        getRestorent(rID);

        update();

        binding.txtViewcart.setOnClickListener(v -> startActivity(new Intent(this, CartActivity.class)));
        binding.imgSearch.setOnClickListener(v ->  startActivity(new Intent(RestaurantsActivity.this, SearchProductActivity.class).putExtra("rid", rID)));
        binding.imgBack.setOnClickListener(v -> finish());
        binding.txtMenu.setOnClickListener(v -> setPopUpWindow(binding.txtMenu));
        binding.lvlMenu.setOnClickListener(v -> setPopUpWindow(binding.txtMenu));
        binding.imgFavrit.setOnClickListener(v -> toggleFavorite());

        // Auto-show offer bottom sheet after a short delay
        new Handler().postDelayed(this::showOfferBottomSheet, 500);

        binding.imgCall.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(Intent.ACTION_CALL);
                intent.setData(Uri.parse("tel:" + restorent.getResultData().getRestuarantData().get(0).getMobile()));
                startActivity(intent);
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
        binding.txtVegnon.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (swichveg == 1) {
                    swichveg = 0;
                    binding.txtVegnon.setCompoundDrawablesWithIntrinsicBounds(getDrawable(R.drawable.ic_toggle_inactive_veg), null, null, null);
                } else {
                    swichveg = 1;
                    binding.txtVegnon.setCompoundDrawablesWithIntrinsicBounds(getDrawable(R.drawable.ic_toggle_active_veg), null, null, null);
                }
                getRestorent(getIntent().getExtras().getString("rid"));
            }
        });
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
        // Show GIF loader
        try {
            if (binding.shimmerRestorent != null) {
                binding.shimmerRestorent.setVisibility(View.VISIBLE);
                binding.lvlMenu.setVisibility(View.GONE); // Hide menu button
                // Load animated GIF using Glide
                Glide.with(this)
                    .asGif()
                    .load(R.drawable.comp_1)
                    .into(binding.imgLoaderGif);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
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
            // используем созданные, но не используемые view
            lInflater = getLayoutInflater();
            View view = lInflater.inflate(R.layout.item_menu, null);

            ((TextView) view.findViewById(R.id.shoe_select_text)).setText("" + restorent.getResultData().getProductData().get(position).getTitle());

            ((TextView) view.findViewById(R.id.size)).setText("" + restorent.getResultData().getProductData().get(position).getMenuitemData().size());


            return view;
        }


        @Override
        public long getItemId(int position) {

            return restorent.getResultData().getProductData().size();
        }

        @Override
        public boolean hasStableIds() {
            return true;
        }

        @Override
        public int getCount() {
            return restorent.getResultData().getProductData().size();
        }

    }


    public void update() {
        List<MenuitemDataItem> itemList = myHelper.getCData();
        if (itemList.size() == 0) {
            binding.lvlViewcart.setVisibility(View.GONE);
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
    public void callback(JsonObject result, String callNo) {
        try {
            if (callNo.equalsIgnoreCase("1")) {
                // Hide GIF loader
                try {
                    if (binding.shimmerRestorent != null) {
                        binding.shimmerRestorent.setVisibility(View.GONE);
                        binding.lvlMenu.setVisibility(View.VISIBLE); // Show menu button
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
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
                    productMainAdapter = new ProductMainAdapter(this, restorent.getResultData().getProductData(), restuarantDataItem.getRestIsopen());
                    binding.recyclerProductMain.setAdapter(productMainAdapter);

                    binding.txtOffer.setText(getString(R.string.offers) + "(" + restorent.getResultData().getCoupon().size() + ")");

                    if (restorent.getResultData().getReviewData().size() != 0) {
                        binding.imgNotfound.setVisibility(View.GONE);
                        binding.recyclerReview.setVisibility(View.VISIBLE);
                    } else {
                        binding.imgNotfound.setVisibility(View.VISIBLE);
                        binding.recyclerReview.setVisibility(View.GONE);
                    }
                    binding.recyclerReview.setAdapter(new ReviewAdp(restorent.getResultData().getReviewData()));

                    if (restuarantDataItem.getIsfavourite() == 0) {
                        binding.imgFavrit.setImageResource(R.drawable.ic_favorite_profile);
                    } else {
                        binding.imgFavrit.setImageResource(R.drawable.ic_favorite);
                    }

                    if (restuarantDataItem.getRestIsopen() == 0) {
                        binding.txtTime.setText(R.string.close);
                        binding.txtTime.setTextColor(getResources().getColor(R.color.red));
                        binding.txtDtimesss.setText(R.string.atthemoment);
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
        // Clean up bottom sheet
        if (offerBottomSheet != null && offerBottomSheet.isShowing()) {
            offerBottomSheet.dismiss();
        }
    }
}

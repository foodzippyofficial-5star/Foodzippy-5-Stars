package com.cscodetech.foodzippy.utiles;

import static com.cscodetech.foodzippy.utiles.SessionManager.coupon;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.core.content.res.ResourcesCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.activity.CartActivity;
import com.cscodetech.foodzippy.activity.HomeActivity;
import com.cscodetech.foodzippy.activity.RestaurantsActivity;
import com.cscodetech.foodzippy.model.AddonItem;
import com.cscodetech.foodzippy.model.Addondata;
import com.cscodetech.foodzippy.model.AddonsubItem;
import com.cscodetech.foodzippy.model.Addonsubdata;
import com.cscodetech.foodzippy.model.MenuitemDataItem;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.google.android.material.bottomsheet.BottomSheetDialog;

import java.util.List;

public class Product {

    public interface OnItemAddedCallback {
        void onItemAdded();
    }

    public static void bottonProductDetails(Context context, MenuitemDataItem dataItem) {
        bottonProductDetails(context, dataItem, null);
    }

    public static void bottonProductDetails(Context context, MenuitemDataItem dataItem, OnItemAddedCallback callback) {
        SessionManager sessionManager = new SessionManager(context);

        Activity activity = (Activity) context;
        BottomSheetDialog mBottomSheetDialog = new BottomSheetDialog(activity);
        View rootView = activity.getLayoutInflater().inflate(R.layout.product_layout, null);
        mBottomSheetDialog.setContentView(rootView);

        ImageView imageView = rootView.findViewById(R.id.imageView);
        ImageView imgTypevag = rootView.findViewById(R.id.img_typevag);
        TextView txtPrize = rootView.findViewById(R.id.txt_prize);
        TextView txtFinalPrice = rootView.findViewById(R.id.txt_final_price);
        TextView txtTitle = rootView.findViewById(R.id.txt_title);
        TextView txtDesc = rootView.findViewById(R.id.txt_desc);
        LinearLayout lvlCart = rootView.findViewById(R.id.lvl_cart);
        TextView txtCustamize = rootView.findViewById(R.id.txt_custamize);
        LinearLayout lvlViewCartBottomsheet = rootView.findViewById(R.id.lvl_view_cart_bottomsheet);
        TextView txtItemBottomsheet = rootView.findViewById(R.id.txt_item_bottomsheet);
        TextView txtTotalBottomsheet = rootView.findViewById(R.id.txt_total_bottomsheet);
        TextView txtViewCartBottomsheet = rootView.findViewById(R.id.txt_view_cart_bottomsheet);

        Glide.with(context).load(APIClient.baseUrl + "/" + dataItem.getItemImg()).thumbnail(Glide.with(context).load(R.drawable.animationbg)).into(imageView);

        // Bind price with discount support
        String currencySymbol = sessionManager.getStringData(SessionManager.currency);
        double basePrice = dataItem.getPrice();

        double finalPriceVal = 0;
        try { finalPriceVal = Double.parseDouble(dataItem.getFinalPrice()); } catch (Exception ignored) {}

        // Use explicit original_price if available, otherwise use base price
        double originalPriceVal = basePrice;
        try {
            String rawOrig = dataItem.getOriginalPrice();
            if (rawOrig != null && !rawOrig.trim().isEmpty()) {
                originalPriceVal = Double.parseDouble(rawOrig.trim());
            }
        } catch (Exception ignored) {}

        boolean hasDiscount = finalPriceVal > 0 && finalPriceVal < originalPriceVal;
        if (hasDiscount) {
            txtPrize.setText(currencySymbol + String.format(java.util.Locale.getDefault(), "%.0f", originalPriceVal));
            txtPrize.setPaintFlags(txtPrize.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            txtFinalPrice.setVisibility(View.VISIBLE);
            txtFinalPrice.setText(currencySymbol + String.format(java.util.Locale.getDefault(), "%.0f", finalPriceVal));
        } else {
            txtPrize.setPaintFlags(txtPrize.getPaintFlags() & (~Paint.STRIKE_THRU_TEXT_FLAG));
            txtPrize.setText(currencySymbol + String.format(java.util.Locale.getDefault(), "%.0f", basePrice));
            txtFinalPrice.setVisibility(View.GONE);
        }

        txtDesc.setText(dataItem.getCdesc());
        txtTitle.setText(dataItem.getTitle());

        if (dataItem.getIsCustomize() == 1) {
            txtCustamize.setVisibility(View.VISIBLE);
        } else {
            txtCustamize.setVisibility(View.GONE);
        }
        if (dataItem.getIsVeg() == 0) {
            imgTypevag.setImageDrawable(context.getResources().getDrawable(R.drawable.ic_nonveg));
        } else if (dataItem.getIsVeg() == 1) {

            imgTypevag.setImageDrawable(context.getResources().getDrawable(R.drawable.ic_veg));

        } else if (dataItem.getIsVeg() == 2) {
            imgTypevag.setImageDrawable(context.getResources().getDrawable(R.drawable.ic_egg));
        }
        
        // Handle bottom sheet dismiss to trigger callback
        mBottomSheetDialog.setOnDismissListener(dialog -> {
            if (callback != null) {
                callback.onItemAdded();
            }
        });

        Runnable refreshViewCart = () -> updateBottomSheetViewCart(
                context,
                mBottomSheetDialog,
                lvlViewCartBottomsheet,
                txtItemBottomsheet,
                txtTotalBottomsheet,
                txtViewCartBottomsheet
        );
        refreshViewCart.run();
        
        lvlCart.setOnClickListener(v -> mBottomSheetDialog.cancel());
        mBottomSheetDialog.show();
        setJoinPlayrList(lvlCart, dataItem, activity, refreshViewCart);

    }


    public static void setJoinPlayrList(LinearLayout lnrView, MenuitemDataItem dataItem, Context mContext) {
        setJoinPlayrList(lnrView, dataItem, mContext, null);
    }

    private static void setJoinPlayrList(LinearLayout lnrView, MenuitemDataItem dataItem, Context mContext, Runnable refreshViewCart) {
        lnrView.removeAllViews();
        SessionManager sessionManager = new SessionManager(mContext);

        MyHelper helper = new MyHelper(mContext);
        final int[] count = {0};
        LayoutInflater inflater = LayoutInflater.from(mContext);
        View view = inflater.inflate(R.layout.custome_cartadd, null);
        TextView txtcount = view.findViewById(R.id.txtcount);

        LinearLayout lvlAddremove = view.findViewById(R.id.lvl_addremove);
        LinearLayout lvlAddcart = view.findViewById(R.id.lvl_addcart);
        LinearLayout imgMins = view.findViewById(R.id.img_mins);
        LinearLayout imgPlus = view.findViewById(R.id.img_plus);
        if (dataItem.getRid() == null) {
            dataItem.setRid(sessionManager.getStringData(SessionManager.restid));
        }
        int qrt = helper.getCard(dataItem.getId());
        if (qrt >= 0) {
            count[0] = qrt;
            txtcount.setText("" + count[0]);
            lvlAddremove.setVisibility(View.VISIBLE);
            lvlAddcart.setVisibility(View.GONE);
        } else {
            lvlAddremove.setVisibility(View.GONE);
            lvlAddcart.setVisibility(View.VISIBLE);
        }

        imgMins.setOnClickListener(v -> {
            count[0] = Integer.parseInt(txtcount.getText().toString());
            count[0] = count[0] - 1;
            txtcount.setText("" + count[0]);
            sessionManager.setIntData(coupon, 0);
            if (count[0] <= 0) {
                txtcount.setText("" + count[0]);
                lvlAddremove.setVisibility(View.GONE);
                lvlAddcart.setVisibility(View.VISIBLE);
                helper.deleteRData(dataItem.getId());
                if (CartActivity.getInstance() != null)
                    CartActivity.getInstance().updateCount();

            } else {
                txtcount.setVisibility(View.VISIBLE);
                txtcount.setText("" + count[0]);
                dataItem.setQty(count[0]);
                helper.insertData(dataItem);
            }


            if (RestaurantsActivity.getInstance() != null) {
                RestaurantsActivity.getInstance().update();
                RestaurantsActivity.getInstance().adepterUpdate();
            }
            if (CartActivity.getInstance() != null)
                CartActivity.getInstance().updateCount();
            
            // Update HomeFragment cart button
            try {
                Class<?> homeFragmentClass = Class.forName("com.cscodetech.foodzippy.fragment.HomeFragment");
                Object homeFragment = homeFragmentClass.getMethod("getInstance").invoke(null);
                if (homeFragment != null) {
                    homeFragmentClass.getMethod("update").invoke(homeFragment);
                }
            } catch (Exception e) {
                // HomeFragment not available
            }
            
            // Update FlashFragment cart button
            try {
                Class<?> flashFragmentClass = Class.forName("com.cscodetech.foodzippy.fragment.FlashFragment");
                Object flashFragment = flashFragmentClass.getMethod("getInstance").invoke(null);
                if (flashFragment != null) {
                    flashFragmentClass.getMethod("update").invoke(flashFragment);
                }
            } catch (Exception e) {
                // FlashFragment not available
            }
            
            // Update HighProteinFragment cart button
            try {
                Class<?> highProteinFragmentClass = Class.forName("com.cscodetech.foodzippy.fragment.HighProteinFragment");
                Object highProteinFragment = highProteinFragmentClass.getMethod("getInstance").invoke(null);
                if (highProteinFragment != null) {
                    highProteinFragmentClass.getMethod("update").invoke(highProteinFragment);
                }
            } catch (Exception e) {
                // HighProteinFragment not available
            }

            runCartUpdater(refreshViewCart);

        });
        imgPlus.setOnClickListener(v -> {
            if (dataItem.getIsCustomize() == 1 && dataItem.getAddondata() != null) {
                bottonRepeat(mContext, dataItem, lnrView, refreshViewCart);
            } else {
                // Normal item - increase quantity
                count[0] = Integer.parseInt(txtcount.getText().toString());
                count[0] = count[0] + 1;
                txtcount.setText("" + count[0]);
                dataItem.setQty(count[0]);
                helper.updateData(dataItem.getId(), count[0]);
                
                if (RestaurantsActivity.getInstance() != null) {
                    RestaurantsActivity.getInstance().update();
                    RestaurantsActivity.getInstance().adepterUpdate();
                }
                if (CartActivity.getInstance() != null)
                    CartActivity.getInstance().updateCount();
                
                // Update HomeFragment cart button
                try {
                    Class<?> homeFragmentClass = Class.forName("com.cscodetech.foodzippy.fragment.HomeFragment");
                    Object homeFragment = homeFragmentClass.getMethod("getInstance").invoke(null);
                    if (homeFragment != null) {
                        homeFragmentClass.getMethod("update").invoke(homeFragment);
                    }
                } catch (Exception e) {
                    // HomeFragment not available
                }
                
                // Update FlashFragment cart button
                try {
                    Class<?> flashFragmentClass = Class.forName("com.cscodetech.foodzippy.fragment.FlashFragment");
                    Object flashFragment = flashFragmentClass.getMethod("getInstance").invoke(null);
                    if (flashFragment != null) {
                        flashFragmentClass.getMethod("update").invoke(flashFragment);
                    }
                } catch (Exception e) {
                    // FlashFragment not available
                }
                
                // Update HighProteinFragment cart button
                try {
                    Class<?> highProteinFragmentClass = Class.forName("com.cscodetech.foodzippy.fragment.HighProteinFragment");
                    Object highProteinFragment = highProteinFragmentClass.getMethod("getInstance").invoke(null);
                    if (highProteinFragment != null) {
                        highProteinFragmentClass.getMethod("update").invoke(highProteinFragment);
                    }
                } catch (Exception e) {
                    // HighProteinFragment not available
                }

                runCartUpdater(refreshViewCart);
            }
        });
        lvlAddcart.setOnClickListener(v -> {

            if (dataItem.getIsCustomize() == 1) {
                count[0] = Integer.parseInt(txtcount.getText().toString());
                count[0] = count[0] + 1;
             
                txtcount.setText("" + count[0]);
                MyHelper myHelper = new MyHelper(mContext);
                int isV = myHelper.isStore(dataItem.getRid());
                if (isV != 0 && isV != Integer.parseInt(dataItem.getRid())) {
                    AlertDialog myQuittingDialogBox = new AlertDialog.Builder(mContext)
                            // set message, title, and icon
                            .setTitle("Items already in cart")
                            .setMessage("Your cart contains items from other restaurant. Would you like to reset your cart for adding items from this restaurant?")

                            .setPositiveButton("Yes", (dialog, whichButton) -> {
                                //your deleting code
                                dialog.dismiss();
                                helper.deleteCard();
                                HomeActivity.getInstance().cartCounter();
                                runCartUpdater(refreshViewCart);
                            })
                            .setNegativeButton("No", (dialog, which) -> dialog.dismiss())
                            .create();

                    myQuittingDialogBox.show();


                } else {
                    bottonCustamazlist(mContext, dataItem, lnrView, refreshViewCart);
                }

            } else {
                count[0] = Integer.parseInt(txtcount.getText().toString());
                count[0] = count[0] + 1;
                txtcount.setText("" + count[0]);

                dataItem.setQty(count[0]);
                dataItem.setAddonID("0");
                if (helper.insertData(dataItem)) {
                    txtcount.setText("" + count[0]);
                    lvlAddcart.setVisibility(View.GONE);
                    lvlAddremove.setVisibility(View.VISIBLE);
                }
            }
            if (RestaurantsActivity.getInstance() != null) {
                RestaurantsActivity.getInstance().update();
                RestaurantsActivity.getInstance().adepterUpdate();
            }
            
            // Update HomeFragment cart button
            try {
                Class<?> homeFragmentClass = Class.forName("com.cscodetech.foodzippy.fragment.HomeFragment");
                Object homeFragment = homeFragmentClass.getMethod("getInstance").invoke(null);
                if (homeFragment != null) {
                    homeFragmentClass.getMethod("update").invoke(homeFragment);
                }
            } catch (Exception e) {
                // HomeFragment not available
            }
            
            // Update FlashFragment cart button
            try {
                Class<?> flashFragmentClass = Class.forName("com.cscodetech.foodzippy.fragment.FlashFragment");
                Object flashFragment = flashFragmentClass.getMethod("getInstance").invoke(null);
                if (flashFragment != null) {
                    flashFragmentClass.getMethod("update").invoke(flashFragment);
                }
            } catch (Exception e) {
                // FlashFragment not available
            }
            
            // Update HighProteinFragment cart button
            try {
                Class<?> highProteinFragmentClass = Class.forName("com.cscodetech.foodzippy.fragment.HighProteinFragment");
                Object highProteinFragment = highProteinFragmentClass.getMethod("getInstance").invoke(null);
                if (highProteinFragment != null) {
                    highProteinFragmentClass.getMethod("update").invoke(highProteinFragment);
                }
            } catch (Exception e) {
                // HighProteinFragment not available
            }

            runCartUpdater(refreshViewCart);

        });
        lnrView.addView(view);
        runCartUpdater(refreshViewCart);
    }

    private static void runCartUpdater(Runnable refreshViewCart) {
        if (refreshViewCart != null) {
            refreshViewCart.run();
        }
    }

    private static void updateBottomSheetViewCart(
            Context context,
            BottomSheetDialog bottomSheetDialog,
            LinearLayout lvlViewCartBottomsheet,
            TextView txtItemBottomsheet,
            TextView txtTotalBottomsheet,
            TextView txtViewCartBottomsheet
    ) {
        if (context == null || lvlViewCartBottomsheet == null) {
            return;
        }

        MyHelper helper = new MyHelper(context);
        List<MenuitemDataItem> itemList = helper.getCData();
        if (itemList == null || itemList.isEmpty()) {
            lvlViewCartBottomsheet.setVisibility(View.GONE);
            return;
        }

        double total = 0;
        int totalItems = 0;
        for (MenuitemDataItem item : itemList) {
            if (item == null || item.getQty() <= 0) {
                continue;
            }

            double addonPrice = 0;
            String addonRaw = item.getAddonPrice();
            if (addonRaw != null && !addonRaw.trim().isEmpty() && !"null".equalsIgnoreCase(addonRaw.trim())) {
                String[] prices = addonRaw.split(",");
                for (String price : prices) {
                    if (price == null || price.trim().isEmpty()) {
                        continue;
                    }
                    try {
                        addonPrice += Double.parseDouble(price.trim());
                    } catch (Exception ignored) {
                    }
                }
            }

            total += (item.getPrice() + addonPrice) * item.getQty();
            totalItems += item.getQty();
        }

        if (totalItems <= 0) {
            lvlViewCartBottomsheet.setVisibility(View.GONE);
            return;
        }

        SessionManager sessionManager = new SessionManager(context);
        String currencySymbol = sessionManager.getStringData(SessionManager.currency);
        if (currencySymbol == null) {
            currencySymbol = "";
        }

        if (txtItemBottomsheet != null) {
            txtItemBottomsheet.setText(totalItems + " " + (totalItems == 1 ? "item" : "items"));
        }
        if (txtTotalBottomsheet != null) {
            txtTotalBottomsheet.setText(currencySymbol + String.format(java.util.Locale.getDefault(), "%.0f", total));
        }

        View.OnClickListener openCartClick = v -> {
            Intent intent = new Intent(context, CartActivity.class);
            if (context instanceof Activity) {
                int isPreorder = ((Activity) context).getIntent().getIntExtra("is_preorder", 0);
                intent.putExtra("is_preorder", isPreorder);
            } else {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            }

            context.startActivity(intent);
            if (bottomSheetDialog != null && bottomSheetDialog.isShowing()) {
                bottomSheetDialog.dismiss();
            }
        };

        lvlViewCartBottomsheet.setOnClickListener(openCartClick);
        if (txtViewCartBottomsheet != null) {
            txtViewCartBottomsheet.setOnClickListener(openCartClick);
        }
        lvlViewCartBottomsheet.setVisibility(View.VISIBLE);
    }

    public static void bottonRepeat(Context context, MenuitemDataItem dataItem, LinearLayout lvlCart) {
        bottonRepeat(context, dataItem, lvlCart, null);
    }

    private static void bottonRepeat(Context context, MenuitemDataItem dataItem, LinearLayout lvlCart, Runnable refreshViewCart) {
        Activity activity = (Activity) context;
        BottomSheetDialog mBottomSheetDialog = new BottomSheetDialog(activity);
        View sheetView = activity.getLayoutInflater().inflate(R.layout.custmizanable_repeat, null);
        mBottomSheetDialog.setContentView(sheetView);
        TextView txtTitle = sheetView.findViewById(R.id.txt_title);
        TextView txtRepeat = sheetView.findViewById(R.id.txt_repeat);
        TextView txtChoose = sheetView.findViewById(R.id.txt_choose);

        txtTitle.setText("" + dataItem.getTitle());
        txtChoose.setOnClickListener(v -> {
            bottonCustamazlist(context, dataItem, lvlCart, refreshViewCart);
            mBottomSheetDialog.cancel();

        });

        txtRepeat.setOnClickListener(v -> {
            MyHelper myHelper = new MyHelper(context);
            
            // Get the last added quantity for this item and increment it
            int currentQty = myHelper.getCard(dataItem.getId());
            if (currentQty > 0) {
                // Item exists, increment quantity
                myHelper.updateData(dataItem.getId(), currentQty + 1);
            } else {
                // Item doesn't exist, add with quantity 1
                dataItem.setQty(1);
                myHelper.insertData(dataItem);
            }
            
            // Show success message
            android.widget.Toast.makeText(context, "Item added to cart", android.widget.Toast.LENGTH_SHORT).show();
            
            // Update UI
            if (RestaurantsActivity.getInstance() != null) {
                RestaurantsActivity.getInstance().update();
                RestaurantsActivity.getInstance().adepterUpdate();
            }
            
            if (CartActivity.getInstance() != null) {
                CartActivity.getInstance().updateCount();
            }
            
            // Update home activity cart counter
            if (HomeActivity.getInstance() != null) {
                HomeActivity.getInstance().cartCounter();
            }
            
            // Update HomeFragment cart button
            try {
                Class<?> homeFragmentClass = Class.forName("com.cscodetech.foodzippy.fragment.HomeFragment");
                Object homeFragment = homeFragmentClass.getMethod("getInstance").invoke(null);
                if (homeFragment != null) {
                    homeFragmentClass.getMethod("update").invoke(homeFragment);
                }
            } catch (Exception e) {
                // HomeFragment not available
            }
            
            // Refresh the cart view to show updated count
            setJoinPlayrList(lvlCart, dataItem, context, refreshViewCart);
            runCartUpdater(refreshViewCart);

            mBottomSheetDialog.cancel();
        });

        mBottomSheetDialog.show();

    }

    private static boolean isRequiredSelection(String rawValue) {
        if (rawValue == null) {
            return false;
        }

        String normalized = rawValue.trim().toLowerCase(java.util.Locale.US);
        return "1".equals(normalized)
                || "true".equals(normalized)
                || "yes".equals(normalized)
                || "required".equals(normalized)
                || "mandatory".equals(normalized);
    }

    private static boolean hasSelectedAddonItem(List<AddonItem> addonItems) {
        if (addonItems == null || addonItems.isEmpty()) {
            return false;
        }

        for (AddonItem item : addonItems) {
            if (item != null && item.isSelect()) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasSelectedSubAddonItem(List<AddonsubItem> addonItems) {
        if (addonItems == null || addonItems.isEmpty()) {
            return false;
        }

        for (AddonsubItem item : addonItems) {
            if (item != null && item.isSelect()) {
                return true;
            }
        }
        return false;
    }

    private static String validateRequiredSelections(MenuitemDataItem dataItem) {
        if (dataItem == null || dataItem.getAddondata() == null) {
            return null;
        }

        for (Addondata addonGroup : dataItem.getAddondata()) {
            if (addonGroup == null) {
                continue;
            }

            if (isRequiredSelection(addonGroup.getAddonIsRequired())
                    && !hasSelectedAddonItem(addonGroup.getAddonItemData())) {
                String title = addonGroup.getTitle() != null ? addonGroup.getTitle().trim() : "required customization";
                if (title.isEmpty()) {
                    title = "required customization";
                }
                return "Please select one option in " + title;
            }

            if (addonGroup.getAddonItemData() == null) {
                continue;
            }

            for (AddonItem addonItem : addonGroup.getAddonItemData()) {
                if (addonItem == null || !addonItem.isSelect() || addonItem.getAddondata() == null) {
                    continue;
                }

                for (Addonsubdata subAddonGroup : addonItem.getAddondata()) {
                    if (subAddonGroup == null) {
                        continue;
                    }

                    if (isRequiredSelection(subAddonGroup.getAddonIsRequired())
                            && !hasSelectedSubAddonItem(subAddonGroup.getAddonItemData())) {
                        String title = subAddonGroup.getTitle() != null ? subAddonGroup.getTitle().trim() : "required customization";
                        if (title.isEmpty()) {
                            title = "required customization";
                        }
                        return "Please select one option in " + title;
                    }
                }
            }
        }

        return null;
    }


    public static void bottonCustamazlist(Context context, MenuitemDataItem dataItem, LinearLayout lvlCart) {
        bottonCustamazlist(context, dataItem, lvlCart, null);
    }

    private static void bottonCustamazlist(Context context, MenuitemDataItem dataItem, LinearLayout lvlCart, Runnable refreshViewCart) {


        Activity activity = (Activity) context;
        SessionManager sessionManager = new SessionManager(context);

        BottomSheetDialog mBottomSheetDialog = new BottomSheetDialog(activity);
        View sheetView = activity.getLayoutInflater().inflate(R.layout.custmizanable_layoutmain, null);
        mBottomSheetDialog.setContentView(sheetView);

        RecyclerView packageRecyclerView = sheetView.findViewById(R.id.package_lst);
        LinearLayout lvl1 = sheetView.findViewById(R.id.lvl1);
        TextView btnAdditem = sheetView.findViewById(R.id.btn_additem);
        TextView txtTitle = sheetView.findViewById(R.id.txt_title);
        TextView txtTotoal = sheetView.findViewById(R.id.txt_totoal);
        TextView btnNextstep = sheetView.findViewById(R.id.btn_nextstep);
        txtTitle.setText("" + dataItem.getTitle());
        
        // Method to calculate and update total price
        Runnable updateTotalPrice = () -> {
            double basePrice = dataItem.getPrice();
            double addonTotal = 0;
            
            // Calculate addon prices
            if (dataItem.getAddondata() != null) {
                for (Addondata addondata : dataItem.getAddondata()) {
                    if (addondata.getAddonItemData() != null) {
                        for (AddonItem addonItem : addondata.getAddonItemData()) {
                            if (addonItem.isSelect()) {
                                try {
                                    addonTotal += Double.parseDouble(addonItem.getPrice());
                                } catch (NumberFormatException e) {
                                    // Skip if price is not a valid number
                                }
                                
                                // Add sub-addon prices
                                if (addonItem.getAddondata() != null) {
                                    for (Addonsubdata subAddon : addonItem.getAddondata()) {
                                        if (subAddon.getAddonItemData() != null) {
                                            for (AddonsubItem subItem : subAddon.getAddonItemData()) {
                                                if (subItem.isSelect()) {
                                                    try {
                                                        addonTotal += Double.parseDouble(subItem.getPrice());
                                                    } catch (NumberFormatException e) {
                                                        // Skip if price is not a valid number
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            
            double totalPrice = basePrice + addonTotal;
            txtTotoal.setText(sessionManager.getStringData(SessionManager.currency) + String.format("%.2f", totalPrice));
        };
        
        // Initial total display
        updateTotalPrice.run();
        
        mBottomSheetDialog.show();
        MyHelper helper = new MyHelper(context);


        LinearLayoutManager recyclerLayoutManager = new LinearLayoutManager(context);
        packageRecyclerView.setLayoutManager(recyclerLayoutManager);


        PackageRecyclerViewAdapter recyclerViewAdapter = new
                PackageRecyclerViewAdapter(dataItem.getAddondata(), context, lvl1, updateTotalPrice);
        packageRecyclerView.setAdapter(recyclerViewAdapter);
        if (dataItem.getRequiredStep() == 1) {
            btnNextstep.setVisibility(View.VISIBLE);
        } else {
            btnAdditem.setVisibility(View.VISIBLE);

        }
        btnNextstep.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (dataItem.getAddondata() == null || dataItem.getAddondata().isEmpty()) {
                    android.widget.Toast.makeText(context, "Please select required customization", android.widget.Toast.LENGTH_SHORT).show();
                    return;
                }

                Addondata firstAddonGroup = dataItem.getAddondata().get(0);
                if (firstAddonGroup == null || firstAddonGroup.getAddonItemData() == null || firstAddonGroup.getAddonItemData().isEmpty()) {
                    android.widget.Toast.makeText(context, "Please select required customization", android.widget.Toast.LENGTH_SHORT).show();
                    return;
                }

                if (isRequiredSelection(firstAddonGroup.getAddonIsRequired())
                        && !hasSelectedAddonItem(firstAddonGroup.getAddonItemData())) {
                    String title = firstAddonGroup.getTitle() != null ? firstAddonGroup.getTitle() : "required customization";
                    android.widget.Toast.makeText(context, "Please select one option in " + title, android.widget.Toast.LENGTH_SHORT).show();
                    return;
                }

                AddonItem selectedParentItem = null;
                for (int j = 0; j < firstAddonGroup.getAddonItemData().size(); j++) {
                    AddonItem addonItem = firstAddonGroup.getAddonItemData().get(j);
                    if (addonItem != null && addonItem.isSelect()) {
                        selectedParentItem = addonItem;
                        break;
                    }
                }

                if (selectedParentItem == null) {
                    android.widget.Toast.makeText(context, "Please select one option to continue", android.widget.Toast.LENGTH_SHORT).show();
                    return;
                }

                // Some required-step items do not have a second sub-addon step.
                // In that case, allow user to continue directly to Add Item.
                if (selectedParentItem.getAddondata() == null || selectedParentItem.getAddondata().isEmpty()) {
                    btnNextstep.setVisibility(View.GONE);
                    btnAdditem.setVisibility(View.VISIBLE);
                    return;
                }

                btnNextstep.setVisibility(View.GONE);
                btnAdditem.setVisibility(View.VISIBLE);

                Log.e("J", "--> " + selectedParentItem.getTitle());
                SubRecyclerViewAdapter recyclerViewAdapter1 = new
                        SubRecyclerViewAdapter(selectedParentItem.getAddondata(), context, lvl1, updateTotalPrice);
                packageRecyclerView.setAdapter(recyclerViewAdapter1);

            }
        });
        btnAdditem.setOnClickListener(v -> {

            String requiredValidationMessage = validateRequiredSelections(dataItem);
            if (requiredValidationMessage != null) {
                android.widget.Toast.makeText(context, requiredValidationMessage, android.widget.Toast.LENGTH_SHORT).show();
                return;
            }

            StringBuilder aid = new StringBuilder();
            StringBuilder title = new StringBuilder();
            StringBuilder price = new StringBuilder();

            // Collect selected addon data
            if (dataItem.getAddondata() != null) {
                for (int i = 0; i < dataItem.getAddondata().size(); i++) {
                    Addondata addondata = dataItem.getAddondata().get(i);
                    if (addondata.getAddonItemData() != null) {
                        for (int j = 0; j < addondata.getAddonItemData().size(); j++) {
                            AddonItem addonItem = addondata.getAddonItemData().get(j);
                            if (addonItem.isSelect()) {
                                if (aid.length() > 0) {
                                    aid.append(",");
                                    title.append(",");
                                    price.append(",");
                                }
                                aid.append(addonItem.getId());
                                title.append(addonItem.getTitle());
                                price.append(addonItem.getPrice());
                                
                                // Also check for sub-addons
                                if (addonItem.getAddondata() != null) {
                                    for (int k = 0; k < addonItem.getAddondata().size(); k++) {
                                        Addonsubdata subAddon = addonItem.getAddondata().get(k);
                                        if (subAddon.getAddonItemData() != null) {
                                            for (int l = 0; l < subAddon.getAddonItemData().size(); l++) {
                                                AddonsubItem subItem = subAddon.getAddonItemData().get(l);
                                                if (subItem.isSelect()) {
                                                    aid.append(",").append(subItem.getId());
                                                    title.append(",").append(subItem.getTitle());
                                                    price.append(",").append(subItem.getPrice());
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            
            // Set addon data
            dataItem.setAddonID(aid.toString());
            dataItem.setAddonTitel(title.toString());
            dataItem.setAddonPrice(price.toString());
            
            // Set quantity to 1 for new item
            dataItem.setQty(1);
            
            // Insert item into cart
            if (helper.insertData(dataItem)) {
                // Show success message
                android.widget.Toast.makeText(context, "Item added to cart", android.widget.Toast.LENGTH_SHORT).show();
                
                // Update UI
                if (RestaurantsActivity.getInstance() != null) {
                    RestaurantsActivity.getInstance().update();
                    RestaurantsActivity.getInstance().adepterUpdate();
                }
                
                if (CartActivity.getInstance() != null) {
                    CartActivity.getInstance().updateCount();
                }
                
                // Update home activity cart counter
                if (HomeActivity.getInstance() != null) {
                    HomeActivity.getInstance().cartCounter();
                }
                
                // Update HomeFragment cart button
                try {
                    Class<?> homeFragmentClass = Class.forName("com.cscodetech.foodzippy.fragment.HomeFragment");
                    Object homeFragment = homeFragmentClass.getMethod("getInstance").invoke(null);
                    if (homeFragment != null) {
                        homeFragmentClass.getMethod("update").invoke(homeFragment);
                    }
                } catch (Exception e) {
                    // HomeFragment not available
                }
                
                // Refresh the cart view to show updated count
                setJoinPlayrList(lvlCart, dataItem, context, refreshViewCart);
                runCartUpdater(refreshViewCart);
                
                mBottomSheetDialog.cancel();
            }
        });


    }

    public static class PackageRecyclerViewAdapter extends
            RecyclerView.Adapter<PackageRecyclerViewAdapter.ViewHolder> {
        SessionManager sessionManager;
        LinearLayout lvl1;
        private List<Addondata> packageList;
        private Context context;
        Typeface customFont;
        private Runnable updateTotalPrice;

        public PackageRecyclerViewAdapter(List<Addondata> packageListIn
                , Context ctx, LinearLayout lvl1, Runnable updateTotalPrice) {
            packageList = packageListIn;
            context = ctx;
            sessionManager = new SessionManager(context);
            this.lvl1 = lvl1;
            this.updateTotalPrice = updateTotalPrice;
            customFont = ResourcesCompat.getFont(context, R.font.gilroymedium);
        }

        @Override
        public PackageRecyclerViewAdapter.ViewHolder onCreateViewHolder(ViewGroup parent,
                                                                        int viewType) {

            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.package_item, parent, false);

            PackageRecyclerViewAdapter.ViewHolder viewHolder =
                    new PackageRecyclerViewAdapter.ViewHolder(view);
            return viewHolder;
        }

        @Override
        public void onBindViewHolder(PackageRecyclerViewAdapter.ViewHolder holder,
                                     int position) {
            Addondata packageModel = packageList.get(position);
            if (packageModel.getAddonLimit() == 0) {
                holder.packageName.setText(packageModel.getTitle());
            } else {
                holder.packageName.setText(packageModel.getTitle() + "(" + packageModel.getAddonLimit() + ")");

            }

            if (packageModel.getAddonIsRadio() == 1) {
                holder.lvlChackbox.setVisibility(View.GONE);
                holder.priceGroup.setVisibility(View.VISIBLE);
                
                // Track currently selected radio button
                final int[] lastCheckedId = {-1};
                
                for (AddonItem item : packageModel.getAddonItemData()) {
                    RadioButton rb = new RadioButton(PackageRecyclerViewAdapter.this.context);
                    rb.setId(Integer.parseInt(item.getId()));
                    rb.setText(item.getTitle() + " " + sessionManager.getStringData(SessionManager.currency) + item.getPrice());
                    rb.setTypeface(customFont);
                    if (item.isSelect()) {
                        rb.setChecked(true);
                        lastCheckedId[0] = rb.getId();
                    }
                    
                    // Add click listener for deselection
                    rb.setOnClickListener(v -> {
                        if (rb.getId() == lastCheckedId[0]) {
                            // Same button clicked again - deselect it
                            rb.setChecked(false);
                            item.setSelect(false);
                            lastCheckedId[0] = -1;
                            
                            // Update total price
                            if (updateTotalPrice != null) {
                                updateTotalPrice.run();
                            }
                        } else {
                            // Different button - update selection
                            lastCheckedId[0] = rb.getId();
                        }
                    });
                    
                    holder.priceGroup.addView(rb);
                }
            } else {
                holder.lvlChackbox.setVisibility(View.VISIBLE);
                holder.priceGroup.setVisibility(View.GONE);

                for (AddonItem item : packageModel.getAddonItemData()) {
                    CheckBox box = new CheckBox(PackageRecyclerViewAdapter.this.context);
                    box.setId(Integer.parseInt(item.getId()));
                    box.setTypeface(customFont);

                    box.setText(item.getTitle() + "  " + sessionManager.getStringData(SessionManager.currency) + item.getPrice());
                    holder.lvlChackbox.addView(box);
                    
                    // Set initial state BEFORE setting listener
                    if (item.isSelect()) {
                        box.setChecked(true);
                    }
                    
                    // Now set the listener
                    box.setOnCheckedChangeListener((buttonView, isChecked) -> {
                        Log.e("checkbox", "Item: " + item.getTitle() + ", isChecked: " + isChecked);
                        if (isChecked) {
                            if (packageModel.getAddonLimit() == 0) {
                                // No limit - allow selection
                                item.setSelect(true);
                            } else {
                                // Check if limit reached (excluding current item)
                                int selectedCount = 0;
                                for (AddonItem addonItem : packageModel.getAddonItemData()) {
                                    if (addonItem.isSelect() && addonItem != item) {
                                        selectedCount++;
                                    }
                                }
                                
                                if (selectedCount < packageModel.getAddonLimit()) {
                                    item.setSelect(true);
                                } else {
                                    // Limit reached, prevent selection
                                    buttonView.setOnCheckedChangeListener(null);
                                    buttonView.setChecked(false);
                                    buttonView.setOnCheckedChangeListener((bv, checked) -> {
                                        if (checked) {
                                            int count = 0;
                                            for (AddonItem addonItem : packageModel.getAddonItemData()) {
                                                if (addonItem.isSelect() && addonItem != item) count++;
                                            }
                                            if (count < packageModel.getAddonLimit()) {
                                                item.setSelect(true);
                                            } else {
                                                bv.setOnCheckedChangeListener(null);
                                                bv.setChecked(false);
                                                bv.setOnCheckedChangeListener((bv2, c2) -> {
                                                    item.setSelect(c2);
                                                    if (updateTotalPrice != null) updateTotalPrice.run();
                                                });
                                                android.widget.Toast.makeText(context, "Maximum " + packageModel.getAddonLimit() + " selections allowed", android.widget.Toast.LENGTH_SHORT).show();
                                            }
                                        } else {
                                            item.setSelect(false);
                                        }
                                        if (updateTotalPrice != null) updateTotalPrice.run();
                                    });
                                    android.widget.Toast.makeText(context, "Maximum " + packageModel.getAddonLimit() + " selections allowed", android.widget.Toast.LENGTH_SHORT).show();
                                    if (updateTotalPrice != null) updateTotalPrice.run();
                                    return;
                                }
                            }
                        } else {
                            // Deselect the item
                            item.setSelect(false);
                        }
                        
                        // Update total price
                        if (updateTotalPrice != null) {
                            updateTotalPrice.run();
                        }
                    });
                }
            }
            holder.priceGroup.setOnCheckedChangeListener((radioGroup, i) -> {


                View radioButton = holder.priceGroup.findViewById(radioGroup.getCheckedRadioButtonId());

                int idx = holder.priceGroup.indexOfChild(radioButton);
                for (int a = 0; a < packageModel.getAddonItemData().size(); a++) {

                    packageModel.getAddonItemData().get(a).setSelect(false);
                }
                packageModel.getAddonItemData().get(idx).setSelect(true);
                
                // Update total price
                if (updateTotalPrice != null) {
                    updateTotalPrice.run();
                }

            });


        }

        @Override
        public int getItemCount() {
            return packageList.size();
        }


        public class ViewHolder extends RecyclerView.ViewHolder {

            public TextView packageName;
            public RadioGroup priceGroup;
            public LinearLayout lvlChackbox;


            public ViewHolder(View view) {
                super(view);
                packageName = view.findViewById(R.id.package_name);
                priceGroup = view.findViewById(R.id.price_grp);
                lvlChackbox = view.findViewById(R.id.lvl_chackbox);


            }
        }
    }


    public static class SubRecyclerViewAdapter extends
            RecyclerView.Adapter<SubRecyclerViewAdapter.ViewHolder> {
        SessionManager sessionManager;
        LinearLayout lvl1;
        private List<Addonsubdata> packageList;
        private Context context;
        Typeface customFont;
        private Runnable updateTotalPrice;


        public SubRecyclerViewAdapter(List<Addonsubdata> packageListIn
                , Context ctx, LinearLayout lvl1, Runnable updateTotalPrice) {
            packageList = packageListIn;
            context = ctx;
            sessionManager = new SessionManager(context);
            this.lvl1 = lvl1;
            customFont = ResourcesCompat.getFont(context, R.font.gilroymedium);
            this.updateTotalPrice = updateTotalPrice;

        }

        @Override
        public SubRecyclerViewAdapter.ViewHolder onCreateViewHolder(ViewGroup parent,
                                                                    int viewType) {

            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.package_item, parent, false);

            SubRecyclerViewAdapter.ViewHolder viewHolder =
                    new SubRecyclerViewAdapter.ViewHolder(view);
            return viewHolder;
        }

        @Override
        public void onBindViewHolder(SubRecyclerViewAdapter.ViewHolder holder,
                                     int position) {
            Addonsubdata packageModel = packageList.get(position);
            if (packageModel.getAddonLimit() == 0) {
                holder.packageName.setText(packageModel.getTitle());
            } else {
                holder.packageName.setText(packageModel.getTitle() + "(" + packageModel.getAddonLimit() + ")");

            }

            if (packageModel.getAddonIsRadio() == 1) {
                holder.lvlChackbox.setVisibility(View.GONE);
                holder.priceGroup.setVisibility(View.VISIBLE);
                
                // Track currently selected radio button
                final int[] lastCheckedId = {-1};

                for (AddonsubItem item : packageModel.getAddonItemData()) {
                    RadioButton rb = new RadioButton(SubRecyclerViewAdapter.this.context);
                    rb.setId(Integer.parseInt(item.getId()));
                    rb.setText(item.getTitle() + " " + sessionManager.getStringData(SessionManager.currency) + item.getPrice());
                    rb.setTypeface(customFont);
                    if (item.isSelect()) {
                        rb.setChecked(true);
                        lastCheckedId[0] = rb.getId();
                    }
                    
                    // Add click listener for deselection
                    rb.setOnClickListener(v -> {
                        if (rb.getId() == lastCheckedId[0]) {
                            // Same button clicked again - deselect it
                            rb.setChecked(false);
                            item.setSelect(false);
                            lastCheckedId[0] = -1;
                            
                            // Update total price
                            if (updateTotalPrice != null) {
                                updateTotalPrice.run();
                            }
                        } else {
                            // Different button - update selection
                            lastCheckedId[0] = rb.getId();
                        }
                    });
                    
                    holder.priceGroup.addView(rb);
                }
            } else {
                holder.priceGroup.setVisibility(View.GONE);
                holder.lvlChackbox.setVisibility(View.VISIBLE);

                for (AddonsubItem item : packageModel.getAddonItemData()) {
                    CheckBox box = new CheckBox(SubRecyclerViewAdapter.this.context);
                    box.setId(Integer.parseInt(item.getId()));

                    box.setText(item.getTitle() + "  " + sessionManager.getStringData(SessionManager.currency) + item.getPrice());

                    box.setTypeface(customFont);

                    holder.lvlChackbox.addView(box);
                    
                    // Set initial state BEFORE setting listener
                    if (item.isSelect()) {
                        box.setChecked(true);
                    }
                    
                    // Now set the listener
                    box.setOnCheckedChangeListener((buttonView, isChecked) -> {
                        Log.e("checkbox", "SubItem: " + item.getTitle() + ", isChecked: " + isChecked);
                        if (isChecked) {
                            if (packageModel.getAddonLimit() == 0) {
                                // No limit - allow selection
                                item.setSelect(true);
                            } else {
                                // Check if limit reached (excluding current item)
                                int selectedCount = 0;
                                for (AddonsubItem addonItem : packageModel.getAddonItemData()) {
                                    if (addonItem.isSelect() && addonItem != item) {
                                        selectedCount++;
                                    }
                                }
                                
                                if (selectedCount < packageModel.getAddonLimit()) {
                                    item.setSelect(true);
                                } else {
                                    // Limit reached, prevent selection
                                    buttonView.setOnCheckedChangeListener(null);
                                    buttonView.setChecked(false);
                                    buttonView.setOnCheckedChangeListener((bv, checked) -> {
                                        if (checked) {
                                            int count = 0;
                                            for (AddonsubItem addonItem : packageModel.getAddonItemData()) {
                                                if (addonItem.isSelect() && addonItem != item) count++;
                                            }
                                            if (count < packageModel.getAddonLimit()) {
                                                item.setSelect(true);
                                            } else {
                                                bv.setOnCheckedChangeListener(null);
                                                bv.setChecked(false);
                                                bv.setOnCheckedChangeListener((bv2, c2) -> {
                                                    item.setSelect(c2);
                                                    if (updateTotalPrice != null) updateTotalPrice.run();
                                                });
                                                android.widget.Toast.makeText(context, "Maximum " + packageModel.getAddonLimit() + " selections allowed", android.widget.Toast.LENGTH_SHORT).show();
                                            }
                                        } else {
                                            item.setSelect(false);
                                        }
                                        if (updateTotalPrice != null) updateTotalPrice.run();
                                    });
                                    android.widget.Toast.makeText(context, "Maximum " + packageModel.getAddonLimit() + " selections allowed", android.widget.Toast.LENGTH_SHORT).show();
                                    if (updateTotalPrice != null) updateTotalPrice.run();
                                    return;
                                }
                            }
                        } else {
                            // Deselect the item
                            item.setSelect(false);
                        }
                        
                        // Update total price
                        if (updateTotalPrice != null) {
                            updateTotalPrice.run();
                        }
                    });
                }
            }
            holder.priceGroup.setOnCheckedChangeListener((radioGroup, i) -> {


                View radioButton = holder.priceGroup.findViewById(radioGroup.getCheckedRadioButtonId());

                int idx = holder.priceGroup.indexOfChild(radioButton);
                for (int a = 0; a < packageModel.getAddonItemData().size(); a++) {

                    packageModel.getAddonItemData().get(a).setSelect(false);
                }
                packageModel.getAddonItemData().get(idx).setSelect(true);
                
                // Update total price
                if (updateTotalPrice != null) {
                    updateTotalPrice.run();
                }

            });


        }

        @Override
        public int getItemCount() {
            return packageList.size();
        }


        public class ViewHolder extends RecyclerView.ViewHolder {

            public TextView packageName;
            public RadioGroup priceGroup;
            public LinearLayout lvlChackbox;


            public ViewHolder(View view) {
                super(view);
                packageName = view.findViewById(R.id.package_name);
                priceGroup = view.findViewById(R.id.price_grp);
                lvlChackbox = view.findViewById(R.id.lvl_chackbox);


            }
        }
    }


}

package com.cscodetech.eatggy.utiles;

import static com.cscodetech.eatggy.utiles.SessionManager.coupon;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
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
import com.cscodetech.eatggy.R;
import com.cscodetech.eatggy.activity.CartActivity;
import com.cscodetech.eatggy.activity.HomeActivity;
import com.cscodetech.eatggy.activity.RestaurantsActivity;
import com.cscodetech.eatggy.model.AddonItem;
import com.cscodetech.eatggy.model.Addondata;
import com.cscodetech.eatggy.model.AddonsubItem;
import com.cscodetech.eatggy.model.Addonsubdata;
import com.cscodetech.eatggy.model.MenuitemDataItem;
import com.cscodetech.eatggy.retrofit.APIClient;
import com.google.android.material.bottomsheet.BottomSheetDialog;

import java.util.List;

public class Product {

    public static void bottonProductDetails(Context context, MenuitemDataItem dataItem) {
        SessionManager sessionManager = new SessionManager(context);

        Activity activity = (Activity) context;
        BottomSheetDialog mBottomSheetDialog = new BottomSheetDialog(activity);
        View rootView = activity.getLayoutInflater().inflate(R.layout.product_layout, null);
        mBottomSheetDialog.setContentView(rootView);

        ImageView imageView = rootView.findViewById(R.id.imageView);
        ImageView imgTypevag = rootView.findViewById(R.id.img_typevag);
        TextView txtPrize = rootView.findViewById(R.id.txt_prize);
        TextView txtTitle = rootView.findViewById(R.id.txt_title);
        TextView txtDesc = rootView.findViewById(R.id.txt_desc);
        LinearLayout lvlCart = rootView.findViewById(R.id.lvl_cart);
        TextView txtCustamize = rootView.findViewById(R.id.txt_custamize);

        Glide.with(context).load(APIClient.baseUrl + "/" + dataItem.getItemImg()).thumbnail(Glide.with(context).load(R.drawable.animationbg)).into(imageView);
        txtPrize.setText(sessionManager.getStringData(SessionManager.currency) + dataItem.getPrice());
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
        lvlCart.setOnClickListener(v -> mBottomSheetDialog.cancel());
        mBottomSheetDialog.show();
        setJoinPlayrList(lvlCart, dataItem, activity);

    }


    public static void setJoinPlayrList(LinearLayout lnrView, MenuitemDataItem dataItem, Context mContext) {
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

        });
        imgPlus.setOnClickListener(v -> {
            if (dataItem.getIsCustomize() == 1 && dataItem.getAddondata() != null) {
                bottonRepeat(mContext, dataItem);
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
                            })
                            .setNegativeButton("No", (dialog, which) -> dialog.dismiss())
                            .create();

                    myQuittingDialogBox.show();


                } else {
                    bottonCustamazlist(mContext, dataItem);
                }

            } else {
                count[0] = Integer.parseInt(txtcount.getText().toString());
                count[0] = count[0] + 1;
                txtcount.setText("" + count[0]);

              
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

        });
        lnrView.addView(view);
    }

    public static void bottonRepeat(Context context, MenuitemDataItem dataItem) {
        Activity activity = (Activity) context;
        BottomSheetDialog mBottomSheetDialog = new BottomSheetDialog(activity);
        View sheetView = activity.getLayoutInflater().inflate(R.layout.custmizanable_repeat, null);
        mBottomSheetDialog.setContentView(sheetView);
        TextView txtTitle = sheetView.findViewById(R.id.txt_title);
        TextView txtRepeat = sheetView.findViewById(R.id.txt_repeat);
        TextView txtChoose = sheetView.findViewById(R.id.txt_choose);

        txtTitle.setText("" + dataItem.getTitle());
        txtChoose.setOnClickListener(v -> {
            bottonCustamazlist(context, dataItem);
            mBottomSheetDialog.cancel();

        });

        txtRepeat.setOnClickListener(v -> {
            MyHelper myHelper = new MyHelper(context);
            int count = myHelper.getCard(dataItem.getId());
           
          

            myHelper.updateData(dataItem.getId(), dataItem.getQty());
            if (RestaurantsActivity.getInstance() != null)
                RestaurantsActivity.getInstance().adepterUpdate();
            if (CartActivity.getInstance() != null)
                CartActivity.getInstance().updateCount();

            mBottomSheetDialog.cancel();


        });

        mBottomSheetDialog.show();

    }


    public static void bottonCustamazlist(Context context, MenuitemDataItem dataItem) {


        Activity activity = (Activity) context;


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
        txtTotoal.setText(new SessionManager(context).getStringData(SessionManager.currency) + dataItem.getPrice());
        mBottomSheetDialog.show();
        MyHelper helper = new MyHelper(context);


        LinearLayoutManager recyclerLayoutManager = new LinearLayoutManager(context);
        packageRecyclerView.setLayoutManager(recyclerLayoutManager);


        PackageRecyclerViewAdapter recyclerViewAdapter = new
                PackageRecyclerViewAdapter(dataItem.getAddondata(), context, lvl1);
        packageRecyclerView.setAdapter(recyclerViewAdapter);
        if (dataItem.getRequiredStep() == 1) {
            btnNextstep.setVisibility(View.VISIBLE);
        } else {
            btnAdditem.setVisibility(View.VISIBLE);

        }
        btnNextstep.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                btnNextstep.setVisibility(View.GONE);
                btnAdditem.setVisibility(View.VISIBLE);


                for (int j = 0; j < dataItem.getAddondata().get(0).getAddonItemData().size(); j++) {
                    if (dataItem.getAddondata().get(0).getAddonItemData().get(j).isSelect()) {
                        Log.e("J", "--> " + dataItem.getAddondata().get(0).getAddonItemData().get(j).getTitle());
                        SubRecyclerViewAdapter recyclerViewAdapter1 = new
                                SubRecyclerViewAdapter(dataItem.getAddondata().get(0).getAddonItemData().get(j).getAddondata(), context, lvl1);
                        packageRecyclerView.setAdapter(recyclerViewAdapter1);
                    }
                }


            }
        });
        btnAdditem.setOnClickListener(v -> {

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
            
            dataItem.setAddonID(aid.toString());
            dataItem.setAddonTitel(title.toString());
            dataItem.setAddonPrice(price.toString());
            if (helper.insertData(dataItem)) {
                if (RestaurantsActivity.getInstance() != null) {
                    RestaurantsActivity.getInstance().update();
                    RestaurantsActivity.getInstance().adepterUpdate();
                } else if (CartActivity.getInstance() != null) {
                    CartActivity.getInstance().updateCount();

                }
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

        public PackageRecyclerViewAdapter(List<Addondata> packageListIn
                , Context ctx, LinearLayout lvl1) {
            packageList = packageListIn;
            context = ctx;
            sessionManager = new SessionManager(context);
            this.lvl1 = lvl1;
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
                for (AddonItem item : packageModel.getAddonItemData()) {
                    RadioButton rb = new RadioButton(PackageRecyclerViewAdapter.this.context);
                    rb.setId(Integer.parseInt(item.getId()));
                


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
                    if (item.isSelect()) {
                        box.setChecked(true);
                    }
                    box.setOnClickListener(v -> {
                        Log.e("text", "-->" + box.getText());
                        if (!box.isChecked()) {
                            packageModel.getAddonItemData().get(packageModel.getAddonItemData().indexOf(item)).setSelect(false);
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


        public SubRecyclerViewAdapter(List<Addonsubdata> packageListIn
                , Context ctx, LinearLayout lvl1) {
            packageList = packageListIn;
            context = ctx;
            sessionManager = new SessionManager(context);
            this.lvl1 = lvl1;
            customFont = ResourcesCompat.getFont(context, R.font.gilroymedium);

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

                for (AddonsubItem item : packageModel.getAddonItemData()) {
                    RadioButton rb = new RadioButton(SubRecyclerViewAdapter.this.context);
                    rb.setId(Integer.parseInt(item.getId()));
                    rb.setText(item.getTitle() + " " + sessionManager.getStringData(SessionManager.currency) + item.getPrice());
                    rb.setTypeface(customFont);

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
                    if (item.isSelect()) {
                        box.setChecked(true);
                    }
                    box.setOnClickListener(v -> {
                        Log.e("text", "-->" + box.getText());
                        if (!box.isChecked()) {
                            packageModel.getAddonItemData().get(packageModel.getAddonItemData().indexOf(item)).setSelect(false);
                        } else {
                            if (packageModel.getAddonLimit() == 0) {
                                packageModel.getAddonItemData().get(packageModel.getAddonItemData().indexOf(item)).setSelect(box.isChecked());

                            } 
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

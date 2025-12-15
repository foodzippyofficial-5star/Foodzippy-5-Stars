package com.cscodetech.eatggy.activity;

import static com.cscodetech.eatggy.utiles.SessionManager.coupon;
import static com.cscodetech.eatggy.utiles.SessionManager.couponid;
import static com.cscodetech.eatggy.utiles.SessionManager.currency;
import static com.cscodetech.eatggy.utiles.SessionManager.istax;
import static com.cscodetech.eatggy.utiles.SessionManager.istip;
import static com.cscodetech.eatggy.utiles.SessionManager.login;
import static com.cscodetech.eatggy.utiles.SessionManager.taxs;
import static com.cscodetech.eatggy.utiles.SessionManager.tips;
import static com.cscodetech.eatggy.utiles.SessionManager.wallet;
import static com.cscodetech.eatggy.utiles.SessionManager.walletname;
import static com.cscodetech.eatggy.utiles.Utility.newAddress;
import static com.cscodetech.eatggy.utiles.Utility.paymentId;
import static com.cscodetech.eatggy.utiles.Utility.paymentsucsses; // Fixed typo
import static com.cscodetech.eatggy.utiles.Utility.tragectionID; // Fixed typo

import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.os.AsyncTask;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.cscodetech.eatggy.R;
import com.cscodetech.eatggy.databinding.ActivityCartBinding;
import com.cscodetech.eatggy.databinding.CustAddressSelectBinding;
import com.cscodetech.eatggy.databinding.AddresssItem1Binding;
import com.cscodetech.eatggy.databinding.CustomePaymentBinding;
import com.cscodetech.eatggy.databinding.CustomePaymentitemBinding;
import com.cscodetech.eatggy.databinding.ItemTipsBinding;
import com.cscodetech.eatggy.adepter.CartAdp;
import com.cscodetech.eatggy.map.OrderTrackerActivity;
import com.cscodetech.eatggy.model.Address;
import com.cscodetech.eatggy.model.Cart;
import com.cscodetech.eatggy.model.MenuitemDataItem;
import com.cscodetech.eatggy.model.MyAddress;
import com.cscodetech.eatggy.model.PaymentItem;
import com.cscodetech.eatggy.model.RestResponse;
import com.cscodetech.eatggy.model.Tips;
import com.cscodetech.eatggy.model.User;
import com.cscodetech.eatggy.retrofit.APIClient;
import com.cscodetech.eatggy.retrofit.GetResult;
import com.cscodetech.eatggy.utiles.CustPrograssbar;
import com.cscodetech.eatggy.utiles.MyHelper;
import com.cscodetech.eatggy.utiles.SessionManager;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;

public class CartActivity extends BaseActivity implements CartAdp.RecyclerTouchListener, GetResult.MyListener {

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
    private Cart cart;
    private double total = 0;
    private double itemtotal = 0;
    private List<Tips> tipsList;
    private double tempWallet = 0;
    private BottomSheetDialog mBottomSheetDialog;
    private int pposition = 0;

    public static CartActivity getInstance() {
        return activity;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCartBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        activity = this;
        custPrograssbar = new CustPrograssbar();
        sessionManager = new SessionManager(this);
        sessionManager.setIntData(coupon, 0);
        myAddress = sessionManager.getAddress();
        user = sessionManager.getUserDetails("");

        myHelper = new MyHelper(this);
        LinearLayoutManager mLayoutManager = new LinearLayoutManager(this, LinearLayoutManager.VERTICAL, false);
        binding.recyclerCart.setLayoutManager(mLayoutManager);
        LinearLayoutManager mLayoutManager1 = new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false);
        binding.recyclerTips.setLayoutManager(mLayoutManager1);

        itemList = myHelper.getCData();
        adapter = new CartAdp(this, itemList);
        binding.recyclerCart.setItemAnimator(new DefaultItemAnimator());
        binding.recyclerCart.setAdapter(adapter);

        if (!itemList.isEmpty()) {
            binding.lvlBottom.setVisibility(View.VISIBLE);
            binding.lvlMain.setVisibility(View.VISIBLE);
            binding.lvlNotfound.setVisibility(View.GONE);
            rid = itemList.get(0).getRid();
            if (sessionManager.getIntData(istip) == 1) {
                String[] separated = sessionManager.getStringData(tips).split(",");
                tipsList = new ArrayList<>();
                for (String price : separated) {
                    Tips tips = new Tips();
                    tips.setPrice(Integer.parseInt(price));
                    tips.setSelect(false);
                    tipsList.add(tips);
                }
                binding.recyclerTips.setAdapter(new TipsAdp(this));
            } else {
                binding.lvlDtips.setVisibility(View.GONE);
            }
            if (myAddress.getType() != null) {
                binding.txtType.setText(myAddress.getType());
                binding.txtAddress.setText(myAddress.getHno() + "," + myAddress.getLandmark() + "," + myAddress.getAddress());
            } else {
                if (sessionManager.getBooleanData(login)) {
                    getAddress();
                } else {
                    binding.lvlBottom.setVisibility(View.GONE);
                    binding.lvlNotlogin.setVisibility(View.VISIBLE);
                }
            }
            getHome(rid);
        } else {
            binding.lvlBottom.setVisibility(View.GONE);
            binding.lvlMain.setVisibility(View.GONE);
            binding.lvlNotfound.setVisibility(View.VISIBLE);
        }

        if (sessionManager.getIntData(wallet) != 0) {
            binding.txtWalletname.setText(sessionManager.getStringData(walletname));
            binding.chWallet.setText(sessionManager.getStringData(currency) + sessionManager.getIntData(wallet));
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
        binding.txtProcess.setOnClickListener(v -> {
            if (cart.getRestuarantData().get(0).getRestIsDeliver() == 1) { // Fixed typo
                if (Integer.parseInt(cart.getRestuarantData().get(0).getRestMorder()) <= itemtotal) {
                    if (total == 0) {
                        paymentId = "5";
                        new AsyncTaskRunner().execute("0");
                    } else {
                        bottomPaymentList();
                    }
                } else {
                    Toast.makeText(this, "Minimum order amount " + cart.getRestuarantData().get(0).getRestMorder(), Toast.LENGTH_LONG).show();
                }
            } else {
                Toast.makeText(this, "We're not delivering to the selected address.", Toast.LENGTH_LONG).show();
            }
        });
        binding.lvlStoreclose.setOnClickListener(v -> finish());
        binding.txtViewll.setOnClickListener(v -> binding.srcollview.fullScroll(View.FOCUS_DOWN));
        binding.btnLogin.setOnClickListener(v -> startActivity(new Intent(this, LoginActivity.class)));
        binding.imgCoopncode.setOnClickListener(v -> {
            if (sessionManager.getIntData(coupon) != 0) {
                binding.imgCoopncode.setImageResource(R.drawable.ic_cancel_coupon);
                sessionManager.setIntData(coupon, 0);
                updateCartData();
            } else {
                int temp = (int) Math.round(total);
                startActivity(new Intent(this, CoupunActivity.class).putExtra("rid", rid).putExtra("amount", temp));
            }
        });
    }

    private void getHome(String rid) {
        custPrograssbar.prograssCreate(this);
        JSONObject jsonObject = new JSONObject();
        try {
            jsonObject.put("rid", rid);
            jsonObject.put("lats", myAddress.getLatMap());
            jsonObject.put("longs", myAddress.getLongMap());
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

    public void updateCount() {
        adapter = new CartAdp(this, myHelper.getCData());
        binding.recyclerCart.setAdapter(adapter);
        updateCartData();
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
        mBottomSheetDialog.setContentView(sheetBinding.getRoot());
        mBottomSheetDialog.setCancelable(false);
        mBottomSheetDialog.show();
    }

    public void updateCartData() {
        total = 0;
        itemtotal = 0;
        double aprice = 0;
        List<MenuitemDataItem> itemList = myHelper.getCData();
        if (!itemList.isEmpty()) {
            binding.lvlBottom.setVisibility(View.VISIBLE);
            binding.lvlMain.setVisibility(View.VISIBLE);
            binding.lvlNotfound.setVisibility(View.GONE);

            for (MenuitemDataItem item : itemList) {
                aprice = 0;
                if (item.getAddonPrice() != null) {
                    String[] separated = item.getAddonPrice().split(",");
                    for (String price : separated) {
                        aprice += Integer.parseInt(price);
                    }
                }
                double temptotal = aprice + item.getPrice();
                itemtotal += (temptotal * item.getQty());
            }
            binding.txtItemtotal.setText(sessionManager.getStringData(currency) + itemtotal);
            total = itemtotal + Double.parseDouble(cart.getRestuarantData().get(0).getRestDcharge()); // Fixed typo
            if (sessionManager.getIntData(coupon) != 0) {
                binding.imgCoopncode.setImageResource(R.drawable.ic_coupon_close);
            } else {
                binding.imgCoopncode.setImageResource(R.drawable.ic_coupon_arrow);
            }
            binding.txtDcharge.setText(sessionManager.getStringData(currency) + Double.parseDouble(cart.getRestuarantData().get(0).getRestDcharge()));
            if (cart.getRestuarantData().get(0).getRestCharge().equalsIgnoreCase("0")) {
                binding.lvlScharge.setVisibility(View.GONE);
            } else {
                binding.lvlScharge.setVisibility(View.VISIBLE);
                binding.txtScharge.setText(sessionManager.getStringData(currency) + cart.getRestuarantData().get(0).getRestCharge());
            }

            if (sessionManager.getIntData(coupon) == 0) {
                binding.lvlDiscount.setVisibility(View.GONE);
                // binding.txtApplycode.setText(R.string.apply_coupon);
                // binding.txtApplycode.setTextColor(getResources().getColor(R.color.black));
            } else {
                // binding.txtApplycode.setText(R.string.coupom_apply);
                // binding.txtApplycode.setTextColor(getResources().getColor(R.color.colorgreen));
                binding.lvlDiscount.setVisibility(View.VISIBLE);
                binding.txtDiscount.setText(sessionManager.getStringData(currency) + sessionManager.getIntData(coupon));
            }

            total += Double.parseDouble(cart.getRestuarantData().get(0).getRestCharge());
            total -= sessionManager.getIntData(coupon);
            if (tipsList.get(pposition).isSelect()) {
                binding.lvlDtips.setVisibility(View.VISIBLE);
                total += tipsList.get(pposition).getPrice();
                binding.txtDeliverytip.setText(sessionManager.getStringData(currency) + tipsList.get(pposition).getPrice());
            } else {
                binding.lvlDtips.setVisibility(View.GONE);
            }
            if (sessionManager.getIntData(istax) == 1) {
                binding.lvlTaxs.setVisibility(View.VISIBLE);
                binding.txtTax.setText(sessionManager.getStringData(currency) + sessionManager.getStringData(taxs));
                total += Integer.parseInt(sessionManager.getStringData(taxs));
            } else {
                binding.lvlTaxs.setVisibility(View.GONE);
            }
            if (user.getIsVerify() == 1 && binding.chWallet.isChecked()) {
                if (sessionManager.getIntData(wallet) <= total) {
                    total -= sessionManager.getIntData(wallet);
                    binding.chWallet.setText(sessionManager.getStringData(currency) + "0");
                    tempWallet = sessionManager.getIntData(wallet);
                } else {
                    tempWallet = sessionManager.getIntData(wallet) - total;
                    binding.chWallet.setText(sessionManager.getStringData(currency) + tempWallet);
                    tempWallet = total;
                    total = 0;
                }
                binding.lvlTwal.setVisibility(View.VISIBLE);
                binding.txtWaltea.setText(sessionManager.getStringData(currency) + tempWallet);
            } else {
                binding.lvlTwal.setVisibility(View.GONE);
                tempWallet = 0;
                binding.chWallet.setText(sessionManager.getStringData(currency) + sessionManager.getIntData(wallet));
            }

            binding.txtTopay.setText(sessionManager.getStringData(currency) + total);
            binding.txtTotal.setText(sessionManager.getStringData(currency) + total);
        } else {
            binding.lvlBottom.setVisibility(View.GONE);
            binding.lvlMain.setVisibility(View.GONE);
            binding.lvlNotfound.setVisibility(View.VISIBLE);
        }
    }

    @Override
    public void onCartItem(String title, int position) {
        // Empty implementation
    }

    public void bottomPaymentList() {
        mBottomSheetDialog = new BottomSheetDialog(this);
        CustomePaymentBinding sheetBinding = CustomePaymentBinding.inflate(getLayoutInflater());
        sheetBinding.txtTotal.setText(getString(R.string.itmetoal) + " " + sessionManager.getStringData(currency) + total);
        for (int i = 0; i < paymentList.size(); i++) {
            PaymentItem paymentItem = paymentList.get(i);
            CustomePaymentitemBinding itemBinding = CustomePaymentitemBinding.inflate(getLayoutInflater());
            itemBinding.txtTitle.setText(paymentItem.getmTitle());
            itemBinding.txtSubtitel.setText(paymentItem.getSubtitle());
            Glide.with(this)
                    .load(APIClient.baseUrl + "/" + paymentItem.getmImg())
                    .thumbnail(Glide.with(this).load(R.drawable.animationbg))
                    .into(itemBinding.imgIcon);
            int finalI = i;
            itemBinding.getRoot().setOnClickListener(v -> {
                paymentId = paymentList.get(finalI).getmId();
                try {
                    switch (paymentList.get(finalI).getmTitle()) {
                        case "Razorpay":
                            int temtoal = (int) Math.round(total);
                            mBottomSheetDialog.cancel();
                            startActivity(new Intent(this, RazerpayActivity.class)
                                    .putExtra("amount", temtoal)
                                    .putExtra("detail", paymentItem));
                            break;
                        case "Cash On Delivery":
                            new AsyncTaskRunner().execute("0");
                            mBottomSheetDialog.cancel();
                            break;
                        case "Paypal":
                            mBottomSheetDialog.cancel();
                            startActivity(new Intent(this, PaypalActivity.class)
                                    .putExtra("amount", total)
                                    .putExtra("detail", paymentItem));
                            break;
                        case "Stripe":
                            mBottomSheetDialog.cancel();
                            startActivity(new Intent(this, StripPaymentActivity.class)
                                    .putExtra("amount", total)
                                    .putExtra("detail", paymentItem));
                            break;
                        case "FlutterWave":
                            mBottomSheetDialog.cancel();
                            startActivity(new Intent(this, FlutterwaveActivity.class)
                                    .putExtra("amount", total));
                            break;
                        case "Paytm":
                            mBottomSheetDialog.cancel();
                            startActivity(new Intent(this, PaytmActivity.class)
                                    .putExtra("amount", total));
                            break;
                        case "SenangPay":
                            mBottomSheetDialog.cancel();
                            startActivity(new Intent(this, SenangpayActivity.class)
                                    .putExtra("amount", total)
                                    .putExtra("detail", paymentItem));
                            break;
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            });
            sheetBinding.lvlList.addView(itemBinding.getRoot());
        }
        mBottomSheetDialog.setContentView(sheetBinding.getRoot());
        mBottomSheetDialog.show();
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
                            aprice += Integer.parseInt(price);
                        }
                    }
                    aprice += Integer.parseInt(res.getString(6));
                    jsonObject.put("pid", res.getString(2));
                    jsonObject.put("title", res.getString(3));
                    jsonObject.put("cost", aprice);
                    jsonObject.put("qty", res.getString(7));
                    jsonObject.put("addon", res.getString(12));
                    jsonObject.put("type", res.getString(10));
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
            jsonObject.put("rest_id", rid);
            jsonObject.put("uid", user.getId());
            jsonObject.put("p_method_id", paymentId);
            jsonObject.put("full_address", myAddress.getHno() + myAddress.getLandmark() + myAddress.getAddress());
            jsonObject.put("atype", myAddress.getType());
            jsonObject.put("d_charge", cart.getRestuarantData().get(0).getRestDcharge());
            jsonObject.put("cou_id", sessionManager.getIntData(couponid));
            jsonObject.put("cou_amt", sessionManager.getIntData(coupon));
            jsonObject.put("transaction_id", tragectionID); // Fixed typo
            jsonObject.put("product_total", total);
            jsonObject.put("product_subtotal", itemtotal);
            jsonObject.put("a_note", binding.edNote.getText().toString());
            jsonObject.put("wall_amt", tempWallet);
            jsonObject.put("tax", sessionManager.getStringData(taxs));
            jsonObject.put("tip", tipsList.get(pposition).isSelect() ? tipsList.get(pposition).getPrice() : "0");
            jsonObject.put("rest_charge", cart.getRestuarantData().get(0).getRestCharge());
            jsonObject.put("lats", myAddress.getLatMap());
            jsonObject.put("longs", myAddress.getLongMap());
            jsonObject.put("ProductData", jsonArray);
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
            if (callNo.equalsIgnoreCase("1")) {
                Gson gson = new Gson();
                cart = gson.fromJson(result.toString(), Cart.class);
                if (cart.getResult().equalsIgnoreCase("true")) {
                    Glide.with(this)
                            .load(APIClient.baseUrl + "/" + cart.getRestuarantData().get(0).getRestImg())
                            .thumbnail(Glide.with(this).load(R.drawable.animationbg))
                            .into(binding.imgRest);
                    binding.txtTitle.setText(cart.getRestuarantData().get(0).getRestTitle());
                    binding.txtLocation.setText(cart.getRestuarantData().get(0).getRestFullAddress());
                    paymentList = new ArrayList<>(cart.getPaymentItems());
                    if (cart.getRestuarantData().get(0).getRestIsopen() == 0) {
                        binding.lvlStoreclose.setVisibility(View.VISIBLE);
                        binding.lvlBottom.setVisibility(View.GONE);
                    }
                    updateCartData();
                }
            } else if (callNo.equalsIgnoreCase("2")) {
                Gson gson = new Gson();
                RestResponse restResponse = gson.fromJson(result.toString(), RestResponse.class);
                sessionManager.setIntData(wallet, Integer.parseInt(restResponse.getWallet()));
                if (restResponse.getResult().equalsIgnoreCase("true")) {
                    myHelper.deleteCard();
                    sessionManager.setIntData(wallet, Integer.parseInt(restResponse.getWallet()));
                    startActivity(new Intent(this, OrderTrackerActivity.class).putExtra("oid", restResponse.getOrderId()));
                    finish();
                } else {
                    finish();
                    Toast.makeText(this, restResponse.getResponseMsg(), Toast.LENGTH_LONG).show();
                }
            } else if (callNo.equalsIgnoreCase("3")) {
                Gson gson = new Gson();
                Address address = gson.fromJson(result.toString(), Address.class);
                if (address.getResult().equalsIgnoreCase("true")) {
                    selectLocation(this, address.getAddressList());
                } else {
                    binding.lvlAddaadress.setVisibility(View.VISIBLE); // Fixed typo
                    binding.lvlBottom.setVisibility(View.GONE);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            custPrograssbar.closePrograssBar();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (cart != null) {
            updateCartData();
        }
        if (newAddress == 1) {
            newAddress = 0;
            myAddress = sessionManager.getAddress();
            if (myAddress.getType() != null) {
                binding.txtType.setText(myAddress.getType());
                binding.txtAddress.setText(myAddress.getHno() + "," + myAddress.getLandmark() + "," + myAddress.getAddress());
            } else {
                if (sessionManager.getBooleanData(login)) {
                    getAddress();
                } else {
                    binding.lvlBottom.setVisibility(View.GONE);
                    binding.lvlNotlogin.setVisibility(View.VISIBLE);
                }
            }
        }
        if (paymentsucsses == 1) { // Fixed typo
            paymentsucsses = 0;
            new AsyncTaskRunner().execute("0");
        }
    }

    public class TipsAdp extends RecyclerView.Adapter<TipsAdp.MyViewHolder> {
        private final Context mContext;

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
            holder.binding.txtTitle.setText(String.valueOf(item.getPrice()));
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
}
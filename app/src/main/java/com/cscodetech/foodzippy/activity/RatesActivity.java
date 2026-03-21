package com.cscodetech.foodzippy.activity;

import static com.cscodetech.foodzippy.utiles.SessionManager.currency;
import static com.cscodetech.foodzippy.utiles.Utility.ratesupdat;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.databinding.ActivityRatesBinding;
import com.cscodetech.foodzippy.databinding.ItemOrderitemBinding;
import com.cscodetech.foodzippy.databinding.ItemRatesBinding;
import com.cscodetech.foodzippy.model.OrderItemsItem;
import com.cscodetech.foodzippy.model.Rate;
import com.cscodetech.foodzippy.model.RestResponse;
import com.cscodetech.foodzippy.model.User;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.retrofit.GetResult;
import com.cscodetech.foodzippy.utiles.CustPrograssbar;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;

public class RatesActivity extends BaseActivity implements GetResult.MyListener {

    private ActivityRatesBinding binding;
    private SessionManager sessionManager;
    private CustPrograssbar custPrograssbar;
    private String oid;
    private User user;
    private List<Modeldata> restList = new ArrayList<>();
    private int pposition = 0;
    private Modeldata restorent;

    @SuppressLint("SetTextI18n")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRatesBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        custPrograssbar = new CustPrograssbar();
        sessionManager = new SessionManager(this);
        user = sessionManager.getUserDetails("");
        oid = getIntent().getStringExtra("oid");

        String[] titles = getResources().getStringArray(R.array.rating);
        int[] icons = {R.drawable.ic_emo_star_one, R.drawable.ic_emo_star_two,
                R.drawable.ic_emo_star_three, R.drawable.ic_emo_star_four, R.drawable.ic_emo_star_five};

        for (int i = 0; i < 5; i++) {
            Modeldata modeldata = new Modeldata();
            modeldata.setIsselect(false);
            modeldata.setRates("" + (i + 1));
            modeldata.setTitle(titles[i]);
            modeldata.setDrawable(icons[i]);
            restList.add(modeldata);
        }

        binding.recyRats.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        binding.recyRats.setAdapter(new RatesAdp(restList));

        binding.txtRatetitle.setText(R.string.howwasres);
        binding.txtRatetitile2.setText(R.string.yourrationand);

        binding.txtSubmit.setOnClickListener(v -> submitRating());
        binding.txtCountinu.setOnClickListener(v -> continueToRiderRating());
        binding.imgBack.setOnClickListener(v -> finish());

        getRestorentWithorder();
    }

    private void getRestorentWithorder() {
        custPrograssbar.prograssCreate(this);
        JSONObject jsonObject = new JSONObject();
        try {
            jsonObject.put("orderid", oid);
        } catch (Exception e) {
            e.printStackTrace();
        }
        RequestBody body = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
        Call<JsonObject> call = APIClient.getInterface().getRestorentRest(body);
        GetResult getResult = new GetResult();
        getResult.setMyListener(this);
        getResult.callForLogin(call, "1");
    }

    private void setNotiList(List<OrderItemsItem> list) {
        binding.lvlItmelist.removeAllViews();
        for (OrderItemsItem item : list) {
            ItemOrderitemBinding itemBinding = ItemOrderitemBinding.inflate(getLayoutInflater());
            itemBinding.txtTitle.setText(item.getItemName());
            itemBinding.txtPextra.setText(item.getItemAddon());
            itemBinding.txtPrice.setText(sessionManager.getStringData(currency) + item.getItemTotal());
            switch (item.getIsVeg()) {
                case "0":
                    itemBinding.txtTitle.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_nonveg, 0, 0, 0);
                    break;
                case "1":
                case "2":
                    itemBinding.txtTitle.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_veg, 0, 0, 0);
                    break;
            }
            binding.lvlItmelist.addView(itemBinding.getRoot());
        }
    }

    @Override
    public void callback(JsonObject result, String callNo) {
        custPrograssbar.closePrograssBar();
        try {
            if (callNo.equals("1")) {
                Rate rate = new Gson().fromJson(result.toString(), Rate.class);
                if (rate.getResult().equalsIgnoreCase("true")) {
                    setNotiList(rate.getRatedata().getOrderItems());
                    binding.txtTime.setText(rate.getRatedata().getOrderCompleteDate());
                    binding.txtStorename.setText(rate.getRatedata().getRestName());
                    binding.txtRidername.setText(rate.getRatedata().getRiderName());
                    Glide.with(this).load(APIClient.baseUrl + "/" + rate.getRatedata().getRestImage()).into(binding.imgTop);
                    Glide.with(this).load(APIClient.baseUrl + "/" + rate.getRatedata().getRiderImage()).into(binding.imgTop2);
                }
            } else if (callNo.equals("2")) {
                RestResponse response = new Gson().fromJson(result.toString(), RestResponse.class);
                if (response.getResult().equalsIgnoreCase("true")) {
                    ratesupdat = true;
                    Toast.makeText(this, "Thank you for your review.", Toast.LENGTH_LONG).show();
                    finish();
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void submitRating() {
        custPrograssbar.prograssCreate(this);
        JSONObject jsonObject = new JSONObject();
        try {
            jsonObject.put("uid", user.getId());
            jsonObject.put("orderid", oid);
            jsonObject.put("rest_rate", restorent.getRates());
            jsonObject.put("rest_text", restorent.getTitle());
            jsonObject.put("rider_rate", restList.get(pposition).getRates());
            jsonObject.put("rider_text", restList.get(pposition).getTitle());
        } catch (Exception e) {
            e.printStackTrace();
        }
        RequestBody body = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
        Call<JsonObject> call = APIClient.getInterface().getSendRates(body);
        GetResult getResult = new GetResult();
        getResult.setMyListener(this);
        getResult.callForLogin(call, "2");
    }

    private void continueToRiderRating() {
        binding.txtRatetitle.setText(R.string.howstheexperien);
        binding.txtRatetitile2.setText(R.string.yourreviewhelps);
        restorent = restList.get(pposition);

        restList.get(pposition).setIsselect(false);
        binding.recyRats.setAdapter(new RatesAdp(restList));

        binding.txtCountinu.setVisibility(View.GONE);
        binding.imgTop.setVisibility(View.GONE);
        binding.txtStorename.setVisibility(View.GONE);

        binding.txtRidername.setVisibility(View.VISIBLE);
        binding.imgTop2.setVisibility(View.VISIBLE);
    }

    public class Modeldata {
        private String title, rates;
        private boolean isselect;
        private int drawable;

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getRates() { return rates; }
        public void setRates(String rates) { this.rates = rates; }
        public boolean isIsselect() { return isselect; }
        public void setIsselect(boolean isselect) { this.isselect = isselect; }
        public int getDrawable() { return drawable; }
        public void setDrawable(int drawable) { this.drawable = drawable; }
    }

    public class RatesAdp extends RecyclerView.Adapter<RatesAdp.MyViewHolder> {

        private final List<Modeldata> list;

        public RatesAdp(List<Modeldata> list) {
            this.list = list;
        }

        class MyViewHolder extends RecyclerView.ViewHolder {
            ItemRatesBinding binding;

            MyViewHolder(ItemRatesBinding b) {
                super(b.getRoot());
                this.binding = b;
            }
        }

        @Override
        public MyViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            ItemRatesBinding itemBinding = ItemRatesBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
            return new MyViewHolder(itemBinding);
        }

        @Override
        public void onBindViewHolder(final MyViewHolder holder, final int position) {
            Modeldata item = list.get(position);
            holder.binding.txtTitle.setText(item.getTitle());
            holder.binding.imgIcon.setImageResource(item.getDrawable());
            holder.binding.txtTitle.setVisibility(item.isIsselect() ? View.VISIBLE : View.GONE);
            holder.binding.lvlBg.setBackground(getDrawable(item.isIsselect() ? R.drawable.r_circle : R.drawable.r_circle1));
            holder.binding.lvlBg.setOnClickListener(v -> {
                if (binding.txtStorename.getVisibility() == View.VISIBLE) {
                    binding.txtCountinu.setVisibility(View.VISIBLE);
                } else {
                    binding.txtSubmit.setVisibility(View.VISIBLE);
                }

                if (!item.isIsselect()) {
                    list.get(pposition).setIsselect(false);
                    pposition = position;
                    item.setIsselect(true);
                    notifyDataSetChanged();
                }
            });
        }

        @Override
        public int getItemCount() {
            return list.size();
        }
    }
}

package com.cscodetech.foodzippy.activity;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.databinding.ActivityFaqBinding;
import com.cscodetech.foodzippy.model.Faq;
import com.cscodetech.foodzippy.model.FaqDataItem;
import com.cscodetech.foodzippy.model.User;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.retrofit.GetResult;
import com.cscodetech.foodzippy.utiles.CustPrograssbar;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import org.json.JSONObject;

import java.util.List;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;

public class FaqActivity extends BaseActivity implements GetResult.MyListener {
    private ActivityFaqBinding binding;
    SessionManager sessionManager;
    CustPrograssbar custPrograssbar;
    User user;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityFaqBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        sessionManager = new SessionManager(FaqActivity.this);
        user = sessionManager.getUserDetails("");
        custPrograssbar = new CustPrograssbar();

        LinearLayoutManager mLayoutManager2 = new LinearLayoutManager(this);
        mLayoutManager2.setOrientation(LinearLayoutManager.VERTICAL);
        binding.recyclerProduct.setLayoutManager(mLayoutManager2);
        binding.recyclerProduct.setItemAnimator(new DefaultItemAnimator());

        binding.imgBack.setOnClickListener(v -> finish());

        getFaq();
    }

    private void getFaq() {
        custPrograssbar.prograssCreate(this);
        JSONObject jsonObject = new JSONObject();
        try {
            jsonObject.put("uid", user.getId());
        } catch (Exception e) {
            e.printStackTrace();
        }
        RequestBody bodyRequest = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
        Call<JsonObject> call = APIClient.getInterface().getFaq(bodyRequest);
        GetResult getResult = new GetResult();
        getResult.setMyListener(this);
        getResult.callForLogin(call, "1");
    }

    @Override
    public void callback(JsonObject result, String callNo) {
        try {
            custPrograssbar.closePrograssBar();
            if (callNo.equalsIgnoreCase("1")) {
                Gson gson = new Gson();
                Faq faq = gson.fromJson(result.toString(), Faq.class);
                if (faq.getResult().equalsIgnoreCase("true")) {
                    binding.recyclerProduct.setAdapter(new MyFaqAdepter(faq.getFaqData()));
                }
            }
        } catch (Exception e) {
            e.toString();
        }
    }

    public class MyFaqAdepter extends RecyclerView.Adapter<MyFaqAdepter.ViewHolder> {
        private List<FaqDataItem> orderData;

        public MyFaqAdepter(List<FaqDataItem> orderData) {
            this.orderData = orderData;
        }

        @Override
        public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.faq_item, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(ViewHolder holder, int position) {
            Log.e("position", "" + position);
            FaqDataItem order = orderData.get(position);
            holder.txtTital.setText("" + order.getQuestion());
            holder.txtAns.setText("" + order.getAnswer());

            holder.lvlClick.setOnClickListener(v -> {
                boolean isExpanded = holder.lvlItem.getVisibility() == View.VISIBLE;
                
                if (isExpanded) {
                    // Collapse
                    holder.lvlItem.animate()
                            .alpha(0f)
                            .scaleY(0.95f)
                            .setDuration(300)
                            .withEndAction(() -> holder.lvlItem.setVisibility(View.GONE))
                            .start();
                    
                    holder.imgRight.animate()
                            .rotation(0f)
                            .setDuration(300)
                            .start();
                } else {
                    // Expand
                    holder.lvlItem.setAlpha(0f);
                    holder.lvlItem.setScaleY(0.95f);
                    holder.lvlItem.setVisibility(View.VISIBLE);
                    
                    holder.lvlItem.animate()
                            .alpha(1f)
                            .scaleY(1f)
                            .setDuration(300)
                            .start();
                    
                    holder.imgRight.animate()
                            .rotation(180f)
                            .setDuration(300)
                            .start();
                }
            });
        }

        @Override
        public int getItemCount() {
            return orderData.size();
        }

        public class ViewHolder extends RecyclerView.ViewHolder {
            TextView txtTital;
            TextView txtAns;
            LinearLayout lvlItem;
            LinearLayout lvlClick;
            ImageView imgRight;

            public ViewHolder(View view) {
                super(view);
                txtTital = view.findViewById(R.id.txt_tital);
                txtAns = view.findViewById(R.id.txt_ans);
                lvlItem = view.findViewById(R.id.lvl_item);
                lvlClick = view.findViewById(R.id.lvl_click);
                imgRight = view.findViewById(R.id.img_right);
            }
        }
    }
}
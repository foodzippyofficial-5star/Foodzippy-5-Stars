
package com.cscodetech.eatggy.activity;

import static com.cscodetech.eatggy.utiles.SessionManager.currency;
import static com.cscodetech.eatggy.utiles.SessionManager.wallet;
import static com.cscodetech.eatggy.utiles.SessionManager.walletname;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cscodetech.eatggy.R;
import com.cscodetech.eatggy.databinding.ActivityMywalletBinding;
import com.cscodetech.eatggy.databinding.ItemHistryBinding;
import com.cscodetech.eatggy.model.User;
import com.cscodetech.eatggy.model.Wallet;
import com.cscodetech.eatggy.model.WalletitemItem;
import com.cscodetech.eatggy.retrofit.APIClient;
import com.cscodetech.eatggy.retrofit.GetResult;
import com.cscodetech.eatggy.utiles.CustPrograssbar;
import com.cscodetech.eatggy.utiles.SessionManager;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import org.json.JSONObject;

import java.util.List;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;

public class MywalletActivity extends BaseActivity implements GetResult.MyListener {

    private ActivityMywalletBinding binding;
    SessionManager sessionManager;
    CustPrograssbar custPrograssbar;
    User user;
    public static boolean walletUp = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMywalletBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        custPrograssbar = new CustPrograssbar();
        sessionManager = new SessionManager(this);
        user = sessionManager.getUserDetails("");

        binding.txtWalletname.setText("" + sessionManager.getStringData(walletname));
        binding.txtTotal.setText("" + sessionManager.getStringData(currency) + sessionManager.getIntData(wallet));

        binding.recyTransaction.setLayoutManager(new GridLayoutManager(this, 1));
        binding.recyTransaction.setItemAnimator(new DefaultItemAnimator());

        binding.imgBack.setOnClickListener(v -> finish());
        binding.txtAddmunny.setOnClickListener(v -> startActivity(new Intent(MywalletActivity.this, AddMoneyActivity.class)));

        getHistry();
    }

    private void getHistry() {
        custPrograssbar.prograssCreate(MywalletActivity.this);
        JSONObject jsonObject = new JSONObject();
        try {
            jsonObject.put("uid", user.getId());
        } catch (Exception e) {
            e.printStackTrace();
        }
        RequestBody bodyRequest = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
        Call<JsonObject> call = APIClient.getInterface().walletReport(bodyRequest);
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
                Wallet walletHistry = gson.fromJson(result.toString(), Wallet.class);
                sessionManager.setIntData(wallet, Integer.parseInt(walletHistry.getWallets()));
                binding.txtTotal.setText("" + sessionManager.getStringData(currency) + sessionManager.getIntData(wallet));
                if (walletHistry.getResult().equalsIgnoreCase("true")) {
                    if (walletHistry.getWalletitem().isEmpty()) {
                        binding.recyTransaction.setVisibility(View.GONE);
                        binding.lvlNotfound.setVisibility(View.VISIBLE);
                    } else {
                        HistryAdp histryAdp = new HistryAdp(walletHistry.getWalletitem());
                        binding.recyTransaction.setAdapter(histryAdp);
                    }
                } else {
                    binding.recyTransaction.setVisibility(View.GONE);
                    binding.lvlNotfound.setVisibility(View.VISIBLE);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public class HistryAdp extends RecyclerView.Adapter<HistryAdp.MyViewHolder> {
        private final List<WalletitemItem> list;

        public HistryAdp(List<WalletitemItem> list) {
            this.list = list;
        }

        public class MyViewHolder extends RecyclerView.ViewHolder {
            ItemHistryBinding binding;

            public MyViewHolder(ItemHistryBinding binding) {
                super(binding.getRoot());
                this.binding = binding;
            }
        }

        @NonNull
        @Override
        public MyViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater inflater = LayoutInflater.from(parent.getContext());
            ItemHistryBinding binding = ItemHistryBinding.inflate(inflater, parent, false);
            return new MyViewHolder(binding);
        }

        @Override
        public void onBindViewHolder(@NonNull MyViewHolder holder, int position) {
            WalletitemItem item = list.get(position);
            holder.binding.txtDate.setText(item.getTdate());
            holder.binding.txtMessage.setText(item.getMessage());

            if (item.getStatus().equalsIgnoreCase("Credit")) {
                holder.binding.txtAmount.setTextColor(holder.itemView.getContext().getResources().getColor(R.color.colorgreen));
                holder.binding.txtAmount.setText("+" + sessionManager.getStringData(SessionManager.currency) + item.getAmt());
            } else {
                holder.binding.txtAmount.setTextColor(holder.itemView.getContext().getResources().getColor(R.color.red));
                holder.binding.txtAmount.setText("-" + sessionManager.getStringData(SessionManager.currency) + item.getAmt());
            }
        }

        @Override
        public int getItemCount() {
            return list.size();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (walletUp) {
            walletUp = false;
            getHistry();
        }
    }
}

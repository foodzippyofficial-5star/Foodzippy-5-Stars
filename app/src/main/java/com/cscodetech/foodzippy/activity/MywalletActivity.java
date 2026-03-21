
package com.cscodetech.foodzippy.activity;

import static com.cscodetech.foodzippy.utiles.SessionManager.currency;
import static com.cscodetech.foodzippy.utiles.SessionManager.wallet;
import static com.cscodetech.foodzippy.utiles.SessionManager.walletname;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.databinding.ActivityMywalletBinding;
import com.cscodetech.foodzippy.databinding.ItemHistryBinding;
import com.cscodetech.foodzippy.model.User;
import com.cscodetech.foodzippy.model.Wallet;
import com.cscodetech.foodzippy.model.WalletitemItem;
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
        
        try {
            user = sessionManager.getUserDetails("");
            Log.d("MywalletActivity", "User object: " + (user != null ? "not null" : "null"));
            if (user != null) {
                Log.d("MywalletActivity", "User ID: " + user.getId());
            }
        } catch (Exception e) {
            Log.e("MywalletActivity", "Error getting user details: " + e.getMessage());
            e.printStackTrace();
            user = null;
        }

        // Set wallet name
        String walletName = sessionManager.getStringData(walletname);
        if (walletName == null || walletName.isEmpty()) {
            walletName = "Foodzippy Money";
        }
        binding.txtWalletname.setText(walletName);
        
        // Set currency and wallet amount
        String currencySymbol = sessionManager.getStringData(currency);
        if (currencySymbol == null || currencySymbol.isEmpty()) {
            currencySymbol = "₹";
        }
        int walletAmount = getWalletAmount();
        binding.txtTotal.setText(currencySymbol + walletAmount);

        binding.recyTransaction.setLayoutManager(new GridLayoutManager(this, 1));
        binding.recyTransaction.setItemAnimator(new DefaultItemAnimator());

        binding.imgBack.setOnClickListener(v -> finish());
        binding.txtAddmunny.setOnClickListener(v -> {
            try {
                startActivity(new Intent(MywalletActivity.this, AddMoneyActivity.class));
            } catch (Exception e) {
                Log.e("MywalletActivity", "Error opening AddMoneyActivity: " + e.getMessage());
            }
        });

        if (user != null && user.getId() != null && !user.getId().isEmpty()) {
            getHistry();
        } else {
            Log.w("MywalletActivity", "User not logged in, showing empty wallet");
            binding.recyTransaction.setVisibility(View.GONE);
            binding.lvlNotfound.setVisibility(View.VISIBLE);
        }
    }

    private void getHistry() {
        if (user == null || user.getId() == null) {
            return;
        }
        
        custPrograssbar.prograssCreate(MywalletActivity.this);
        JSONObject jsonObject = new JSONObject();
        try {
            jsonObject.put("uid", user.getId());
        } catch (Exception e) {
            e.printStackTrace();
            custPrograssbar.closePrograssBar();
            return;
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
                if (result == null) {
                    Log.e("MywalletActivity", "Result is null in callback");
                    binding.recyTransaction.setVisibility(View.GONE);
                    binding.lvlNotfound.setVisibility(View.VISIBLE);
                    return;
                }
                
                Gson gson = new Gson();
                Wallet walletHistry = gson.fromJson(result.toString(), Wallet.class);
                
                if (walletHistry != null && walletHistry.getWallets() != null && !walletHistry.getWallets().isEmpty()) {
                    try {
                        sessionManager.setIntData(wallet, Integer.parseInt(walletHistry.getWallets()));
                    } catch (NumberFormatException e) {
                        Log.e("MywalletActivity", "Error parsing wallet amount: " + e.getMessage());
                        sessionManager.setIntData(wallet, 0);
                    }
                }
                
                String currencySymbol = sessionManager.getStringData(currency);
                if (currencySymbol == null || currencySymbol.isEmpty()) {
                    currencySymbol = "₹";
                }
                binding.txtTotal.setText(currencySymbol + getWalletAmount());
                
                if (walletHistry != null && walletHistry.getResult() != null && walletHistry.getResult().equalsIgnoreCase("true")) {
                    if (walletHistry.getWalletitem() != null && !walletHistry.getWalletitem().isEmpty()) {
                        HistryAdp histryAdp = new HistryAdp(walletHistry.getWalletitem());
                        binding.recyTransaction.setAdapter(histryAdp);
                        binding.recyTransaction.setVisibility(View.VISIBLE);
                        binding.lvlNotfound.setVisibility(View.GONE);
                    } else {
                        binding.recyTransaction.setVisibility(View.GONE);
                        binding.lvlNotfound.setVisibility(View.VISIBLE);
                    }
                } else {
                    binding.recyTransaction.setVisibility(View.GONE);
                    binding.lvlNotfound.setVisibility(View.VISIBLE);
                }
            }
        } catch (Exception e) {
            Log.e("MywalletActivity", "Error in callback: " + e.getMessage());
            e.printStackTrace();
            if (binding != null) {
                binding.recyTransaction.setVisibility(View.GONE);
                binding.lvlNotfound.setVisibility(View.VISIBLE);
            }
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
            try {
                WalletitemItem item = list.get(position);
                if (item == null) return;
                
                holder.binding.txtDate.setText(item.getTdate() != null ? item.getTdate() : "");
                holder.binding.txtMessage.setText(item.getMessage() != null ? item.getMessage() : "");

                String currencySymbol = sessionManager.getStringData(SessionManager.currency);
                if (currencySymbol == null || currencySymbol.isEmpty()) {
                    currencySymbol = "₹";
                }
                
                String amount = item.getAmt() != null ? item.getAmt() : "0";
                
                if (item.getStatus() != null && item.getStatus().equalsIgnoreCase("Credit")) {
                    holder.binding.txtAmount.setTextColor(holder.itemView.getContext().getResources().getColor(R.color.colorgreen));
                    holder.binding.txtAmount.setText("+" + currencySymbol + amount);
                } else {
                    holder.binding.txtAmount.setTextColor(holder.itemView.getContext().getResources().getColor(R.color.red));
                    holder.binding.txtAmount.setText("-" + currencySymbol + amount);
                }
            } catch (Exception e) {
                Log.e("MywalletActivity", "Error in onBindViewHolder: " + e.getMessage());
                e.printStackTrace();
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

    /**
     * Safely get wallet amount - handles both String and Int stored in SharedPreferences
     */
    private int getWalletAmount() {
        try {
            return sessionManager.getIntData(wallet);
        } catch (ClassCastException e) {
            // wallet was stored as String, read it as String and parse
            try {
                String walletStr = sessionManager.getStringData(wallet);
                if (walletStr != null && !walletStr.isEmpty()) {
                    int amount = Integer.parseInt(walletStr);
                    // Fix the stored type for future
                    sessionManager.setIntData(wallet, amount);
                    return amount;
                }
            } catch (Exception ex) {
                Log.e("MywalletActivity", "Error parsing wallet string: " + ex.getMessage());
            }
            return 0;
        }
    }
}

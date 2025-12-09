package com.cscodetech.eatggy.activity;

import static com.cscodetech.eatggy.utiles.Utility.newAddress;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.cscodetech.eatggy.R;
import com.cscodetech.eatggy.databinding.ActivityAddressListBinding; // Generated ViewBinding for activity
import com.cscodetech.eatggy.databinding.AddresssItemBinding; // Generated ViewBinding for RecyclerView item
import com.cscodetech.eatggy.model.Address;
import com.cscodetech.eatggy.model.MyAddress;
import com.cscodetech.eatggy.model.RestResponse;
import com.cscodetech.eatggy.model.User;
import com.cscodetech.eatggy.retrofit.APIClient;
import com.cscodetech.eatggy.retrofit.GetResult;
import com.cscodetech.eatggy.utiles.CustPrograssbar;
import com.cscodetech.eatggy.utiles.SessionManager;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.List;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;

public class AddressListActivity extends BaseActivity implements GetResult.MyListener {

    private ActivityAddressListBinding binding;
    private CustPrograssbar custPrograssbar;
    private SessionManager sessionManager;
    private User user;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAddressListBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        custPrograssbar = new CustPrograssbar();
        sessionManager = new SessionManager(this);
        user = sessionManager.getUserDetails("");
        LinearLayoutManager layoutManager = new LinearLayoutManager(this, LinearLayoutManager.VERTICAL, false);
        binding.recycleAddress.setLayoutManager(layoutManager);

        // Set click listeners
        binding.imgBack.setOnClickListener(v -> finish());
        binding.lvlAddAddress.setOnClickListener(v -> {
            newAddress = 1;
            startActivity(new Intent(this, MapActivity.class));
        });

        getAddress();
    }

    private void getAddress() {
        custPrograssbar.prograssCreate(this);
        JSONObject jsonObject = new JSONObject();
        try {
            jsonObject.put("uid", user.getId());
            RequestBody bodyRequest = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
            Call<JsonObject> call = APIClient.getInterface().addressList(bodyRequest);
            GetResult getResult = new GetResult();
            getResult.setMyListener(this);
            getResult.callForLogin(call, "1");
        } catch (JSONException e) {
            e.printStackTrace();
            custPrograssbar.closePrograssBar();
        }
    }

    private void removeAddress(String aid) {
        custPrograssbar.prograssCreate(this);
        JSONObject jsonObject = new JSONObject();
        try {
            jsonObject.put("uid", user.getId());
            jsonObject.put("aid", aid);
            RequestBody bodyRequest = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
            Call<JsonObject> call = APIClient.getInterface().removeAddress(bodyRequest);
            GetResult getResult = new GetResult();
            getResult.setMyListener(this);
            getResult.callForLogin(call, "2");
        } catch (JSONException e) {
            e.printStackTrace();
            custPrograssbar.closePrograssBar();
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
            AddresssItemBinding itemBinding = AddresssItemBinding.inflate(LayoutInflater.from(context), parent, false);
            return new AddressHolder(itemBinding);
        }

        @Override
        public void onBindViewHolder(@NonNull AddressHolder holder, int position) {
            MyAddress address = listItems.get(position);
            holder.binding.txtType.setText(address.getType());
            holder.binding.txtFulladdress.setText(address.getHno() + "," + address.getLandmark() + "," + address.getAddress());
            Glide.with(context)
                    .load(APIClient.baseUrl + "/" + address.getAddressImage())
                    .into(holder.binding.imgBanner);

            holder.binding.txtEdit.setOnClickListener(v -> {
                newAddress = 1;
                startActivity(new Intent(AddressListActivity.this, MapActivity.class)
                        .putExtra("lat", Double.parseDouble(address.getLatMap()))
                        .putExtra("long", Double.parseDouble(address.getLongMap()))
                        .putExtra("landmark", address.getLandmark())
                        .putExtra("hno", address.getHno())
                        .putExtra("atype", address.getType())
                        .putExtra("newuser", "old")
                        .putExtra("userid", user.getId())
                        .putExtra("aid", address.getId()));
            });

            holder.binding.txtDelete.setOnClickListener(v -> removeAddress(address.getId()));
        }

        @Override
        public int getItemCount() {
            return listItems.size();
        }

        public class AddressHolder extends RecyclerView.ViewHolder {
            private final AddresssItemBinding binding;

            public AddressHolder(AddresssItemBinding binding) {
                super(binding.getRoot());
                this.binding = binding;
            }
        }
    }

    @Override
    public void callback(JsonObject result, String callNo) {
        try {
            custPrograssbar.closePrograssBar();
            if (callNo.equalsIgnoreCase("1")) {
                Gson gson = new Gson();
                Address address = gson.fromJson(result.toString(), Address.class);
                if (address.getResult().equalsIgnoreCase("true")) {
                    binding.recycleAddress.setVisibility(View.VISIBLE);
                    binding.recycleAddress.setAdapter(new AdapterAddress(AddressListActivity.this, address.getAddressList()));
                } else {
                    binding.recycleAddress.setVisibility(View.GONE);
                    sessionManager.setAddress(new MyAddress());
                }
            } else if (callNo.equalsIgnoreCase("2")) {
                Gson gson = new Gson();
                RestResponse restResponse = gson.fromJson(result.toString(), RestResponse.class);
                if (restResponse.getResult().equalsIgnoreCase("true")) {
                    getAddress();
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
        if (sessionManager != null && newAddress == 1) {
            newAddress = 0;
            getAddress();
        }
    }
}
package com.cscodetech.eatggy.activity;

import static com.cscodetech.eatggy.utiles.Utility.changeAddress;
import static com.cscodetech.eatggy.utiles.Utility.newAddress;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.cscodetech.eatggy.R;
import com.cscodetech.eatggy.databinding.ActivityDeliveryLocationBinding;
import com.cscodetech.eatggy.model.Address;
import com.cscodetech.eatggy.model.MyAddress;
import com.cscodetech.eatggy.model.User;
import com.cscodetech.eatggy.retrofit.APIClient;
import com.cscodetech.eatggy.retrofit.GetResult;
import com.cscodetech.eatggy.utiles.CustPrograssbar;
import com.cscodetech.eatggy.utiles.SessionManager;
import com.google.android.gms.common.api.Status;
import com.google.android.libraries.places.api.model.Place;
import com.google.android.libraries.places.widget.Autocomplete;
import com.google.android.libraries.places.widget.AutocompleteActivity;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import org.json.JSONObject;

import java.util.List;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;

public class DeliveryLocationActivity extends BaseActivity implements GetResult.MyListener {
    private ActivityDeliveryLocationBinding binding;
    CustPrograssbar custPrograssbar;
    SessionManager sessionManager;
    User user;
    int placeAutocompleteRequestCode = 1011;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityDeliveryLocationBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        custPrograssbar = new CustPrograssbar();
        sessionManager = new SessionManager(DeliveryLocationActivity.this);
        user = sessionManager.getUserDetails("");

        LinearLayoutManager layoutManager = new LinearLayoutManager(DeliveryLocationActivity.this, LinearLayoutManager.VERTICAL, false);
        binding.recycleAddress.setLayoutManager(layoutManager);
        getAddress();

        binding.lvlCurrentlocation.setOnClickListener(v ->
                startActivity(new Intent(DeliveryLocationActivity.this, MapActivity.class)));

        binding.imgBack.setOnClickListener(v -> finish());
    }

    private void getAddress() {
        custPrograssbar.prograssCreate(this);
        JSONObject jsonObject = new JSONObject();
        try {
            jsonObject.put("uid", user.getId());
        } catch (Exception e) {
            e.printStackTrace();
        }
        RequestBody bodyRequest = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
        Call<JsonObject> call = APIClient.getInterface().addressList(bodyRequest);
        GetResult getResult = new GetResult();
        getResult.setMyListener(this);
        getResult.callForLogin(call, "1");
    }

    public class AdepterAddress extends RecyclerView.Adapter<AdepterAddress.BannerHolder> {
        private Context context;
        private List<MyAddress> listItems;

        public AdepterAddress(Context context, List<MyAddress> mBanner) {
            this.context = context;
            this.listItems = mBanner;
        }

        @NonNull
        @Override
        public AdepterAddress.BannerHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(context).inflate(R.layout.addresss_item, parent, false);
            return new AdepterAddress.BannerHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull AdepterAddress.BannerHolder holder, int position) {
            holder.txtType.setText("" + listItems.get(position).getType());
            holder.txtFulladdress.setText("" + listItems.get(position).getHno() + "," + listItems.get(position).getLandmark() + "," + listItems.get(position).getAddress());
            Glide.with(context).load(APIClient.baseUrl + "/" + listItems.get(position).getAddressImage()).into(holder.imgBanner);

            holder.txtEdit.setVisibility(View.GONE);
            holder.txtDelete.setVisibility(View.GONE);

            holder.lvlHome.setOnClickListener(v -> {
                sessionManager.setAddress(listItems.get(position));
                finish();
            });
        }

        @Override
        public int getItemCount() {
            return listItems.size();
        }

        public class BannerHolder extends RecyclerView.ViewHolder {
            ImageView imgBanner;
            TextView txtType;
            TextView txtFulladdress;
            TextView txtEdit;
            TextView txtDelete;
            LinearLayout lvlHome;

            public BannerHolder(@NonNull View itemView) {
                super(itemView);
                imgBanner = itemView.findViewById(R.id.img_banner);
                txtType = itemView.findViewById(R.id.txt_type);
                txtFulladdress = itemView.findViewById(R.id.txt_fulladdress);
                txtEdit = itemView.findViewById(R.id.txt_edit);
                txtDelete = itemView.findViewById(R.id.txt_delete);
                lvlHome = itemView.findViewById(R.id.lvl_home);
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == placeAutocompleteRequestCode) {
            if (resultCode == RESULT_OK) {
                Place place = Autocomplete.getPlaceFromIntent(data);
                Log.e("lat", "" + place.getLatLng().latitude);
                Log.e("lat", "" + place.getLatLng().longitude);
            } else if (resultCode == AutocompleteActivity.RESULT_ERROR) {
                Status status = Autocomplete.getStatusFromIntent(data);
                Log.e("TAG", status.getStatusMessage());
            } else if (resultCode == RESULT_CANCELED) {
                // The user canceled the operation.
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
                    binding.recycleAddress.setAdapter(new AdepterAddress(DeliveryLocationActivity.this, address.getAddressList()));
                    changeAddress = true;
                }
            }
        } catch (Exception e) {
            e.toString();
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
package com.cscodetech.eatggy.activity;

import static com.cscodetech.eatggy.utiles.SessionManager.login;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.cscodetech.eatggy.R;
import com.cscodetech.eatggy.databinding.ActivityHomeBinding;
import com.cscodetech.eatggy.databinding.AddresssItem1Binding;
import com.cscodetech.eatggy.fragment.AccountFragment;
import com.cscodetech.eatggy.fragment.HomeFragment;
import com.cscodetech.eatggy.model.Address;
import com.cscodetech.eatggy.model.MyAddress;
import com.cscodetech.eatggy.model.User;
import com.cscodetech.eatggy.retrofit.APIClient;
import com.cscodetech.eatggy.retrofit.GetResult;
import com.cscodetech.eatggy.utiles.CustPrograssbar;
import com.cscodetech.eatggy.utiles.MyHelper;
import com.cscodetech.eatggy.utiles.SessionManager;
import com.cscodetech.eatggy.utiles.Utility;
import com.google.android.material.bottomnavigation.BottomNavigationItemView;
import com.google.android.material.bottomnavigation.BottomNavigationMenuView;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;

public class HomeActivity extends BaseActivity implements BottomNavigationView.OnNavigationItemSelectedListener, GetResult.MyListener {

    private ActivityHomeBinding binding;
    SessionManager sessionManager;
    MyHelper myHelper;
    public static HomeActivity homeActivity;
    View cartBadge;
    CustPrograssbar custPrograssbar;
    User user;

    public static HomeActivity getInstance() {
        return homeActivity;
    }

    @RequiresApi(api = Build.VERSION_CODES.M)
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityHomeBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        custPrograssbar = new CustPrograssbar();
        homeActivity = this;

        cartBadge = LayoutInflater.from(this).inflate(R.layout.custom_cart_item_layout, binding.bottomNavigation, false);
        myHelper = new MyHelper(this);
        sessionManager = new SessionManager(this);
        user = sessionManager.getUserDetails("");
        binding.bottomNavigation.setOnNavigationItemSelectedListener(this);

        LocationManager manager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        if (!manager.isProviderEnabled(LocationManager.GPS_PROVIDER) && Utility.hasGPSDevice(this)) {
            if (sessionManager.getBooleanData(login)) {
                getAddress();
            } else {
                selectLocation(this, new ArrayList<>());
            }
        } else {
            requestPermissions(new String[]{Manifest.permission.CALL_PHONE, Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION}, 101);
            binding.bottomNavigation.setSelectedItemId(R.id.menu_food);
        }

        cartCounter();
    }

    public void isDevlopermode() {
        binding.lvlDmode.setVisibility(View.VISIBLE);
        binding.fragmentFrame.setVisibility(View.GONE);
        binding.bottomNavigation.setVisibility(View.GONE);
    }

    public void cartCounter() {


        int total = myHelper.getAllData().getCount();

        TextView txtItemt = cartBadge.findViewById(R.id.txt_itemt);

        if (total > 0) {
            txtItemt.setText(String.valueOf(total));
            cartBadge.setVisibility(View.VISIBLE);
        } else {
            cartBadge.setVisibility(View.GONE);
        }

    }

    public void callFragment(Fragment fragmentClass) {
        FragmentManager fragmentManager = getSupportFragmentManager();
        fragmentManager.beginTransaction().replace(R.id.fragment_frame, fragmentClass).addToBackStack("adds").commit();
    }

    BottomSheetDialog mBottomSheetDialog;

    public void selectLocation(Context context, List<MyAddress> list) {
        Activity activity = (Activity) context;
        mBottomSheetDialog = new BottomSheetDialog(activity);
        View sheetView = activity.getLayoutInflater().inflate(R.layout.cust_location_layout, null);
        Button button = sheetView.findViewById(R.id.btn_location);
        TextView txtTitle = sheetView.findViewById(R.id.txt_title);
        RecyclerView rvList = sheetView.findViewById(R.id.rv_list);

        if (sessionManager.getBooleanData(login)) {
            rvList.setLayoutManager(new LinearLayoutManager(this));
            rvList.setAdapter(new AdepterAddress(this, list));
        } else {
            rvList.setVisibility(View.GONE);
            txtTitle.setVisibility(View.GONE);
        }

        button.setOnClickListener(v -> {
            LocationManager manager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
            if (!manager.isProviderEnabled(LocationManager.GPS_PROVIDER) && Utility.hasGPSDevice(this)) {
                Utility.enableLoc(this);
                mBottomSheetDialog.cancel();
                
            }
        });

        mBottomSheetDialog.setContentView(sheetView);
        mBottomSheetDialog.setCancelable(false);
        mBottomSheetDialog.show();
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

    @Override
    public boolean onNavigationItemSelected(MenuItem item) {
        int itemId = item.getItemId();
        if (itemId == R.id.menu_home) {
            // Navigate back to GuestHomeActivity
            startActivity(new Intent(this, GuestHomeActivity.class));
            finish();
            return true;
        } else if (itemId == R.id.menu_food) {
            callFragment(new HomeFragment());
            return true;
        } else if (itemId == R.id.menu_flash) {
            // Show Flash content inside the HomeActivity so the bottom tab remains visible
            callFragment(new com.cscodetech.eatggy.fragment.FlashFragment());
            return true;
        } else if (itemId == R.id.menu_high_protein) {
            // High Protein - load fragment matching mock header
            callFragment(new com.cscodetech.eatggy.fragment.HighProteinFragment());
            return true;
        } else if (itemId == R.id.menu_reorder) {
            callFragment(new com.cscodetech.eatggy.fragment.ReorderFragment());
            return true;
        }
        return false;
    }


    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode == -1) {
            callFragment(new HomeFragment());
        }
    }

    @Override
    public void callback(JsonObject result, String callNo) {
        custPrograssbar.closePrograssBar();
        if ("1".equalsIgnoreCase(callNo)) {
            Address address = new Gson().fromJson(result.toString(), Address.class);
            if ("true".equalsIgnoreCase(address.getResult())) {
                selectLocation(this, address.getAddressList());
            }
        }
    }

    public class AdepterAddress extends RecyclerView.Adapter<AdepterAddress.BannerHolder> {
        private final Context context;
        private final List<MyAddress> listItems;

        public AdepterAddress(Context context, List<MyAddress> listItems) {
            this.context = context;
            this.listItems = listItems;
        }

        @NonNull
        @Override
        public BannerHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater inflater = LayoutInflater.from(context);
            AddresssItem1Binding binding = AddresssItem1Binding.inflate(inflater, parent, false);
            return new BannerHolder(binding);
        }

        @Override
        public void onBindViewHolder(@NonNull BannerHolder holder, int position) {
            MyAddress item = listItems.get(position);
            holder.binding.txtType.setText(item.getType());
            holder.binding.txtFulladdress.setText(item.getAddress());
            Glide.with(context).load(APIClient.baseUrl + "/" + item.getAddressImage()).into(holder.binding.imgBanner);

            holder.binding.lvlHome.setOnClickListener(v -> {
                sessionManager.setAddress(item);
                if (mBottomSheetDialog != null)
                    mBottomSheetDialog.cancel();
                binding.bottomNavigation.setSelectedItemId(R.id.menu_food);
            });
        }

        @Override
        public int getItemCount() {
            return listItems.size();
        }

        public class BannerHolder extends RecyclerView.ViewHolder {
            AddresssItem1Binding binding;

            public BannerHolder(@NonNull AddresssItem1Binding binding) {
                super(binding.getRoot());
                this.binding = binding;
            }
        }
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        Fragment fragment = getSupportFragmentManager().findFragmentById(R.id.fragment_frame);
        if (!(fragment instanceof HomeFragment)) {
            finish();
        }
    }
}

package com.cscodetech.eatggy.fragment;

import static com.cscodetech.eatggy.utiles.Utility.changeAddress;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cscodetech.eatggy.R;
import com.cscodetech.eatggy.activity.DeliveryLocationActivity;
import com.cscodetech.eatggy.activity.HomeActivity;
import com.cscodetech.eatggy.activity.OffersActivity;
import com.cscodetech.eatggy.activity.RestaurantsActivity;
import com.cscodetech.eatggy.activity.RestorentListActivity;
import com.cscodetech.eatggy.adepter.BannerAdp;
import com.cscodetech.eatggy.adepter.CategoryAdp;
import com.cscodetech.eatggy.adepter.PopularRestaurantsAdp;
import com.cscodetech.eatggy.adepter.RestaurantsAdp;
import com.cscodetech.eatggy.databinding.FragmentHomeBinding;
import com.cscodetech.eatggy.model.BannerItem;
import com.cscodetech.eatggy.model.Home;
import com.cscodetech.eatggy.model.MyAddress;
import com.cscodetech.eatggy.model.User;
import com.cscodetech.eatggy.retrofit.APIClient;
import com.cscodetech.eatggy.retrofit.GetResult;
import com.cscodetech.eatggy.utiles.CustPrograssbar;
import com.cscodetech.eatggy.utiles.SessionManager;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import org.json.JSONObject;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;

public class HomeFragment extends Fragment implements CategoryAdp.RecyclerTouchListener, BannerAdp.RecyclerTouchListener, RestaurantsAdp.RecyclerTouchListener, GetResult.MyListener, PopularRestaurantsAdp.RecyclerTouchListener {

    private FragmentHomeBinding binding;
    SessionManager sessionManager;
    MyAddress myAddress;
    CustPrograssbar custPrograssbar;
    User user;
    RestaurantsAdp restaurantsAdp;
    PopularRestaurantsAdp popularRestaurantsAdp;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        custPrograssbar = new CustPrograssbar();
        sessionManager = new SessionManager(getActivity());
        user = sessionManager.getUserDetails("");

        if (user.getName() != null)
            binding.txtTitleCategory.setText(user.getName() + ", " + getResources().getString(R.string.what_s_on_your_mind));

        setupRecyclerViews();

        myAddress = sessionManager.getAddress();
        updateAddressUI();
        getHome();

        binding.txtAddress.setOnClickListener(v -> startActivity(new Intent(getActivity(), DeliveryLocationActivity.class)));
        binding.txtOffers.setOnClickListener(v -> startActivity(new Intent(getActivity(), OffersActivity.class)));

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            binding.recyclerRestorent.addOnScrollListener(new RecyclerView.OnScrollListener() {
                @Override
                public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                    super.onScrolled(recyclerView, dx, dy);
                    int starPos = ((LinearLayoutManager) binding.recyclerRestorent.getLayoutManager()).findFirstVisibleItemPosition();
                    int lastPos = ((LinearLayoutManager) binding.recyclerRestorent.getLayoutManager()).findLastVisibleItemPosition();
                    if (starPos <= lastPos) {
                        while (true) {
                            RestaurantsAdp.MyViewHolder holder = (RestaurantsAdp.MyViewHolder) binding.recyclerRestorent.findViewHolderForLayoutPosition(starPos);
                            if (holder != null) {
//                                holder.imageView.setRotation(holder.imageView.getRotation() + (float) dy);
                            }
                            if (starPos == lastPos) break;
                            ++starPos;
                        }
                    }
                }
            });
        }

        return binding.getRoot();
    }

    private void setupRecyclerViews() {
        binding.recyclerBanner.setLayoutManager(new LinearLayoutManager(getActivity(), LinearLayoutManager.HORIZONTAL, false));
        binding.recyclerBanner.setItemAnimator(new DefaultItemAnimator());

        binding.recyclerCategory.setLayoutManager(new GridLayoutManager(getActivity(), 2, GridLayoutManager.HORIZONTAL, false));
        binding.recyclerCategory.setItemAnimator(new DefaultItemAnimator());

        binding.recyclerRestorent.setLayoutManager(new LinearLayoutManager(getActivity(), LinearLayoutManager.VERTICAL, false));
        binding.recyclerRestorent.setItemAnimator(new DefaultItemAnimator());

        binding.recyclerPopular.setLayoutManager(new LinearLayoutManager(getActivity(), LinearLayoutManager.HORIZONTAL, false));
        binding.recyclerPopular.setItemAnimator(new DefaultItemAnimator());
    }

    private void updateAddressUI() {
        if (myAddress.getType() != null) {
            binding.txtType.setVisibility(View.VISIBLE);
            binding.txtType.setText(myAddress.getType());
        } else {
            binding.txtType.setVisibility(View.GONE);
        }
        binding.txtAddress.setText(myAddress.getAddress());
    }

    private void getHome() {
        custPrograssbar.prograssCreate(getActivity());
        JSONObject jsonObject = new JSONObject();
        try {
            jsonObject.put("uid", user.getId());
            jsonObject.put("lats", myAddress.getLatMap());
            jsonObject.put("longs", myAddress.getLongMap());
        } catch (Exception e) {
            e.printStackTrace();
        }
        RequestBody bodyRequest = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
        Call<JsonObject> call = APIClient.getInterface().getHome(bodyRequest);
        GetResult getResult = new GetResult();
        getResult.setMyListener(this);
        getResult.callForLogin(call, "1");
    }

    @Override
    public void callback(JsonObject result, String callNo) {
        try {
            custPrograssbar.closePrograssBar();
            if (callNo.equalsIgnoreCase("1")) {
                Home home = new Gson().fromJson(result.toString(), Home.class);
                if (home.getResult().equalsIgnoreCase("true")) {
                    sessionManager.setIntData(SessionManager.istip, home.getResultData().getMainData().getIsTip());
                    sessionManager.setStringData(SessionManager.tips, home.getResultData().getMainData().getTip());
                    sessionManager.setIntData(SessionManager.istax, home.getResultData().getMainData().getIsTax());
                    sessionManager.setStringData(SessionManager.taxs, home.getResultData().getMainData().getTax());
                    sessionManager.setStringData(SessionManager.walletname, home.getResultData().getMainData().getWname());
                    sessionManager.setStringData(SessionManager.currency, home.getResultData().getMainData().getCurrency());

                    binding.recyclerBanner.setAdapter(new BannerAdp(getActivity(), home.getResultData().getBanner(), this));
                    binding.recyclerCategory.setAdapter(new CategoryAdp(getActivity(), home.getResultData().getCatlist(), this));
                    restaurantsAdp = new RestaurantsAdp(getActivity(), home.getResultData().getRestuarantData(), this);
                    binding.recyclerRestorent.setAdapter(restaurantsAdp);
                    popularRestaurantsAdp = new PopularRestaurantsAdp(getActivity(), home.getResultData().getPopularRestuarant(), this);
                    binding.recyclerPopular.setAdapter(popularRestaurantsAdp);

                    if (home.getResultData().getMainData().getSnote().equalsIgnoreCase("1")) {
                        binding.lvlNote.setVisibility(View.VISIBLE);
                        binding.txtSnote.setText(home.getResultData().getMainData().getNote());
                    } else {
                        binding.lvlNote.setVisibility(View.GONE);
                    }
                    binding.imgFooter.setVisibility(View.VISIBLE);

                    if (home.getResultData().getMainData().getIsDmode().equalsIgnoreCase("1")) {
                        HomeActivity.getInstance().isDevlopermode();
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    public void onCategoryItem(String cid, String title, String image) {
        startActivity(new Intent(getActivity(), RestorentListActivity.class).putExtra("cid", cid).putExtra("title", title).putExtra("image", image));
    }

    @Override
    public void onBannerItem(BannerItem item, int position) {
        if (!item.getRid().equalsIgnoreCase("0")) {
            startActivity(new Intent(getActivity(), RestaurantsActivity.class).putExtra("rid", item.getRid()));
        }
    }

    @Override
    public void onRestaurantsItem(String rid, int position) {
        startActivity(new Intent(getActivity(), RestaurantsActivity.class).putExtra("rid", rid));
    }

    @Override
    public void onPopularRestaurantsItem(String rid, int position) {
        startActivity(new Intent(getActivity(), RestaurantsActivity.class).putExtra("rid", rid));
    }

    @Override
    public void onResume() {
        super.onResume();
        if (changeAddress && custPrograssbar != null && sessionManager != null) {
            changeAddress = false;
            myAddress = sessionManager.getAddress();
            updateAddressUI();
            getHome();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}

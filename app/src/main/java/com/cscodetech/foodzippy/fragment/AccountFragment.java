package com.cscodetech.foodzippy.fragment;

import static com.cscodetech.foodzippy.utiles.SessionManager.languages;
import static com.cscodetech.foodzippy.utiles.SessionManager.walletname;
import static com.cscodetech.foodzippy.utiles.Utility.newAddress;
import static com.cscodetech.foodzippy.utiles.Utility.ratesupdat;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.RequiresApi;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.activity.*;
import com.cscodetech.foodzippy.adepter.OrderAdp;
import com.cscodetech.foodzippy.databinding.FragmentAccountBinding;
import com.cscodetech.foodzippy.model.*;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.retrofit.GetResult;
import com.cscodetech.foodzippy.utiles.CustPrograssbar;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.textfield.TextInputEditText;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;

public class AccountFragment extends Fragment implements OrderAdp.RecyclerTouchListener, GetResult.MyListener {

    private FragmentAccountBinding binding;
    private CustPrograssbar custPrograssbar;
    private SessionManager sessionManager;
    private User user;
    private OrderAdp orderAdp;
    private int count = 1;
    private List<OrderHistoryItem> orderHistoryItems = new ArrayList<>();

    public AccountFragment() {}

    @RequiresApi(api = Build.VERSION_CODES.M)
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentAccountBinding.inflate(inflater, container, false);
        sessionManager = new SessionManager(requireActivity());
        custPrograssbar = new CustPrograssbar();
        user = sessionManager.getUserDetails("");

        setupViews();
        getOrders();

        return binding.getRoot();
    }

    private void setupViews() {
        binding.txtName.setText(user.getName());
        binding.txtNoandemail.setText(user.getMobile());
        binding.txtWallettital.setText(sessionManager.getStringData(walletname));

        binding.myOrder.setLayoutManager(new LinearLayoutManager(getActivity()));

        binding.lvlLanguage.setOnClickListener(v -> showLanguageBottomSheet());
        binding.lvlRefer.setOnClickListener(v -> startActivity(new Intent(getActivity(), ReferlActivity.class)));
        binding.lvlAddress.setOnClickListener(v -> {
            newAddress = 1;
            startActivity(new Intent(getActivity(), AddressListActivity.class));
        });
        binding.txtLoadmore.setOnClickListener(v -> {
            count++;
            getOrders();
        });
        binding.lvlFavrits.setOnClickListener(v -> startActivity(new Intent(getActivity(), FavritsActivity.class)));
        binding.lvlOffers.setOnClickListener(v -> startActivity(new Intent(getActivity(), OffersActivity.class)));
        binding.lvlFaq.setOnClickListener(v -> startActivity(new Intent(getActivity(), FaqActivity.class)));
        binding.txtEdit.setOnClickListener(v -> editProfile(getActivity()));
        binding.lvlHelp.setOnClickListener(v -> startActivity(new Intent(getActivity(), HelpActivity.class)));

        binding.lvlMunny.setOnClickListener(v -> {
            Intent intent = (user.getIsVerify() == 0)
                    ? new Intent(getActivity(), WalletActivatActivity.class)
                    : new Intent(getActivity(), MywalletActivity.class);
            startActivity(intent);
        });

        binding.lvlLogout.setOnClickListener(v -> {
            sessionManager.logoutUser();
            User defaultUser = new User();
            defaultUser.setId("0");
            sessionManager.setUserDetails("", defaultUser);
            startActivity(new Intent(getActivity(), LoginActivity.class)
                    .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        });

        binding.lvlMyaccount.setOnClickListener(v -> {
            if (binding.lvlSubacount.getVisibility() == View.VISIBLE) {
                binding.lvlSubacount.setVisibility(View.GONE);
                binding.imgArror.setImageResource(R.drawable.ic_profile_arrow_down);
            } else {
                binding.lvlSubacount.setVisibility(View.VISIBLE);
                binding.imgArror.setImageResource(R.drawable.ic_profile_arrow_right);
            }
        });
    }

    private void getOrders() {
        custPrograssbar.prograssCreate(getActivity());
        JSONObject jsonObject = new JSONObject();
        try {
            jsonObject.put("uid", user.getId());
            jsonObject.put("page", count);
        } catch (Exception e) {
            e.printStackTrace();
        }
        RequestBody bodyRequest = RequestBody.create(
                MediaType.parse("application/json"), jsonObject.toString());
        Call<JsonObject> call = APIClient.getInterface().getOrderHistry(bodyRequest);
        GetResult getResult = new GetResult();
        getResult.setMyListener(this);
        getResult.callForLogin(call, "1");
    }

    @Override
    public void callback(JsonObject result, String callNo) {
        try {
            custPrograssbar.closePrograssBar();
            Gson gson = new Gson();

            if ("1".equals(callNo)) {
                Order order = gson.fromJson(result.toString(), Order.class);
                if (order.getResult().equalsIgnoreCase("true")) {
                    if (orderHistoryItems.isEmpty()) {
                        orderHistoryItems = order.getOrderHistory();
                        if (orderHistoryItems.size() < 4) {
                            binding.txtLoadmore.setVisibility(View.GONE);
                        }
                        orderAdp = new OrderAdp(getActivity(), orderHistoryItems, this);
                        binding.myOrder.setAdapter(orderAdp);
                    } else if (!order.getOrderHistory().isEmpty()) {
                        orderHistoryItems.addAll(order.getOrderHistory());
                        orderAdp.notifyDataSetChanged();
                    } else {
                        binding.txtLoadmore.setVisibility(View.GONE);
                    }
                }
            } else if ("2".equals(callNo)) {
                Login loginUser = gson.fromJson(result.toString(), Login.class);
                if (loginUser.getResult().equalsIgnoreCase("true")) {
                    sessionManager.setUserDetails("", loginUser.getUserLogin());
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void showLanguageBottomSheet() {
        BottomSheetDialog sheetDialog = new BottomSheetDialog(getActivity());
        View view = getLayoutInflater().inflate(R.layout.custome_launguage, null);

        view.findViewById(R.id.lvl_english).setOnClickListener(v -> setLanguage("en"));
        view.findViewById(R.id.lvl_gujrati).setOnClickListener(v -> setLanguage("gu"));
        view.findViewById(R.id.lvl_arb).setOnClickListener(v -> setLanguage("ar"));
        view.findViewById(R.id.lvl_hind).setOnClickListener(v -> setLanguage("hi"));

        sheetDialog.setContentView(view);
        sheetDialog.show();
    }

    private void setLanguage(String langCode) {
        sessionManager.setStringData(languages, langCode);
        Intent intent = new Intent(getActivity(), HomeActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        requireActivity().finish();
    }

    private void editProfile(Context context) {
        Activity activity = (Activity) context;
        BottomSheetDialog dialog = new BottomSheetDialog(activity);
        View rootView = activity.getLayoutInflater().inflate(R.layout.editeacount_layout, null);
        dialog.setContentView(rootView);

        EditText edName = rootView.findViewById(R.id.ed_name);
        TextView btnCreate = rootView.findViewById(R.id.btn_create);
        TextInputEditText edPassword = rootView.findViewById(R.id.ed_password);

        edName.setText(user.getName());
        edPassword.setText(user.getPassword());

        btnCreate.setOnClickListener(v -> {
            if (TextUtils.isEmpty(edName.getText())) {
                edName.setError(getString(R.string.emobile));
            } else if (TextUtils.isEmpty(edPassword.getText())) {
                edPassword.setError(getString(R.string.epassword));
            } else {
                dialog.dismiss();
                updateProfile(edName.getText().toString(), edPassword.getText().toString());
            }
        });

        dialog.show();
    }

    private void updateProfile(String name, String password) {
        custPrograssbar.prograssCreate(getActivity());
        JSONObject jsonObject = new JSONObject();
        try {
            jsonObject.put("uid", user.getId());
            jsonObject.put("name", name);
            jsonObject.put("password", password);
        } catch (Exception e) {
            e.printStackTrace();
        }

        RequestBody bodyRequest = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
        Call<JsonObject> call = APIClient.getInterface().updateProfile(bodyRequest);
        GetResult getResult = new GetResult();
        getResult.setMyListener(this);
        getResult.callForLogin(call, "2");
    }

    @Override
    public void onOrderItem(String oid) {
        startActivity(new Intent(getActivity(), OrderActivity.class).putExtra("oid", oid));
    }

    @Override
    public void onResume() {
        super.onResume();
        if (ratesupdat) {
            ratesupdat = false;
            getOrders();
        }
    }
}

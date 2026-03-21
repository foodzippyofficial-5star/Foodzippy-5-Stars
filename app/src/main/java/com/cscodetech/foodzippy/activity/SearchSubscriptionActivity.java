package com.cscodetech.foodzippy.activity;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.adepter.ServiceRestaurantAdapter;
import com.cscodetech.foodzippy.model.Home;
import com.cscodetech.foodzippy.model.RestuarantDataItem;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.retrofit.UserService;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class SearchSubscriptionActivity extends AppCompatActivity {

    private static final String TAG = "SearchSubscriptionActivity";

    private EditText edtSearch;
    private RecyclerView recyclerResults;
    private TextView txtEmpty;
    private TextView txtNoResults;

    private ServiceRestaurantAdapter adapter;
    private List<RestuarantDataItem> displayList = new ArrayList<>();
    private List<RestuarantDataItem> fullList = new ArrayList<>();

    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_search_subscription);

        sessionManager = new SessionManager(this);

        edtSearch = findViewById(R.id.edt_search);
        recyclerResults = findViewById(R.id.recycler_results);
        txtEmpty = findViewById(R.id.txt_empty);
        txtNoResults = findViewById(R.id.txt_no_results);

        // Back button
        findViewById(R.id.img_back).setOnClickListener(v -> finish());

        // Setup RecyclerView
        adapter = new ServiceRestaurantAdapter(this, displayList, restaurant -> {
            Intent intent = new Intent(SearchSubscriptionActivity.this, SubscriptionPlansActivity.class);
            intent.putExtra("rest_id", restaurant.getRestId());
            intent.putExtra("rest_title", restaurant.getRestTitle());
            intent.putExtra("rest_img", restaurant.getRestImg());
            intent.putExtra("rest_address", restaurant.getRestFullAddress());
            startActivity(intent);
        });
        recyclerResults.setLayoutManager(new LinearLayoutManager(this));
        recyclerResults.setAdapter(adapter);

        // TextWatcher for live search
        edtSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterList(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        // Show keyboard automatically
        edtSearch.requestFocus();
        edtSearch.post(() -> {
            InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (imm != null) imm.showSoftInput(edtSearch, InputMethodManager.SHOW_IMPLICIT);
        });

        // Fetch data from API
        fetchRestaurantData();
    }

    private void filterList(String query) {
        displayList.clear();
        if (query.trim().isEmpty()) {
            // Show "type to search" hint
            txtEmpty.setVisibility(View.VISIBLE);
            txtNoResults.setVisibility(View.GONE);
            recyclerResults.setVisibility(View.GONE);
            adapter.notifyDataSetChanged();
            return;
        }

        String lower = query.toLowerCase().trim();
        for (RestuarantDataItem item : fullList) {
            if (item.getRestTitle() != null && item.getRestTitle().toLowerCase().contains(lower)) {
                displayList.add(item);
            }
        }

        adapter.notifyDataSetChanged();

        txtEmpty.setVisibility(View.GONE);
        if (displayList.isEmpty()) {
            txtNoResults.setVisibility(View.VISIBLE);
            recyclerResults.setVisibility(View.GONE);
        } else {
            txtNoResults.setVisibility(View.GONE);
            recyclerResults.setVisibility(View.VISIBLE);
        }
    }

    private void fetchRestaurantData() {
        try {
            JSONObject jsonObject = new JSONObject();

            String uid = "0";
            String lats = "26.9124";
            String longs = "75.7873";

            try {
                if (sessionManager.getUserDetails(SessionManager.user) != null) {
                    String tempId = sessionManager.getUserDetails(SessionManager.user).getId();
                    uid = (tempId != null && !tempId.isEmpty()) ? tempId : "0";
                }
                if (sessionManager.getAddress() != null) {
                    lats = sessionManager.getAddress().getLatMap() != null
                            ? sessionManager.getAddress().getLatMap() : "26.9124";
                    longs = sessionManager.getAddress().getLongMap() != null
                            ? sessionManager.getAddress().getLongMap() : "75.7873";
                }
            } catch (Exception e) {
                Log.e(TAG, "Error getting user data: " + e.getMessage());
            }

            jsonObject.put("uid", uid);
            jsonObject.put("lats", lats);
            jsonObject.put("longs", longs);
            jsonObject.put("service_type", "Subscription");

            RequestBody requestBody = RequestBody.create(
                    MediaType.parse("application/json; charset=utf-8"),
                    jsonObject.toString()
            );

            UserService userService = APIClient.getInterface();
            userService.getHome(requestBody).enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    if (response.isSuccessful() && response.body() != null) {
                        try {
                            Home home = new Gson().fromJson(response.body().toString(), Home.class);
                            if (home != null && "true".equalsIgnoreCase(home.getResult())) {
                                if (home.getResultData() != null
                                        && home.getResultData().getRestuarantData() != null) {
                                    fullList.clear();
                                    fullList.addAll(home.getResultData().getRestuarantData());
                                    Log.d(TAG, "Loaded " + fullList.size() + " restaurants");
                                }
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Parse error: " + e.getMessage());
                        }
                    }
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    Log.e(TAG, "API failed: " + t.getMessage());
                    Toast.makeText(SearchSubscriptionActivity.this,
                            "Failed to load restaurants", Toast.LENGTH_SHORT).show();
                }
            });

        } catch (Exception e) {
            Log.e(TAG, "Error creating request: " + e.getMessage());
        }
    }
}

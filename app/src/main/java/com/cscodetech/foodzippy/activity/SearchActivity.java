package com.cscodetech.foodzippy.activity;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.adepter.RestaurantsAdp;
import com.cscodetech.foodzippy.model.MyAddress;
import com.cscodetech.foodzippy.model.RetorentList;
import com.cscodetech.foodzippy.model.RestuarantDataItem;
import com.cscodetech.foodzippy.model.User;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.retrofit.GetResult;
import com.cscodetech.foodzippy.utiles.CustPrograssbar;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;

import org.json.JSONObject;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;

public class SearchActivity extends AppCompatActivity implements GetResult.MyListener, RestaurantsAdp.RecyclerTouchListener {

    private static final String TAG = "SearchActivity";
    private static final String PREFS_NAME = "SearchPrefs";
    private static final String KEY_RECENT_SEARCHES = "recent_searches";
    private static final int MAX_RECENT_SEARCHES = 10;
    private static final int VOICE_RECOGNITION_REQUEST_CODE = 1001;

    // Interface for recent search click listener
    interface OnSearchClickListener {
        void onSearchClick(String query);
    }

    private AutoCompleteTextView edSearch;
    private android.widget.ImageView imgBack;
    private android.widget.ImageView imgMic;
    private RecyclerView recyclerRecentSearches;
    private RecyclerView recyclerSearchResults;
    private View lvlRecentSearches;
    private View lvlNotFound;

    private RecentSearchAdapter recentSearchAdapter;
    private RestaurantsAdp restaurantsAdp;
    private ArrayAdapter<String> restaurantSuggestionAdapter;

    private List<String> recentSearches = new ArrayList<>();

    private SessionManager sessionManager;
    private CustPrograssbar custPrograssbar;
    private MyAddress myAddress;
    private User user;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_search);

        sessionManager = new SessionManager(this);
        custPrograssbar = new CustPrograssbar();
        myAddress = sessionManager.getAddress();
        user = sessionManager.getUserDetails("");

        initViews();
        loadRecentSearches();
        setupListeners();
        setupRecyclerViews();

        // Auto-focus on search field and show keyboard
        edSearch.requestFocus();
        edSearch.postDelayed(() -> {
            android.view.inputmethod.InputMethodManager imm = 
                (android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.showSoftInput(edSearch, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT);
            }
        }, 200);
    }

    private void initViews() {
        imgBack = findViewById(R.id.img_back);
        edSearch = findViewById(R.id.ed_search);
        restaurantSuggestionAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, new ArrayList<>());
        edSearch.setAdapter(restaurantSuggestionAdapter);
        edSearch.setThreshold(1);
        imgMic = findViewById(R.id.img_mic);
        recyclerRecentSearches = findViewById(R.id.recycler_recent_searches);
        recyclerSearchResults = findViewById(R.id.recycler_search_results);
        lvlRecentSearches = findViewById(R.id.lvl_recent_searches);
        lvlNotFound = findViewById(R.id.lvl_not_found);
    }

    private void setupListeners() {
        imgBack.setOnClickListener(v -> {
            finish();
            overridePendingTransition(R.anim.fade_in, R.anim.slide_out_to_top);
        });

        imgMic.setOnClickListener(v -> startVoiceRecognition());

        edSearch.setOnItemClickListener((parent, view, position, id) -> {
            String selected = (String) parent.getItemAtPosition(position);
            edSearch.setText(selected);
            edSearch.setSelection(selected.length());
            saveRecentSearch(selected);
            performSearch(selected);
        });

        edSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String query = s.toString().trim();
                if (query.length() > 0) {
                    performSearch(query);
                } else {
                    showRecentSearches();
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        edSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH) {
                String query = edSearch.getText().toString().trim();
                if (!query.isEmpty()) {
                    saveRecentSearch(query);
                    performSearch(query);
                }
                return true;
            }
            return false;
        });
    }

    private void setupRecyclerViews() {
        // Recent searches with GridLayoutManager for horizontal wrapping
        GridLayoutManager gridLayoutManager = new GridLayoutManager(this, 1);
        gridLayoutManager.setOrientation(GridLayoutManager.HORIZONTAL);
        recyclerRecentSearches.setLayoutManager(gridLayoutManager);

        recentSearchAdapter = new RecentSearchAdapter(recentSearches, query -> {
            edSearch.setText(query);
            edSearch.setSelection(query.length());
            performSearch(query);
        });
        recyclerRecentSearches.setAdapter(recentSearchAdapter);

        // Search results
        recyclerSearchResults.setLayoutManager(new LinearLayoutManager(this));
    }

    private void showRecentSearches() {
        lvlRecentSearches.setVisibility(recentSearches.isEmpty() ? View.GONE : View.VISIBLE);
        recyclerSearchResults.setVisibility(View.GONE);
        lvlNotFound.setVisibility(View.GONE);
    }

    private void performSearch(String query) {
        if (query.isEmpty()) {
            showRecentSearches();
            return;
        }

        lvlRecentSearches.setVisibility(View.GONE);

        JSONObject jsonObject = new JSONObject();
        try {
            jsonObject.put("uid", user.getId());
            jsonObject.put("keyword", query);
            jsonObject.put("lats", myAddress.getLatMap());
            jsonObject.put("longs", myAddress.getLongMap());
        } catch (Exception e) {
            e.printStackTrace();
        }

        RequestBody bodyRequest = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
        Call<JsonObject> call = APIClient.getInterface().getSearchRestorent(bodyRequest);
        GetResult getResult = new GetResult();
        getResult.setMyListener(this);
        getResult.callForLogin(call, "1");
    }

    private void startVoiceRecognition() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.RECORD_AUDIO}, 102);
                return;
            }
        }

        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault());
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Say something to search...");

        try {
            startActivityForResult(intent, VOICE_RECOGNITION_REQUEST_CODE);
        } catch (Exception e) {
            Toast.makeText(this, "Voice recognition not supported", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == VOICE_RECOGNITION_REQUEST_CODE && resultCode == RESULT_OK && data != null) {
            ArrayList<String> result = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (result != null && !result.isEmpty()) {
                String voiceText = result.get(0);
                edSearch.setText(voiceText);
                edSearch.setSelection(voiceText.length());
                performSearch(voiceText);
                saveRecentSearch(voiceText);
            }
        }
    }

    private void loadRecentSearches() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String json = prefs.getString(KEY_RECENT_SEARCHES, null);
        
        if (json != null) {
            Type type = new TypeToken<List<String>>(){}.getType();
            recentSearches = new Gson().fromJson(json, type);
            if (recentSearches == null) {
                recentSearches = new ArrayList<>();
            }
        }
    }

    private void saveRecentSearch(String query) {
        if (query == null || query.trim().isEmpty()) {
            return;
        }

        query = query.trim();

        // Remove if already exists (to move to top)
        recentSearches.remove(query);

        // Add to beginning
        recentSearches.add(0, query);

        // Limit to MAX_RECENT_SEARCHES
        if (recentSearches.size() > MAX_RECENT_SEARCHES) {
            recentSearches = recentSearches.subList(0, MAX_RECENT_SEARCHES);
        }

        // Save to SharedPreferences
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String json = new Gson().toJson(recentSearches);
        prefs.edit().putString(KEY_RECENT_SEARCHES, json).apply();

        // Update UI
        if (recentSearchAdapter != null) {
            recentSearchAdapter.updateData(recentSearches);
        }
    }

    @Override
    public void callback(JsonObject result, String callNo) {
        try {
            if ("1".equalsIgnoreCase(callNo)) {
                Gson gson = new Gson();
                RetorentList response = gson.fromJson(result.toString(), RetorentList.class);

                if (response.getRestuarantData() != null && response.getRestuarantData().size() != 0) {
                    // Populate autocomplete suggestions with restaurant names
                    List<String> names = new ArrayList<>();
                    for (RestuarantDataItem r : response.getRestuarantData()) {
                        if (r.getRestTitle() != null && !r.getRestTitle().trim().isEmpty()) {
                            names.add(r.getRestTitle().trim());
                        }
                    }
                    if (restaurantSuggestionAdapter != null) {
                        restaurantSuggestionAdapter.clear();
                        restaurantSuggestionAdapter.addAll(names);
                        restaurantSuggestionAdapter.notifyDataSetChanged();
                        if (!names.isEmpty()) edSearch.showDropDown();
                    }

                    recyclerSearchResults.setVisibility(View.VISIBLE);
                    lvlNotFound.setVisibility(View.GONE);
                    restaurantsAdp = new RestaurantsAdp(this, response.getRestuarantData(), this);
                    recyclerSearchResults.setAdapter(restaurantsAdp);
                } else {
                    recyclerSearchResults.setVisibility(View.GONE);
                    lvlNotFound.setVisibility(View.VISIBLE);
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Error parsing search results: " + e.getMessage());
            recyclerSearchResults.setVisibility(View.GONE);
            lvlNotFound.setVisibility(View.VISIBLE);
        }
    }

    @Override
    public void onRestaurantsItem(String rid, int position) {
        Intent intent = new Intent(this, RestaurantsActivity.class);
        intent.putExtra("rid", rid);
        startActivity(intent);
    }

    // Recent Search Adapter
    class RecentSearchAdapter extends RecyclerView.Adapter<RecentSearchAdapter.ViewHolder> {
        private List<String> searches;
        private OnSearchClickListener listener;

        RecentSearchAdapter(List<String> searches, OnSearchClickListener listener) {
            this.searches = searches;
            this.listener = listener;
        }

        void updateData(List<String> newSearches) {
            this.searches = newSearches;
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_recent_search, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            String query = searches.get(position);
            holder.txtSearchQuery.setText(query);
            holder.itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onSearchClick(query);
                }
            });
        }

        @Override
        public int getItemCount() {
            return searches.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView txtSearchQuery;

            ViewHolder(View itemView) {
                super(itemView);
                txtSearchQuery = itemView.findViewById(R.id.txt_search_query);
            }
        }
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        overridePendingTransition(R.anim.fade_in, R.anim.slide_out_to_top);
    }
}

package com.cscodetech.foodzippy.fragment;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.text.TextUtils;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.VideoView;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;


import com.bumptech.glide.Glide;
import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.activity.DeliveryLocationActivity;
import com.cscodetech.foodzippy.activity.DineInActivity;
import com.cscodetech.foodzippy.activity.DriveThruActivity;
import com.cscodetech.foodzippy.activity.MapActivity;
import com.cscodetech.foodzippy.activity.PlusBenefitsActivity;
import com.cscodetech.foodzippy.activity.ProfileActivity;
import com.cscodetech.foodzippy.activity.SubscriptionActivity;
import com.cscodetech.foodzippy.activity.TakeawayActivity;
import com.cscodetech.foodzippy.model.HomeBannerItem;
import com.cscodetech.foodzippy.model.HomeBannerResponse;
import com.cscodetech.foodzippy.model.MyAddress;
import com.cscodetech.foodzippy.model.User;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class GuestHomeFragment extends Fragment {

    private static final String TAG = "GuestHomeFragment";
    private static final String PREF_NAME = "GuestBannerCache";
    private static final String KEY_BANNER_DATA = "banner_data";
    private static final String KEY_BANNER_TIMESTAMP = "banner_timestamp";
    private static final long CACHE_DURATION = 24 * 60 * 60 * 1000; // 24 hours
    
    private FrameLayout bannerContainer;
    private ImageView imgBannerBg;
    private VideoView videoBannerBg;
    private TextView txtLocationType;
    private TextView txtLocationAddress;
    private EditText etSearch;
    private ImageView imgMic;
    private SharedPreferences bannerPrefs;
    private SessionManager sessionManager;

    // Voice recognition launcher
    private final ActivityResultLauncher<Intent> voiceRecognitionLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    ArrayList<String> matches = result.getData().getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
                    if (matches != null && !matches.isEmpty()) {
                        // Set the recognized text in search bar
                        String recognizedText = matches.get(0);
                        if (etSearch != null) {
                            etSearch.setText(recognizedText);
                            etSearch.setSelection(recognizedText.length()); // Move cursor to end
                        }
                    }
                }
            }
    );

    public GuestHomeFragment() {
        // Required empty public constructor
    }

    public static GuestHomeFragment newInstance() {
        return new GuestHomeFragment();
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_guest_home, container, false);
        
        // ✅ Edge-to-edge: Extend banner HEIGHT to fill behind status bar (no white gap)
        View bannerView = view.findViewById(R.id.banner_container);
        View topContent = view.findViewById(R.id.top_overlay_content);

        if (bannerView != null && topContent != null) {
            ViewCompat.setOnApplyWindowInsetsListener(view, (v, insets) -> {
                int statusBarHeight = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top;

                // Increase banner height to fill behind notch/status bar.
                ViewGroup.LayoutParams bannerParams = bannerView.getLayoutParams();
                int originalHeight = dpToPx(320); // 320dp from XML
                bannerParams.height = originalHeight + statusBarHeight;
                bannerView.setLayoutParams(bannerParams);

                // Push overlay content below status bar area.
                topContent.setPadding(
                        topContent.getPaddingLeft(),
                        statusBarHeight + dpToPx(12),
                        topContent.getPaddingRight(),
                        topContent.getPaddingBottom()
                );

                return WindowInsetsCompat.CONSUMED;
            });
            ViewCompat.requestApplyInsets(view);
        }
     
        // Initialize SessionManager
        sessionManager = new SessionManager(getActivity());
        
        
        // Initialize SharedPreferences for banner caching
        if (getActivity() != null) {
            bannerPrefs = getActivity().getSharedPreferences(PREF_NAME, android.content.Context.MODE_PRIVATE);
        }
        
        // Setup banner background (video and image)
        bannerContainer = view.findViewById(R.id.banner_container);
        imgBannerBg = view.findViewById(R.id.img_banner_bg);
        videoBannerBg = view.findViewById(R.id.video_banner_bg);
        txtLocationType = view.findViewById(R.id.txt_location_type);
        txtLocationAddress = view.findViewById(R.id.txt_location_address);

        updateLocationHeaderFromSession();
        
        // Setup search bar and mic button
        etSearch = view.findViewById(R.id.et_search);
        imgMic = view.findViewById(R.id.img_mic);
        
        setupSearchBar();
        
        // Setup search bar click to open SearchActivity with slide animation
        View searchBarContainer = view.findViewById(R.id.search_bar_container);
        View.OnClickListener searchClickListener = v -> {
            Intent intent = new Intent(getActivity(), com.cscodetech.foodzippy.activity.SearchActivity.class);
            startActivity(intent);
            // Apply slide-in from top animation
            getActivity().overridePendingTransition(R.anim.slide_in_from_top, R.anim.fade_out);
        };
        
        if (searchBarContainer != null) {
            searchBarContainer.setOnClickListener(searchClickListener);
        }
        if (etSearch != null) {
            etSearch.setOnClickListener(searchClickListener);
        }
        
        // Load banner from cache first, then fetch from API
        loadBannerFromCache();
        fetchMainBanners();

        // Make the whole Food Delivery card clickable - navigate directly to Home
        CardView cardFoodDelivery = view.findViewById(R.id.card_food_delivery);
        if (cardFoodDelivery != null) {
            cardFoodDelivery.setOnClickListener(v -> {
                // Auto-detect current location and navigate to HomeActivity
                autoDetectLocationAndNavigateHome();
            });
        }
        
        // Setup buy_plus icon click listener
        ImageView imgBuyPlus = view.findViewById(R.id.img_buy_plus);
        if (imgBuyPlus != null) {
            imgBuyPlus.setOnClickListener(v -> {
                // Navigate to Plus Benefits screen
                startActivity(new Intent(getActivity(), PlusBenefitsActivity.class));
            });
        }
        
        // Setup takeaway card click listener
        CardView cardTakeaway = view.findViewById(R.id.card_takeaway);
        if (cardTakeaway != null) {
            cardTakeaway.setOnClickListener(v -> {
                // Navigate to Takeaway screen
                startActivity(new Intent(getActivity(), TakeawayActivity.class));
            });
        }
        
        // Setup dine-in card click listener
        CardView cardDineIn = view.findViewById(R.id.card_dine_in);
        if (cardDineIn != null) {
            cardDineIn.setOnClickListener(v -> {
                // Navigate to Dine-In screen
                startActivity(new Intent(getActivity(), DineInActivity.class));
            });
        }
        
        // Setup drive-thru card click listener
        CardView cardDriveThru = view.findViewById(R.id.card_drive_thru);
        if (cardDriveThru != null) {
            cardDriveThru.setOnClickListener(v -> {
                // Navigate to Drive-Thru screen
                startActivity(new Intent(getActivity(), DriveThruActivity.class));
            });
        }
        
        // Setup subscription card click listener
        CardView cardSubscription = view.findViewById(R.id.card_subscription);
        if (cardSubscription != null) {
            cardSubscription.setOnClickListener(v -> {
                // Navigate to Subscription screen
                startActivity(new Intent(getActivity(), SubscriptionActivity.class));
            });
        }

        // Setup profile icon click listener
        CardView cardProfile = view.findViewById(R.id.card_profile);
        if (cardProfile != null) {
            cardProfile.setOnClickListener(v -> {
                // Navigate to Profile screen
                startActivity(new Intent(getActivity(), ProfileActivity.class));
            });
        }
        
        // Setup location click listener
        View layoutLocation = view.findViewById(R.id.layout_location);
        if (layoutLocation != null) {
            layoutLocation.setOnClickListener(v -> {
                // Navigate to delivery location selection screen
                startActivity(new Intent(getActivity(), DeliveryLocationActivity.class));
            });
        }
        
        return view;
    }
       private int dpToPx(int dp) {
            float density = getResources().getDisplayMetrics().density;
            return Math.round(dp * density);
    }
    
    /**
     * Setup search bar functionality
     */
    private void setupSearchBar() {
        // Search bar now opens SearchActivity on click
        // Voice recognition and other functionality moved to SearchActivity
        
        // Keep mic button for quick voice search (optional)
        if (imgMic != null) {
            imgMic.setOnClickListener(v -> {
                // Open SearchActivity directly
                Intent intent = new Intent(getActivity(), com.cscodetech.foodzippy.activity.SearchActivity.class);
                startActivity(intent);
                getActivity().overridePendingTransition(R.anim.slide_in_from_top, R.anim.fade_out);
            });
        }
    }
    
    /**
     * Start voice recognition
     */
    private void startVoiceRecognition() {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault());
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to search...");
        
        try {
            voiceRecognitionLauncher.launch(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(getActivity(), "Voice input not supported on your device", Toast.LENGTH_SHORT).show();
        }
    }
    
    /**
     * Perform search with the given query
     */
    private void performSearch(String query) {
        if (query == null || query.trim().isEmpty()) {
            Toast.makeText(getActivity(), "Please enter search text", Toast.LENGTH_SHORT).show();
            return;
        }
        
        Log.d(TAG, "Performing search for: " + query);
        Toast.makeText(getActivity(), "Searching for: " + query, Toast.LENGTH_SHORT).show();
        
        // TODO: Implement actual search API call here
        // You can call your search API and show results
        // For now, just showing a toast message
    }
    
    private void fetchMainBanners() {
        try {
            // Get user ID from session
            String uid = "419"; // Default guest uid
            try {
                User user = sessionManager.getUserDetails(SessionManager.user);
                if (user != null && user.getId() != null && !user.getId().isEmpty()) {
                    uid = user.getId();
                }
            } catch (Exception e) {
                Log.d(TAG, "Using default guest uid: " + e.getMessage());
            }
            
            // Create request body with uid
            JsonObject param = new JsonObject();
            param.addProperty("uid", uid);
            okhttp3.RequestBody body = okhttp3.RequestBody.create(
                okhttp3.MediaType.parse("application/json"),
                param.toString()
            );
            
            Call<JsonObject> call = APIClient.getInterface().getGuestHomeBanners(body);
            call.enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    if (getActivity() == null) return;
                    
                    try {
                        if (response.body() != null) {
                            Log.d(TAG, "Banner API Response: " + response.body().toString());
                            JsonObject responseObj = response.body();
                            
                            if (responseObj.has("Result") && responseObj.get("Result").getAsString().equalsIgnoreCase("true") &&
                                responseObj.has("Banners")) {
                                
                                com.google.gson.JsonArray bannersArray = responseObj.getAsJsonArray("Banners");
                                if (bannersArray != null && bannersArray.size() > 0) {
                                    // Convert to HomeBannerItem list
                                    List<HomeBannerItem> bannerList = new ArrayList<>();
                                    for (int i = 0; i < bannersArray.size(); i++) {
                                        JsonObject bannerObj = bannersArray.get(i).getAsJsonObject();
                                        HomeBannerItem item = new HomeBannerItem();
                                        if (bannerObj.has("banner_img")) {
                                            item.setImg(bannerObj.get("banner_img").getAsString());
                                        }
                                        bannerList.add(item);
                                    }
                                    
                                    // Save to cache
                                    saveBannerToCache(bannerList);
                                    
                                    // Get first banner and set as background
                                    loadBannerBackground(bannerList);
                                }
                            } else {
                                Log.e(TAG, "No banners found in response");
                            }
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Error parsing banner response: " + e.getMessage());
                    }
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    Log.e(TAG, "API call failed: " + t.getMessage());
                }
            });
            
        } catch (Exception e) {
            Log.e(TAG, "Error fetching banners: " + e.getMessage());
        }
    }
    
    /**
     * Save banner list to cache
     */
    private void saveBannerToCache(List<HomeBannerItem> bannerList) {
        try {
            String bannerJson = new Gson().toJson(bannerList);
            bannerPrefs.edit()
                .putString(KEY_BANNER_DATA, bannerJson)
                .putLong(KEY_BANNER_TIMESTAMP, System.currentTimeMillis())
                .apply();
            Log.d(TAG, "Banners saved to cache");
        } catch (Exception e) {
            Log.e(TAG, "Error saving banners to cache: " + e.getMessage());
        }
    }
    
    /**
     * Load banner from cache
     */
    private void loadBannerFromCache() {
        if (bannerPrefs == null) {
            return;
        }
        try {
            long cachedTime = bannerPrefs.getLong(KEY_BANNER_TIMESTAMP, 0);
            long currentTime = System.currentTimeMillis();
            
            // Check if cache exists and is not expired
            if (cachedTime > 0 && (currentTime - cachedTime) < CACHE_DURATION) {
                String bannerJson = bannerPrefs.getString(KEY_BANNER_DATA, null);
                if (bannerJson != null) {
                    HomeBannerItem[] bannerArray = new Gson().fromJson(bannerJson, HomeBannerItem[].class);
                    if (bannerArray != null && bannerArray.length > 0) {
                        List<HomeBannerItem> cachedBanners = new ArrayList<>();
                        for (HomeBannerItem item : bannerArray) {
                            cachedBanners.add(item);
                        }
                        Log.d(TAG, "Loading banners from cache");
                        loadBannerBackground(cachedBanners);
                    }
                }
            } else if (cachedTime > 0) {
                Log.d(TAG, "Banner cache expired");
            }
        } catch (Exception e) {
            Log.e(TAG, "Error loading banners from cache: " + e.getMessage());
        }
    }
    
    private void loadBannerBackground(List<HomeBannerItem> bannerList) {
        if (getActivity() == null || bannerList.isEmpty()) {
            return;
        }
        
        // Get first banner
        HomeBannerItem firstBanner = bannerList.get(0);
        String bannerUrl = firstBanner.getImg();
        
        if (bannerUrl != null && !bannerUrl.isEmpty()) {
            // Build full URL if needed
            String fullUrl = bannerUrl;
            if (!bannerUrl.startsWith("http")) {
                fullUrl = APIClient.baseUrl + "/" + bannerUrl;
            }
            
            Log.d(TAG, "Loading banner: " + fullUrl);
            
            // Check if it's a video (mp4) or image
            String lowerUrl = fullUrl.toLowerCase();
            if (lowerUrl.endsWith(".mp4") || lowerUrl.endsWith(".webm") || lowerUrl.endsWith(".3gp")) {
                // It's a video - show VideoView, hide ImageView
                if (videoBannerBg != null && imgBannerBg != null) {
                    imgBannerBg.setVisibility(View.GONE);
                    videoBannerBg.setVisibility(View.VISIBLE);
                    
                    Uri videoUri = Uri.parse(fullUrl);
                    videoBannerBg.setVideoURI(videoUri);
                    
                    // Loop video and mute
                    videoBannerBg.setOnPreparedListener(mp -> {
                        mp.setLooping(true);
                        mp.setVolume(0f, 0f); // Mute video
                        videoBannerBg.start();
                    });
                    
                    videoBannerBg.setOnErrorListener((mp, what, extra) -> {
                        Log.e(TAG, "Video playback error: " + what);
                        // Fallback to showing default image
                        videoBannerBg.setVisibility(View.GONE);
                        imgBannerBg.setVisibility(View.VISIBLE);
                        return true;
                    });
                }
            } else {
                // It's an image - show ImageView, hide VideoView
                if (videoBannerBg != null) {
                    videoBannerBg.setVisibility(View.GONE);
                }
                if (imgBannerBg != null && isAdded() && getActivity() != null && !getActivity().isFinishing()) {
                    imgBannerBg.setVisibility(View.VISIBLE);
                    // Load image with Glide (supports png, jpg, gif)
                    Glide.with(getActivity()).load(fullUrl).centerCrop().into(imgBannerBg);
                }
            }
        }
        
        // Show banner container with slide-down animation
        showBannerWithAnimation();
    }
    
    @Override
    public void onResume() {
        super.onResume();
        updateLocationHeaderFromSession();
        // Resume video if it was playing
        if (videoBannerBg != null && videoBannerBg.getVisibility() == View.VISIBLE) {
            videoBannerBg.start();
        }
    }
    
    @Override
    public void onPause() {
        super.onPause();
        // Pause video when fragment is not visible
        if (videoBannerBg != null && videoBannerBg.isPlaying()) {
            videoBannerBg.pause();
        }
    }
    
    @Override
    public void onDestroyView() {
        super.onDestroyView();
        // Stop and release video
        if (videoBannerBg != null) {
            videoBannerBg.stopPlayback();
        }
    }
    
    private void showBannerWithAnimation() {
        if (bannerContainer != null && getActivity() != null) {
            bannerContainer.setVisibility(View.VISIBLE);
            try {
                Animation slideDown = AnimationUtils.loadAnimation(getActivity(), R.anim.slide_down);
                bannerContainer.startAnimation(slideDown);
            } catch (Exception e) {
                Log.e(TAG, "Animation error: " + e.getMessage());
            }
        }
    }
    
    /**
     * Auto-detect current location and navigate to HomeActivity
     */
    private void autoDetectLocationAndNavigateHome() {
        // Simply navigate to HomeActivity which will handle location detection
        // HomeActivity already has location detection logic in onCreate
        Intent intent = new Intent(getActivity(), com.cscodetech.foodzippy.activity.HomeActivity.class);
        intent.putExtra("autoDetectLocation", true); // Flag to auto-detect location
        startActivity(intent);
        
        // Finish current activity if needed
        if (getActivity() != null) {
            getActivity().finish();
        }
    }

    private void updateLocationHeaderFromSession() {
        if (sessionManager == null || txtLocationType == null || txtLocationAddress == null) {
            return;
        }

        txtLocationType.setText("Current Location");
        txtLocationAddress.setText("Tap to set your delivery location");

        MyAddress savedAddress = sessionManager.getAddress();
        if (savedAddress == null) {
            return;
        }

        String typeText = safeTrim(savedAddress.getType());
        if (!TextUtils.isEmpty(typeText)) {
            txtLocationType.setText(typeText);
        }

        String fullAddress = buildAddressText(savedAddress);
        if (!TextUtils.isEmpty(fullAddress)) {
            txtLocationAddress.setText(fullAddress);
        }
    }

    private String buildAddressText(MyAddress address) {
        if (address == null) {
            return "";
        }

        StringBuilder builder = new StringBuilder();
        appendAddressPart(builder, address.getHno());
        appendAddressPart(builder, address.getLandmark());
        appendAddressPart(builder, address.getAddress());

        return builder.toString();
    }

    private void appendAddressPart(StringBuilder builder, String part) {
        String safePart = safeTrim(part);
        if (TextUtils.isEmpty(safePart)) {
            return;
        }

        if (builder.length() > 0) {
            builder.append(", ");
        }
        builder.append(safePart);
    }

    private String safeTrim(String value) {
        return value == null ? "" : value.trim();
    }
}

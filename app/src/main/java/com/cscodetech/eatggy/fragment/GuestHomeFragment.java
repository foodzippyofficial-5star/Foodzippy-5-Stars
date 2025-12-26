package com.cscodetech.eatggy.fragment;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.Toast;
import android.widget.VideoView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.cscodetech.eatggy.R;
import com.cscodetech.eatggy.activity.DineInActivity;
import com.cscodetech.eatggy.activity.DriveThruActivity;
import com.cscodetech.eatggy.activity.MapActivity;
import com.cscodetech.eatggy.activity.PlusBenefitsActivity;
import com.cscodetech.eatggy.activity.ProfileActivity;
import com.cscodetech.eatggy.activity.SubscriptionActivity;
import com.cscodetech.eatggy.activity.TakeawayActivity;
import com.cscodetech.eatggy.model.HomeBannerItem;
import com.cscodetech.eatggy.model.HomeBannerResponse;
import com.cscodetech.eatggy.retrofit.APIClient;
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
    
    private ImageView imgBannerBg;
    private VideoView videoBannerBg;
    private ProgressBar bannerLoader;
    private EditText etSearch;
    private ImageView imgMic;

    // Voice recognition launcher
    private final ActivityResultLauncher<Intent> voiceRecognitionLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == getActivity().RESULT_OK && result.getData() != null) {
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
        
        // Setup banner background (video and image)
        imgBannerBg = view.findViewById(R.id.img_banner_bg);
        videoBannerBg = view.findViewById(R.id.video_banner_bg);
        bannerLoader = view.findViewById(R.id.banner_loader);
        
        // Setup search bar and mic button
        etSearch = view.findViewById(R.id.et_search);
        imgMic = view.findViewById(R.id.img_mic);
        
        setupSearchBar();
        
        // Fetch banners from API
        fetchMainBanners();
        
        // Setup food_delivery banner click listener
        ImageView imgFoodDelivery = view.findViewById(R.id.img_food_delivery);
        if (imgFoodDelivery != null) {
            imgFoodDelivery.setOnClickListener(v -> {
                // Navigate to location screen (MapActivity)
                Intent intent = new Intent(getActivity(), MapActivity.class);
                intent.putExtra("fromGuest", true); // Flag to indicate coming from guest
                startActivity(intent);
            });
        }

        // Make the whole Food Delivery card clickable (not just the icon)
        CardView cardFoodDelivery = view.findViewById(R.id.card_food_delivery);
        if (cardFoodDelivery != null) {
            cardFoodDelivery.setOnClickListener(v -> {
                Intent intent = new Intent(getActivity(), MapActivity.class);
                intent.putExtra("fromGuest", true);
                startActivity(intent);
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
        
        return view;
    }
    
    /**
     * Setup search bar functionality
     */
    private void setupSearchBar() {
        if (etSearch == null) return;
        
        // Handle search action when user presses search/enter key
        etSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                performSearch(etSearch.getText().toString());
                return true;
            }
            return false;
        });
        
        // Optional: Real-time search as user types
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                // You can implement real-time search filtering here if needed
                Log.d(TAG, "Search text changed: " + s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
        
        // Setup mic button for voice input
        if (imgMic != null) {
            imgMic.setOnClickListener(v -> startVoiceRecognition());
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
        if (bannerLoader != null) bannerLoader.setVisibility(View.VISIBLE);
        
        try {
            Call<JsonObject> call = APIClient.getInterface().getHomeBanners();
            call.enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    if (getActivity() == null) return;
                    
                    try {
                        if (response.body() != null) {
                            Log.d(TAG, "Banner API Response: " + response.body().toString());
                            HomeBannerResponse bannerResponse = new Gson().fromJson(response.body().toString(), HomeBannerResponse.class);
                            
                            if (bannerResponse.getResult() != null && 
                                bannerResponse.getResult().equalsIgnoreCase("true") &&
                                bannerResponse.getBannerData() != null && 
                                !bannerResponse.getBannerData().isEmpty()) {
                                
                                // Get first banner and set as background
                                loadBannerBackground(bannerResponse.getBannerData());
                            } else {
                                Log.e(TAG, "No banners found in response");
                                hideLoader();
                            }
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Error parsing banner response: " + e.getMessage());
                        hideLoader();
                    }
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    Log.e(TAG, "API call failed: " + t.getMessage());
                    hideLoader();
                }
            });
            
        } catch (Exception e) {
            Log.e(TAG, "Error fetching banners: " + e.getMessage());
        }
    }
    
    private void loadBannerBackground(List<HomeBannerItem> bannerList) {
        if (getActivity() == null || bannerList.isEmpty()) {
            hideLoader();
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
                if (imgBannerBg != null) {
                    imgBannerBg.setVisibility(View.VISIBLE);
                    // Load image with Glide (supports png, jpg, gif)
                    Glide.with(getActivity())
                            .load(fullUrl)
                            .centerCrop()
                            .into(imgBannerBg);
                }
            }
        }
        
        hideLoader();
    }
    
    @Override
    public void onResume() {
        super.onResume();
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
    
    private void hideLoader() {
        if (bannerLoader != null) {
            bannerLoader.setVisibility(View.GONE);
        }
    }
}

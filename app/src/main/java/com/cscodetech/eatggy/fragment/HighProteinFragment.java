package com.cscodetech.eatggy.fragment;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.VideoView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;

import com.cscodetech.eatggy.R;
import com.cscodetech.eatggy.activity.RestaurantDetailActivity;
import com.cscodetech.eatggy.model.ServicesBannerDatum;
import com.cscodetech.eatggy.utiles.BannerHelper;

public class HighProteinFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_high_protein, container, false);
        
        // Initialize views
        ImageView imgBanner = view.findViewById(R.id.img_hp_banner);
        VideoView videoHighProteinHeader = view.findViewById(R.id.video_high_protein_header);
        ProgressBar loader = view.findViewById(R.id.hp_banner_loader);
        
        // Completely clear all views to prevent cross-contamination
        if (getContext() != null) {
            com.bumptech.glide.Glide.with(getContext()).clear(imgBanner);
        }
        imgBanner.setImageDrawable(null);
        imgBanner.setImageBitmap(null);
        
        videoHighProteinHeader.suspend();
        videoHighProteinHeader.stopPlayback();
        videoHighProteinHeader.setVideoURI(null);
        
        // Force hide everything first
        videoHighProteinHeader.setVisibility(View.GONE);
        imgBanner.setVisibility(View.GONE);
        loader.setVisibility(View.VISIBLE);
        
        // Load banner from API
        loadHighProteinBanner(imgBanner, videoHighProteinHeader, loader);

        // Set click listener for restaurant card
        CardView cardRestaurantHp1 = view.findViewById(R.id.card_restaurant_hp1);
        cardRestaurantHp1.setOnClickListener(v -> openRestaurantDetail("Baskin Robbins - Ice Cream Desserts", "25-30 mins | Jayanagar"));

        // Bind popular brand grid items and set click listeners
        int[] brandIds = new int[]{R.id.hp_brand_item_1, R.id.hp_brand_item_2, R.id.hp_brand_item_3, R.id.hp_brand_item_4,
                R.id.hp_brand_item_5, R.id.hp_brand_item_6, R.id.hp_brand_item_7, R.id.hp_brand_item_8};

        for (int id : brandIds) {
            View brandView = view.findViewById(id);
            if (brandView != null) {
                brandView.setOnClickListener(v -> {
                    String name = "";
                    if (brandView instanceof LinearLayout) {
                        View maybeText = ((LinearLayout) brandView).getChildAt(1);
                        if (maybeText instanceof TextView) {
                            name = ((TextView) maybeText).getText().toString();
                        }
                    }
                    if (name.isEmpty()) name = "Restaurant";
                    openRestaurantDetail(name, "25-30 mins | Jayanagar");
                });
            }
        }
        
        return view;
    }

    private void openRestaurantDetail(String restaurantName, String deliveryInfo) {
        Intent intent = new Intent(getActivity(), RestaurantDetailActivity.class);
        intent.putExtra("restaurant_name", restaurantName);
        intent.putExtra("delivery_info", deliveryInfo);
        startActivity(intent);
    }
    
    private void loadHighProteinBanner(ImageView imgBanner, VideoView videoView, ProgressBar loader) {
        // Don't load from cache immediately - wait for API to prevent cross-contamination
        SharedPreferences prefs = getContext().getSharedPreferences("HighProteinBannerCache", Context.MODE_PRIVATE);
        
        // Fetch banner from API
        BannerHelper bannerHelper = new BannerHelper(getContext());
        bannerHelper.fetchBanner("Food Delivery", "High Protein", new BannerHelper.BannerLoadCallback() {
            @Override
            public void onBannerLoaded(ServicesBannerDatum banner) {
                if (getContext() != null && getActivity() != null) {
                    Log.d("HighProteinFragment", "Banner loaded from API: " + banner.getImg());
                    loader.setVisibility(View.GONE);
                    
                    // Save to HighProtein-specific cache
                    String bannerUrl = banner.getImg();
                    if (bannerUrl != null && !bannerUrl.isEmpty()) {
                        SharedPreferences.Editor editor = prefs.edit();
                        editor.putString("high_protein_banner_url", bannerUrl);
                        editor.putLong("high_protein_banner_timestamp", System.currentTimeMillis());
                        editor.apply();
                    }
                    
                    BannerHelper.displayBanner(getContext(), banner, imgBanner, videoView);
                }
            }

            @Override
            public void onBannerFailed(String error) {
                Log.e("HighProteinFragment", "Banner API failed: " + error);
                if (getActivity() != null && getContext() != null) {
                    // Try to load from HighProtein-specific cache
                    String cachedBannerUrl = prefs.getString("high_protein_banner_url", null);
                    if (cachedBannerUrl != null && !cachedBannerUrl.isEmpty()) {
                        Log.d("HighProteinFragment", "Loading from cache after API failure: " + cachedBannerUrl);
                        loader.setVisibility(View.GONE);
                        loadBannerFromUrl(cachedBannerUrl, imgBanner, videoView);
                    } else {
                        // No fallback video available - raw animation files not included
                        loader.setVisibility(View.GONE);
                        // videoView.setVisibility(View.VISIBLE);
                        // Uri videoUri = Uri.parse("android.resource://" + getActivity().getPackageName() + "/" + R.raw.high_protein_animation);
                        // videoView.setVideoURI(videoUri);
                        // videoView.setOnPreparedListener(mp -> {
                        //     mp.setLooping(true);
                        //     videoView.start();
                        // });
                    }
                }
            }
        });
    }
    
    private void loadBannerFromUrl(String bannerUrl, ImageView imgBanner, VideoView videoView) {
        if (getContext() == null) return;
        
        // Clear views first
        com.bumptech.glide.Glide.with(getContext()).clear(imgBanner);
        imgBanner.setImageDrawable(null);
        videoView.stopPlayback();
        videoView.setVideoURI(null);
        
        String fullUrl = bannerUrl.startsWith("http") ? bannerUrl : com.cscodetech.eatggy.retrofit.APIClient.baseUrl + "/" + bannerUrl;
        String extension = getFileExtension(fullUrl).toLowerCase();
        
        if (extension.equals("mp4") || extension.equals("webm") || extension.equals("3gp") || extension.equals("avi")) {
            // Video
            imgBanner.setVisibility(View.GONE);
            videoView.setVisibility(View.VISIBLE);
            Uri videoUri = Uri.parse(fullUrl);
            videoView.setVideoURI(videoUri);
            videoView.setOnPreparedListener(mp -> {
                mp.setLooping(true);
                videoView.start();
            });
        } else {
            // Image or GIF
            videoView.setVisibility(View.GONE);
            imgBanner.setVisibility(View.VISIBLE);
            com.bumptech.glide.Glide.with(getContext())
                .load(fullUrl)
                .into(imgBanner);
        }
    }
    
    private String getFileExtension(String url) {
        if (url == null || url.isEmpty()) return "";
        int queryIndex = url.indexOf('?');
        if (queryIndex > 0) url = url.substring(0, queryIndex);
        int dotIndex = url.lastIndexOf('.');
        if (dotIndex > 0 && dotIndex < url.length() - 1) {
            return url.substring(dotIndex + 1);
        }
        return "";
    }
}


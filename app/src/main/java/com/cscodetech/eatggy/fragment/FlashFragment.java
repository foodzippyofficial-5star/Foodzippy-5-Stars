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

public class FlashFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_flash, container, false);
        
        // Initialize views
        ImageView imgBanner = view.findViewById(R.id.img_flash_banner);
        VideoView videoFlashHeader = view.findViewById(R.id.video_flash_header);
        ProgressBar loader = view.findViewById(R.id.flash_banner_loader);
        
        // Completely clear all views to prevent cross-contamination
        if (getContext() != null) {
            com.bumptech.glide.Glide.with(getContext()).clear(imgBanner);
        }
        imgBanner.setImageDrawable(null);
        imgBanner.setImageBitmap(null);
        
        videoFlashHeader.suspend();
        videoFlashHeader.stopPlayback();
        videoFlashHeader.setVideoURI(null);
        
        // Force hide everything first
        videoFlashHeader.setVisibility(View.GONE);
        imgBanner.setVisibility(View.GONE);
        loader.setVisibility(View.VISIBLE);
        
        // Load banner from API
        loadFlashBanner(imgBanner, videoFlashHeader, loader);

        // Set click listeners for restaurant cards
        CardView cardRestaurant1 = view.findViewById(R.id.card_restaurant1);
        CardView cardRestaurant2 = view.findViewById(R.id.card_restaurant2);
        CardView cardRestaurant3 = view.findViewById(R.id.card_restaurant3);

        cardRestaurant1.setOnClickListener(v -> openRestaurantDetail("Baskin Robbins - Ice Cream Desserts", "25-30 mins | Jagatpura"));
        cardRestaurant2.setOnClickListener(v -> openRestaurantDetail("Kanha", "25-30 mins | Jagatpura"));
        cardRestaurant3.setOnClickListener(v -> openRestaurantDetail("Food Palace", "25-30 mins | Jagatpura"));

        // Bind popular brand grid items and set click listeners
        int[] brandIds = new int[]{R.id.brand_item_1, R.id.brand_item_2, R.id.brand_item_3, R.id.brand_item_4,
                R.id.brand_item_5, R.id.brand_item_6, R.id.brand_item_7, R.id.brand_item_8};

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
                    openRestaurantDetail(name, "25-30 mins | Jagatpura");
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
    
    private void loadFlashBanner(ImageView imgBanner, VideoView videoView, ProgressBar loader) {
        // Don't load from cache immediately - wait for API to prevent cross-contamination
        SharedPreferences prefs = getContext().getSharedPreferences("FlashBannerCache", Context.MODE_PRIVATE);
        
        // Fetch banner from API
        BannerHelper bannerHelper = new BannerHelper(getContext());
        bannerHelper.fetchBanner("Food Delivery", "Flash", new BannerHelper.BannerLoadCallback() {
            @Override
            public void onBannerLoaded(ServicesBannerDatum banner) {
                if (getContext() != null && getActivity() != null) {
                    Log.d("FlashFragment", "Banner loaded from API: " + banner.getImg());
                    loader.setVisibility(View.GONE);
                    
                    // Save to Flash-specific cache
                    String bannerUrl = banner.getImg();
                    if (bannerUrl != null && !bannerUrl.isEmpty()) {
                        SharedPreferences.Editor editor = prefs.edit();
                        editor.putString("flash_banner_url", bannerUrl);
                        editor.putLong("flash_banner_timestamp", System.currentTimeMillis());
                        editor.apply();
                    }
                    
                    BannerHelper.displayBanner(getContext(), banner, imgBanner, videoView);
                }
            }

            @Override
            public void onBannerFailed(String error) {
                Log.e("FlashFragment", "Banner API failed: " + error);
                if (getActivity() != null && getContext() != null) {
                    // Try to load from Flash-specific cache
                    String cachedBannerUrl = prefs.getString("flash_banner_url", null);
                    if (cachedBannerUrl != null && !cachedBannerUrl.isEmpty()) {
                        Log.d("FlashFragment", "Loading from cache after API failure: " + cachedBannerUrl);
                        loader.setVisibility(View.GONE);
                        loadBannerFromUrl(cachedBannerUrl, imgBanner, videoView);
                    } else {
                        // No fallback video available - raw animation files not included
                        loader.setVisibility(View.GONE);
                        // videoView.setVisibility(View.VISIBLE);
                        // Uri videoUri = Uri.parse("android.resource://" + getActivity().getPackageName() + "/" + R.raw.flash_animation);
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


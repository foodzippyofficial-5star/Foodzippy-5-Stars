package com.cscodetech.eatggy.fragment;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.VideoView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;

import com.cscodetech.eatggy.R;
import com.cscodetech.eatggy.activity.RestaurantDetailActivity;

public class FlashFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_flash, container, false);
        
        // Initialize and play flash header video
        VideoView videoFlashHeader = view.findViewById(R.id.video_flash_header);
        Uri videoUri = Uri.parse("android.resource://" + getActivity().getPackageName() + "/" + R.raw.flash_animation);
        videoFlashHeader.setVideoURI(videoUri);
        videoFlashHeader.setOnPreparedListener(mp -> {
            mp.setLooping(true);
            videoFlashHeader.start();
        });

        // Set click listeners for restaurant cards
        CardView cardRestaurant1 = view.findViewById(R.id.card_restaurant1);
        CardView cardRestaurant2 = view.findViewById(R.id.card_restaurant2);
        CardView cardRestaurant3 = view.findViewById(R.id.card_restaurant3);

        cardRestaurant1.setOnClickListener(v -> openRestaurantDetail("Baskin Robbins - Ice Cream Desserts", "25-30 mins | Jagatpura"));
        cardRestaurant2.setOnClickListener(v -> openRestaurantDetail("Kanha", "25-30 mins | Jagatpura"));
        cardRestaurant3.setOnClickListener(v -> openRestaurantDetail("Food Palace", "25-30 mins | Jagatpura"));
        
        return view;
    }

    private void openRestaurantDetail(String restaurantName, String deliveryInfo) {
        Intent intent = new Intent(getActivity(), RestaurantDetailActivity.class);
        intent.putExtra("restaurant_name", restaurantName);
        intent.putExtra("delivery_info", deliveryInfo);
        startActivity(intent);
    }
}


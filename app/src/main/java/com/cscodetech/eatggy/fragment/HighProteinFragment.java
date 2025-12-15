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

public class HighProteinFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_high_protein, container, false);
        
        // Initialize and play high protein header video
        VideoView videoHighProteinHeader = view.findViewById(R.id.video_high_protein_header);
        Uri videoUri = Uri.parse("android.resource://" + getActivity().getPackageName() + "/" + R.raw.high_protein_animation);
        videoHighProteinHeader.setVideoURI(videoUri);
        videoHighProteinHeader.setOnPreparedListener(mp -> {
            mp.setLooping(true);
            videoHighProteinHeader.start();
        });

        // Set click listener for restaurant card
        CardView cardRestaurantHp1 = view.findViewById(R.id.card_restaurant_hp1);
        cardRestaurantHp1.setOnClickListener(v -> openRestaurantDetail("Baskin Robbins - Ice Cream Desserts", "25-30 mins | Jayanagar"));
        
        return view;
    }

    private void openRestaurantDetail(String restaurantName, String deliveryInfo) {
        Intent intent = new Intent(getActivity(), RestaurantDetailActivity.class);
        intent.putExtra("restaurant_name", restaurantName);
        intent.putExtra("delivery_info", deliveryInfo);
        startActivity(intent);
    }
}


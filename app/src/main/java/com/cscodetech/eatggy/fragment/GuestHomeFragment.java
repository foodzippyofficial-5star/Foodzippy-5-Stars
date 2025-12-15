package com.cscodetech.eatggy.fragment;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.VideoView;

import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;

import com.cscodetech.eatggy.R;
import com.cscodetech.eatggy.activity.DineInActivity;
import com.cscodetech.eatggy.activity.DriveThruActivity;
import com.cscodetech.eatggy.activity.MapActivity;
import com.cscodetech.eatggy.activity.PlusBenefitsActivity;
import com.cscodetech.eatggy.activity.ProfileActivity;
import com.cscodetech.eatggy.activity.SubscriptionActivity;
import com.cscodetech.eatggy.activity.TakeawayActivity;

public class GuestHomeFragment extends Fragment {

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
        
        // Setup video banner
        VideoView videoBanner = view.findViewById(R.id.video_banner);
        if (videoBanner != null) {
            Uri videoUri = Uri.parse("android.resource://" + getActivity().getPackageName() + "/" + R.raw.home_animation);
            videoBanner.setVideoURI(videoUri);
            
            // Loop the video
            videoBanner.setOnPreparedListener(mp -> {
                mp.setLooping(true);
                mp.start();
            });
            
            // Start video playback
            videoBanner.start();
        }
        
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
}

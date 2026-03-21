package com.cscodetech.foodzippy.activity;

import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.cscodetech.foodzippy.R;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;

public class RestaurantDetailsActivity extends AppCompatActivity {

    private BottomSheetDialog offerBottomSheet;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_restaurant_details);

        // Setup toolbar
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> onBackPressed());

        // Auto-show offer bottom sheet after a short delay for smooth transition
        new Handler().postDelayed(this::showOfferBottomSheet, 300);
    }

    /**
     * Show the offer bottom sheet dialog automatically
     * Similar to Swiggy's offer presentation
     */
    private void showOfferBottomSheet() {
        try {
            // Create BottomSheetDialog
            offerBottomSheet = new BottomSheetDialog(this, com.google.android.material.R.style.Theme_Design_BottomSheetDialog);
            
            // Inflate custom layout
            View bottomSheetView = LayoutInflater.from(this)
                    .inflate(R.layout.bottomsheet_offer, null);
            
            // Set the content view
            offerBottomSheet.setContentView(bottomSheetView);
            
            // Setup close button
            ImageView btnClose = bottomSheetView.findViewById(R.id.btn_close);
            if (btnClose != null) {
                btnClose.setOnClickListener(v -> {
                    if (offerBottomSheet != null && offerBottomSheet.isShowing()) {
                        offerBottomSheet.dismiss();
                    }
                });
            }
            
            // Configure bottom sheet behavior - must be done after setContentView
            offerBottomSheet.setOnShowListener(dialogInterface -> {
                BottomSheetDialog dialog = (BottomSheetDialog) dialogInterface;
                View bottomSheet = dialog.findViewById(com.google.android.material.R.id.design_bottom_sheet);
                
                if (bottomSheet != null) {
                    BottomSheetBehavior<View> behavior = BottomSheetBehavior.from(bottomSheet);
                    
                    // Set peek height to 45% of screen height (reduced from 70%)
                    int displayHeight = getResources().getDisplayMetrics().heightPixels;
                    int peekHeight = (int) (displayHeight * 0.45);
                    behavior.setPeekHeight(peekHeight);
                    
                    // Set initial state to expanded
                    behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
                    
                    // Make it expandable and smooth
                    behavior.setSkipCollapsed(false);
                    behavior.setHideable(true);
                    behavior.setDraggable(true);
                    
                    // Set max height to 60% of screen (reduced from 90%)
                    ViewGroup.LayoutParams layoutParams = bottomSheet.getLayoutParams();
                    layoutParams.height = (int) (displayHeight * 0.6);
                    bottomSheet.setLayoutParams(layoutParams);
                }
            });
            
            // Add smooth dimming effect
            if (offerBottomSheet.getWindow() != null) {
                offerBottomSheet.getWindow().setDimAmount(0.5f);
            }
            
            // Show the bottom sheet
            offerBottomSheet.show();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Clean up bottom sheet
        if (offerBottomSheet != null && offerBottomSheet.isShowing()) {
            offerBottomSheet.dismiss();
        }
    }
}

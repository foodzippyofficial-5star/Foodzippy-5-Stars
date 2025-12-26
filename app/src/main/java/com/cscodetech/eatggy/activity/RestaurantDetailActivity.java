package com.cscodetech.eatggy.activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.cscodetech.eatggy.R;
import com.google.android.material.bottomsheet.BottomSheetDialog;

public class RestaurantDetailActivity extends AppCompatActivity {

    private BottomSheetDialog bottomSheetDialog;
    private int itemQuantity = 1;
    private int basePrice = 199;
    private int totalItemsInCart = 0;
    private View btnViewCart;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_restaurant_detail);

        // Get data from intent
        String restaurantName = getIntent().getStringExtra("restaurant_name");
        String deliveryInfo = getIntent().getStringExtra("delivery_info");

        // Update restaurant name and delivery info if provided
        if (restaurantName != null) {
            TextView txtRestaurantName = findViewById(R.id.txt_restaurant_name);
            if (txtRestaurantName != null) {
                txtRestaurantName.setText(restaurantName);
            }
        }

        if (deliveryInfo != null) {
            TextView txtDeliveryInfo = findViewById(R.id.txt_delivery_info);
            if (txtDeliveryInfo != null) {
                txtDeliveryInfo.setText(deliveryInfo);
            }
        }

        // Back button click listener
        View imgBack = findViewById(R.id.img_back);
        if (imgBack != null) {
            imgBack.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    finish();
                }
            });
        }

        // Setup view cart button (initially hidden)
        btnViewCart = findViewById(R.id.btn_view_cart);
        if (btnViewCart != null) {
            btnViewCart.setVisibility(View.GONE);
            btnViewCart.setOnClickListener(v -> {
                // Navigate to cart activity
                Intent intent = new Intent(RestaurantDetailActivity.this, CartActivity.class);
                startActivity(intent);
            });
        }

        // Setup add buttons for product cards
        setupAddButtons();
    }

    private void setupAddButtons() {
        // Setup add button for product card 1
        TextView btnAdd1 = findViewById(R.id.btn_add_1);
        if (btnAdd1 != null) {
            btnAdd1.setOnClickListener(v -> {
                showAddItemBottomSheet("Chocolate Fruit Cake", 199);
            });
        }
    }

    private void showAddItemBottomSheet(String itemName, int itemPrice) {
        bottomSheetDialog = new BottomSheetDialog(this);
        View bottomSheetView = getLayoutInflater().inflate(R.layout.bottom_sheet_add_item, null);
        bottomSheetDialog.setContentView(bottomSheetView);

        // Initialize views
        TextView txtItemName = bottomSheetView.findViewById(R.id.txt_item_name);
        TextView txtQuantity = bottomSheetView.findViewById(R.id.txt_quantity);
        TextView btnDecrease = bottomSheetView.findViewById(R.id.btn_decrease);
        TextView btnIncrease = bottomSheetView.findViewById(R.id.btn_increase);
        TextView btnAddItem = bottomSheetView.findViewById(R.id.btn_add_item);
        TextView imgClose = bottomSheetView.findViewById(R.id.img_close);

        // Checkboxes for customization
        CheckBox cbLatte = bottomSheetView.findViewById(R.id.cb_latte);
        CheckBox cbCappuccino = bottomSheetView.findViewById(R.id.cb_cappuccino);
        CheckBox cbSnack1 = bottomSheetView.findViewById(R.id.cb_snack_1);
        CheckBox cbSnack2 = bottomSheetView.findViewById(R.id.cb_snack_2);
        CheckBox cbSnack3 = bottomSheetView.findViewById(R.id.cb_snack_3);
        CheckBox cbSnack4 = bottomSheetView.findViewById(R.id.cb_snack_4);

        // Set item details
        txtItemName.setText(itemName);
        basePrice = itemPrice;
        itemQuantity = 1;
        updateAddItemButton(btnAddItem, txtQuantity);

        // Close button
        imgClose.setOnClickListener(v -> bottomSheetDialog.dismiss());

        // Quantity controls
        btnDecrease.setOnClickListener(v -> {
            if (itemQuantity > 1) {
                itemQuantity--;
                updateAddItemButton(btnAddItem, txtQuantity);
            }
        });

        btnIncrease.setOnClickListener(v -> {
            itemQuantity++;
            updateAddItemButton(btnAddItem, txtQuantity);
        });

        // Checkbox listeners for price calculation
        View.OnClickListener checkboxListener = v -> {
            updateAddItemButton(btnAddItem, txtQuantity);
        };

        cbLatte.setOnClickListener(checkboxListener);
        cbCappuccino.setOnClickListener(checkboxListener);
        cbSnack1.setOnClickListener(checkboxListener);
        cbSnack2.setOnClickListener(checkboxListener);
        cbSnack3.setOnClickListener(checkboxListener);
        cbSnack4.setOnClickListener(checkboxListener);

        // Add item button
        btnAddItem.setOnClickListener(v -> {
            totalItemsInCart += itemQuantity;
            Toast.makeText(this, itemQuantity + " item(s) added to cart", Toast.LENGTH_SHORT).show();
            
            // Show view cart button
            if (btnViewCart != null) {
                btnViewCart.setVisibility(View.VISIBLE);
            }
            
            bottomSheetDialog.dismiss();
            itemQuantity = 1; // Reset quantity
        });

        bottomSheetDialog.show();
    }

    private void updateAddItemButton(TextView btnAddItem, TextView txtQuantity) {
        txtQuantity.setText(String.valueOf(itemQuantity));
        
        // Calculate total price (base price + any add-ons)
        int totalPrice = basePrice * itemQuantity;
        
        // Add checkbox prices if any are selected
        View bottomSheetView = (View) btnAddItem.getParent().getParent();
        if (bottomSheetView != null) {
            CheckBox cbLatte = bottomSheetView.findViewById(R.id.cb_latte);
            CheckBox cbCappuccino = bottomSheetView.findViewById(R.id.cb_cappuccino);
            CheckBox cbSnack1 = bottomSheetView.findViewById(R.id.cb_snack_1);
            CheckBox cbSnack2 = bottomSheetView.findViewById(R.id.cb_snack_2);
            CheckBox cbSnack3 = bottomSheetView.findViewById(R.id.cb_snack_3);
            CheckBox cbSnack4 = bottomSheetView.findViewById(R.id.cb_snack_4);
            
            int addOnPrice = 0;
            if (cbLatte != null && cbLatte.isChecked()) addOnPrice += 129;
            if (cbCappuccino != null && cbCappuccino.isChecked()) addOnPrice += 129;
            if (cbSnack1 != null && cbSnack1.isChecked()) addOnPrice += 129;
            if (cbSnack2 != null && cbSnack2.isChecked()) addOnPrice += 129;
            if (cbSnack3 != null && cbSnack3.isChecked()) addOnPrice += 129;
            if (cbSnack4 != null && cbSnack4.isChecked()) addOnPrice += 129;
            
            totalPrice += addOnPrice * itemQuantity;
        }
        
        btnAddItem.setText("Add Item | ₹" + totalPrice);
    }
}

package com.cscodetech.foodzippy.model;

import com.google.gson.annotations.SerializedName;

public class ImportantItem {

    @SerializedName("item_id")
    private int itemId;

    @SerializedName("item_name")
    private String itemName;

    @SerializedName("image")
    private String image;

    @SerializedName("price")
    private String price;

    @SerializedName("restaurant_id")
    private int restaurantId;

    @SerializedName("restaurant_name")
    private String restaurantName;

    public int getItemId() { return itemId; }
    public String getItemName() { return itemName; }
    public String getImage() { return image; }
    public String getPrice() { return price; }
    public int getRestaurantId() { return restaurantId; }
    public String getRestaurantName() { return restaurantName; }
}

package com.cscodetech.foodzippy.model;

import com.google.gson.annotations.SerializedName;

public class ZippyCafeItem {
    @SerializedName("id")
    private String id;
    
    @SerializedName("name")
    private String foodName;
    
    @SerializedName("image")
    private String foodImage;
    
    @SerializedName("old_price")
    private String oldPrice;
    
    @SerializedName("new_price")
    private String newPrice;
    
    @SerializedName("rating")
    private String rating;
    
    @SerializedName("reviews")
    private String reviews;
    
    @SerializedName("restaurant_name")
    private String restaurantName;
    
    @SerializedName("restaurant_id")
    private String restaurantId;
    
    @SerializedName("is_veg")
    private String isVeg;

    // Constructor for creating sample/dummy data
    public ZippyCafeItem(String id, String foodName, String foodImage, String oldPrice, String newPrice, 
                         String rating, String reviews, String restaurantName, String restaurantId, String isVeg) {
        this.id = id;
        this.foodName = foodName;
        this.foodImage = foodImage;
        this.oldPrice = oldPrice;
        this.newPrice = newPrice;
        this.rating = rating;
        this.reviews = reviews;
        this.restaurantName = restaurantName;
        this.restaurantId = restaurantId;
        this.isVeg = isVeg;
    }

    // Getters
    public String getId() {
        return id;
    }

    public String getFoodName() {
        return foodName;
    }

    public String getFoodImage() {
        return foodImage;
    }

    public String getOldPrice() {
        return oldPrice;
    }

    public String getNewPrice() {
        return newPrice;
    }

    public String getRating() {
        return rating;
    }

    public String getReviews() {
        return reviews;
    }

    public String getRestaurantName() {
        return restaurantName;
    }

    public String getRestaurantId() {
        return restaurantId;
    }

    public String getIsVeg() {
        return isVeg;
    }

    // Setters
    public void setId(String id) {
        this.id = id;
    }

    public void setFoodName(String foodName) {
        this.foodName = foodName;
    }

    public void setFoodImage(String foodImage) {
        this.foodImage = foodImage;
    }

    public void setOldPrice(String oldPrice) {
        this.oldPrice = oldPrice;
    }

    public void setNewPrice(String newPrice) {
        this.newPrice = newPrice;
    }

    public void setRating(String rating) {
        this.rating = rating;
    }

    public void setReviews(String reviews) {
        this.reviews = reviews;
    }

    public void setRestaurantName(String restaurantName) {
        this.restaurantName = restaurantName;
    }

    public void setRestaurantId(String restaurantId) {
        this.restaurantId = restaurantId;
    }

    public void setIsVeg(String isVeg) {
        this.isVeg = isVeg;
    }
}

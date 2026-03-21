package com.cscodetech.foodzippy.model;

import com.google.gson.annotations.SerializedName;

public class MealCard {
    
    @SerializedName("id")
    private String id;
    
    @SerializedName("meal_name")
    private String mealName;
    
    @SerializedName("description")
    private String description;
    
    @SerializedName("background_color")
    private String backgroundColor;
    
    @SerializedName("image_url")
    private String imageUrl;
    
    @SerializedName("meal_type")
    private String mealType;

    public MealCard() {
    }

    public MealCard(String id, String mealName, String description, String backgroundColor, String imageUrl, String mealType) {
        this.id = id;
        this.mealName = mealName;
        this.description = description;
        this.backgroundColor = backgroundColor;
        this.imageUrl = imageUrl;
        this.mealType = mealType;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getMealName() {
        return mealName;
    }

    public void setMealName(String mealName) {
        this.mealName = mealName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getBackgroundColor() {
        return backgroundColor;
    }

    public void setBackgroundColor(String backgroundColor) {
        this.backgroundColor = backgroundColor;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public String getMealType() {
        return mealType;
    }

    public void setMealType(String mealType) {
        this.mealType = mealType;
    }
}

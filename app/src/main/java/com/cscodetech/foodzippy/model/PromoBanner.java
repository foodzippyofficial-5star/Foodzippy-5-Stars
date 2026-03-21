package com.cscodetech.foodzippy.model;

import com.google.gson.annotations.SerializedName;

public class PromoBanner {
    @SerializedName("id")
    private String id;
    
    @SerializedName("title")
    private String title;
    
    @SerializedName("subtitle")
    private String subtitle;
    
    @SerializedName("banner_img")
    private String bannerImg;
    
    @SerializedName("banner_type")
    private String bannerType;
    
    @SerializedName("type_id")
    private String typeId; // restaurant_id
    
    @SerializedName("external_link")
    private String externalLink;
    
    @SerializedName("bg_color")
    private String backgroundColor;
    
    @SerializedName("restaurant_name")
    private String restaurantName;
    
    // For backward compatibility with dummy data
    private int imageResId;

    public PromoBanner() {
    }

    // Constructor for dummy data (backward compatibility)
    public PromoBanner(int imageResId, String title, String subtitle, String backgroundColor) {
        this.imageResId = imageResId;
        this.title = title;
        this.subtitle = subtitle;
        this.backgroundColor = backgroundColor;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getSubtitle() {
        return subtitle;
    }

    public void setSubtitle(String subtitle) {
        this.subtitle = subtitle;
    }

    public String getBannerImg() {
        return bannerImg;
    }

    public void setBannerImg(String bannerImg) {
        this.bannerImg = bannerImg;
    }

    public String getBannerType() {
        return bannerType;
    }

    public void setBannerType(String bannerType) {
        this.bannerType = bannerType;
    }

    public String getTypeId() {
        return typeId;
    }

    public void setTypeId(String typeId) {
        this.typeId = typeId;
    }

    public String getExternalLink() {
        return externalLink;
    }

    public void setExternalLink(String externalLink) {
        this.externalLink = externalLink;
    }

    public String getBackgroundColor() {
        return backgroundColor;
    }

    public void setBackgroundColor(String backgroundColor) {
        this.backgroundColor = backgroundColor;
    }

    public String getRestaurantName() {
        return restaurantName;
    }

    public void setRestaurantName(String restaurantName) {
        this.restaurantName = restaurantName;
    }

    public int getImageResId() {
        return imageResId;
    }

    public void setImageResId(int imageResId) {
        this.imageResId = imageResId;
    }
}

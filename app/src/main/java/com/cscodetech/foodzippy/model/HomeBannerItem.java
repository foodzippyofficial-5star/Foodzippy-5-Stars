package com.cscodetech.foodzippy.model;

import com.google.gson.annotations.SerializedName;

public class HomeBannerItem {
    @SerializedName("id")
    private String id;
    
    @SerializedName("img")
    private String img;
    
    @SerializedName("rid")
    private String rid;
    
    @SerializedName("status")
    private String status;
    
    @SerializedName("restaurant_id")
    private Long restaurantId;
    
    @SerializedName("restaurant_name")
    private String restaurantName;
    
    @SerializedName("is_clickable")
    private Boolean isClickable;

    public String getId() { return id; }
    public void setId(String value) { this.id = value; }

    public String getImg() { return img; }
    public void setImg(String value) { this.img = value; }

    public String getRid() { return rid; }
    public void setRid(String value) { this.rid = value; }

    public String getStatus() { return status; }
    public void setStatus(String value) { this.status = value; }

    public Long getRestaurantId() { return restaurantId; }
    public void setRestaurantId(Long value) { this.restaurantId = value; }

    public String getRestaurantName() { return restaurantName; }
    public void setRestaurantName(String value) { this.restaurantName = value; }

    public Boolean getIsClickable() { return isClickable; }
    public void setIsClickable(Boolean value) { this.isClickable = value; }
}

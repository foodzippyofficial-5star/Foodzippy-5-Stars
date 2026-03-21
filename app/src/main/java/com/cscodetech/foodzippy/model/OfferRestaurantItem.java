package com.cscodetech.foodzippy.model;

import com.google.gson.annotations.SerializedName;

public class OfferRestaurantItem {
    @SerializedName("rest_id")
    private int restId;

    @SerializedName("rest_title")
    private String restTitle;

    @SerializedName("rest_img")
    private String restImg;

    @SerializedName("rest_full_address")
    private String restFullAddress;

    @SerializedName("rest_rating")
    private String restRating;

    @SerializedName("rest_deliverytime")
    private String restDeliverytime;

    @SerializedName("rest_costfortwo")
    private String restCostfortwo;

    @SerializedName("rest_is_veg")
    private String restIsVeg;

    @SerializedName("rest_is_open")
    private int restIsOpen;

    @SerializedName("rest_charge")
    private String restCharge;

    @SerializedName("rest_dcharge")
    private String restDcharge;

    @SerializedName("rest_morder")
    private String restMorder;

    @SerializedName("rest_sdesc")
    private String restSdesc;

    @SerializedName("rest_distance")
    private String restDistance;

    @SerializedName("IS_FAVOURITE")
    private int isFavourite;

    // Getters and Setters
    public int getRestId() {
        return restId;
    }

    public void setRestId(int restId) {
        this.restId = restId;
    }

    public String getRestTitle() {
        return restTitle;
    }

    public void setRestTitle(String restTitle) {
        this.restTitle = restTitle;
    }

    public String getRestImg() {
        return restImg;
    }

    public void setRestImg(String restImg) {
        this.restImg = restImg;
    }

    public String getRestFullAddress() {
        return restFullAddress;
    }

    public void setRestFullAddress(String restFullAddress) {
        this.restFullAddress = restFullAddress;
    }

    public String getRestRating() {
        return restRating;
    }

    public void setRestRating(String restRating) {
        this.restRating = restRating;
    }

    public String getRestDeliverytime() {
        return restDeliverytime;
    }

    public void setRestDeliverytime(String restDeliverytime) {
        this.restDeliverytime = restDeliverytime;
    }

    public String getRestCostfortwo() {
        return restCostfortwo;
    }

    public void setRestCostfortwo(String restCostfortwo) {
        this.restCostfortwo = restCostfortwo;
    }

    public String getRestIsVeg() {
        return restIsVeg;
    }

    public void setRestIsVeg(String restIsVeg) {
        this.restIsVeg = restIsVeg;
    }

    public int getRestIsOpen() {
        return restIsOpen;
    }

    public void setRestIsOpen(int restIsOpen) {
        this.restIsOpen = restIsOpen;
    }

    public String getRestCharge() {
        return restCharge;
    }

    public void setRestCharge(String restCharge) {
        this.restCharge = restCharge;
    }

    public String getRestDcharge() {
        return restDcharge;
    }

    public void setRestDcharge(String restDcharge) {
        this.restDcharge = restDcharge;
    }

    public String getRestMorder() {
        return restMorder;
    }

    public void setRestMorder(String restMorder) {
        this.restMorder = restMorder;
    }

    public String getRestSdesc() {
        return restSdesc;
    }

    public void setRestSdesc(String restSdesc) {
        this.restSdesc = restSdesc;
    }

    public String getRestDistance() {
        return restDistance;
    }

    public void setRestDistance(String restDistance) {
        this.restDistance = restDistance;
    }

    public int getIsFavourite() {
        return isFavourite;
    }

    public void setIsFavourite(int isFavourite) {
        this.isFavourite = isFavourite;
    }
}

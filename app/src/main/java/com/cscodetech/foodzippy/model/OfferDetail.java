package com.cscodetech.foodzippy.model;

import com.google.gson.annotations.SerializedName;

public class OfferDetail {
    @SerializedName("id")
    private int id;

    @SerializedName("title")
    private String title;

    @SerializedName("subtitle")
    private String subtitle;

    @SerializedName("discount_text")
    private String discountText;

    @SerializedName("offer_img")
    private String offerImg;

    @SerializedName("offer_type")
    private String offerType;

    @SerializedName("accepted_restaurant_count")
    private int acceptedRestaurantCount;

    public int getId() {
        return id;
    }

    public void setId(int id) {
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

    public String getDiscountText() {
        return discountText;
    }

    public void setDiscountText(String discountText) {
        this.discountText = discountText;
    }

    public String getOfferImg() {
        return offerImg;
    }

    public void setOfferImg(String offerImg) {
        this.offerImg = offerImg;
    }

    public String getOfferType() {
        return offerType;
    }

    public void setOfferType(String offerType) {
        this.offerType = offerType;
    }

    public int getAcceptedRestaurantCount() {
        return acceptedRestaurantCount;
    }

    public void setAcceptedRestaurantCount(int acceptedRestaurantCount) {
        this.acceptedRestaurantCount = acceptedRestaurantCount;
    }
}

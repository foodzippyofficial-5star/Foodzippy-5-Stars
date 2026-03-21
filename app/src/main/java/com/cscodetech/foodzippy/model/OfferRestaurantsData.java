package com.cscodetech.foodzippy.model;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class OfferRestaurantsData {
    @SerializedName("ResponseCode")
    private String responseCode;

    @SerializedName("Result")
    private String result;

    @SerializedName("ResponseMsg")
    private String responseMsg;

    @SerializedName("Offer")
    private OfferDetail offer;

    @SerializedName("Restaurants")
    private List<OfferRestaurantItem> restaurants;

    public String getResponseCode() {
        return responseCode;
    }

    public void setResponseCode(String responseCode) {
        this.responseCode = responseCode;
    }

    public String getResult() {
        return result;
    }

    public void setResult(String result) {
        this.result = result;
    }

    public String getResponseMsg() {
        return responseMsg;
    }

    public void setResponseMsg(String responseMsg) {
        this.responseMsg = responseMsg;
    }

    public OfferDetail getOffer() {
        return offer;
    }

    public void setOffer(OfferDetail offer) {
        this.offer = offer;
    }

    public List<OfferRestaurantItem> getRestaurants() {
        return restaurants;
    }

    public void setRestaurants(List<OfferRestaurantItem> restaurants) {
        this.restaurants = restaurants;
    }
}

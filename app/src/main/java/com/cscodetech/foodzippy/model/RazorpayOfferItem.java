package com.cscodetech.foodzippy.model;

import com.google.gson.annotations.SerializedName;

public class RazorpayOfferItem {

    @SerializedName("id")
    private int id;

    @SerializedName("title")
    private String title;

    @SerializedName("offer_id")
    private String offerId;

    @SerializedName("description")
    private String description;

    @SerializedName("discount")
    private int discount;

    @SerializedName("max_discount")
    private int maxDiscount;

    @SerializedName("payment_method")
    private String paymentMethod;

    public int getId() { return id; }
    public String getTitle() { return title; }
    public String getOfferId() { return offerId; }
    public String getDescription() { return description; }
    public int getDiscount() { return discount; }
    public int getMaxDiscount() { return maxDiscount; }
    public String getPaymentMethod() { return paymentMethod; }
}

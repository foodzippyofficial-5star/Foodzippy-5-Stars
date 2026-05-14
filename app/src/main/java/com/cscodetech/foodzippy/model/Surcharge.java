package com.cscodetech.foodzippy.model;

import com.google.gson.annotations.Expose;
import com.google.gson.annotations.SerializedName;

public class Surcharge {

    @SerializedName("title")
    @Expose
    private String title;

    @SerializedName("amount")
    @Expose
    private String amount;

    public String getTitle() { return title; }
    public String getAmount() { return amount; }
}

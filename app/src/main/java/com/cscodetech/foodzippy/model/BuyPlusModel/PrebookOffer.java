package com.cscodetech.foodzippy.model.BuyPlusModel;

import com.google.gson.annotations.SerializedName;

public class PrebookOffer {
    @SerializedName("title")
    private String title;
    
    @SerializedName("discount")
    private Long discount;
    
    @SerializedName("image")
    private Object image;

    public String getTitle() { return title; }
    public void setTitle(String value) { this.title = value; }

    public Long getDiscount() { return discount; }
    public void setDiscount(Long value) { this.discount = value; }

    public Object getImage() { return image; }
    public void setImage(Object value) { this.image = value; }
}

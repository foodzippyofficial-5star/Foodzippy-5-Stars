package com.cscodetech.foodzippy.model;

import com.google.gson.annotations.SerializedName;
import java.util.ArrayList;
import java.util.List;

public class MenuitemDatum {
    @SerializedName("id")
    private String id;
    
    @SerializedName("title")
    private String title;
    
    @SerializedName("item_img")
    private String itemImg;
    
    @SerializedName("price")
    private String price;
    
    @SerializedName("is_veg")
    private String isVeg;
    
    @SerializedName("is_customize")
    private String isCustomize;
    
    @SerializedName("cdesc")
    private String cdesc;
    
    @SerializedName("required_step")
    private Long requiredStep;
    
    @SerializedName("addondata")
    private List<Addondatum> addondata;
    
    @SerializedName("delivery_type")
    private String deliveryType;
    
    @SerializedName("delivery_type_label")
    private String deliveryTypeLabel;
    
    @SerializedName("delivery_type_icon")
    private String deliveryTypeIcon;
    
    @SerializedName("is_subscription")
    private String isSubscription;

    public String getID() { return id; }
    public void setID(String value) { this.id = value; }

    public String getTitle() { return title; }
    public void setTitle(String value) { this.title = value; }

    public String getItemImg() { return itemImg; }
    public void setItemImg(String value) { this.itemImg = value; }

    public String getPrice() { return price; }
    public void setPrice(String value) { this.price = value; }

    public String getIsVeg() { return isVeg; }
    public void setIsVeg(String value) { this.isVeg = value; }

    public String getIsCustomize() { return isCustomize; }
    public void setIsCustomize(String value) { this.isCustomize = value; }

    public String getCdesc() { return cdesc; }
    public void setCdesc(String value) { this.cdesc = value; }

    public Long getRequiredStep() { return requiredStep; }
    public void setRequiredStep(Long value) { this.requiredStep = value; }

    public List<Addondatum> getAddondata() { 
        return addondata != null ? addondata : new ArrayList<>();
    }
    public void setAddondata(List<Addondatum> value) { this.addondata = value; }
    
    public String getDeliveryType() { return deliveryType; }
    public void setDeliveryType(String value) { this.deliveryType = value; }
    
    public String getDeliveryTypeLabel() { return deliveryTypeLabel; }
    public void setDeliveryTypeLabel(String value) { this.deliveryTypeLabel = value; }
    
    public String getDeliveryTypeIcon() { return deliveryTypeIcon; }
    public void setDeliveryTypeIcon(String value) { this.deliveryTypeIcon = value; }
    
    public String getIsSubscription() { return isSubscription; }
    public void setIsSubscription(String value) { this.isSubscription = value; }
}

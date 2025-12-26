package com.cscodetech.eatggy.model;

import com.google.gson.annotations.SerializedName;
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

    public List<Addondatum> getAddondata() { return addondata; }
    public void setAddondata(List<Addondatum> value) { this.addondata = value; }
}

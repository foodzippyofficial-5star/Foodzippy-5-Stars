package com.cscodetech.foodzippy.model;

import com.google.gson.annotations.SerializedName;
import java.util.ArrayList;
import java.util.List;

public class Addondatum {
    @SerializedName("id")
    private String id;
    
    @SerializedName("title")
    private String title;
    
    @SerializedName("addon_is_radio")
    private String addonIsRadio;
    
    @SerializedName("addon_is_quantity")
    private String addonIsQuantity;
    
    @SerializedName("addon_limit")
    private String addonLimit;
    
    @SerializedName("addon_is_required")
    private String addonIsRequired;
    
    @SerializedName("addon_item_data")
    private List<AddonItem> addonItemData;

    public String getID() { return id; }
    public void setID(String value) { this.id = value; }

    public String getTitle() { return title; }
    public void setTitle(String value) { this.title = value; }

    public String getAddonIsRadio() { return addonIsRadio; }
    public void setAddonIsRadio(String value) { this.addonIsRadio = value; }

    public String getAddonIsQuantity() { return addonIsQuantity; }
    public void setAddonIsQuantity(String value) { this.addonIsQuantity = value; }

    public String getAddonLimit() { return addonLimit; }
    public void setAddonLimit(String value) { this.addonLimit = value; }

    public String getAddonIsRequired() { return addonIsRequired; }
    public void setAddonIsRequired(String value) { this.addonIsRequired = value; }

    public List<AddonItem> getAddonItemData() { 
        return addonItemData != null ? addonItemData : new ArrayList<>();
    }
    public void setAddonItemData(List<AddonItem> value) { this.addonItemData = value; }
}

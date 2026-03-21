package com.cscodetech.foodzippy.model;

import com.google.gson.annotations.Expose;
import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.List;


public class AddonItem {

    @SerializedName("id")
    @Expose
    private String id;
    @SerializedName("title")
    @Expose
    private String title;
    @SerializedName("price")
    @Expose
    private String price;

    @SerializedName("subaddondata")
    @Expose
    private List<Addonsubdata> addondata = null;

    private boolean isSelect =false;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getPrice() {
        return price;
    }

    public void setPrice(String price) {
        this.price = price;
    }

    public boolean isSelect() {
        return isSelect;
    }

    public void setSelect(boolean select) {
        isSelect = select;
    }

    public List<Addonsubdata> getAddondata() {
        return addondata != null ? addondata : new ArrayList<>();
    }

    public void setAddondata(List<Addonsubdata> addondata) {
        this.addondata = addondata;
    }
}
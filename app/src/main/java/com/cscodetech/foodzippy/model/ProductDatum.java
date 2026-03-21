package com.cscodetech.foodzippy.model;

import com.google.gson.annotations.SerializedName;
import java.util.ArrayList;
import java.util.List;

public class ProductDatum {
    @SerializedName("id")
    private String id;
    
    @SerializedName("title")
    private String title;
    
    @SerializedName("Menuitem_Data")
    private List<MenuitemDatum> menuitemData;

    public String getID() { return id; }
    public void setID(String value) { this.id = value; }

    public String getTitle() { return title; }
    public void setTitle(String value) { this.title = value; }

    public List<MenuitemDatum> getMenuitemData() { 
        return menuitemData != null ? menuitemData : new ArrayList<>();
    }
    public void setMenuitemData(List<MenuitemDatum> value) { this.menuitemData = value; }
}

package com.cscodetech.foodzippy.model.BuyPlusModel;

import com.google.gson.annotations.SerializedName;

public class Benefit {
    @SerializedName("id")
    private Long id;
    
    @SerializedName("title")
    private String title;
    
    @SerializedName("description")
    private String description;
    
    @SerializedName("icon")
    private String icon;

    public Long getID() { return id; }
    public void setID(Long value) { this.id = value; }

    public String getTitle() { return title; }
    public void setTitle(String value) { this.title = value; }

    public String getDescription() { return description; }
    public void setDescription(String value) { this.description = value; }

    public String getIcon() { return icon; }
    public void setIcon(String value) { this.icon = value; }
}

package com.cscodetech.foodzippy.model;

import com.google.gson.annotations.SerializedName;

/**
 * Category data from HomeData API
 */
public class CategoryData {
    @SerializedName("id")
    private String id;
    
    @SerializedName("title")
    private String title;
    
    @SerializedName("cat_img")
    private String catImg;

    public String getId() { return id; }
    public void setId(String value) { this.id = value; }

    public String getTitle() { return title; }
    public void setTitle(String value) { this.title = value; }

    public String getCatImg() { return catImg; }
    public void setCatImg(String value) { this.catImg = value; }
}

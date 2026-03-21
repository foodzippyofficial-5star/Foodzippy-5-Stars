package com.cscodetech.foodzippy.model;

import com.google.gson.annotations.SerializedName;

/**
 * Banner data from HomeData API
 */
public class BannerData {
    @SerializedName("id")
    private String id;
    
    @SerializedName("img")
    private String img;
    
    @SerializedName("rid")
    private String rid;

    public String getId() { return id; }
    public void setId(String value) { this.id = value; }

    public String getImg() { return img; }
    public void setImg(String value) { this.img = value; }

    public String getRid() { return rid; }
    public void setRid(String value) { this.rid = value; }
}

package com.cscodetech.foodzippy.model;

import com.google.gson.annotations.SerializedName;

public class MenuImageDatum {
    @SerializedName("menu_img")
    private String menuImg;
    
    @SerializedName("id")
    private String id;
    
    @SerializedName("rid")
    private String rid;

    public String getMenuImg() {
        return menuImg;
    }

    public void setMenuImg(String menuImg) {
        this.menuImg = menuImg;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getRid() {
        return rid;
    }

    public void setRid(String rid) {
        this.rid = rid;
    }
}

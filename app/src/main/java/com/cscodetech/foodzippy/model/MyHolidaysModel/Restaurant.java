package com.cscodetech.foodzippy.model.MyHolidaysModel;

import com.google.gson.annotations.SerializedName;

public class Restaurant {
    @SerializedName("id")
    private String id;
    
    @SerializedName("name")
    private String name;
    
    @SerializedName("image")
    private String image;
    
    @SerializedName("mobile")
    private String mobile;
    
    @SerializedName("address")
    private String address;

    public String getId() { return id; }
    public void setId(String value) { this.id = value; }

    public String getName() { return name; }
    public void setName(String value) { this.name = value; }

    public String getImage() { return image; }
    public void setImage(String value) { this.image = value; }

    public String getMobile() { return mobile; }
    public void setMobile(String value) { this.mobile = value; }

    public String getAddress() { return address; }
    public void setAddress(String value) { this.address = value; }
}

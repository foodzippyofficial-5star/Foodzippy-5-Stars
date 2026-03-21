package com.cscodetech.foodzippy.model.MyHolidaysModel;

import com.google.gson.annotations.SerializedName;

public class UserInfo {
    @SerializedName("id")
    private String id;
    
    @SerializedName("name")
    private String name;
    
    @SerializedName("mobile")
    private String mobile;

    public String getId() { return id; }
    public void setId(String value) { this.id = value; }

    public String getName() { return name; }
    public void setName(String value) { this.name = value; }

    public String getMobile() { return mobile; }
    public void setMobile(String value) { this.mobile = value; }
}

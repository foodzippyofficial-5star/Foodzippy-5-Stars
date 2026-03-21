package com.cscodetech.foodzippy.model;

import com.google.gson.annotations.SerializedName;

public class ServicesBannerDatum {
    @SerializedName("id")
    private String id;
    
    @SerializedName("img")
    private String img;
    
    @SerializedName("service_type")
    private String serviceType;
    
    @SerializedName("type")
    private String type;
    
    @SerializedName("status")
    private String status;

    public String getId() { return id; }
    public void setId(String value) { this.id = value; }

    public String getImg() { return img; }
    public void setImg(String value) { this.img = value; }

    public String getServiceType() { return serviceType; }
    public void setServiceType(String value) { this.serviceType = value; }

    public String getType() { return type; }
    public void setType(String value) { this.type = value; }

    public String getStatus() { return status; }
    public void setStatus(String value) { this.status = value; }
}

package com.cscodetech.foodzippy.model;

import com.google.gson.annotations.SerializedName;

public class OffersDatum {
    @SerializedName("id")
    private String id;
    
    @SerializedName("rest_id")
    private String restID;
    
    @SerializedName("title")
    private String title;
    
    @SerializedName("description")
    private String description;
    
    @SerializedName("image")
    private String image;
    
    @SerializedName("start_date")
    private String startDate;
    
    @SerializedName("end_date")
    private String endDate;
    
    @SerializedName("is_global")
    private Long isGlobal;

    public String getID() { return id; }
    public void setID(String value) { this.id = value; }

    public String getRESTID() { return restID; }
    public void setRESTID(String value) { this.restID = value; }

    public String getTitle() { return title; }
    public void setTitle(String value) { this.title = value; }

    public String getDescription() { return description; }
    public void setDescription(String value) { this.description = value; }

    public String getImage() { return image; }
    public void setImage(String value) { this.image = value; }

    public String getStartDate() { return startDate; }
    public void setStartDate(String value) { this.startDate = value; }

    public String getEndDate() { return endDate; }
    public void setEndDate(String value) { this.endDate = value; }

    public Long getIsGlobal() { return isGlobal; }
    public void setIsGlobal(Long value) { this.isGlobal = value; }
}

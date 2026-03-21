package com.cscodetech.foodzippy.model.MyHolidaysModel;

import com.google.gson.annotations.SerializedName;

public class Plan {
    @SerializedName("title")
    private String title;
    
    @SerializedName("days")
    private Long days;

    public String getTitle() { return title; }
    public void setTitle(String value) { this.title = value; }

    public Long getDays() { return days; }
    public void setDays(Long value) { this.days = value; }
}

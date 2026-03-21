package com.cscodetech.foodzippy.model.MyHolidaysModel;

import com.google.gson.annotations.SerializedName;

public class Subscription {
    @SerializedName("start_date")
    private String startDate;
    
    @SerializedName("start_date_formatted")
    private String startDateFormatted;
    
    @SerializedName("end_date")
    private String endDate;
    
    @SerializedName("end_date_formatted")
    private String endDateFormatted;
    
    @SerializedName("amount")
    private String amount;
    
    @SerializedName("status")
    private String status;

    public String getStartDate() { return startDate; }
    public void setStartDate(String value) { this.startDate = value; }

    public String getStartDateFormatted() { return startDateFormatted; }
    public void setStartDateFormatted(String value) { this.startDateFormatted = value; }

    public String getEndDate() { return endDate; }
    public void setEndDate(String value) { this.endDate = value; }

    public String getEndDateFormatted() { return endDateFormatted; }
    public void setEndDateFormatted(String value) { this.endDateFormatted = value; }

    public String getAmount() { return amount; }
    public void setAmount(String value) { this.amount = value; }

    public String getStatus() { return status; }
    public void setStatus(String value) { this.status = value; }
}

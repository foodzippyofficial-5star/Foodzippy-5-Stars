package com.cscodetech.foodzippy.model.MyHolidaysModel;

import com.google.gson.annotations.SerializedName;

public class Statistics {
    @SerializedName("total")
    private Long total;
    
    @SerializedName("pending")
    private Long pending;
    
    @SerializedName("approved")
    private Long approved;
    
    @SerializedName("rejected")
    private Long rejected;

    public Long getTotal() { return total; }
    public void setTotal(Long value) { this.total = value; }

    public Long getPending() { return pending; }
    public void setPending(Long value) { this.pending = value; }

    public Long getApproved() { return approved; }
    public void setApproved(Long value) { this.approved = value; }

    public Long getRejected() { return rejected; }
    public void setRejected(Long value) { this.rejected = value; }
}

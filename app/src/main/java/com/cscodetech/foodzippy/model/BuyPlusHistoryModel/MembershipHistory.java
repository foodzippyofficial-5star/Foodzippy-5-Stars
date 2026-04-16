package com.cscodetech.foodzippy.model.BuyPlusHistoryModel;

import com.google.gson.annotations.SerializedName;

public class MembershipHistory {
    @SerializedName(value = "membership_id", alternate = {"membershipId", "membershipID", "mid", "id"})
    private String membershipID;
    
    @SerializedName("plan_name")
    private String planName;
    
    @SerializedName("plan_subtitle")
    private String planSubtitle;
    
    @SerializedName("start_date")
    private String startDate;
    
    @SerializedName("start_date_formatted")
    private String startDateFormatted;
    
    @SerializedName("end_date")
    private String endDate;
    
    @SerializedName("end_date_formatted")
    private String endDateFormatted;
    
    @SerializedName("paid_amount")
    private Long paidAmount;
    
    @SerializedName("payment_method")
    private String paymentMethod;
    
    @SerializedName("transaction_no")
    private String transactionNo;
    
    @SerializedName("status")
    private String status;
    
    @SerializedName("status_text")
    private String statusText;
    
    @SerializedName("status_icon")
    private String statusIcon;
    
    @SerializedName("is_active")
    private Boolean isActive;
    
    @SerializedName("days_remaining")
    private Long daysRemaining;
    
    @SerializedName("color_start")
    private String colorStart;
    
    @SerializedName("color_end")
    private String colorEnd;
    
    @SerializedName("icon")
    private String icon;
    
    @SerializedName("purchased_at")
    private String purchasedAt;
    
    @SerializedName("purchased_at_formatted")
    private String purchasedAtFormatted;

    public String getMembershipID() { return membershipID; }
    public void setMembershipID(String value) { this.membershipID = value; }

    public String getPlanName() { return planName; }
    public void setPlanName(String value) { this.planName = value; }

    public String getPlanSubtitle() { return planSubtitle; }
    public void setPlanSubtitle(String value) { this.planSubtitle = value; }

    public String getStartDate() { return startDate; }
    public void setStartDate(String value) { this.startDate = value; }

    public String getStartDateFormatted() { return startDateFormatted; }
    public void setStartDateFormatted(String value) { this.startDateFormatted = value; }

    public String getEndDate() { return endDate; }
    public void setEndDate(String value) { this.endDate = value; }

    public String getEndDateFormatted() { return endDateFormatted; }
    public void setEndDateFormatted(String value) { this.endDateFormatted = value; }

    public Long getPaidAmount() { return paidAmount; }
    public void setPaidAmount(Long value) { this.paidAmount = value; }

    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String value) { this.paymentMethod = value; }

    public String getTransactionNo() { return transactionNo; }
    public void setTransactionNo(String value) { this.transactionNo = value; }

    public String getStatus() { return status; }
    public void setStatus(String value) { this.status = value; }

    public String getStatusText() { return statusText; }
    public void setStatusText(String value) { this.statusText = value; }

    public String getStatusIcon() { return statusIcon; }
    public void setStatusIcon(String value) { this.statusIcon = value; }

    public Boolean getIsActive() { return isActive; }
    public void setIsActive(Boolean value) { this.isActive = value; }

    public Long getDaysRemaining() { return daysRemaining; }
    public void setDaysRemaining(Long value) { this.daysRemaining = value; }

    public String getColorStart() { return colorStart; }
    public void setColorStart(String value) { this.colorStart = value; }

    public String getColorEnd() { return colorEnd; }
    public void setColorEnd(String value) { this.colorEnd = value; }

    public String getIcon() { return icon; }
    public void setIcon(String value) { this.icon = value; }

    public String getPurchasedAt() { return purchasedAt; }
    public void setPurchasedAt(String value) { this.purchasedAt = value; }

    public String getPurchasedAtFormatted() { return purchasedAtFormatted; }
    public void setPurchasedAtFormatted(String value) { this.purchasedAtFormatted = value; }
}

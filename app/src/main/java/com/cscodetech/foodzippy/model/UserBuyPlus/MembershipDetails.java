package com.cscodetech.foodzippy.model.UserBuyPlus;

import com.google.gson.annotations.SerializedName;

public class MembershipDetails {
    @SerializedName("membership_id")
    private Long membershipID;
    
    @SerializedName("plan_id")
    private Long planID;
    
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
    
    @SerializedName("discount_percentage")
    private Long discountPercentage;
    
    @SerializedName("max_discount")
    private Long maxDiscount;
    
    @SerializedName("free_delivery")
    private Boolean freeDelivery;
    
    @SerializedName("min_order_amount")
    private Long minOrderAmount;
    
    @SerializedName("no_surge_fee")
    private Boolean noSurgeFee;
    
    @SerializedName("color_start")
    private String colorStart;
    
    @SerializedName("color_end")
    private String colorEnd;
    
    @SerializedName("icon")
    private Object icon;
    
    @SerializedName("days_remaining")
    private Long daysRemaining;
    
    @SerializedName("status")
    private String status;

    public Long getMembershipID() { return membershipID; }
    public void setMembershipID(Long value) { this.membershipID = value; }

    public Long getPlanID() { return planID; }
    public void setPlanID(Long value) { this.planID = value; }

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

    public Long getDiscountPercentage() { return discountPercentage; }
    public void setDiscountPercentage(Long value) { this.discountPercentage = value; }

    public Long getMaxDiscount() { return maxDiscount; }
    public void setMaxDiscount(Long value) { this.maxDiscount = value; }

    public Boolean getFreeDelivery() { return freeDelivery; }
    public void setFreeDelivery(Boolean value) { this.freeDelivery = value; }

    public Long getMinOrderAmount() { return minOrderAmount; }
    public void setMinOrderAmount(Long value) { this.minOrderAmount = value; }

    public Boolean getNoSurgeFee() { return noSurgeFee; }
    public void setNoSurgeFee(Boolean value) { this.noSurgeFee = value; }

    public String getColorStart() { return colorStart; }
    public void setColorStart(String value) { this.colorStart = value; }

    public String getColorEnd() { return colorEnd; }
    public void setColorEnd(String value) { this.colorEnd = value; }

    public Object getIcon() { return icon; }
    public void setIcon(Object value) { this.icon = value; }

    public Long getDaysRemaining() { return daysRemaining; }
    public void setDaysRemaining(Long value) { this.daysRemaining = value; }

    public String getStatus() { return status; }
    public void setStatus(String value) { this.status = value; }
}

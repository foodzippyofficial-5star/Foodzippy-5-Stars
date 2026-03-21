package com.cscodetech.foodzippy.model.subscription;

import com.google.gson.annotations.SerializedName;
import java.io.Serializable;
import java.util.List;

public class SubscriptionPlan implements Serializable {
    
    @SerializedName("plan_id")
    private String planId;
    
    @SerializedName("plan_title")
    private String planTitle;
    
    @SerializedName("plan_description")
    private String planDescription;
    
    @SerializedName("plan_days")
    private String planDays;
    
    @SerializedName("plan_total_price")
    private String planTotalPrice;
    
    @SerializedName("plan_per_day_price")
    private Double planPerDayPrice;
    
    @SerializedName("plan_status")
    private String planStatus;
    
    @SerializedName("restaurant_id")
    private String restaurantId;
    
    @SerializedName("restaurant_distance")
    private String restaurantDistance;
    
    @SerializedName("plan_items")
    private List<PlanItem> planItems;
    
    @SerializedName("created_at")
    private String createdAt;
    
    // Not from API - set locally to track if user has subscribed to this plan
    private boolean isSubscribed = false;

    public String getPlanId() { return planId; }
    public void setPlanId(String value) { this.planId = value; }

    public String getPlanTitle() { return planTitle; }
    public void setPlanTitle(String value) { this.planTitle = value; }

    public String getPlanDescription() { return planDescription; }
    public void setPlanDescription(String value) { this.planDescription = value; }

    public String getPlanDays() { return planDays; }
    public void setPlanDays(String value) { this.planDays = value; }

    public String getPlanTotalPrice() { return planTotalPrice; }
    public void setPlanTotalPrice(String value) { this.planTotalPrice = value; }

    public Double getPlanPerDayPrice() { return planPerDayPrice; }
    public void setPlanPerDayPrice(Double value) { this.planPerDayPrice = value; }

    public String getPlanStatus() { return planStatus; }
    public void setPlanStatus(String value) { this.planStatus = value; }

    public String getRestaurantId() { return restaurantId; }
    public void setRestaurantId(String value) { this.restaurantId = value; }

    public String getRestaurantDistance() { return restaurantDistance; }
    public void setRestaurantDistance(String value) { this.restaurantDistance = value; }

    public List<PlanItem> getPlanItems() { return planItems; }
    public void setPlanItems(List<PlanItem> value) { this.planItems = value; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String value) { this.createdAt = value; }
    
    // Helper method to get total days as int
    public int getDaysCount() {
        try {
            return Integer.parseInt(planDays);
        } catch (Exception e) {
            return 0;
        }
    }
    
    // Helper method to get total price as double
    public double getTotalPriceValue() {
        try {
            return Double.parseDouble(planTotalPrice);
        } catch (Exception e) {
            return 0;
        }
    }
    
    // Subscription status tracking
    public boolean isSubscribed() { return isSubscribed; }
    public void setSubscribed(boolean subscribed) { this.isSubscribed = subscribed; }
}

package com.cscodetech.foodzippy.model.MyHolidaysModel;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class HolidayRequest {
    @SerializedName("request_id")
    private String requestId;
    
    @SerializedName("order_id")
    private String orderId;
    
    @SerializedName("restaurant")
    private Restaurant restaurant;
    
    @SerializedName("plan")
    private Plan plan;
    
    @SerializedName("subscription")
    private Subscription subscription;
    
    @SerializedName("requested_date")
    private String requestedDate;
    
    @SerializedName("requested_date_formatted")
    private String requestedDateFormatted;
    
    @SerializedName("day_name")
    private String dayName;
    
    @SerializedName("is_past_date")
    private Boolean isPastDate;
    
    @SerializedName("is_today")
    private Boolean isToday;
    
    @SerializedName("is_future")
    private Boolean isFuture;
    
    @SerializedName("reason")
    private String reason;
    
    @SerializedName("status")
    private String status;
    
    @SerializedName("status_text")
    private String statusText;
    
    @SerializedName("status_color")
    private String statusColor;
    
    @SerializedName("status_icon")
    private String statusIcon;
    
    @SerializedName("admin_notes")
    private String adminNotes;
    
    @SerializedName("approved_at")
    private String approvedAt;
    
    @SerializedName("approved_at_formatted")
    private String approvedAtFormatted;
    
    @SerializedName("created_at")
    private String createdAt;
    
    @SerializedName("created_at_formatted")
    private String createdAtFormatted;
    
    @SerializedName("updated_at")
    private String updatedAt;
    
    @SerializedName("affected_meals")
    private List<AffectedMeal> affectedMeals;
    
    @SerializedName("total_meals_affected")
    private Long totalMealsAffected;
    
    @SerializedName("can_cancel")
    private Boolean canCancel;

    public String getRequestId() { return requestId; }
    public void setRequestId(String value) { this.requestId = value; }

    public String getOrderId() { return orderId; }
    public void setOrderId(String value) { this.orderId = value; }

    public Restaurant getRestaurant() { return restaurant; }
    public void setRestaurant(Restaurant value) { this.restaurant = value; }

    public Plan getPlan() { return plan; }
    public void setPlan(Plan value) { this.plan = value; }

    public Subscription getSubscription() { return subscription; }
    public void setSubscription(Subscription value) { this.subscription = value; }

    public String getRequestedDate() { return requestedDate; }
    public void setRequestedDate(String value) { this.requestedDate = value; }

    public String getRequestedDateFormatted() { return requestedDateFormatted; }
    public void setRequestedDateFormatted(String value) { this.requestedDateFormatted = value; }

    public String getDayName() { return dayName; }
    public void setDayName(String value) { this.dayName = value; }

    public Boolean getIsPastDate() { return isPastDate; }
    public void setIsPastDate(Boolean value) { this.isPastDate = value; }

    public Boolean getIsToday() { return isToday; }
    public void setIsToday(Boolean value) { this.isToday = value; }

    public Boolean getIsFuture() { return isFuture; }
    public void setIsFuture(Boolean value) { this.isFuture = value; }

    public String getReason() { return reason; }
    public void setReason(String value) { this.reason = value; }

    public String getStatus() { return status; }
    public void setStatus(String value) { this.status = value; }

    public String getStatusText() { return statusText; }
    public void setStatusText(String value) { this.statusText = value; }

    public String getStatusColor() { return statusColor; }
    public void setStatusColor(String value) { this.statusColor = value; }

    public String getStatusIcon() { return statusIcon; }
    public void setStatusIcon(String value) { this.statusIcon = value; }

    public String getAdminNotes() { return adminNotes; }
    public void setAdminNotes(String value) { this.adminNotes = value; }

    public String getApprovedAt() { return approvedAt; }
    public void setApprovedAt(String value) { this.approvedAt = value; }

    public String getApprovedAtFormatted() { return approvedAtFormatted; }
    public void setApprovedAtFormatted(String value) { this.approvedAtFormatted = value; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String value) { this.createdAt = value; }

    public String getCreatedAtFormatted() { return createdAtFormatted; }
    public void setCreatedAtFormatted(String value) { this.createdAtFormatted = value; }

    public String getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(String value) { this.updatedAt = value; }

    public List<AffectedMeal> getAffectedMeals() { return affectedMeals; }
    public void setAffectedMeals(List<AffectedMeal> value) { this.affectedMeals = value; }

    public Long getTotalMealsAffected() { return totalMealsAffected; }
    public void setTotalMealsAffected(Long value) { this.totalMealsAffected = value; }

    public Boolean getCanCancel() { return canCancel; }
    public void setCanCancel(Boolean value) { this.canCancel = value; }
}

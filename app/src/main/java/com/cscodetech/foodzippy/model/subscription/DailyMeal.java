package com.cscodetech.foodzippy.model.subscription;

import com.google.gson.annotations.SerializedName;
import java.io.Serializable;

public class DailyMeal implements Serializable {
    
    @SerializedName("id")
    private String id;
    
    @SerializedName("meal_id")
    private String mealId;
    
    @SerializedName("meal_type")
    private String mealType; // "breakfast", "lunch", "dinner"
    
    @SerializedName("meal_icon")
    private String mealIcon;
    
    @SerializedName("delivery_date")
    private String deliveryDate;
    
    @SerializedName("day_name")
    private String dayName;
    
    @SerializedName("date_formatted")
    private String dateFormatted;
    
    @SerializedName("is_today")
    private boolean isToday;
    
    @SerializedName("is_past")
    private boolean isPast;
    
    @SerializedName("is_future")
    private boolean isFuture;
    
    @SerializedName("item_id")
    private String itemId;
    
    @SerializedName("item_title")
    private String itemTitle;
    
    @SerializedName("item_img")
    private String itemImg;
    
    @SerializedName("item_price")
    private String itemPrice;
    
    @SerializedName("is_veg")
    private boolean isVeg;
    
    @SerializedName("is_egg")
    private boolean isEgg;
    
    @SerializedName("is_non_veg")
    private boolean isNonVeg;
    
    @SerializedName("is_holiday")
    private boolean isHoliday;
    
    @SerializedName("status")
    private String status; // "scheduled", "delivered", "holiday"
    
    @SerializedName("notes")
    private String notes;

    // Getters and Setters
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }
    
    public String getMealId() {
        return mealId;
    }

    public void setMealId(String mealId) {
        this.mealId = mealId;
    }
    
    public String getMealType() {
        return mealType;
    }

    public void setMealType(String mealType) {
        this.mealType = mealType;
    }
    
    public String getMealIcon() {
        return mealIcon;
    }

    public void setMealIcon(String mealIcon) {
        this.mealIcon = mealIcon;
    }

    public String getDeliveryDate() {
        return deliveryDate;
    }

    public void setDeliveryDate(String deliveryDate) {
        this.deliveryDate = deliveryDate;
    }

    public String getDayName() {
        return dayName;
    }

    public void setDayName(String dayName) {
        this.dayName = dayName;
    }

    public String getDateFormatted() {
        return dateFormatted;
    }

    public void setDateFormatted(String dateFormatted) {
        this.dateFormatted = dateFormatted;
    }

    public boolean isToday() {
        return isToday;
    }

    public void setToday(boolean today) {
        isToday = today;
    }

    public boolean isPast() {
        return isPast;
    }

    public void setPast(boolean past) {
        isPast = past;
    }

    public boolean isFuture() {
        return isFuture;
    }

    public void setFuture(boolean future) {
        isFuture = future;
    }

    public String getItemId() {
        return itemId;
    }

    public void setItemId(String itemId) {
        this.itemId = itemId;
    }

    public String getItemTitle() {
        return itemTitle;
    }

    public void setItemTitle(String itemTitle) {
        this.itemTitle = itemTitle;
    }

    public String getItemImg() {
        return itemImg;
    }

    public void setItemImg(String itemImg) {
        this.itemImg = itemImg;
    }

    public String getItemPrice() {
        return itemPrice;
    }

    public void setItemPrice(String itemPrice) {
        this.itemPrice = itemPrice;
    }

    public boolean isVeg() {
        return isVeg;
    }

    public void setVeg(boolean veg) {
        isVeg = veg;
    }

    public boolean isEgg() {
        return isEgg;
    }

    public void setEgg(boolean egg) {
        isEgg = egg;
    }

    public boolean isNonVeg() {
        return isNonVeg;
    }

    public void setNonVeg(boolean nonVeg) {
        isNonVeg = nonVeg;
    }

    public boolean isHoliday() {
        return isHoliday;
    }

    public void setHoliday(boolean holiday) {
        isHoliday = holiday;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}

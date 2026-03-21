package com.cscodetech.foodzippy.model.subscription;

import com.google.gson.annotations.SerializedName;
import java.io.Serializable;

public class PlanItem implements Serializable {
    
    @SerializedName("day_number")
    private String dayNumber;
    
    @SerializedName("item_id")
    private String itemId;
    
    @SerializedName("item_title")
    private String itemTitle;
    
    @SerializedName("item_img")
    private String itemImg;
    
    @SerializedName("meal_type")
    private String mealType;
    
    @SerializedName("price")
    private String price;
    
    @SerializedName("is_veg")
    private String isVeg;
    
    @SerializedName("is_egg")
    private String isEgg;

    public String getDayNumber() { return dayNumber; }
    public void setDayNumber(String value) { this.dayNumber = value; }

    public String getItemId() { return itemId; }
    public void setItemId(String value) { this.itemId = value; }

    public String getItemTitle() { return itemTitle; }
    public void setItemTitle(String value) { this.itemTitle = value; }

    public String getItemImg() { return itemImg; }
    public void setItemImg(String value) { this.itemImg = value; }

    public String getMealType() { return mealType; }
    public void setMealType(String value) { this.mealType = value; }

    public String getPrice() { return price; }
    public void setPrice(String value) { this.price = value; }

    public String getIsVeg() { return isVeg; }
    public void setIsVeg(String value) { this.isVeg = value; }

    public String getIsEgg() { return isEgg; }
    public void setIsEgg(String value) { this.isEgg = value; }
    
    // Helper methods
    public int getDayNumberInt() {
        try {
            return Integer.parseInt(dayNumber);
        } catch (Exception e) {
            return 1;
        }
    }
    
    public double getPriceValue() {
        try {
            return Double.parseDouble(price);
        } catch (Exception e) {
            return 0;
        }
    }
    
    public boolean isVegetarian() {
        return "1".equals(isVeg);
    }
    
    public boolean hasEgg() {
        return "1".equals(isEgg);
    }
}

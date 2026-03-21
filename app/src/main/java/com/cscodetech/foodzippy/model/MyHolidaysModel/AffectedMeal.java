package com.cscodetech.foodzippy.model.MyHolidaysModel;

import com.google.gson.annotations.SerializedName;

public class AffectedMeal {
    @SerializedName("meal_type")
    private String mealType;
    
    @SerializedName("meal_icon")
    private String mealIcon;
    
    @SerializedName("item_title")
    private String itemTitle;
    
    @SerializedName("item_img")
    private String itemImg;
    
    @SerializedName("item_price")
    private String itemPrice;
    
    @SerializedName("is_veg")
    private Boolean isVeg;
    
    @SerializedName("is_egg")
    private Boolean isEgg;
    
    @SerializedName("is_non_veg")
    private Boolean isNonVeg;

    public String getMealType() { return mealType; }
    public void setMealType(String value) { this.mealType = value; }

    public String getMealIcon() { return mealIcon; }
    public void setMealIcon(String value) { this.mealIcon = value; }

    public String getItemTitle() { return itemTitle; }
    public void setItemTitle(String value) { this.itemTitle = value; }

    public String getItemImg() { return itemImg; }
    public void setItemImg(String value) { this.itemImg = value; }

    public String getItemPrice() { return itemPrice; }
    public void setItemPrice(String value) { this.itemPrice = value; }

    public Boolean getIsVeg() { return isVeg; }
    public void setIsVeg(Boolean value) { this.isVeg = value; }

    public Boolean getIsEgg() { return isEgg; }
    public void setIsEgg(Boolean value) { this.isEgg = value; }

    public Boolean getIsNonVeg() { return isNonVeg; }
    public void setIsNonVeg(Boolean value) { this.isNonVeg = value; }
}

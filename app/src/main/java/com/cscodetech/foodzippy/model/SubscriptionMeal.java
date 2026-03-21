package com.cscodetech.foodzippy.model;

import java.util.List;

public class SubscriptionMeal {
    private String id;
    private String name;
    private String description;
    private String price;
    private String image;
    private String day;
    private String mealType;
    private boolean isSelected;
    private boolean isVeg;
    private List<Addondata> addondata;
    private List<AddonItem> selectedAddons;

    public SubscriptionMeal(String id, String name, String description, String price, String image, String day, String mealType) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.price = price;
        this.image = image;
        this.day = day;
        this.mealType = mealType;
        this.isSelected = false;
        this.isVeg = true; // Default to veg
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getPrice() {
        return price;
    }

    public String getImage() {
        return image;
    }

    public String getDay() {
        return day;
    }

    public String getMealType() {
        return mealType;
    }

    public boolean isSelected() {
        return isSelected;
    }

    public void setSelected(boolean selected) {
        isSelected = selected;
    }
    
    public boolean isVeg() {
        return isVeg;
    }
    
    public void setVeg(boolean veg) {
        isVeg = veg;
    }
    
    public List<Addondata> getAddondata() {
        return addondata;
    }
    
    public void setAddondata(List<Addondata> addondata) {
        this.addondata = addondata;
    }
    
    public List<AddonItem> getSelectedAddons() {
        return selectedAddons;
    }
    
    public void setSelectedAddons(List<AddonItem> selectedAddons) {
        this.selectedAddons = selectedAddons;
    }
    
    public boolean hasAddons() {
        return addondata != null && !addondata.isEmpty();
    }
}

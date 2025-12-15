package com.cscodetech.eatggy.model;

public class SubscriptionMeal {
    private String id;
    private String name;
    private String description;
    private String price;
    private String image;
    private String day;
    private String mealType;
    private boolean isSelected;

    public SubscriptionMeal(String id, String name, String description, String price, String image, String day, String mealType) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.price = price;
        this.image = image;
        this.day = day;
        this.mealType = mealType;
        this.isSelected = false;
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
}

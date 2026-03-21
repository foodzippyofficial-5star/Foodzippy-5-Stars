package com.cscodetech.foodzippy.model;

public class SubscriptionMenuItem {
    private String id;
    private String name;
    private String description;
    private int price;
    private boolean isVeg;
    private int quantity;
    private String imageUrl;

    public SubscriptionMenuItem(String id, String name, String description, int price, boolean isVeg) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.price = price;
        this.isVeg = isVeg;
        this.quantity = 0;
    }

    public SubscriptionMenuItem(String id, String name, String description, int price, boolean isVeg, String imageUrl) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.price = price;
        this.isVeg = isVeg;
        this.quantity = 0;
        this.imageUrl = imageUrl;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public int getPrice() {
        return price;
    }

    public void setPrice(int price) {
        this.price = price;
    }

    public boolean isVeg() {
        return isVeg;
    }

    public void setVeg(boolean veg) {
        isVeg = veg;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }
}

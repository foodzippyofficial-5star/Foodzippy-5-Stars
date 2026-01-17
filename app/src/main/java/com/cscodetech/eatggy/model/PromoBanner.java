package com.cscodetech.eatggy.model;

public class PromoBanner {
    private int imageResId;
    private String title;
    private String subtitle;
    private String backgroundColor;

    public PromoBanner(int imageResId, String title, String subtitle, String backgroundColor) {
        this.imageResId = imageResId;
        this.title = title;
        this.subtitle = subtitle;
        this.backgroundColor = backgroundColor;
    }

    public int getImageResId() {
        return imageResId;
    }

    public void setImageResId(int imageResId) {
        this.imageResId = imageResId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getSubtitle() {
        return subtitle;
    }

    public void setSubtitle(String subtitle) {
        this.subtitle = subtitle;
    }

    public String getBackgroundColor() {
        return backgroundColor;
    }

    public void setBackgroundColor(String backgroundColor) {
        this.backgroundColor = backgroundColor;
    }
}

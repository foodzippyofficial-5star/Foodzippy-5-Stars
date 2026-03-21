package com.cscodetech.foodzippy.model;

public class RestaurantOffer {
    private String id;
    private String title;
    private String subtitle;
    private String subOffer1;
    private String subOffer2;
    private boolean showUsefulBits;

    public RestaurantOffer(String id, String title, String subtitle, String subOffer1, String subOffer2, boolean showUsefulBits) {
        this.id = id;
        this.title = title;
        this.subtitle = subtitle;
        this.subOffer1 = subOffer1;
        this.subOffer2 = subOffer2;
        this.showUsefulBits = showUsefulBits;
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getSubtitle() {
        return subtitle;
    }

    public String getSubOffer1() {
        return subOffer1;
    }

    public String getSubOffer2() {
        return subOffer2;
    }

    public boolean isShowUsefulBits() {
        return showUsefulBits;
    }
}

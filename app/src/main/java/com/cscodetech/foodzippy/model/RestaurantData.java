package com.cscodetech.foodzippy.model;

import com.google.gson.annotations.SerializedName;
import java.util.List;

/**
 * Restaurant data from HomeData API
 */
public class RestaurantData {
    @SerializedName("rest_id")
    private String restId;
    
    @SerializedName("rest_title")
    private String restTitle;
    
    @SerializedName("rest_img")
    private String restImg;
    
    @SerializedName("rest_rating")
    private String restRating;
    
    @SerializedName("rest_deliverytime")
    private String restDeliverytime;
    
    @SerializedName("rest_costfortwo")
    private String restCostfortwo;
    
    @SerializedName("rest_is_veg")
    private String restIsVeg;
    
    @SerializedName("rest_full_address")
    private String restFullAddress;
    
    @SerializedName("rest_charge")
    private String restCharge;
    
    @SerializedName("rest_is_open")
    private String restIsOpen;
    
    @SerializedName("rest_services")
    private List<String> restServices;
    
    @SerializedName("cou_title")
    private String couTitle;
    
    @SerializedName("cou_subtitle")
    private String couSubtitle;
    
    @SerializedName("rest_dcharge")
    private String restDcharge;
    
    @SerializedName("rest_morder")
    private String restMorder;
    
    @SerializedName("rest_sdesc")
    private String restSdesc;
    
    @SerializedName("rest_distance")
    private String restDistance;
    
    @SerializedName("IS_FAVOURITE")
    private Long isFavourite;
    
    @SerializedName("rest_lats")
    private String restLats;
    
    @SerializedName("rest_longs")
    private String restLongs;

    public String getRestId() { return restId; }
    public void setRestId(String value) { this.restId = value; }

    public String getRestTitle() { return restTitle; }
    public void setRestTitle(String value) { this.restTitle = value; }

    public String getRestImg() { return restImg; }
    public void setRestImg(String value) { this.restImg = value; }

    public String getRestRating() { return restRating; }
    public void setRestRating(String value) { this.restRating = value; }

    public String getRestDeliverytime() { return restDeliverytime; }
    public void setRestDeliverytime(String value) { this.restDeliverytime = value; }

    public String getRestCostfortwo() { return restCostfortwo; }
    public void setRestCostfortwo(String value) { this.restCostfortwo = value; }

    public String getRestIsVeg() { return restIsVeg; }
    public void setRestIsVeg(String value) { this.restIsVeg = value; }

    public String getRestFullAddress() { return restFullAddress; }
    public void setRestFullAddress(String value) { this.restFullAddress = value; }

    public String getRestCharge() { return restCharge; }
    public void setRestCharge(String value) { this.restCharge = value; }

    public String getRestIsOpen() { return restIsOpen; }
    public void setRestIsOpen(String value) { this.restIsOpen = value; }

    public List<String> getRestServices() { return restServices; }
    public void setRestServices(List<String> value) { this.restServices = value; }

    public String getCouTitle() { return couTitle; }
    public void setCouTitle(String value) { this.couTitle = value; }

    public String getCouSubtitle() { return couSubtitle; }
    public void setCouSubtitle(String value) { this.couSubtitle = value; }

    public String getRestDcharge() { return restDcharge; }
    public void setRestDcharge(String value) { this.restDcharge = value; }

    public String getRestMorder() { return restMorder; }
    public void setRestMorder(String value) { this.restMorder = value; }

    public String getRestSdesc() { return restSdesc; }
    public void setRestSdesc(String value) { this.restSdesc = value; }

    public String getRestDistance() { return restDistance; }
    public void setRestDistance(String value) { this.restDistance = value; }

    public Long getIsFavourite() { return isFavourite; }
    public void setIsFavourite(Long value) { this.isFavourite = value; }

    public String getRestLats() { return restLats; }
    public void setRestLats(String value) { this.restLats = value; }

    public String getRestLongs() { return restLongs; }
    public void setRestLongs(String value) { this.restLongs = value; }
}

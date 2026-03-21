package com.cscodetech.foodzippy.model;

import com.google.gson.annotations.SerializedName;
import java.util.ArrayList;
import java.util.List;

public class RestuarantDatum {
    @SerializedName("rest_id")
    private String restID;
    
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
    
    @SerializedName("rest_landmark")
    private String restLandmark;
    
    @SerializedName("rest_mobile")
    private String restMobile;
    
    @SerializedName("rest_lats")
    private String restLats;
    
    @SerializedName("rest_longs")
    private String restLongs;
    
    @SerializedName("rest_charge")
    private String restCharge;
    
    @SerializedName("rest_licence")
    private String restLicence;
    
    @SerializedName("rest_dcharge")
    private String restDcharge;
    
    @SerializedName("rest_morder")
    private String restMorder;
    
    @SerializedName("rest_is_open")
    private String restIsOpen;
    
    @SerializedName("rest_sdesc")
    private String restSdesc;
    
    @SerializedName("rest_distance")
    private String restDistance;
    
    @SerializedName("IS_FAVOURITE")
    private Long isFavourite;
    
    @SerializedName("delivery_types")
    private List<String> deliveryTypes;
    
    @SerializedName("delivery_types_labels")
    private List<DeliveryTypesLabel> deliveryTypesLabels;

    public String getRESTID() { return restID; }
    public void setRESTID(String value) { this.restID = value; }

    public String getRESTTitle() { return restTitle; }
    public void setRESTTitle(String value) { this.restTitle = value; }

    public String getRESTImg() { return restImg; }
    public void setRESTImg(String value) { this.restImg = value; }

    public String getRESTRating() { return restRating; }
    public void setRESTRating(String value) { this.restRating = value; }

    public String getRESTDeliverytime() { return restDeliverytime; }
    public void setRESTDeliverytime(String value) { this.restDeliverytime = value; }

    public String getRESTCostfortwo() { return restCostfortwo; }
    public void setRESTCostfortwo(String value) { this.restCostfortwo = value; }

    public String getRESTIsVeg() { return restIsVeg; }
    public void setRESTIsVeg(String value) { this.restIsVeg = value; }

    public String getRESTFullAddress() { return restFullAddress; }
    public void setRESTFullAddress(String value) { this.restFullAddress = value; }

    public String getRESTLandmark() { return restLandmark; }
    public void setRESTLandmark(String value) { this.restLandmark = value; }

    public String getRESTMobile() { return restMobile; }
    public void setRESTMobile(String value) { this.restMobile = value; }

    public String getRESTLats() { return restLats; }
    public void setRESTLats(String value) { this.restLats = value; }

    public String getRESTLongs() { return restLongs; }
    public void setRESTLongs(String value) { this.restLongs = value; }

    public String getRESTCharge() { return restCharge; }
    public void setRESTCharge(String value) { this.restCharge = value; }

    public String getRESTLicence() { return restLicence; }
    public void setRESTLicence(String value) { this.restLicence = value; }

    public String getRESTDcharge() { return restDcharge; }
    public void setRESTDcharge(String value) { this.restDcharge = value; }

    public String getRESTMorder() { return restMorder; }
    public void setRESTMorder(String value) { this.restMorder = value; }

    public String getRESTIsOpen() { return restIsOpen; }
    public void setRESTIsOpen(String value) { this.restIsOpen = value; }

    public String getRESTSdesc() { return restSdesc; }
    public void setRESTSdesc(String value) { this.restSdesc = value; }

    public String getRESTDistance() { return restDistance; }
    public void setRESTDistance(String value) { this.restDistance = value; }

    public Long getIsFavourite() { return isFavourite; }
    public void setIsFavourite(Long value) { this.isFavourite = value; }
    
    public List<String> getDeliveryTypes() {
        return deliveryTypes != null ? deliveryTypes : new ArrayList<>();
    }
    public void setDeliveryTypes(List<String> value) { this.deliveryTypes = value; }
    
    public List<DeliveryTypesLabel> getDeliveryTypesLabels() {
        return deliveryTypesLabels != null ? deliveryTypesLabels : new ArrayList<>();
    }
    public void setDeliveryTypesLabels(List<DeliveryTypesLabel> value) { this.deliveryTypesLabels = value; }
    
    public static class DeliveryTypesLabel {
        @SerializedName("type")
        private String type;
        
        @SerializedName("label")
        private String label;
        
        @SerializedName("icon")
        private String icon;
        
        public String getType() { return type; }
        public void setType(String value) { this.type = value; }
        
        public String getLabel() { return label; }
        public void setLabel(String value) { this.label = value; }
        
        public String getIcon() { return icon; }
        public void setIcon(String value) { this.icon = value; }
    }
}

package com.cscodetech.foodzippy.model;

import com.google.gson.annotations.SerializedName;

public class OfferPopup {
    @SerializedName("ResponseCode")
    private String responseCode;
    
    @SerializedName("Result")
    private String result;
    
    @SerializedName("ResponseMsg")
    private String responseMsg;
    
    @SerializedName("OfferData")
    private OfferData offerData;

    public String getResponseCode() {
        return responseCode;
    }

    public void setResponseCode(String responseCode) {
        this.responseCode = responseCode;
    }

    public String getResult() {
        return result;
    }

    public void setResult(String result) {
        this.result = result;
    }

    public String getResponseMsg() {
        return responseMsg;
    }

    public void setResponseMsg(String responseMsg) {
        this.responseMsg = responseMsg;
    }

    public OfferData getOfferData() {
        return offerData;
    }

    public void setOfferData(OfferData offerData) {
        this.offerData = offerData;
    }

    public static class OfferData {
        @SerializedName("offer_id")
        private String offerId;
        
        @SerializedName("banner_title")
        private String bannerTitle;
        
        @SerializedName("banner_type")
        private String bannerType;
        
        @SerializedName("offer_text")
        private String offerText;
        
        @SerializedName("banner_img")
        private String bannerImg;
        
        @SerializedName("restaurant_id")
        private String restaurantId;
        
        @SerializedName("restaurant_name")
        private String restaurantName;
        
        @SerializedName("restaurant_image")
        private String restaurantImage;

        public String getOfferId() {
            return offerId;
        }

        public void setOfferId(String offerId) {
            this.offerId = offerId;
        }

        public String getBannerTitle() {
            return bannerTitle;
        }

        public void setBannerTitle(String bannerTitle) {
            this.bannerTitle = bannerTitle;
        }

        public String getBannerType() {
            return bannerType;
        }

        public void setBannerType(String bannerType) {
            this.bannerType = bannerType;
        }

        public String getOfferText() {
            return offerText;
        }

        public void setOfferText(String offerText) {
            this.offerText = offerText;
        }

        public String getBannerImg() {
            return bannerImg;
        }

        public void setBannerImg(String bannerImg) {
            this.bannerImg = bannerImg;
        }

        public String getRestaurantId() {
            return restaurantId;
        }

        public void setRestaurantId(String restaurantId) {
            this.restaurantId = restaurantId;
        }

        public String getRestaurantName() {
            return restaurantName;
        }

        public void setRestaurantName(String restaurantName) {
            this.restaurantName = restaurantName;
        }

        public String getRestaurantImage() {
            return restaurantImage;
        }

        public void setRestaurantImage(String restaurantImage) {
            this.restaurantImage = restaurantImage;
        }
    }
}

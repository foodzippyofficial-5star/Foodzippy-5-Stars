package com.cscodetech.foodzippy.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class CashbackBannerResponse {

    @SerializedName("ResponseCode")
    private String responseCode;

    @SerializedName("Result")
    private String result;

    @SerializedName("ResponseMsg")
    private String responseMsg;

    @SerializedName("TotalBanners")
    private int totalBanners;

    @SerializedName("Banners")
    private List<CashbackBannerItem> banners;

    @SerializedName("Status")
    private String status;

    public String getResponseCode() {
        return responseCode;
    }

    public String getResult() {
        return result;
    }

    public String getResponseMsg() {
        return responseMsg;
    }

    public int getTotalBanners() {
        return totalBanners;
    }

    public List<CashbackBannerItem> getBanners() {
        return banners;
    }

    public String getStatus() {
        return status;
    }

    public static class CashbackBannerItem {
        @SerializedName("id")
        private int id;

        @SerializedName("banner_name")
        private String bannerName;

        @SerializedName("banner_img")
        private String bannerImg;

        @SerializedName("cashback_type")
        private String cashbackType;

        @SerializedName("status")
        private int status;

        public int getId() {
            return id;
        }

        public String getBannerName() {
            return bannerName;
        }

        public String getBannerImg() {
            return bannerImg;
        }

        public String getCashbackType() {
            return cashbackType;
        }

        public int getStatus() {
            return status;
        }
    }
}

package com.cscodetech.foodzippy.model;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class AdsBannerResponse {

    @SerializedName("ResponseCode")
    private String responseCode;

    @SerializedName("Result")
    private String result;

    @SerializedName("AdsBannerData")
    private List<AdsBannerItem> adsBannerData;

    public String getResponseCode() { return responseCode; }
    public String getResult() { return result; }
    public List<AdsBannerItem> getAdsBannerData() { return adsBannerData; }

    public static class AdsBannerItem {
        @SerializedName("id")
        private int id;

        @SerializedName("title")
        private String title;

        @SerializedName("banner_img")
        private String bannerImg;

        @SerializedName("banner_type")
        private String bannerType;

        @SerializedName("is_zippy_cafe")
        private int isZippyCafe;

        @SerializedName("status")
        private int status;

        public int getId() { return id; }
        public String getTitle() { return title; }
        public String getBannerImg() { return bannerImg; }
        public String getBannerType() { return bannerType; }
        public int getIsZippyCafe() { return isZippyCafe; }
        public int getStatus() { return status; }
    }
}

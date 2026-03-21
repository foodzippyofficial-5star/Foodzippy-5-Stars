package com.cscodetech.foodzippy.model;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class HomeBannerResponse {
    @SerializedName("ResponseCode")
    private String responseCode;
    
    @SerializedName("Result")
    private String result;
    
    @SerializedName("ResponseMsg")
    private String responseMsg;
    
    @SerializedName("total_banners")
    private Long totalBanners;
    
    @SerializedName("BannerData")
    private List<HomeBannerItem> bannerData;

    public String getResponseCode() { return responseCode; }
    public void setResponseCode(String value) { this.responseCode = value; }

    public String getResult() { return result; }
    public void setResult(String value) { this.result = value; }

    public String getResponseMsg() { return responseMsg; }
    public void setResponseMsg(String value) { this.responseMsg = value; }

    public Long getTotalBanners() { return totalBanners; }
    public void setTotalBanners(Long value) { this.totalBanners = value; }

    public List<HomeBannerItem> getBannerData() { return bannerData; }
    public void setBannerData(List<HomeBannerItem> value) { this.bannerData = value; }
}

package com.cscodetech.foodzippy.model;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class BannerModel {
    @SerializedName("ResponseCode")
    private String responseCode;
    
    @SerializedName("Result")
    private String result;
    
    @SerializedName("ResponseMsg")
    private String responseMsg;
    
    @SerializedName("filter_applied")
    private String filterApplied;
    
    @SerializedName("service_type")
    private String serviceType;
    
    @SerializedName("total_banners")
    private Long totalBanners;
    
    @SerializedName("ServicesBannerData")
    private List<ServicesBannerDatum> servicesBannerData;

    public String getResponseCode() { return responseCode; }
    public void setResponseCode(String value) { this.responseCode = value; }

    public String getResult() { return result; }
    public void setResult(String value) { this.result = value; }

    public String getResponseMsg() { return responseMsg; }
    public void setResponseMsg(String value) { this.responseMsg = value; }

    public String getFilterApplied() { return filterApplied; }
    public void setFilterApplied(String value) { this.filterApplied = value; }

    public String getServiceType() { return serviceType; }
    public void setServiceType(String value) { this.serviceType = value; }

    public Long getTotalBanners() { return totalBanners; }
    public void setTotalBanners(Long value) { this.totalBanners = value; }

    public List<ServicesBannerDatum> getServicesBannerData() { return servicesBannerData; }
    public void setServicesBannerData(List<ServicesBannerDatum> value) { this.servicesBannerData = value; }
}

package com.cscodetech.foodzippy.model;

import com.google.gson.annotations.SerializedName;
import java.util.List;

/**
 * Response model for e_home_data.php API
 * Used for Food Delivery, Take-Away, Dine-In, Drive-Thru, and Subscription screens
 */
public class HomeDataResponse {
    @SerializedName("ResponseCode")
    private String responseCode;
    
    @SerializedName("Result")
    private String result;
    
    @SerializedName("ResponseMsg")
    private String responseMsg;
    
    @SerializedName("HomeData")
    private HomeDataContent homeData;

    public String getResponseCode() { return responseCode; }
    public void setResponseCode(String value) { this.responseCode = value; }

    public String getResult() { return result; }
    public void setResult(String value) { this.result = value; }

    public String getResponseMsg() { return responseMsg; }
    public void setResponseMsg(String value) { this.responseMsg = value; }

    public HomeDataContent getHomeData() { return homeData; }
    public void setHomeData(HomeDataContent value) { this.homeData = value; }
}

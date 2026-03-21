package com.cscodetech.foodzippy.model;

import com.google.gson.annotations.SerializedName;

public class RestaurentDetailModel {
    @SerializedName("ResponseCode")
    private String responseCode;
    
    @SerializedName("Result")
    private String result;
    
    @SerializedName("ResponseMsg")
    private String responseMsg;
    
    @SerializedName("RestData")
    private RESTData restData;

    public String getResponseCode() { return responseCode; }
    public void setResponseCode(String value) { this.responseCode = value; }

    public String getResult() { return result; }
    public void setResult(String value) { this.result = value; }

    public String getResponseMsg() { return responseMsg; }
    public void setResponseMsg(String value) { this.responseMsg = value; }

    public RESTData getRESTData() { return restData; }
    public void setRESTData(RESTData value) { this.restData = value; }
}

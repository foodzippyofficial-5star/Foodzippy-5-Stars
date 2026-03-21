package com.cscodetech.foodzippy.model;

import com.google.gson.annotations.SerializedName;

public class ProfileModel {

    @SerializedName("ResponseCode")
    private String responseCode;

    @SerializedName("Result")
    private String result;

    @SerializedName("ResponseMsg")
    private String responseMsg;

    @SerializedName("UserDetails")
    private UserDetails userDetails;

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

    public UserDetails getUserDetails() {
        return userDetails;
    }

    public void setUserDetails(UserDetails userDetails) {
        this.userDetails = userDetails;
    }

    public boolean isSuccess() {
        return "1".equals(responseCode);
    }
}

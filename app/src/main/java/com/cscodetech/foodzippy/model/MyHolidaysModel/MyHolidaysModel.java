package com.cscodetech.foodzippy.model.MyHolidaysModel;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class MyHolidaysModel {
    @SerializedName("ResponseCode")
    private String responseCode;
    
    @SerializedName("Result")
    private String result;
    
    @SerializedName("ResponseMsg")
    private String responseMsg;
    
    @SerializedName("user_info")
    private UserInfo userInfo;
    
    @SerializedName("statistics")
    private Statistics statistics;
    
    @SerializedName("total_requests")
    private Long totalRequests;
    
    @SerializedName("holiday_requests")
    private List<HolidayRequest> holidayRequests;

    public String getResponseCode() { return responseCode; }
    public void setResponseCode(String value) { this.responseCode = value; }

    public String getResult() { return result; }
    public void setResult(String value) { this.result = value; }

    public String getResponseMsg() { return responseMsg; }
    public void setResponseMsg(String value) { this.responseMsg = value; }

    public UserInfo getUserInfo() { return userInfo; }
    public void setUserInfo(UserInfo value) { this.userInfo = value; }

    public Statistics getStatistics() { return statistics; }
    public void setStatistics(Statistics value) { this.statistics = value; }

    public Long getTotalRequests() { return totalRequests; }
    public void setTotalRequests(Long value) { this.totalRequests = value; }

    public List<HolidayRequest> getHolidayRequests() { return holidayRequests; }
    public void setHolidayRequests(List<HolidayRequest> value) { this.holidayRequests = value; }
}

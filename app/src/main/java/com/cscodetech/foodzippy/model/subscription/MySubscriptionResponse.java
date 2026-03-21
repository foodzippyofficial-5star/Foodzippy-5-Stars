package com.cscodetech.foodzippy.model.subscription;

import com.google.gson.annotations.SerializedName;
import java.io.Serializable;
import java.util.List;

public class MySubscriptionResponse implements Serializable {
    
    @SerializedName("ResponseCode")
    private String responseCode;
    
    @SerializedName("Result")
    private String result;
    
    @SerializedName("ResponseMsg")
    private String responseMsg;
    
    @SerializedName("has_active_subscription")
    private boolean hasActiveSubscription;
    
    @SerializedName("user_info")
    private UserInfo userInfo;
    
    @SerializedName("total_active_orders")
    private int totalActiveOrders;
    
    @SerializedName("active_orders")
    private List<ActiveSubscription> activeOrders;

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

    public boolean isHasActiveSubscription() {
        return hasActiveSubscription;
    }

    public void setHasActiveSubscription(boolean hasActiveSubscription) {
        this.hasActiveSubscription = hasActiveSubscription;
    }

    public UserInfo getUserInfo() {
        return userInfo;
    }

    public void setUserInfo(UserInfo userInfo) {
        this.userInfo = userInfo;
    }

    public int getTotalActiveOrders() {
        return totalActiveOrders;
    }

    public void setTotalActiveOrders(int totalActiveOrders) {
        this.totalActiveOrders = totalActiveOrders;
    }

    public List<ActiveSubscription> getActiveOrders() {
        return activeOrders;
    }

    public void setActiveOrders(List<ActiveSubscription> activeOrders) {
        this.activeOrders = activeOrders;
    }

    // Inner class for UserInfo
    public static class UserInfo implements Serializable {
        @SerializedName("id")
        private String id;
        
        @SerializedName("name")
        private String name;
        
        @SerializedName("mobile")
        private String mobile;

        public String getId() {
            return id;
        }

        public void setId(String id) {
            this.id = id;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getMobile() {
            return mobile;
        }

        public void setMobile(String mobile) {
            this.mobile = mobile;
        }
    }
}

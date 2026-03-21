package com.cscodetech.foodzippy.model.subscription;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class SubscriptionPlansResponse {
    
    @SerializedName("ResponseCode")
    private String responseCode;
    
    @SerializedName("Result")
    private String result;
    
    @SerializedName("ResponseMsg")
    private String responseMsg;
    
    @SerializedName("subscription_plans")
    private List<SubscriptionPlan> subscriptionPlans;

    public String getResponseCode() { return responseCode; }
    public void setResponseCode(String value) { this.responseCode = value; }

    public String getResult() { return result; }
    public void setResult(String value) { this.result = value; }

    public String getResponseMsg() { return responseMsg; }
    public void setResponseMsg(String value) { this.responseMsg = value; }

    public List<SubscriptionPlan> getSubscriptionPlans() { return subscriptionPlans; }
    public void setSubscriptionPlans(List<SubscriptionPlan> value) { this.subscriptionPlans = value; }
}

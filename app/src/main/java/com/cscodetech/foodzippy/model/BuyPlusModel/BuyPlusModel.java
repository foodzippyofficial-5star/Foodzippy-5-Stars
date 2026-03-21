package com.cscodetech.foodzippy.model.BuyPlusModel;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class BuyPlusModel {
    @SerializedName("ResponseCode")
    private String responseCode;
    
    @SerializedName("Result")
    private String result;
    
    @SerializedName("ResponseMsg")
    private String responseMsg;
    
    @SerializedName("total_plans")
    private Long totalPlans;
    
    @SerializedName("membership_plans")
    private List<MembershipPlan> membershipPlans;

    public String getResponseCode() { return responseCode; }
    public void setResponseCode(String value) { this.responseCode = value; }

    public String getResult() { return result; }
    public void setResult(String value) { this.result = value; }

    public String getResponseMsg() { return responseMsg; }
    public void setResponseMsg(String value) { this.responseMsg = value; }

    public Long getTotalPlans() { return totalPlans; }
    public void setTotalPlans(Long value) { this.totalPlans = value; }

    public List<MembershipPlan> getMembershipPlans() { return membershipPlans; }
    public void setMembershipPlans(List<MembershipPlan> value) { this.membershipPlans = value; }
}

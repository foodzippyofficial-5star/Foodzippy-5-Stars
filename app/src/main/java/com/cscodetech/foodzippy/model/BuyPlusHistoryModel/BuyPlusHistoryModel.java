package com.cscodetech.foodzippy.model.BuyPlusHistoryModel;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class BuyPlusHistoryModel {
    @SerializedName("ResponseCode")
    private String responseCode;
    
    @SerializedName("Result")
    private String result;
    
    @SerializedName("ResponseMsg")
    private String responseMsg;
    
    @SerializedName("total_memberships")
    private Long totalMemberships;
    
    @SerializedName("membership_history")
    private List<MembershipHistory> membershipHistory;

    public String getResponseCode() { return responseCode; }
    public void setResponseCode(String value) { this.responseCode = value; }

    public String getResult() { return result; }
    public void setResult(String value) { this.result = value; }

    public String getResponseMsg() { return responseMsg; }
    public void setResponseMsg(String value) { this.responseMsg = value; }

    public Long getTotalMemberships() { return totalMemberships; }
    public void setTotalMemberships(Long value) { this.totalMemberships = value; }

    public List<MembershipHistory> getMembershipHistory() { return membershipHistory; }
    public void setMembershipHistory(List<MembershipHistory> value) { this.membershipHistory = value; }
}

package com.cscodetech.foodzippy.model.UserBuyPlus;

import com.google.gson.annotations.SerializedName;

public class UserBuyPlusModel {
    @SerializedName("ResponseCode")
    private String responseCode;
    
    @SerializedName("Result")
    private String result;
    
    @SerializedName("ResponseMsg")
    private String responseMsg;
    
    @SerializedName("has_membership")
    private Boolean hasMembership;
    
    @SerializedName("membership_details")
    private MembershipDetails membershipDetails;

    public String getResponseCode() { return responseCode; }
    public void setResponseCode(String value) { this.responseCode = value; }

    public String getResult() { return result; }
    public void setResult(String value) { this.result = value; }

    public String getResponseMsg() { return responseMsg; }
    public void setResponseMsg(String value) { this.responseMsg = value; }

    public Boolean getHasMembership() { return hasMembership; }
    public void setHasMembership(Boolean value) { this.hasMembership = value; }

    public MembershipDetails getMembershipDetails() { return membershipDetails; }
    public void setMembershipDetails(MembershipDetails value) { this.membershipDetails = value; }
}

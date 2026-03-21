package com.cscodetech.foodzippy.model;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class HomeOfferResponse {
    @SerializedName("ResponseCode")
    private String responseCode;

    @SerializedName("Result")
    private String result;

    @SerializedName("ResponseMsg")
    private String responseMsg;

    @SerializedName("TotalOffers")
    private int totalOffers;

    @SerializedName("Offers")
    private List<HomeOffer> offers;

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

    public int getTotalOffers() {
        return totalOffers;
    }

    public void setTotalOffers(int totalOffers) {
        this.totalOffers = totalOffers;
    }

    public List<HomeOffer> getOffers() {
        return offers;
    }

    public void setOffers(List<HomeOffer> offers) {
        this.offers = offers;
    }
}

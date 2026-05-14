package com.cscodetech.foodzippy.model;

import com.google.gson.annotations.Expose;
import com.google.gson.annotations.SerializedName;

import java.util.List;

public class Cart {
    @SerializedName("ResponseCode")
    @Expose
    private String responseCode;
    @SerializedName("Result")
    @Expose
    private String result;
    @SerializedName("ResponseMsg")
    @Expose
    private String responseMsg;
    @SerializedName("restuarant_data")
    @Expose
    private List<RestuarantDataItem> restuarantData = null;

    @SerializedName("paymentdata")
    private List<PaymentItem> paymentItems;

    @SerializedName("surcharge")
    private List<Surcharge> surcharge;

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

    public List<RestuarantDataItem> getRestuarantData() {
        return restuarantData;
    }

    public void setRestuarantData(List<RestuarantDataItem> restuarantData) {
        this.restuarantData = restuarantData;
    }

    public List<PaymentItem> getPaymentItems() {
        return paymentItems;
    }

    public void setPaymentItems(List<PaymentItem> paymentItems) {
        this.paymentItems = paymentItems;
    }

    public List<Surcharge> getSurcharge() {
        return surcharge;
    }

    public void setSurcharge(List<Surcharge> surcharge) {
        this.surcharge = surcharge;
    }
}

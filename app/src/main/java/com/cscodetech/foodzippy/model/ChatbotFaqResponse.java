package com.cscodetech.foodzippy.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class ChatbotFaqResponse {

    @SerializedName("ResponseCode")
    private String responseCode;

    @SerializedName("Result")
    private String result;

    @SerializedName("ResponseMsg")
    private String responseMsg;

    @SerializedName("faqs")
    private List<FaqDataItem> faqs;

    public String getResponseCode() {
        return responseCode;
    }

    public String getResult() {
        return result;
    }

    public String getResponseMsg() {
        return responseMsg;
    }

    public List<FaqDataItem> getFaqs() {
        return faqs;
    }
}

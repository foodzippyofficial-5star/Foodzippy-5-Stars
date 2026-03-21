package com.cscodetech.foodzippy.model;

import com.google.gson.annotations.SerializedName;

/**
 * Main data info from HomeData API
 */
public class MainDataInfo {
    @SerializedName("id")
    private String id;
    
    @SerializedName("webname")
    private String webname;
    
    @SerializedName("weblogo")
    private String weblogo;
    
    @SerializedName("timezone")
    private String timezone;
    
    @SerializedName("currency")
    private String currency;
    
    @SerializedName("wname")
    private String wname;
    
    @SerializedName("pstore")
    private String pstore;
    
    @SerializedName("pdboy")
    private String pdboy;
    
    @SerializedName("one_key")
    private String oneKey;
    
    @SerializedName("one_hash")
    private String oneHash;
    
    @SerializedName("d_key")
    private String dKey;
    
    @SerializedName("d_hash")
    private String dHash;
    
    @SerializedName("scredit")
    private String scredit;
    
    @SerializedName("rcredit")
    private String rcredit;
    
    @SerializedName("is_dmode")
    private String isDmode;
    
    @SerializedName("is_tax")
    private String isTax;
    
    @SerializedName("s_note")
    private String sNote;
    
    @SerializedName("note")
    private String note;
    
    @SerializedName("tax")
    private String tax;
    
    @SerializedName("is_tip")
    private String isTip;
    
    @SerializedName("tip")
    private String tip;

    public String getId() { return id; }
    public void setId(String value) { this.id = value; }

    public String getWebname() { return webname; }
    public void setWebname(String value) { this.webname = value; }

    public String getWeblogo() { return weblogo; }
    public void setWeblogo(String value) { this.weblogo = value; }

    public String getTimezone() { return timezone; }
    public void setTimezone(String value) { this.timezone = value; }

    public String getCurrency() { return currency; }
    public void setCurrency(String value) { this.currency = value; }

    public String getWname() { return wname; }
    public void setWname(String value) { this.wname = value; }

    public String getPstore() { return pstore; }
    public void setPstore(String value) { this.pstore = value; }

    public String getPdboy() { return pdboy; }
    public void setPdboy(String value) { this.pdboy = value; }

    public String getOneKey() { return oneKey; }
    public void setOneKey(String value) { this.oneKey = value; }

    public String getOneHash() { return oneHash; }
    public void setOneHash(String value) { this.oneHash = value; }

    public String getDKey() { return dKey; }
    public void setDKey(String value) { this.dKey = value; }

    public String getDHash() { return dHash; }
    public void setDHash(String value) { this.dHash = value; }

    public String getScredit() { return scredit; }
    public void setScredit(String value) { this.scredit = value; }

    public String getRcredit() { return rcredit; }
    public void setRcredit(String value) { this.rcredit = value; }

    public String getIsDmode() { return isDmode; }
    public void setIsDmode(String value) { this.isDmode = value; }

    public String getIsTax() { return isTax; }
    public void setIsTax(String value) { this.isTax = value; }

    public String getSNote() { return sNote; }
    public void setSNote(String value) { this.sNote = value; }

    public String getNote() { return note; }
    public void setNote(String value) { this.note = value; }

    public String getTax() { return tax; }
    public void setTax(String value) { this.tax = value; }

    public String getIsTip() { return isTip; }
    public void setIsTip(String value) { this.isTip = value; }

    public String getTip() { return tip; }
    public void setTip(String value) { this.tip = value; }
}

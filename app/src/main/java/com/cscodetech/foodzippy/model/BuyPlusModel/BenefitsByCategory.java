package com.cscodetech.foodzippy.model.BuyPlusModel;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class BenefitsByCategory {
    @SerializedName("category")
    private String category;
    
    @SerializedName("benefits")
    private List<Benefit> benefits;

    public String getCategory() { return category; }
    public void setCategory(String value) { this.category = value; }

    public List<Benefit> getBenefits() { return benefits; }
    public void setBenefits(List<Benefit> value) { this.benefits = value; }
}

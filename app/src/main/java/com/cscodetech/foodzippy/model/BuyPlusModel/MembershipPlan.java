package com.cscodetech.foodzippy.model.BuyPlusModel;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class MembershipPlan {
    @SerializedName("id")
    private Long id;
    
    @SerializedName("plan_name")
    private String planName;
    
    @SerializedName("plan_subtitle")
    private String planSubtitle;
    
    @SerializedName("duration_months")
    private Long durationMonths;
    
    @SerializedName("original_price")
    private Long originalPrice;
    
    @SerializedName("offer_price")
    private Long offerPrice;
    
    @SerializedName("savings")
    private Long savings;
    
    @SerializedName("free_delivery")
    private Boolean freeDelivery;
    
    @SerializedName("min_order_amount")
    private Long minOrderAmount;
    
    @SerializedName("discount_percentage")
    private Long discountPercentage;
    
    @SerializedName("max_discount")
    private Long maxDiscount;
    
    @SerializedName("no_surge_fee")
    private Boolean noSurgeFee;
    
    @SerializedName("prebook_offer")
    private PrebookOffer prebookOffer;
    
    @SerializedName("has_coupon")
    private Boolean hasCoupon;
    
    @SerializedName("coupon_text")
    private String couponText;
    
    @SerializedName("color_start")
    private String colorStart;
    
    @SerializedName("color_end")
    private String colorEnd;
    
    @SerializedName("icon")
    private Object icon;
    
    @SerializedName("benefits_by_category")
    private List<BenefitsByCategory> benefitsByCategory;

    public Long getID() { return id; }
    public void setID(Long value) { this.id = value; }

    public String getPlanName() { return planName; }
    public void setPlanName(String value) { this.planName = value; }

    public String getPlanSubtitle() { return planSubtitle; }
    public void setPlanSubtitle(String value) { this.planSubtitle = value; }

    public Long getDurationMonths() { return durationMonths; }
    public void setDurationMonths(Long value) { this.durationMonths = value; }

    public Long getOriginalPrice() { return originalPrice; }
    public void setOriginalPrice(Long value) { this.originalPrice = value; }

    public Long getOfferPrice() { return offerPrice; }
    public void setOfferPrice(Long value) { this.offerPrice = value; }

    public Long getSavings() { return savings; }
    public void setSavings(Long value) { this.savings = value; }

    public Boolean getFreeDelivery() { return freeDelivery; }
    public void setFreeDelivery(Boolean value) { this.freeDelivery = value; }

    public Long getMinOrderAmount() { return minOrderAmount; }
    public void setMinOrderAmount(Long value) { this.minOrderAmount = value; }

    public Long getDiscountPercentage() { return discountPercentage; }
    public void setDiscountPercentage(Long value) { this.discountPercentage = value; }

    public Long getMaxDiscount() { return maxDiscount; }
    public void setMaxDiscount(Long value) { this.maxDiscount = value; }

    public Boolean getNoSurgeFee() { return noSurgeFee; }
    public void setNoSurgeFee(Boolean value) { this.noSurgeFee = value; }

    public PrebookOffer getPrebookOffer() { return prebookOffer; }
    public void setPrebookOffer(PrebookOffer value) { this.prebookOffer = value; }

    public Boolean getHasCoupon() { return hasCoupon; }
    public void setHasCoupon(Boolean value) { this.hasCoupon = value; }

    public String getCouponText() { return couponText; }
    public void setCouponText(String value) { this.couponText = value; }

    public String getColorStart() { return colorStart; }
    public void setColorStart(String value) { this.colorStart = value; }

    public String getColorEnd() { return colorEnd; }
    public void setColorEnd(String value) { this.colorEnd = value; }

    public Object getIcon() { return icon; }
    public void setIcon(Object value) { this.icon = value; }

    public List<BenefitsByCategory> getBenefitsByCategory() { return benefitsByCategory; }
    public void setBenefitsByCategory(List<BenefitsByCategory> value) { this.benefitsByCategory = value; }
}

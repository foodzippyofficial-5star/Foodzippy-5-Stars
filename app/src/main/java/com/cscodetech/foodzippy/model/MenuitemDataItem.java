package com.cscodetech.foodzippy.model;

import com.google.gson.annotations.Expose;
import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.List;

public class MenuitemDataItem{

	@SerializedName("item_img")
	private String itemImg;

	@SerializedName("price")
	private Object price;  // Object handles both JSON string "200" and JSON number 200

	@SerializedName("original_price")
	private String originalPrice;

	@SerializedName("offer_percentage")
	private int offerPercentage;

	@SerializedName("offer_percentage_text")
	private String offerPercentageText;

	@SerializedName("discount_amount")
	private String discountAmount;

	@SerializedName("final_price")
	private String finalPrice;

	@SerializedName("is_customize")
	private int isCustomize;

	@SerializedName("required_step")
	private int requiredStep;

	@SerializedName("cdesc")
	private String cdesc;

	@SerializedName("is_quantity")
	private String isQuantity;

	@SerializedName("id")
	private String id;

	@SerializedName("title")
	private String title;

	@SerializedName("is_veg")
	private int isVeg;

	@SerializedName("is_subscription")
	private String isSubscription;

	@SerializedName("addondata")
	@Expose
	private List<Addondata> addondata = null;

	private String addonID;
	private String addonTitel;
	private String addonPrice;
	private int qty;
	private String rid;
	private String rtitel;
	private String rlocation;
	private String rimage;

	public String getItemImg(){
		return itemImg;
	}

	public double getPrice(){
		if (price == null) return 0;
		try {
			return Double.parseDouble(price.toString().trim().replaceAll("[^0-9.]", ""));
		} catch (Exception e) {
			return 0;
		}
	}

	/**
	 * Returns the effective cart price: finalPrice if a valid discount exists, otherwise the base price.
	 */
	public double getEffectivePrice() {
		try {
			double fp = Double.parseDouble(finalPrice);
			double compareTo = getPrice();
			if (originalPrice != null && !originalPrice.trim().isEmpty()) {
				compareTo = Double.parseDouble(originalPrice.trim());
			}
			if (fp > 0 && fp < compareTo) {
				return fp;
			}
		} catch (Exception ignored) {}
		return getPrice();
	}

	public String getOriginalPrice() {
		return originalPrice;
	}

	public int getOfferPercentage() {
		return offerPercentage;
	}

	public String getOfferPercentageText() {
		return offerPercentageText;
	}

	public String getDiscountAmount() {
		return discountAmount;
	}

	public String getFinalPrice() {
		return finalPrice;
	}

	public int getIsCustomize(){
		return isCustomize;
	}

	public String getCdesc(){
		return cdesc;
	}

	public String getIsQuantity(){
		return isQuantity;
	}

	public String getId(){
		return id;
	}

	public String getTitle(){
		return title;
	}

	public int getIsVeg(){
		return isVeg;
	}

	public List<Addondata> getAddondata() {
		return addondata != null ? addondata : new ArrayList<>();
	}

	public void setItemImg(String itemImg) {
		this.itemImg = itemImg;
	}

	public void setPrice(double price) {
		this.price = price;
	}

	public void setOriginalPrice(String originalPrice) {
		this.originalPrice = originalPrice;
	}

	public void setOfferPercentage(int offerPercentage) {
		this.offerPercentage = offerPercentage;
	}

	public void setOfferPercentageText(String offerPercentageText) {
		this.offerPercentageText = offerPercentageText;
	}

	public void setDiscountAmount(String discountAmount) {
		this.discountAmount = discountAmount;
	}

	public void setFinalPrice(String finalPrice) {
		this.finalPrice = finalPrice;
	}

	public void setIsCustomize(int isCustomize) {
		this.isCustomize = isCustomize;
	}

	public void setCdesc(String cdesc) {
		this.cdesc = cdesc;
	}

	public void setIsQuantity(String isQuantity) {
		this.isQuantity = isQuantity;
	}

	public void setId(String id) {
		this.id = id;
	}

	public void setTitle(String title) {
		this.title = title;
	}

	public void setIsVeg(int isVeg) {
		this.isVeg = isVeg;
	}

	public String getIsSubscription() {
		return isSubscription;
	}

	public void setIsSubscription(String isSubscription) {
		this.isSubscription = isSubscription;
	}

	public void setAddondata(List<Addondata> addondata) {
		this.addondata = addondata;
	}

	public String getAddonID() {
		return addonID;
	}

	public void setAddonID(String addonID) {
		this.addonID = addonID;
	}

	public String getAddonTitel() {
		return addonTitel;
	}

	public void setAddonTitel(String addonTitel) {
		this.addonTitel = addonTitel;
	}

	public String getAddonPrice() {
		return addonPrice;
	}

	public void setAddonPrice(String addonPrice) {
		this.addonPrice = addonPrice;
	}

	public int getQty() {
		return qty;
	}

	public void setQty(int qty) {
		this.qty = qty;
	}

	public String getRid() {
		return rid;
	}

	public void setRid(String rid) {
		this.rid = rid;
	}

	public String getRtitel() {
		return rtitel;
	}

	public void setRtitel(String rtitel) {
		this.rtitel = rtitel;
	}

	public String getRlocation() {
		return rlocation;
	}

	public void setRlocation(String rlocation) {
		this.rlocation = rlocation;
	}

	public String getRimage() {
		return rimage;
	}

	public void setRimage(String rimage) {
		this.rimage = rimage;
	}

	public int getRequiredStep() {
		return requiredStep;
	}

	public void setRequiredStep(int requiredStep) {
		this.requiredStep = requiredStep;
	}
}
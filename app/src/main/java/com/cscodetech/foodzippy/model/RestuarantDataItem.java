package com.cscodetech.foodzippy.model;

import android.text.TextUtils;
import com.google.gson.annotations.SerializedName;
import java.util.ArrayList;
import java.util.List;

public class RestuarantDataItem{

	@SerializedName("rest_charge")
	private String restCharge;

	@SerializedName("rest_dcharge")
	private String restDcharge;

	@SerializedName("rest_costfortwo")
	private String restCostfortwo;

	@SerializedName("rest_distance")
	private String restDistance;

	@SerializedName("rest_id")
	private String restId;

	@SerializedName("rest_img")
	private String restImg;

	@SerializedName("rest_logo")
	private String restLogo;

	@SerializedName("rest_img1")
	private String restImg1;

	@SerializedName("rest_img2")
	private String restImg2;

	@SerializedName("rest_img3")
	private String restImg3;

	@SerializedName("rest_title")
	private String restTitle;

	@SerializedName("rest_rating")
	private String restRating;

	@SerializedName("rest_morder")
	private String restMorder;

	@SerializedName("rest_sdesc")
	private String restSdesc;

	@SerializedName("rest_deliverytime")
	private String restDeliverytime;

	@SerializedName("rest_is_veg")
	private int restIsVeg;

	@SerializedName("rest_full_address")
	private String restFullAddress;

	@SerializedName("cou_title")
	private String couTitle;

	@SerializedName("cou_subtitle")
	private String couSubtitle;

	@SerializedName("rest_landmark")
	private String restLandmark;

	@SerializedName("IS_FAVOURITE")
	private int isfavourite;

	@SerializedName("rest_licence")
	private String restLicence;

	@SerializedName("rest_is_open")
	private int restIsopen;

	@SerializedName("rest_is_deliver")
	private int restIsDeliver;

	@SerializedName("rest_mobile")
	private String mobile;

	@SerializedName("rest_lats")
	private String restLats;

	@SerializedName("rest_longs")
	private String restLongs;

	@SerializedName("is_preorder")
	private int isPreorder;

	@SerializedName("open_time")
	private String openTime;

	@SerializedName("close_time")
	private String closeTime;

	@SerializedName("delivery_types")
	private List<String> deliveryTypes;

	@SerializedName("delivery_types_labels")
	private List<DeliveryTypesLabel> deliveryTypesLabels;

	// Inner class for DeliveryTypesLabel
	public static class DeliveryTypesLabel {
		@SerializedName("type")
		private String type;
		
		@SerializedName("label")
		private String label;
		
		@SerializedName("icon")
		private String icon;

		public String getType() { return type; }
		public void setType(String type) { this.type = type; }

		public String getLabel() { return label; }
		public void setLabel(String label) { this.label = label; }

		public String getIcon() { return icon; }
		public void setIcon(String icon) { this.icon = icon; }
	}

	public String getRestCharge(){
		return restCharge;
	}

	public String getRestDcharge(){
		return restDcharge;
	}

	public String getRestCostfortwo(){
		return restCostfortwo;
	}

	public String getRestDistance(){
		return restDistance;
	}

	public String getRestId(){
		return restId;
	}

	public String getRestImg(){
		return restImg;
	}

	public String getRestLogo(){
		return restLogo;
	}

	public String getRestImg1() {
		return restImg1;
	}

	public String getRestImg2() {
		return restImg2;
	}

	public String getRestImg3() {
		return restImg3;
	}

	public void setRestLogo(String restLogo){
		this.restLogo = restLogo;
	}

	public String getRestTitle(){
		return restTitle;
	}

	public String getRestRating(){
		return restRating;
	}

	public String getRestMorder(){
		return restMorder;
	}

	public String getRestSdesc(){
		return restSdesc;
	}

	public String getRestDeliverytime(){
		return restDeliverytime;
	}

	public int getRestIsVeg(){
		return restIsVeg;
	}

	public String getRestFullAddress(){
		return restFullAddress;
	}

	public String getCouTitle() {
		return couTitle;
	}

	public void setCouTitle(String couTitle) {
		this.couTitle = couTitle;
	}

	public String getCouSubtitle() {
		return couSubtitle;
	}

	public void setCouSubtitle(String couSubtitle) {
		this.couSubtitle = couSubtitle;
	}

	public String getRestLandmark() {
		return restLandmark;
	}

	public void setRestLandmark(String restLandmark) {
		this.restLandmark = restLandmark;
	}

	public String getRestLicence() {
		return restLicence;
	}

	public void setRestLicence(String restLicence) {
		this.restLicence = restLicence;
	}

	public int getIsfavourite() {
		return isfavourite;
	}

	public void setIsfavourite(int isfavourite) {
		this.isfavourite = isfavourite;
	}

	public int getRestIsopen() {
		return restIsopen;
	}

	public void setRestIsopen(int restIsopen) {
		this.restIsopen = restIsopen;
	}

	public String getMobile() {
		return mobile;
	}

	public void setMobile(String mobile) {
		this.mobile = mobile;
	}

	public String getRestLats() {
		return restLats;
	}

	public void setRestLats(String restLats) {
		this.restLats = restLats;
	}

	public String getRestLongs() {
		return restLongs;
	}

	public void setRestLongs(String restLongs) {
		this.restLongs = restLongs;
	}

	public int getRestIsDeliver() {
		return restIsDeliver;
	}

	public void setRestIsDeliver(int restIsDeliver) {
		this.restIsDeliver = restIsDeliver;
	}

	public List<String> getDeliveryTypes() {
		return deliveryTypes;
	}

	public void setDeliveryTypes(List<String> deliveryTypes) {
		this.deliveryTypes = deliveryTypes;
	}

	public List<DeliveryTypesLabel> getDeliveryTypesLabels() {
		return deliveryTypesLabels;
	}

	public void setDeliveryTypesLabels(List<DeliveryTypesLabel> deliveryTypesLabels) {
		this.deliveryTypesLabels = deliveryTypesLabels;
	}

	public int getIsPreorder() {
		return isPreorder;
	}

	public void setIsPreorder(int isPreorder) {
		this.isPreorder = isPreorder;
	}

	public String getOpenTime() {
		return openTime;
	}

	public void setOpenTime(String openTime) {
		this.openTime = openTime;
	}

	public String getCloseTime() {
		return closeTime;
	}

	public void setCloseTime(String closeTime) {
		this.closeTime = closeTime;
	}

	// Helper method to check if restaurant has a specific delivery type
	public boolean hasDeliveryType(String type) {
		if (deliveryTypesLabels != null) {
			for (DeliveryTypesLabel label : deliveryTypesLabels) {
				if (label.getType() != null && label.getType().equalsIgnoreCase(type)) {
					return true;
				}
			}
		}
		return false;
	}

	public List<String> getAllRestaurantImages() {
		List<String> images = new ArrayList<>();
		if (!TextUtils.isEmpty(restImg)) {
			images.add(restImg);
		}
		if (!TextUtils.isEmpty(restImg1)) {
			images.add(restImg1);
		}
		if (!TextUtils.isEmpty(restImg2)) {
			images.add(restImg2);
		}
		if (!TextUtils.isEmpty(restImg3)) {
			images.add(restImg3);
		}
		return images;
	}
}
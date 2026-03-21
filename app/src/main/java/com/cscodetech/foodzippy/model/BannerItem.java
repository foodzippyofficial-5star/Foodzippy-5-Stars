package com.cscodetech.foodzippy.model;

import com.google.gson.annotations.SerializedName;

public class BannerItem{

	@SerializedName("img")
	private String img;

	@SerializedName("id")
	private String id;

	@SerializedName("rid")
	private String rid;

	@SerializedName("status")
	private String status;

	@SerializedName("restaurant_id")
	private String restaurantId;

	@SerializedName("restaurant_name")
	private String restaurantName;

	@SerializedName("is_clickable")
	private String isClickable;

	public String getImg(){
		return img;
	}

	public String getId(){
		return id;
	}

	public String getRid() {
		return rid;
	}

	public void setRid(String rid) {
		this.rid = rid;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public String getRestaurantId() {
		return restaurantId;
	}

	public void setRestaurantId(String restaurantId) {
		this.restaurantId = restaurantId;
	}

	public String getRestaurantName() {
		return restaurantName;
	}

	public void setRestaurantName(String restaurantName) {
		this.restaurantName = restaurantName;
	}

	public String getIsClickable() {
		return isClickable;
	}

	public void setIsClickable(String isClickable) {
		this.isClickable = isClickable;
	}
}
package com.cscodetech.foodzippy.model;

import com.google.gson.annotations.Expose;
import com.google.gson.annotations.SerializedName;

import java.util.List;

public class RestorentData {

	@SerializedName("Coupon")
	private List<CouponItem> coupon;

	@SerializedName("Product_Data")
	private List<ProductDataItem> productData;

	@SerializedName("restuarant_data")
	private List<RestuarantDataItem> restuarantData;


	@SerializedName("Gallery_Data")
	@Expose
	private List<String> galleryData = null;
	@SerializedName("Review_Data")
	@Expose
	private List<ReviewDatum> reviewData = null;

	public List<CouponItem> getCoupon(){
		return coupon;
	}

	public List<ProductDataItem> getProductData(){
		return productData;
	}

	public List<RestuarantDataItem> getRestuarantData(){
		return restuarantData;
	}

	public List<String> getGalleryData() {
		return galleryData;
	}

	public void setGalleryData(List<String> galleryData) {
		this.galleryData = galleryData;
	}

	public List<ReviewDatum> getReviewData() {
		return reviewData;
	}

	public void setReviewData(List<ReviewDatum> reviewData) {
		this.reviewData = reviewData;
	}
}
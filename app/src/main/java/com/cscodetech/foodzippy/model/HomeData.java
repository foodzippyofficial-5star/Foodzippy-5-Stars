package com.cscodetech.foodzippy.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class HomeData {

	@SerializedName("wallet")
	private int wallet;

	@SerializedName("Main_Data")
	private MainData mainData;

	@SerializedName("Banner")
	private List<BannerItem> banner;

	@SerializedName("Catlist")
	private List<CatlistItem> catlist;

	@SerializedName("restuarant_data")
	private List<RestuarantDataItem> restuarantData;

	@SerializedName("popular_restuarant")
	private List<RestuarantDataItem> popularRestuarant;

	@SerializedName("ImportantRestaurant")
	private RestuarantDataItem importantRestaurant;

	@SerializedName("ZippyCafe")
	private RestuarantDataItem zippyCafe;

	@SerializedName("pagination")
	private Pagination pagination;

	public int getWallet(){
		return wallet;
	}

	public MainData getMainData(){
		return mainData;
	}

	public List<BannerItem> getBanner(){
		return banner;
	}

	public List<CatlistItem> getCatlist(){
		return catlist;
	}

	public List<RestuarantDataItem> getRestuarantData(){
		return restuarantData;
	}

	public List<RestuarantDataItem> getPopularRestuarant() {
		return popularRestuarant;
	}

	public void setPopularRestuarant(List<RestuarantDataItem> popularRestuarant) {
		this.popularRestuarant = popularRestuarant;
	}

	public RestuarantDataItem getImportantRestaurant() {
		return importantRestaurant;
	}

	public void setImportantRestaurant(RestuarantDataItem importantRestaurant) {
		this.importantRestaurant = importantRestaurant;
	}

	public RestuarantDataItem getZippyCafe() {
		return zippyCafe;
	}

	public void setZippyCafe(RestuarantDataItem zippyCafe) {
		this.zippyCafe = zippyCafe;
	}

	public Pagination getPagination() {
		return pagination;
	}
}
package com.cscodetech.eatggy.model;

import com.google.gson.annotations.SerializedName;

public class BannerItem{

	@SerializedName("img")
	private String img;

	@SerializedName("id")
	private String id;

	@SerializedName("rid")
	private String rid;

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
}
package com.cscodetech.foodzippy.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class OrderInfo{

	@SerializedName(value = "rid", alternate = {"rest_id", "restaurant_id"})
	private String rid;

	@SerializedName("rest_charge")
	private String restCharge;

	@SerializedName("wall_amt")
	private String wallAmt;

	@SerializedName("coupon_title")
	private String couponTitle;

	@SerializedName("p_method_name")
	private String pMethodName;

	@SerializedName("cou_amt")
	private String couAmt;

	@SerializedName("surcharge_list")
	private List<Surcharge> surchargeList;

	@SerializedName("total_surcharge")
	private String totalSurcharge;

	@SerializedName("o_status")
	private String oStatus;

	@SerializedName("order_complete_date")
	private String orderCompleteDate;

	@SerializedName("address_type")
	private String addressType;

	@SerializedName("rider_tip")
	private String riderTip;

	@SerializedName("cust_address")
	private String custAddress;

	@SerializedName("tax")
	private String tax;

	@SerializedName("rest_name")
	private String restName;

	@SerializedName("delivery_charge")
	private String deliveryCharge;

	@SerializedName("rest_address")
	private String restAddress;

	@SerializedName("rest_img")
	private String restImg;

	@SerializedName("subtotal")
	private String subtotal;

	@SerializedName("rider_name")
	private String riderName;

	@SerializedName("order_total")
	private String orderTotal;

	@SerializedName("order_id")
	private String orderId;

	@SerializedName("order_type")
	private String orderType;

	@SerializedName("takeaway_time")
	private String takeawayTime;

	@SerializedName("is_preorder")
	private int isPreorder;

	@SerializedName("rest_opens_at")
	private String restOpensAt;

	@SerializedName("is_scheduled")
	private int isScheduled;

	@SerializedName("schedule_date")
	private String scheduleDate;

	@SerializedName("schedule_time")
	private String scheduleTime;

	@SerializedName("schedule_display_date")
	private String scheduleDisplayDate;

	@SerializedName("schedule_display_time")
	private String scheduleDisplayTime;

	@SerializedName("estimated_delivery_time")
	private String estimatedDeliveryTime;

	@SerializedName("order_end_time")
	private String orderEndTime;

	@SerializedName("current_server_time")
	private String currentServerTime;

	@SerializedName("razorpay_discount_amount")
	private String razorpayDiscountAmount;

	@SerializedName("order_items")
	private List<OrderItemsItem> orderItems;

	public String getRestCharge(){
		return restCharge;
	}

	public String getWallAmt(){
		return wallAmt;
	}

	public String getCouponTitle(){
		return couponTitle;
	}

	public String getPMethodName(){
		return pMethodName;
	}

	public String getCouAmt(){
		return couAmt;
	}

	public List<Surcharge> getSurchargeList(){
		return surchargeList;
	}

	public String getTotalSurcharge(){
		return totalSurcharge;
	}

	public String getOStatus(){
		return oStatus;
	}

	public String getOrderCompleteDate(){
		return orderCompleteDate;
	}

	public String getAddressType(){
		return addressType;
	}

	public String getRiderTip(){
		return riderTip;
	}

	public String getCustAddress(){
		return custAddress;
	}

	public String getTax(){
		return tax;
	}

	public String getRestName(){
		return restName;
	}

	public String getDeliveryCharge(){
		return deliveryCharge;
	}

	public String getRestAddress(){
		return restAddress;
	}

	public String getRestImg(){
		return restImg;
	}

	public String getSubtotal(){
		return subtotal;
	}

	public String getRiderName(){
		return riderName;
	}

	public String getOrderTotal(){
		return orderTotal;
	}

	public String getOrderId(){
		return orderId;
	}

	public String getOrderType(){
		return orderType;
	}

	public String getTakeawayTime(){
		return takeawayTime;
	}

	public int getIsPreorder(){
		return isPreorder;
	}

	public String getRestOpensAt(){
		return restOpensAt;
	}

	public int getIsScheduled(){
		return isScheduled;
	}

	public String getScheduleDate(){
		return scheduleDate;
	}

	public String getScheduleTime(){
		return scheduleTime;
	}

	public String getScheduleDisplayDate(){
		return scheduleDisplayDate;
	}

	public String getScheduleDisplayTime(){
		return scheduleDisplayTime;
	}

	public String getEstimatedDeliveryTime(){
		return estimatedDeliveryTime;
	}

	public String getOrderEndTime(){
		return orderEndTime;
	}

	public String getCurrentServerTime(){
		return currentServerTime;
	}

	public List<OrderItemsItem> getOrderItems(){
		return orderItems;
	}

	public String getRid(){
		return rid;
	}

	public String getRazorpayDiscountAmount(){
		return razorpayDiscountAmount;
	}
}
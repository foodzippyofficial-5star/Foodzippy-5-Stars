package com.cscodetech.foodzippy.retrofit;


import com.google.gson.JsonObject;

import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.Field;
import retrofit2.http.FormUrlEncoded;
import retrofit2.http.GET;
import retrofit2.http.HTTP;
import retrofit2.http.POST;
import retrofit2.http.Query;

public interface UserService {

    @POST(APIClient.APPEND_URL + "e_reg_user.php")
    Call<JsonObject> createUser(@Body RequestBody requestBody);

    @POST(APIClient.APPEND_URL + "e_login_user.php")
    Call<JsonObject> loginUser(@Body RequestBody requestBody);

    @POST(APIClient.APPEND_URL + "e_address_user.php")
    Call<JsonObject> addressAdd(@Body RequestBody requestBody);

    @POST(APIClient.APPEND_URL + "e_address_list.php")
    Call<JsonObject> addressList(@Body RequestBody requestBody);

    @POST(APIClient.APPEND_URL + "e_home_data.php")
    Call<JsonObject> getHome(@Body RequestBody requestBody);

    @POST(APIClient.APPEND_URL + "e_cart_data.php")
    Call<JsonObject> getcartData(@Body RequestBody requestBody);

    @POST(APIClient.APPEND_URL + "e_cat_data.php")
    Call<JsonObject> getCarData(@Body RequestBody requestBody);

    @POST(APIClient.APPEND_URL + "e_rest_data.php")
    Call<JsonObject> getRestorent(@Body RequestBody requestBody);

    @POST(APIClient.APPEND_URL + "e_rest_data.php")
    Call<ResponseBody> getRestorentRaw(@Body RequestBody requestBody);

    @POST(APIClient.APPEND_URL + "e_fav.php")
    Call<JsonObject> getRestorentFavrit(@Body RequestBody requestBody);

    @POST(APIClient.APPEND_URL + "e_rate_data.php")
    Call<JsonObject> getRestorentRest(@Body RequestBody requestBody);

        @POST(APIClient.APPEND_URL + "e_country_code.php")
        Call<JsonObject> getCodelist(@Body RequestBody requestBody);

    @POST(APIClient.APPEND_URL + "e_check_coupon.php")
    Call<JsonObject> checkCoupon(@Body RequestBody requestBody);

    @POST(APIClient.APPEND_URL + "e_couponlist.php")
    Call<JsonObject> getCouponList(@Body RequestBody requestBody);

    @POST(APIClient.APPEND_URL + "e_order_now.php")
    Call<JsonObject> getOrderNow(@Body RequestBody requestBody);

    @POST(APIClient.APPEND_URL + "e_order_history.php")
    Call<JsonObject> getOrderHistry(@Body RequestBody requestBody);

    @POST(APIClient.APPEND_URL + "e_reorder.php")
    Call<JsonObject> getReorder(@Body RequestBody requestBody);

    @POST(APIClient.APPEND_URL + "e_order_information.php")
    Call<JsonObject> getOrderDetalis(@Body RequestBody requestBody);

    @POST(APIClient.APPEND_URL + "e_map_info.php")
    Call<JsonObject> getOrderMaps(@Body RequestBody requestBody);

    @POST(APIClient.APPEND_URL + "e_fav_list.php")
    Call<JsonObject> getFavrits(@Body RequestBody requestBody);

    @POST(APIClient.APPEND_URL + "e_offerlist.php")
    Call<JsonObject> getOffers(@Body RequestBody requestBody);

    @POST(APIClient.APPEND_URL + "e_faq.php")
    Call<JsonObject> getFaq(@Body RequestBody requestBody);

    @POST(APIClient.APPEND_URL + "e_chatbot_faq.php")
    Call<JsonObject> getChatbotFaq(@Body RequestBody requestBody);

    @POST(APIClient.APPEND_URL + "e_rate_update.php")
    Call<JsonObject> getSendRates(@Body RequestBody requestBody);

    @POST(APIClient.APPEND_URL + "e_rest_product_search.php")
    Call<JsonObject> getSearchProduct(@Body RequestBody requestBody);

    @POST(APIClient.APPEND_URL + "e_rest_search.php")
    Call<JsonObject> getSearchRestorent(@Body RequestBody requestBody);

    @POST(APIClient.APPEND_URL + "e_forget_password.php")
    Call<JsonObject> getForgot(@Body RequestBody object);

    @POST(APIClient.APPEND_URL + "e_mobile_check.php")
    Call<JsonObject> getMobileCheck(@Body RequestBody object);

    @POST(APIClient.APPEND_URL + "e_pagelist.php")
    Call<JsonObject> getEpagelist(@Body RequestBody object);

    @POST(APIClient.APPEND_URL + "e_add_delete.php")
    Call<JsonObject> removeAddress(@Body RequestBody object);

    @POST(APIClient.APPEND_URL + "e_order_cancle.php")
    Call<JsonObject> orderCancel(@Body RequestBody object);

    @POST(APIClient.APPEND_URL + "e_profile_edit.php")
    Call<JsonObject> updateProfile(@Body RequestBody  object);

    @POST(APIClient.APPEND_URL + "e_wallet_activate.php")
    Call<JsonObject> walletActivate(@Body RequestBody object);

    @POST(APIClient.APPEND_URL + "e_wallet_report.php")
    Call<JsonObject> walletReport(@Body RequestBody object);

    @POST(APIClient.APPEND_URL + "e_wallet_up.php")
    Call<JsonObject> walletUpdate(@Body RequestBody object);

    @POST(APIClient.APPEND_URL + "e_paymentgateway.php")
    Call<JsonObject> paymentlist(@Body RequestBody object);

    @POST(APIClient.APPEND_URL + "e_getdata.php")
    Call<JsonObject> getRefercode(@Body RequestBody object);

    @GET(APIClient.APPEND_URL + "e_referral_code.php")
    Call<JsonObject> getReferralCode(@Query("uid") String uid);

    @POST(APIClient.APPEND_URL + "e_referral_code.php")
    Call<JsonObject> generateReferralCode(@Body RequestBody requestBody);

    @POST("eapi/e_apply_referral.php")
    Call<JsonObject> applyReferral(@Body RequestBody requestBody);

    @POST(APIClient.APPEND_URL + "e_cashback_redeem.php")
    Call<JsonObject> redeemCashback(@Body RequestBody requestBody);

    @POST(APIClient.APPEND_URL + "send_otp.php")
    Call<JsonObject> send_otp(@Body RequestBody requestBody);

    @POST(APIClient.APPEND_URL + "e_services_banner.php")
    Call<JsonObject> getServicesBanner(@Body RequestBody requestBody);

    @GET(APIClient.APPEND_URL + "e_services_banner.php")
    Call<JsonObject> getZippyCafeBanners(@Query("is_zippy_cafe") int isZippyCafe);

    @GET(APIClient.APPEND_URL + "e_ads_banners.php")
    Call<JsonObject> getAdsBanners(@Query("is_zippy_cafe") int isZippyCafe);

    @POST(APIClient.APPEND_URL + "e_banner_api.php")
    Call<JsonObject> getHomeBanners();

    @POST(APIClient.APPEND_URL + "e_user_profile.php")
    Call<JsonObject> getUserProfile(@Body RequestBody requestBody);

    @POST(APIClient.APPEND_URL + "e_subscription_plans.php")
    Call<JsonObject> getSubscriptionPlans(@Body RequestBody requestBody);

    @POST(APIClient.APPEND_URL + "e_subscription_order.php")
    Call<JsonObject> createSubscriptionOrder(@Body RequestBody requestBody);

    @POST(APIClient.APPEND_URL + "e_user_subscription.php")
    Call<JsonObject> getUserSubscriptions(@Body RequestBody requestBody);

    @POST(APIClient.APPEND_URL + "e_skip_meal.php")
    Call<JsonObject> skipMeal(@Body RequestBody requestBody);

    @POST(APIClient.APPEND_URL + "e_request_holiday.php")
    Call<JsonObject> requestHoliday(@Body RequestBody requestBody);

    @POST(APIClient.APPEND_URL + "e_holiday_requests.php")
    Call<JsonObject> getHolidayRequests(@Body RequestBody requestBody);

    @GET(APIClient.APPEND_URL + "e_membership_plans.php")
    Call<JsonObject> getMembershipPlans();

    @POST(APIClient.APPEND_URL + "e_purchase_membership.php")
    Call<JsonObject> purchaseMembership(@Body RequestBody requestBody);

    @POST(APIClient.APPEND_URL + "e_check_user_membership.php")
    Call<JsonObject> checkUserMembership(@Body RequestBody requestBody);

    @POST(APIClient.APPEND_URL + "e_membership_history.php")
    Call<JsonObject> getMembershipHistory(@Body RequestBody requestBody);

    @POST(APIClient.APPEND_URL + "e_cancel_membership.php")
    Call<JsonObject> cancelMembership(@Body RequestBody requestBody);

    @POST(APIClient.APPEND_URL + "e_verify_coupon.php")
    Call<JsonObject> verifyCoupon(@Body RequestBody requestBody);

    @POST(APIClient.APPEND_URL + "e_dine_get_settings.php")
    Call<JsonObject> getDineSettings(@Body RequestBody requestBody);

    @POST(APIClient.APPEND_URL + "e_dine_book_table.php")
    Call<JsonObject> bookDineTable(@Body RequestBody requestBody);

    @POST(APIClient.APPEND_URL + "e_user_dine_bookings.php")
    Call<ResponseBody> getUserDineBookingsRaw(@Body RequestBody requestBody);

    @POST(APIClient.APPEND_URL + "e_home_banners.php")
    Call<JsonObject> getGuestHomeBanners(@Body RequestBody requestBody);

    @GET(APIClient.APPEND_URL + "e_facility_list.php")
    Call<JsonObject> getFacilityList();

    @GET(APIClient.APPEND_URL + "e_home_offers.php")
    Call<JsonObject> getHomeOffers();

    @POST(APIClient.APPEND_URL + "e_home_offer_restaurants.php")
    Call<JsonObject> getOfferRestaurants(@Body RequestBody requestBody);

    @POST(APIClient.APPEND_URL + "e_corporate_cashback_send_otp.php")
    Call<JsonObject> sendCorporateOtp(@Body RequestBody requestBody);

    @POST(APIClient.APPEND_URL + "e_corporate_cashback_verify_otp.php")
    Call<JsonObject> verifyCorporateOtp(@Body RequestBody requestBody);

    @POST(APIClient.APPEND_URL + "e_student_cashback_send_otp.php")
    Call<JsonObject> sendStudentOtp(@Body RequestBody requestBody);

    @POST(APIClient.APPEND_URL + "e_student_cashback_verify_otp.php")
    Call<JsonObject> verifyStudentOtp(@Body RequestBody requestBody);

    @POST(APIClient.APPEND_URL + "e_sbi_add_money.php")
    Call<JsonObject> sbiAddMoney(@Body RequestBody requestBody);

    @POST(APIClient.APPEND_URL + "e_sbi_payment_verify.php")
    Call<JsonObject> sbiPaymentVerify(@Body RequestBody requestBody);

    @GET(APIClient.APPEND_URL + "e_subscription_banners.php")
    Call<JsonObject> getSubscriptionBanners();
    
    @GET(APIClient.APPEND_URL + "e_cashback_banner.php")
    Call<JsonObject> getCashbackBanners();

    @POST(APIClient.APPEND_URL + "e_subscription_banners.php")
    Call<JsonObject> getSubscriptionBanners(@Body RequestBody requestBody);

    @GET(APIClient.APPEND_URL + "e_register_restaurant_link.php")
    Call<JsonObject> getRestaurantRegisterLink();
    
    @POST(APIClient.APPEND_URL + "e_get_offer_popup.php")
    Call<JsonObject> getOfferPopup(@Body RequestBody requestBody);
    
    @POST(APIClient.APPEND_URL + "e_track_offer_click.php")
    Call<JsonObject> trackOfferClick(@Body RequestBody requestBody);

    @POST(APIClient.APPEND_URL + "save_token.php")
    Call<JsonObject> saveFcmToken(@Body RequestBody requestBody);

    @GET(APIClient.APPEND_URL + "get_token.php")
    Call<JsonObject> getFcmTokenFromServer(@Query("user_id") String userId);

    @POST(APIClient.APPEND_URL + "e_chat_ws_token.php")
    Call<JsonObject> getSupportChatWsToken(@Body RequestBody requestBody);

    @POST(APIClient.APPEND_URL + "e_chat_history.php")
    Call<JsonObject> getSupportChatHistory(@Body RequestBody requestBody);

    @POST(APIClient.APPEND_URL + "eapi/user_logout.php")
    Call<JsonObject> userLogout(@Body RequestBody requestBody);

    @POST(APIClient.APPEND_URL + "e_user_refund_list.php")
    Call<JsonObject> getUserRefundList(@Body RequestBody requestBody);

    @HTTP(method = "DELETE", path = APIClient.APPEND_URL + "e_address_delete.php", hasBody = true)
    Call<JsonObject> deleteAddress(@Body RequestBody requestBody);

    @GET("sapi/get_offer.php")
    Call<JsonObject> getRestaurantOffer(@retrofit2.http.Query("rest_id") String restId);

    @POST(APIClient.APPEND_URL + "e_order_support.php")
    Call<JsonObject> submitOrderSupport(@Body RequestBody requestBody);

    @GET(APIClient.APPEND_URL + "get_razorpay_offers.php")
    Call<JsonObject> getRazorpayOffers();

    @POST(APIClient.APPEND_URL + "create_razorpay_order.php")
    Call<JsonObject> createRazorpayOrder(@Body RequestBody requestBody);

    @GET(APIClient.APPEND_URL + "get_important_items.php")
    Call<JsonObject> getImportantItems();

    @GET(APIClient.APPEND_URL + "e_popup_banners.php")
    Call<JsonObject> getPopupBanners();

    @GET(APIClient.APPEND_URL + "get_item_details.php")
    Call<JsonObject> getItemDetails(@Query("item_id") int itemId);

    @POST(APIClient.APPEND_URL + "e_combined_search.php")
    Call<JsonObject> getCombinedSearch(@Body RequestBody requestBody);
}
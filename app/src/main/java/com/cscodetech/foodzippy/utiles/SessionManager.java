package com.cscodetech.foodzippy.utiles;

import android.content.Context;
import android.content.SharedPreferences;
import android.preference.PreferenceManager;

import com.cscodetech.foodzippy.model.MyAddress;
import com.cscodetech.foodzippy.model.User;
import com.google.gson.Gson;


public class SessionManager {

    private final SharedPreferences mPrefs;
    SharedPreferences.Editor mEditor;
    public static String intro = "intro";
    public static String login = "login";
    public static String isGuest = "isGuest";
    public static String isopen = "isopen";
    public static String user = "users";
    public static String dcharge = "dcharge";
    public static String address = "address";
    public static String wallet = "wallet";
    public static String istip = "tip";
    public static String tips = "tips";
    public static String istax = "tax";
    public static String taxs = "taxs";
    public static String walletname = "walletname";


    public static String currency = "currency";
    public static String pincode = "pincode";
    public static String pincoded = "pincoded";
    public static String coupon = "coupon";
    public static String couponid = "couponid";
    public static String storename = "storename";
    public static String restid = "restid";
    public static String orderType = "order_type";
    public static String takeawayTime = "takeaway_time";
    public static String savedPaymentId = "saved_payment_id";
    public static String savedPaymentName = "saved_payment_name";


    public static String terms = "terms";
    public static String contact = "contact";
    public static String about = "about";
    public static String policy = "policy";
    public static String languages = "language";

    // Train order context — set when user enters cart via "Order Food on Train" flow.
    public static String trainIsActive = "train_is_active";
    public static String trainRestId = "train_rest_id";
    public static String trainPnr = "train_pnr";
    public static String trainNumber = "train_number";
    public static String trainName = "train_name";
    public static String trainCoach = "train_coach";
    public static String trainSeat = "train_seat";
    public static String trainPlatform = "train_platform";
    public static String trainStation = "train_station";
    public static String trainStationLat = "train_station_lat";
    public static String trainStationLng = "train_station_lng";

    public SessionManager(Context context) {
        mPrefs = PreferenceManager.getDefaultSharedPreferences(context);
        mEditor = mPrefs.edit();
    }

    public void setStringData(String key, String val) {
        mEditor.putString(key, val);
        mEditor.commit();
    }

    public String getStringData(String key) {
        return mPrefs.getString(key, "");
    }

    public String getStringDatal(String key) {
        return mPrefs.getString(key, "en");
    }

    public void setFloatData(String key, float val) {
        mEditor.putFloat(key, val);
        mEditor.commit();
    }

    public float getFloatData(String key) {
        return mPrefs.getFloat(key, 0);
    }

    public void setBooleanData(String key, Boolean val) {
        mEditor.putBoolean(key, val);
        mEditor.commit();
    }

    public boolean getBooleanData(String key) {
        return mPrefs.getBoolean(key, false);
    }

    public void setIntData(String key, int val) {
        mEditor.putInt(key, val);
        mEditor.commit();
    }

    public int getIntData(String key) {
        return mPrefs.getInt(key, 0);
    }

    public void setUserDetails(String key, User val) {
        mEditor.putString(user, new Gson().toJson(val));
        mEditor.commit();
    }

    public User getUserDetails(String key) {
        return new Gson().fromJson(mPrefs.getString(user, ""), User.class);
    }

    public void setAddress(MyAddress val) {
        mEditor.putString("Address", new Gson().toJson(val));
        mEditor.commit();
    }

    public MyAddress getAddress() {
        return new Gson().fromJson(mPrefs.getString("Address", ""), MyAddress.class);
    }

    public void logoutUser() {
        mEditor.clear();
        mEditor.commit();
    }

    public void clearTrainOrderContext() {
        mEditor.remove(trainIsActive);
        mEditor.remove(trainRestId);
        mEditor.remove(trainPnr);
        mEditor.remove(trainNumber);
        mEditor.remove(trainName);
        mEditor.remove(trainCoach);
        mEditor.remove(trainSeat);
        mEditor.remove(trainPlatform);
        mEditor.remove(trainStation);
        mEditor.remove(trainStationLat);
        mEditor.remove(trainStationLng);
        mEditor.commit();
    }
}

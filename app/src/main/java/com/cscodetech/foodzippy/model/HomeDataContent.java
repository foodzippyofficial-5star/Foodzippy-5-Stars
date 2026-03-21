package com.cscodetech.foodzippy.model;

import com.google.gson.annotations.SerializedName;
import java.util.List;

/**
 * Content of HomeData from e_home_data.php API response
 */
public class HomeDataContent {
    @SerializedName("Banner")
    private List<BannerData> banner;
    
    @SerializedName("Catlist")
    private List<CategoryData> catlist;
    
    @SerializedName("Main_Data")
    private MainDataInfo mainData;
    
    @SerializedName("wallet")
    private Object wallet;
    
    @SerializedName("restuarant_data")
    private List<RestaurantData> restaurantData;
    
    @SerializedName("popular_restuarant")
    private List<RestaurantData> popularRestaurant;
    
    @SerializedName("service_filter_applied")
    private String serviceFilterApplied;
    
    @SerializedName("filtered_service")
    private String filteredService;

    public List<BannerData> getBanner() { return banner; }
    public void setBanner(List<BannerData> value) { this.banner = value; }

    public List<CategoryData> getCatlist() { return catlist; }
    public void setCatlist(List<CategoryData> value) { this.catlist = value; }

    public MainDataInfo getMainData() { return mainData; }
    public void setMainData(MainDataInfo value) { this.mainData = value; }

    public Object getWallet() { return wallet; }
    public void setWallet(Object value) { this.wallet = value; }

    public List<RestaurantData> getRestaurantData() { return restaurantData; }
    public void setRestaurantData(List<RestaurantData> value) { this.restaurantData = value; }

    public List<RestaurantData> getPopularRestaurant() { return popularRestaurant; }
    public void setPopularRestaurant(List<RestaurantData> value) { this.popularRestaurant = value; }

    public String getServiceFilterApplied() { return serviceFilterApplied; }
    public void setServiceFilterApplied(String value) { this.serviceFilterApplied = value; }

    public String getFilteredService() { return filteredService; }
    public void setFilteredService(String value) { this.filteredService = value; }
}

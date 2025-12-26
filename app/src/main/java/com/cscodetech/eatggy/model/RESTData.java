package com.cscodetech.eatggy.model;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class RESTData {
    @SerializedName("Coupon")
    private List<Object> coupon;
    
    @SerializedName("Product_Data")
    private List<ProductDatum> productData;
    
    @SerializedName("restuarant_data")
    private List<RestuarantDatum> restuarantData;
    
    @SerializedName("Gallery_Data")
    private List<String> galleryData;
    
    @SerializedName("Menu_Images")
    private List<String> menuImages;
    
    @SerializedName("Menuitem_Data")
    private List<MenuitemDatum> menuitemData;
    
    @SerializedName("Offers_Data")
    private List<OffersDatum> offersData;
    
    @SerializedName("Review_Data")
    private List<Object> reviewData;

    public List<Object> getCoupon() { return coupon; }
    public void setCoupon(List<Object> value) { this.coupon = value; }

    public List<ProductDatum> getProductData() { return productData; }
    public void setProductData(List<ProductDatum> value) { this.productData = value; }

    public List<RestuarantDatum> getRestuarantData() { return restuarantData; }
    public void setRestuarantData(List<RestuarantDatum> value) { this.restuarantData = value; }

    public List<String> getGalleryData() { return galleryData; }
    public void setGalleryData(List<String> value) { this.galleryData = value; }

    public List<String> getMenuImages() { return menuImages; }
    public void setMenuImages(List<String> value) { this.menuImages = value; }
    
    public List<MenuitemDatum> getMenuitemData() { return menuitemData; }
    public void setMenuitemData(List<MenuitemDatum> value) { this.menuitemData = value; }

    public List<OffersDatum> getOffersData() { return offersData; }
    public void setOffersData(List<OffersDatum> value) { this.offersData = value; }

    public List<Object> getReviewData() { return reviewData; }
    public void setReviewData(List<Object> value) { this.reviewData = value; }
}

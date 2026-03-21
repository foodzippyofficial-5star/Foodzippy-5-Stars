package com.cscodetech.foodzippy.model;

import com.google.gson.annotations.SerializedName;
import java.util.ArrayList;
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
    
    @SerializedName("filters_applied")
    private Object filtersApplied;

    public List<Object> getCoupon() { 
        return coupon != null ? coupon : new ArrayList<>();
    }
    public void setCoupon(List<Object> value) { this.coupon = value; }

    public List<ProductDatum> getProductData() { 
        return productData != null ? productData : new ArrayList<>();
    }
    public void setProductData(List<ProductDatum> value) { this.productData = value; }

    public List<RestuarantDatum> getRestuarantData() { 
        return restuarantData != null ? restuarantData : new ArrayList<>();
    }
    public void setRestuarantData(List<RestuarantDatum> value) { this.restuarantData = value; }

    public List<String> getGalleryData() { 
        return galleryData != null ? galleryData : new ArrayList<>();
    }
    public void setGalleryData(List<String> value) { this.galleryData = value; }

    public List<String> getMenuImages() { 
        return menuImages != null ? menuImages : new ArrayList<>();
    }
    public void setMenuImages(List<String> value) { this.menuImages = value; }
    
    public List<MenuitemDatum> getMenuitemData() { 
        return menuitemData != null ? menuitemData : new ArrayList<>();
    }
    public void setMenuitemData(List<MenuitemDatum> value) { this.menuitemData = value; }

    public List<OffersDatum> getOffersData() { 
        return offersData != null ? offersData : new ArrayList<>();
    }
    public void setOffersData(List<OffersDatum> value) { this.offersData = value; }

    public List<Object> getReviewData() { 
        return reviewData != null ? reviewData : new ArrayList<>();
    }
    public void setReviewData(List<Object> value) { this.reviewData = value; }
    
    public Object getFiltersApplied() { return filtersApplied; }
    public void setFiltersApplied(Object value) { this.filtersApplied = value; }
}

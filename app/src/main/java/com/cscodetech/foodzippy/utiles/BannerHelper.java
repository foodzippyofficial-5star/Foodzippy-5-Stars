package com.cscodetech.foodzippy.utiles;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.VideoView;

import androidx.annotation.Nullable;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.cscodetech.foodzippy.model.BannerModel;
import com.cscodetech.foodzippy.model.ServicesBannerDatum;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import org.json.JSONObject;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;

public class BannerHelper {

    private static final String TAG = "BannerHelper";
    private static final String PREF_NAME = "BannerCache";
    private static final long CACHE_DURATION = 24 * 60 * 60 * 1000; // 24 hours in milliseconds
    
    public interface BannerLoadCallback {
        void onBannerLoaded(ServicesBannerDatum banner);
        void onBannerFailed(String error);
    }
    
    private Context context;
    private BannerLoadCallback callback;
    private SharedPreferences bannerPrefs;
    
    public BannerHelper(Context context) {
        this.context = context;
        this.bannerPrefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }
    
    /**
     * Get cache key for banner
     */
    private String getCacheKey(String serviceType, String type) {
        return "banner_" + serviceType.replace(" ", "_") + "_" + (type != null ? type : "");
    }
    
    /**
     * Get timestamp cache key
     */
    private String getTimestampKey(String serviceType, String type) {
        return "timestamp_" + serviceType.replace(" ", "_") + "_" + (type != null ? type : "");
    }
    
    /**
     * Save banner to cache
     */
    private void saveBannerToCache(String serviceType, String type, ServicesBannerDatum banner) {
        try {
            String key = getCacheKey(serviceType, type);
            String timestampKey = getTimestampKey(serviceType, type);
            String bannerJson = new Gson().toJson(banner);
            
            bannerPrefs.edit()
                .putString(key, bannerJson)
                .putLong(timestampKey, System.currentTimeMillis())
                .apply();
            
            Log.d(TAG, "Banner saved to cache: " + key);
        } catch (Exception e) {
            Log.e(TAG, "Error saving banner to cache: " + e.getMessage());
        }
    }
    
    /**
     * Load banner from cache
     */
    private ServicesBannerDatum loadBannerFromCache(String serviceType, String type) {
        try {
            String key = getCacheKey(serviceType, type);
            String timestampKey = getTimestampKey(serviceType, type);
            
            // Check if cache exists and is not expired
            long cachedTime = bannerPrefs.getLong(timestampKey, 0);
            long currentTime = System.currentTimeMillis();
            
            if (cachedTime > 0 && (currentTime - cachedTime) < CACHE_DURATION) {
                String bannerJson = bannerPrefs.getString(key, null);
                if (bannerJson != null) {
                    ServicesBannerDatum banner = new Gson().fromJson(bannerJson, ServicesBannerDatum.class);
                    Log.d(TAG, "Banner loaded from cache: " + key);
                    return banner;
                }
            } else if (cachedTime > 0) {
                Log.d(TAG, "Cache expired for: " + key);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error loading banner from cache: " + e.getMessage());
        }
        return null;
    }
    
    /**
     * Fetch banner for a specific service type
     * @param serviceType - "Food Delivery", "Take-Away", "Dine-In", "Drive-Thru", "Subcription"
     * @param callback - callback to receive the first banner
     */
    public void fetchBanner(String serviceType, BannerLoadCallback callback) {
        fetchBanner(serviceType, "", callback);
    }
    
    /**
     * Fetch banner for a specific service type and type
     * @param serviceType - "Food Delivery", "Take-Away", "Dine-In", "Drive-Thru", "Subcription"
     * @param type - "Main", "Flash", "High Protein", etc.
     * @param callback - callback to receive the first banner
     */
    public void fetchBanner(String serviceType, String type, BannerLoadCallback callback) {
        this.callback = callback;
        
        // First, try to load from cache
        ServicesBannerDatum cachedBanner = loadBannerFromCache(serviceType, type);
        if (cachedBanner != null && callback != null) {
            Log.d(TAG, "Using cached banner for " + serviceType + " - " + type);
            // Pre-warm Glide memory cache so displayBanner() loads instantly
            if (cachedBanner.getImg() != null && !cachedBanner.getImg().isEmpty()) {
                String preloadUrl = APIClient.baseUrl + "/" + cachedBanner.getImg();
                try {
                    Glide.with(context).load(preloadUrl)
                            .diskCacheStrategy(DiskCacheStrategy.ALL)
                            .preload();
                } catch (Exception ignored) {}
            }
            callback.onBannerLoaded(cachedBanner);
            // Still fetch from API in background to update cache
        }
        
        try {
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("service_type", serviceType);
            jsonObject.put("type", type != null ? type : "");
            
            Log.d(TAG, "Fetching banner from API with params: " + jsonObject.toString());
            
            RequestBody bodyRequest = RequestBody.create(
                MediaType.parse("application/json"), 
                jsonObject.toString()
            );
            
            // Use direct retrofit callback instead of GetResult to avoid static listener conflict
            Call<JsonObject> call = APIClient.getInterface().getServicesBanner(bodyRequest);
            call.enqueue(new retrofit2.Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, retrofit2.Response<JsonObject> response) {
                    try {
                        if (response.isSuccessful() && response.body() != null) {
                            Log.d(TAG, "Banner API response: " + response.body().toString().substring(0, Math.min(200, response.body().toString().length())));
                            BannerModel bannerModel = new Gson().fromJson(response.body().toString(), BannerModel.class);
                            
                            Log.d(TAG, "Banner model result: " + bannerModel.getResult() + ", data size: " + (bannerModel.getServicesBannerData() != null ? bannerModel.getServicesBannerData().size() : "null"));
                            
                            if (bannerModel.getResult() != null && 
                                bannerModel.getResult().equalsIgnoreCase("true") &&
                                bannerModel.getServicesBannerData() != null && 
                                !bannerModel.getServicesBannerData().isEmpty()) {
                                
                                ServicesBannerDatum firstBanner = bannerModel.getServicesBannerData().get(0);
                                
                                // Save to cache
                                saveBannerToCache(serviceType, type, firstBanner);
                                
                                Log.d(TAG, "First banner URL: " + firstBanner.getImg());
                                // Only call callback if we didn't already load from cache
                                if (cachedBanner == null && BannerHelper.this.callback != null) {
                                    BannerHelper.this.callback.onBannerLoaded(firstBanner);
                                }
                            } else {
                                Log.w(TAG, "No banners found in response");
                                // Only call callback if we didn't already load from cache
                                if (cachedBanner == null && BannerHelper.this.callback != null) {
                                    BannerHelper.this.callback.onBannerFailed("No banners found");
                                }
                            }
                        } else {
                            Log.e(TAG, "Banner API failed: " + response.message());
                            // Only call callback if we didn't already load from cache
                            if (cachedBanner == null && BannerHelper.this.callback != null) {
                                BannerHelper.this.callback.onBannerFailed(response.message());
                            }
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Error parsing banner response: " + e.getMessage());
                        e.printStackTrace();
                        // Only call callback if we didn't already load from cache
                        if (cachedBanner == null && BannerHelper.this.callback != null) {
                            BannerHelper.this.callback.onBannerFailed(e.getMessage());
                        }
                    }
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    Log.e(TAG, "Banner API call failed: " + t.getMessage());
                    // Only call callback if we didn't already load from cache
                    if (cachedBanner == null && BannerHelper.this.callback != null) {
                        BannerHelper.this.callback.onBannerFailed(t.getMessage());
                    }
                }
            });
            
        } catch (Exception e) {
            Log.e(TAG, "Error fetching banner: " + e.getMessage());
            // Only call callback if we didn't already load from cache
            if (cachedBanner == null && callback != null) {
                callback.onBannerFailed(e.getMessage());
            }
        }
    }
    
    /**
     * Display banner in ImageView or VideoView based on file type
     * @param banner - banner data
     * @param imageView - ImageView to display image/gif (can be null)
     * @param videoView - VideoView to display video (can be null if not needed)
     */
    public static void displayBanner(Context context, ServicesBannerDatum banner, 
                                     @Nullable ImageView imageView, @Nullable VideoView videoView) {
        if (context == null || banner == null || banner.getImg() == null || banner.getImg().isEmpty()) {
            Log.e(TAG, "Cannot display banner - context or banner is null/empty");
            return;
        }
        
        String bannerUrl = APIClient.baseUrl + "/" + banner.getImg();
        String extension = getFileExtension(bannerUrl).toLowerCase();
        
        Log.d(TAG, "Loading banner: " + bannerUrl + " extension: " + extension);
        
        if (extension.equals("mp4") || extension.equals("webm") || extension.equals("3gp")) {
            // Video format - use VideoView
            if (videoView != null) {
                if (imageView != null) {
                    imageView.setVisibility(View.GONE);
                }
                videoView.setVisibility(View.VISIBLE);
                
                Uri videoUri = Uri.parse(bannerUrl);
                videoView.setVideoURI(videoUri);
                videoView.setOnPreparedListener(mp -> {
                    mp.setLooping(true);
                    videoView.start();
                });
                videoView.start();
            }
        } else if (extension.equals("gif")) {
            // GIF format - use Glide with GIF support
            if (videoView != null) videoView.setVisibility(View.GONE);
            if (imageView != null) {
                imageView.setVisibility(View.VISIBLE);
                Glide.with(context)
                    .asGif()
                    .load(bannerUrl)
                    .diskCacheStrategy(DiskCacheStrategy.ALL)
                    .into(imageView);
            }
        } else {
            // Image format (png, jpg, etc.) - use Glide
            if (videoView != null) videoView.setVisibility(View.GONE);
            if (imageView != null) {
                imageView.setVisibility(View.VISIBLE);
                Glide.with(context)
                    .load(bannerUrl)
                    .diskCacheStrategy(DiskCacheStrategy.ALL)
                    .into(imageView);
            }
        }
    }
    
    /**
     * Get file extension from URL
     */
    private static String getFileExtension(String url) {
        if (url == null || url.isEmpty()) {
            return "";
        }
        
        // Remove query parameters if any
        int queryIndex = url.indexOf('?');
        if (queryIndex > 0) {
            url = url.substring(0, queryIndex);
        }
        
        int dotIndex = url.lastIndexOf('.');
        if (dotIndex > 0 && dotIndex < url.length() - 1) {
            return url.substring(dotIndex + 1);
        }
        
        return "";
    }
}

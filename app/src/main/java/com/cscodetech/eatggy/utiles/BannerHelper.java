package com.cscodetech.eatggy.utiles;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.VideoView;

import androidx.annotation.Nullable;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.load.resource.gif.GifDrawable;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.Target;
import com.cscodetech.eatggy.R;
import com.cscodetech.eatggy.model.BannerModel;
import com.cscodetech.eatggy.model.ServicesBannerDatum;
import com.cscodetech.eatggy.retrofit.APIClient;
import com.cscodetech.eatggy.retrofit.GetResult;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import org.json.JSONObject;

import java.util.List;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;

public class BannerHelper implements GetResult.MyListener {

    private static final String TAG = "BannerHelper";
    
    public interface BannerLoadCallback {
        void onBannerLoaded(ServicesBannerDatum banner);
        void onBannerFailed(String error);
    }
    
    private Context context;
    private BannerLoadCallback callback;
    
    public BannerHelper(Context context) {
        this.context = context;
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
        
        try {
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("service_type", serviceType);
            jsonObject.put("type", type != null ? type : "");
            
            RequestBody bodyRequest = RequestBody.create(
                MediaType.parse("application/json"), 
                jsonObject.toString()
            );
            
            Call<JsonObject> call = APIClient.getInterface().getServicesBanner(bodyRequest);
            GetResult getResult = new GetResult();
            getResult.setMyListener(this);
            getResult.callForLogin(call, "banner");
            
        } catch (Exception e) {
            Log.e(TAG, "Error fetching banner: " + e.getMessage());
            if (callback != null) {
                callback.onBannerFailed(e.getMessage());
            }
        }
    }
    
    @Override
    public void callback(JsonObject result, String callNo) {
        try {
            if (callNo.equalsIgnoreCase("banner")) {
                Gson gson = new Gson();
                BannerModel bannerModel = gson.fromJson(result.toString(), BannerModel.class);
                
                if (bannerModel.getResult() != null && 
                    bannerModel.getResult().equalsIgnoreCase("true") &&
                    bannerModel.getServicesBannerData() != null && 
                    !bannerModel.getServicesBannerData().isEmpty()) {
                    
                    // Return the first banner
                    ServicesBannerDatum firstBanner = bannerModel.getServicesBannerData().get(0);
                    if (callback != null) {
                        callback.onBannerLoaded(firstBanner);
                    }
                } else {
                    if (callback != null) {
                        callback.onBannerFailed("No banners found");
                    }
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Error parsing banner response: " + e.getMessage());
            if (callback != null) {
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
        if (banner == null || banner.getImg() == null) {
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
            if (videoView != null) {
                videoView.setVisibility(View.GONE);
            }
            if (imageView != null) {
                imageView.setVisibility(View.VISIBLE);
                
                Glide.with(context)
                    .asGif()
                    .load(bannerUrl)
                    .placeholder(R.drawable.animationbg)
                    .error(R.drawable.animationbg)
                    .into(imageView);
            }
        } else {
            // Image format (png, jpg, etc.) - use Glide
            if (videoView != null) {
                videoView.setVisibility(View.GONE);
            }
            if (imageView != null) {
                imageView.setVisibility(View.VISIBLE);
                
                Glide.with(context)
                    .load(bannerUrl)
                    .placeholder(R.drawable.animationbg)
                    .error(R.drawable.animationbg)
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

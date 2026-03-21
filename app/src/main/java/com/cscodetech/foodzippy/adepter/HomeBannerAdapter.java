package com.cscodetech.foodzippy.adepter;

import android.content.Context;
import android.net.Uri;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.VideoView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.model.HomeBannerItem;
import com.cscodetech.foodzippy.retrofit.APIClient;

import java.util.List;

public class HomeBannerAdapter extends RecyclerView.Adapter<HomeBannerAdapter.BannerViewHolder> {

    private static final String TAG = "HomeBannerAdapter";
    private Context context;
    private List<HomeBannerItem> bannerList;
    private OnBannerClickListener clickListener;

    public interface OnBannerClickListener {
        void onBannerClick(HomeBannerItem banner);
    }

    public HomeBannerAdapter(Context context, List<HomeBannerItem> bannerList) {
        this.context = context;
        this.bannerList = bannerList;
    }

    public void setOnBannerClickListener(OnBannerClickListener listener) {
        this.clickListener = listener;
    }

    @NonNull
    @Override
    public BannerViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_api_banner, parent, false);
        return new BannerViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull BannerViewHolder holder, int position) {
        HomeBannerItem banner = bannerList.get(position);
        
        if (banner.getImg() == null || banner.getImg().isEmpty()) {
            Log.e(TAG, "Banner image URL is null or empty at position: " + position);
            return;
        }
        
        String bannerUrl = banner.getImg().startsWith("http") 
            ? banner.getImg() 
            : APIClient.baseUrl + "/" + banner.getImg();
        
        Log.d(TAG, "Loading banner: " + bannerUrl);
        
        String extension = getFileExtension(bannerUrl).toLowerCase();

        if (extension.equals("mp4") || extension.equals("webm") || extension.equals("3gp") || extension.equals("avi")) {
            // Video format
            holder.imageView.setVisibility(View.GONE);
            holder.videoView.setVisibility(View.VISIBLE);
            
            Uri videoUri = Uri.parse(bannerUrl);
            holder.videoView.setVideoURI(videoUri);
            holder.videoView.setOnPreparedListener(mp -> {
                mp.setLooping(true);
                mp.setVolume(0f, 0f);
                mp.start();
            });
            holder.videoView.start();
        } else if (extension.equals("gif")) {
            // GIF format
            holder.videoView.setVisibility(View.GONE);
            holder.imageView.setVisibility(View.VISIBLE);
            
            Glide.with(context)
                .asGif()
                .load(bannerUrl)
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .placeholder(R.drawable.animationbg)
                .error(R.drawable.animationbg)
                .into(holder.imageView);
        } else {
            // Image format (png, jpg, etc.)
            holder.videoView.setVisibility(View.GONE);
            holder.imageView.setVisibility(View.VISIBLE);
            
            Glide.with(context)
                .load(bannerUrl)
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .placeholder(R.drawable.animationbg)
                .error(R.drawable.animationbg)
                .into(holder.imageView);
        }

        // Set click listener if banner is clickable
        if (banner.getIsClickable() != null && banner.getIsClickable() && clickListener != null) {
            holder.itemView.setOnClickListener(v -> clickListener.onBannerClick(banner));
        }
    }

    @Override
    public int getItemCount() {
        return bannerList != null ? bannerList.size() : 0;
    }

    private String getFileExtension(String url) {
        if (url == null || url.isEmpty()) {
            return "";
        }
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

    public static class BannerViewHolder extends RecyclerView.ViewHolder {
        ImageView imageView;
        VideoView videoView;

        public BannerViewHolder(@NonNull View itemView) {
            super(itemView);
            imageView = itemView.findViewById(R.id.img_banner);
            videoView = itemView.findViewById(R.id.video_banner);
        }
    }
}

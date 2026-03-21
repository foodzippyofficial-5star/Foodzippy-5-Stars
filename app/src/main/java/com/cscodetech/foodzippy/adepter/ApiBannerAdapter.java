package com.cscodetech.foodzippy.adepter;

import android.content.Context;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.VideoView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.model.ServicesBannerDatum;
import com.cscodetech.foodzippy.retrofit.APIClient;

import java.util.List;

public class ApiBannerAdapter extends RecyclerView.Adapter<ApiBannerAdapter.BannerViewHolder> {

    private Context context;
    private List<ServicesBannerDatum> bannerList;

    public ApiBannerAdapter(Context context, List<ServicesBannerDatum> bannerList) {
        this.context = context;
        this.bannerList = bannerList;
    }

    @NonNull
    @Override
    public BannerViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_api_banner, parent, false);
        return new BannerViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull BannerViewHolder holder, int position) {
        ServicesBannerDatum banner = bannerList.get(position);
        String bannerUrl = APIClient.baseUrl + "/" + banner.getImg();
        String extension = getFileExtension(bannerUrl).toLowerCase();

        if (extension.equals("mp4") || extension.equals("webm") || extension.equals("3gp")) {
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
                .placeholder(R.drawable.animationbg)
                .error(R.drawable.animationbg)
                .into(holder.imageView);
        } else {
            // Image format (png, jpg, etc.)
            holder.videoView.setVisibility(View.GONE);
            holder.imageView.setVisibility(View.VISIBLE);
            
            Glide.with(context)
                .load(bannerUrl)
                .placeholder(R.drawable.animationbg)
                .error(R.drawable.animationbg)
                .into(holder.imageView);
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

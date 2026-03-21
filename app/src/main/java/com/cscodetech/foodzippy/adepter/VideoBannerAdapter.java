package com.cscodetech.foodzippy.adepter;

import android.content.Context;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.VideoView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.cscodetech.foodzippy.R;

public class VideoBannerAdapter extends RecyclerView.Adapter<VideoBannerAdapter.VideoViewHolder> {

    private Context context;
    private int videoResource;
    private int itemCount;

    public VideoBannerAdapter(Context context, int videoResource, int itemCount) {
        this.context = context;
        this.videoResource = videoResource;
        this.itemCount = itemCount;
    }

    @NonNull
    @Override
    public VideoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_video_banner, parent, false);
        return new VideoViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull VideoViewHolder holder, int position) {
        Uri videoUri = Uri.parse("android.resource://" + context.getPackageName() + "/" + videoResource);
        holder.videoView.setVideoURI(videoUri);
        
        holder.videoView.setOnPreparedListener(mp -> {
            mp.setLooping(true);
            mp.setVolume(0f, 0f); // Mute the video
            mp.start();
        });
        
        holder.videoView.start();
    }

    @Override
    public int getItemCount() {
        return itemCount;
    }

    public static class VideoViewHolder extends RecyclerView.ViewHolder {
        VideoView videoView;

        public VideoViewHolder(@NonNull View itemView) {
            super(itemView);
            videoView = itemView.findViewById(R.id.video_view);
        }
    }
}

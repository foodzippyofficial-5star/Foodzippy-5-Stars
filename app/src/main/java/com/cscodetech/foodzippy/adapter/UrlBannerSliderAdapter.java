package com.cscodetech.foodzippy.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.cscodetech.foodzippy.R;

import java.util.ArrayList;
import java.util.List;

public class UrlBannerSliderAdapter extends RecyclerView.Adapter<UrlBannerSliderAdapter.ViewHolder> {

    private final Context context;
    private final List<String> urls;

    public UrlBannerSliderAdapter(Context context, List<String> urls) {
        this.context = context;
        this.urls = urls != null ? new ArrayList<>(urls) : new ArrayList<>();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_banner_slider, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Glide.with(context)
                .load(urls.get(position))
                .placeholder(R.drawable.placeholder)
                .error(R.drawable.placeholder)
                .centerCrop()
                .into(holder.bannerImage);
    }

    @Override
    public int getItemCount() {
        return urls.size();
    }

    public void updateList(List<String> newUrls) {
        urls.clear();
        if (newUrls != null) urls.addAll(newUrls);
        notifyDataSetChanged();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        final ImageView bannerImage;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            bannerImage = itemView.findViewById(R.id.banner_image);
        }
    }
}

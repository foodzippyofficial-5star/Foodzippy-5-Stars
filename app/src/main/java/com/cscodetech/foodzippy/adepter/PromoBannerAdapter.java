package com.cscodetech.foodzippy.adepter;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.model.PromoBanner;
import com.cscodetech.foodzippy.retrofit.APIClient;

import java.util.List;

public class PromoBannerAdapter extends RecyclerView.Adapter<PromoBannerAdapter.BannerViewHolder> {

    private List<PromoBanner> bannerList;
    private OnBannerClickListener clickListener;

    public interface OnBannerClickListener {
        void onBannerClick(PromoBanner banner, int position);
    }

    public PromoBannerAdapter(List<PromoBanner> bannerList) {
        this.bannerList = bannerList;
    }

    public void setOnBannerClickListener(OnBannerClickListener listener) {
        this.clickListener = listener;
    }

    @NonNull
    @Override
    public BannerViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_promo_banner, parent, false);
        return new BannerViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull BannerViewHolder holder, int position) {
        PromoBanner banner = bannerList.get(position);
        
        holder.txtTitle.setText(banner.getTitle());
        holder.txtSubtitle.setText(banner.getSubtitle());
        
        // Load image - check if it's URL or resource ID
        if (banner.getBannerImg() != null && !banner.getBannerImg().isEmpty()) {
            // Load from URL
            String imageUrl = banner.getBannerImg().startsWith("http")
                ? banner.getBannerImg()
                : APIClient.baseUrl + "/" + banner.getBannerImg();
            Glide.with(holder.itemView.getContext())
                    .load(imageUrl)
                    .placeholder(R.drawable.placeholder)
                    .error(R.drawable.placeholder)
                    .centerCrop()
                    .into(holder.imgBackground);
        } else if (banner.getImageResId() != 0) {
            // Load from resource (for backward compatibility)
            holder.imgBackground.setImageResource(banner.getImageResId());
        } else {
            // Default placeholder
            holder.imgBackground.setImageResource(R.drawable.placeholder);
        }
        
        holder.itemView.setOnClickListener(v -> {
            if (clickListener != null) {
                clickListener.onBannerClick(banner, position);
            }
        });
    }

    @Override
    public int getItemCount() {
        return bannerList != null ? bannerList.size() : 0;
    }

    static class BannerViewHolder extends RecyclerView.ViewHolder {
        ImageView imgBackground;
        TextView txtTitle;
        TextView txtSubtitle;

        public BannerViewHolder(@NonNull View itemView) {
            super(itemView);
            imgBackground = itemView.findViewById(R.id.img_banner_background);
            txtTitle = itemView.findViewById(R.id.txt_banner_title);
            txtSubtitle = itemView.findViewById(R.id.txt_banner_subtitle);
        }
    }
}

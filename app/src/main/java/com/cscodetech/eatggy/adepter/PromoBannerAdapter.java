package com.cscodetech.eatggy.adepter;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.cscodetech.eatggy.R;
import com.cscodetech.eatggy.model.PromoBanner;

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
        holder.imgBackground.setImageResource(banner.getImageResId());
        
        // Background color removed to eliminate border effect around cards
        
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

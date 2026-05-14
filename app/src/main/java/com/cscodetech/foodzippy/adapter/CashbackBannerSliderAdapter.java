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
import com.cscodetech.foodzippy.model.CashbackBannerResponse;
import com.cscodetech.foodzippy.retrofit.APIClient;

import java.util.ArrayList;
import java.util.List;

public class CashbackBannerSliderAdapter extends RecyclerView.Adapter<CashbackBannerSliderAdapter.BannerViewHolder> {

    public interface OnBannerClickListener {
        void onBannerClick(CashbackBannerResponse.CashbackBannerItem item);
    }

    private final Context context;
    private final OnBannerClickListener onBannerClickListener;
    private final List<CashbackBannerResponse.CashbackBannerItem> bannerList;

    public CashbackBannerSliderAdapter(Context context,
                                       List<CashbackBannerResponse.CashbackBannerItem> bannerList,
                                       OnBannerClickListener onBannerClickListener) {
        this.context = context;
        this.bannerList = bannerList != null ? bannerList : new ArrayList<>();
        this.onBannerClickListener = onBannerClickListener;
    }

    @NonNull
    @Override
    public BannerViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_banner_slider, parent, false);
        return new BannerViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull BannerViewHolder holder, int position) {
        CashbackBannerResponse.CashbackBannerItem item = bannerList.get(position);
        String bannerPath = item != null ? item.getBannerImg() : null;
        if (bannerPath == null || bannerPath.trim().isEmpty()) {
            Glide.with(context)
                .load(R.drawable.placeholder)
                .centerCrop()
                .into(holder.bannerImage);
        } else {
            String imageUrl = bannerPath.startsWith("http")
                ? bannerPath
                : APIClient.baseUrl + bannerPath;

            Glide.with(context)
                .load(imageUrl)
                .placeholder(R.drawable.placeholder)
                .error(R.drawable.placeholder)
                .centerCrop()
                .into(holder.bannerImage);
        }

        holder.itemView.setOnClickListener(v -> {
            if (onBannerClickListener != null && item != null) {
                onBannerClickListener.onBannerClick(item);
            }
        });
    }

    @Override
    public int getItemCount() {
        return bannerList.size();
    }

    public void updateList(List<CashbackBannerResponse.CashbackBannerItem> newList) {
        List<CashbackBannerResponse.CashbackBannerItem> safeList = newList != null
                ? new ArrayList<>(newList)
                : new ArrayList<>();

        bannerList.clear();
        bannerList.addAll(safeList);
        notifyDataSetChanged();
    }

    public static class BannerViewHolder extends RecyclerView.ViewHolder {
        ImageView bannerImage;

        public BannerViewHolder(@NonNull View itemView) {
            super(itemView);
            bannerImage = itemView.findViewById(R.id.banner_image);
        }
    }
}

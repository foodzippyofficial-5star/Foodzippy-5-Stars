package com.cscodetech.foodzippy.adepter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.model.RestuarantDataItem;
import com.cscodetech.foodzippy.retrofit.APIClient;

import java.util.List;

public class PopularBrandAdapter extends RecyclerView.Adapter<PopularBrandAdapter.BrandViewHolder> {

    private Context context;
    private List<RestuarantDataItem> brandList;
    private OnBrandClickListener listener;

    public interface OnBrandClickListener {
        void onBrandClick(RestuarantDataItem brand);
    }

    public PopularBrandAdapter(Context context, List<RestuarantDataItem> brandList, OnBrandClickListener listener) {
        this.context = context;
        this.brandList = brandList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public BrandViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_popular_brand, parent, false);
        return new BrandViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull BrandViewHolder holder, int position) {
        RestuarantDataItem brand = brandList.get(position);
        
        // Set brand/restaurant name
        holder.txtBrandName.setText(brand.getRestTitle());
        
        // Load logo if available, otherwise fallback to rest_img
        String logoUrl = brand.getRestLogo();
        String imgUrl = brand.getRestImg();
        String imageUrl = (logoUrl != null && !logoUrl.isEmpty()) ? logoUrl : imgUrl;
        if (imageUrl != null && !imageUrl.isEmpty()) {
            if (!imageUrl.startsWith("http")) {
                imageUrl = APIClient.baseUrl + "/" + imageUrl;
            }
            Glide.with(context)
                    .load(imageUrl)
                    .placeholder(R.drawable.subs_cake)
                    .error(R.drawable.subs_cake)
                    .centerCrop()
                    .into(holder.imgBrand);
        }
        
        // Click listener
        holder.cardBrand.setOnClickListener(v -> {
            if (listener != null) {
                listener.onBrandClick(brand);
            }
        });
    }

    @Override
    public int getItemCount() {
        return brandList != null ? brandList.size() : 0;
    }

    public void updateData(List<RestuarantDataItem> newList) {
        this.brandList = newList;
        notifyDataSetChanged();
    }

    static class BrandViewHolder extends RecyclerView.ViewHolder {
        CardView cardBrand;
        ImageView imgBrand;
        TextView txtBrandName;

        public BrandViewHolder(@NonNull View itemView) {
            super(itemView);
            cardBrand = itemView.findViewById(R.id.card_brand);
            imgBrand = itemView.findViewById(R.id.img_brand);
            txtBrandName = itemView.findViewById(R.id.txt_brand_name);
        }
    }
}

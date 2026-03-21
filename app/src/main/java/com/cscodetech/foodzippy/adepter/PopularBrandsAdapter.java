package com.cscodetech.foodzippy.adepter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.model.RestuarantDataItem;
import com.cscodetech.foodzippy.retrofit.APIClient;

import java.util.List;

public class PopularBrandsAdapter extends RecyclerView.Adapter<PopularBrandsAdapter.ViewHolder> {

    private Context context;
    private List<RestuarantDataItem> brandList;
    private OnBrandClickListener listener;

    public interface OnBrandClickListener {
        void onBrandClick(String restaurantId, int position);
    }

    public PopularBrandsAdapter(Context context, List<RestuarantDataItem> brandList, OnBrandClickListener listener) {
        this.context = context;
        this.brandList = brandList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_popular_brand, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        RestuarantDataItem brand = brandList.get(position);

        // Set brand name
        holder.txtBrandName.setText(brand.getRestTitle());

        // Load brand image
        Glide.with(context)
                .load(APIClient.baseUrl + "/" + brand.getRestImg())
                .placeholder(R.drawable.placeholder)
                .into(holder.imgBrand);

        // Click listener
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onBrandClick(brand.getRestId(), position);
            }
        });
    }

    @Override
    public int getItemCount() {
        return brandList != null ? brandList.size() : 0;
    }

    public void updateList(List<RestuarantDataItem> newList) {
        if (newList != null) {
            this.brandList = newList;
            notifyDataSetChanged();
        }
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView imgBrand;
        TextView txtBrandName;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            imgBrand = itemView.findViewById(R.id.img_brand);
            txtBrandName = itemView.findViewById(R.id.txt_brand_name);
        }
    }
}

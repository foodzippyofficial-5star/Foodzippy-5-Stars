package com.cscodetech.foodzippy.adepter;

import android.content.Context;
import android.os.Build;
import android.text.Html;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.databinding.ItemCouponBinding; // Generated ViewBinding class
import com.cscodetech.foodzippy.model.CouponItem;
import com.cscodetech.foodzippy.retrofit.APIClient;

import java.util.List;

public class CouponAdp extends RecyclerView.Adapter<CouponAdp.MyViewHolder> {
    private Context mContext;
    private List<CouponItem> categoryList;

    public interface RecyclerTouchListener {
        public void onCouponItem(String titel, CouponItem couponItem);
    }

    public class MyViewHolder extends RecyclerView.ViewHolder {
        private final ItemCouponBinding binding; // ViewBinding instance

        public MyViewHolder(ItemCouponBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }

    public CouponAdp(Context mContext, List<CouponItem> categoryList) {
        this.mContext = mContext;
        this.categoryList = categoryList;
    }

    @Override
    public MyViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        ItemCouponBinding binding = ItemCouponBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new MyViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(final MyViewHolder holder, int position) {
        CouponItem item = categoryList.get(position);
        holder.binding.txtTitle.setText(item.getCouponTitle());
        holder.binding.txtSubtitle.setText(item.getSubtitle());
        holder.binding.txtCoupon.setText(item.getCouponCode());

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            holder.binding.txtDesc.setText(Html.fromHtml(item.getCDesc(), Html.FROM_HTML_MODE_COMPACT));
        } else {
            holder.binding.txtDesc.setText(Html.fromHtml(item.getCDesc()));
        }
        Glide.with(mContext).load(APIClient.baseUrl + "/" + item.getCImg()).into(holder.binding.imageView);
    }

    @Override
    public int getItemCount() {
        return categoryList.size();
    }
}
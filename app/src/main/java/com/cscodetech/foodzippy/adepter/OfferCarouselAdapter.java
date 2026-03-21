package com.cscodetech.foodzippy.adepter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.model.CouponItem;

import java.util.List;

public class OfferCarouselAdapter extends RecyclerView.Adapter<OfferCarouselAdapter.OfferVH> {

    private final List<CouponItem> items;

    public OfferCarouselAdapter(List<CouponItem> items) {
        this.items = items;
    }

    @NonNull
    @Override
    public OfferVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_offer_carousel, parent, false);
        return new OfferVH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull OfferVH holder, int position) {
        CouponItem item = items.get(position);

        // Title: coupon code or coupon title
        String code = item.getCouponCode();
        String title = item.getCouponTitle();
        holder.txtTitle.setText((code != null && !code.isEmpty()) ? code : (title != null ? title : "OFFER"));

        // Description
        String desc = item.getCDesc();
        if (desc != null && !desc.isEmpty()) {
            holder.txtDesc.setText(desc);
            holder.txtDesc.setVisibility(View.VISIBLE);
        } else {
            holder.txtDesc.setVisibility(View.GONE);
        }

        // Counter  e.g. "1/5"
        holder.txtCounter.setText((position + 1) + "/" + items.size());
    }

    @Override
    public int getItemCount() {
        return items != null ? items.size() : 0;
    }

    static class OfferVH extends RecyclerView.ViewHolder {
        TextView txtTitle, txtDesc, txtCounter;

        OfferVH(@NonNull View itemView) {
            super(itemView);
            txtTitle   = itemView.findViewById(R.id.txt_offer_title);
            txtDesc    = itemView.findViewById(R.id.txt_offer_desc);
            txtCounter = itemView.findViewById(R.id.txt_offer_counter);
        }
    }
}

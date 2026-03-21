package com.cscodetech.foodzippy.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.model.RestaurantOffer;

import java.util.List;

public class DineInOfferAdapter extends RecyclerView.Adapter<DineInOfferAdapter.ViewHolder> {

    private Context context;
    private List<RestaurantOffer> offerList;

    public DineInOfferAdapter(Context context, List<RestaurantOffer> offerList) {
        this.context = context;
        this.offerList = offerList;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_dine_in_offer, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        RestaurantOffer offer = offerList.get(position);

        holder.txtOfferTitle.setText(offer.getTitle());
        holder.txtOfferSubtitle.setText(offer.getSubtitle());

        // Show/hide sub offers
        if (offer.getSubOffer1() != null && !offer.getSubOffer1().isEmpty()) {
            holder.layoutSubOffer.setVisibility(View.VISIBLE);
            holder.txtSubOffer1.setText(offer.getSubOffer1());
            holder.txtSubOffer2.setText(offer.getSubOffer2());
        } else {
            holder.layoutSubOffer.setVisibility(View.GONE);
        }

        // Show/hide useful bits
        if (offer.isShowUsefulBits()) {
            holder.layoutUsefulBits.setVisibility(View.VISIBLE);
        } else {
            holder.layoutUsefulBits.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return offerList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView txtOfferTitle, txtOfferSubtitle;
        TextView txtSubOffer1, txtSubOffer2;
        LinearLayout layoutSubOffer, layoutUsefulBits;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            txtOfferTitle = itemView.findViewById(R.id.txt_offer_title);
            txtOfferSubtitle = itemView.findViewById(R.id.txt_offer_subtitle);
            txtSubOffer1 = itemView.findViewById(R.id.txt_sub_offer1);
            txtSubOffer2 = itemView.findViewById(R.id.txt_sub_offer2);
            layoutSubOffer = itemView.findViewById(R.id.layout_sub_offer);
            layoutUsefulBits = itemView.findViewById(R.id.layout_useful_bits);
        }
    }
}

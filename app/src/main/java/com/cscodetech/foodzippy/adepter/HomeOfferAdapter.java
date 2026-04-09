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
import com.cscodetech.foodzippy.model.HomeOffer;
import com.cscodetech.foodzippy.retrofit.APIClient;

import java.util.List;

public class HomeOfferAdapter extends RecyclerView.Adapter<HomeOfferAdapter.OfferViewHolder> {

    private Context context;
    private List<HomeOffer> offerList;
    private OnOfferClickListener clickListener;

    public interface OnOfferClickListener {
        void onOfferClick(HomeOffer offer, int position);
    }

    public HomeOfferAdapter(Context context, List<HomeOffer> offerList) {
        this.context = context;
        this.offerList = offerList;
    }

    public void setOnOfferClickListener(OnOfferClickListener listener) {
        this.clickListener = listener;
    }

    @NonNull
    @Override
    public OfferViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_home_offer, parent, false);
        return new OfferViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull OfferViewHolder holder, int position) {
        HomeOffer offer = offerList.get(position);
        
        // Set discount text
        if (offer.getDiscountText() != null && !offer.getDiscountText().isEmpty()) {
            holder.txtDiscount.setText(offer.getDiscountText());
        }
        
        // Use offer image as bottom icon (card background stays static like design)
        if (offer.getOfferImg() != null && !offer.getOfferImg().isEmpty()) {
            String imageUrl = APIClient.baseUrl + "/" + offer.getOfferImg();

            Glide.with(context)
                    .load(imageUrl)
                .fitCenter()
                    .into(holder.imgOfferIcon);
        } else {
            holder.imgOfferIcon.setImageResource(R.drawable.ic_offer);
        }
        
        holder.itemView.setOnClickListener(v -> {
            if (clickListener != null) {
                clickListener.onOfferClick(offer, position);
            }
        });
    }

    @Override
    public int getItemCount() {
        return offerList != null ? offerList.size() : 0;
    }

    static class OfferViewHolder extends RecyclerView.ViewHolder {
        ImageView imgOfferIcon;
        TextView txtDiscount;

        public OfferViewHolder(@NonNull View itemView) {
            super(itemView);
            imgOfferIcon = itemView.findViewById(R.id.img_offer_icon);
            txtDiscount = itemView.findViewById(R.id.txt_discount);
        }
    }
}

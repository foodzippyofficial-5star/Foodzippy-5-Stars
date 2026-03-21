package com.cscodetech.foodzippy.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.model.OffersDatum;

import java.util.List;

public class SpecialOfferAdapter extends RecyclerView.Adapter<SpecialOfferAdapter.ViewHolder> {

    private Context context;
    private List<OffersDatum> offerList;
    private OnOfferClickListener listener;

    public interface OnOfferClickListener {
        void onOfferClick(OffersDatum offer);
    }

    public SpecialOfferAdapter(Context context, List<OffersDatum> offerList, OnOfferClickListener listener) {
        this.context = context;
        this.offerList = offerList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_special_offer, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        OffersDatum offer = offerList.get(position);

        holder.txtTitle.setText(offer.getTitle());
        
        if (offer.getDescription() != null && !offer.getDescription().isEmpty()) {
            holder.txtDescription.setVisibility(View.VISIBLE);
            holder.txtDescription.setText(offer.getDescription());
        } else {
            holder.txtDescription.setVisibility(View.GONE);
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onOfferClick(offer);
            }
        });
    }

    @Override
    public int getItemCount() {
        return offerList != null ? offerList.size() : 0;
    }

    public void updateData(List<OffersDatum> newList) {
        this.offerList = newList;
        notifyDataSetChanged();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView txtTitle, txtDescription;
        CardView cardOffer;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            txtTitle = itemView.findViewById(R.id.txt_offer_title);
            txtDescription = itemView.findViewById(R.id.txt_offer_description);
            cardOffer = itemView.findViewById(R.id.card_offer);
        }
    }
}

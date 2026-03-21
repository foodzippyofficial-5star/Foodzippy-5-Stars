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
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.model.Facility;
import com.cscodetech.foodzippy.retrofit.APIClient;

import java.util.List;

public class FacilityAdapter extends RecyclerView.Adapter<FacilityAdapter.ViewHolder> {

    private Context context;
    private List<Facility> facilityList;
    private OnFacilityClickListener listener;

    public interface OnFacilityClickListener {
        void onFacilityClick(Facility facility, int position);
    }

    public FacilityAdapter(Context context, List<Facility> facilityList, OnFacilityClickListener listener) {
        this.context = context;
        this.facilityList = facilityList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_facility, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Facility facility = facilityList.get(position);

        // Set title
        holder.txtTitle.setText(facility.getTitle());

        // Load image with Glide
        String imageUrl = APIClient.baseUrl + "/" + facility.getImg();
        Glide.with(context)
                .load(imageUrl)
                .placeholder(R.drawable.ic_user)
                .error(R.drawable.ic_user)
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .into(holder.imgFacility);

        // Click listener
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onFacilityClick(facility, position);
            }
        });
    }

    @Override
    public int getItemCount() {
        return facilityList != null ? facilityList.size() : 0;
    }

    public void updateList(List<Facility> newList) {
        this.facilityList = newList;
        notifyDataSetChanged();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView imgFacility;
        TextView txtTitle;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            imgFacility = itemView.findViewById(R.id.img_facility);
            txtTitle = itemView.findViewById(R.id.txt_facility_title);
        }
    }
}

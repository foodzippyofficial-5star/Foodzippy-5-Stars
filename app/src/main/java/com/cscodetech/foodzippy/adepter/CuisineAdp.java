package com.cscodetech.foodzippy.adepter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.model.CatlistItem;
import com.cscodetech.foodzippy.retrofit.APIClient;

import java.util.List;

public class CuisineAdp extends RecyclerView.Adapter<CuisineAdp.MyViewHolder> {
    private Context mContext;
    private List<CatlistItem> cuisineList;
    private int selectedPosition = -1;
    private CuisineClickListener listener;
    // Keep original ordering so we can restore on deselect
    private List<CatlistItem> originalList;

    public interface CuisineClickListener {
        void onCuisineSelected(String catId, String title, int position);
        void onCuisineDeselected();
    }

    public class MyViewHolder extends RecyclerView.ViewHolder {
        public TextView cuisineName;
        public ImageView cuisineImage;
        public View selectionBorder;
        public FrameLayout layoutTick;

        public MyViewHolder(View view) {
            super(view);
            cuisineName = view.findViewById(R.id.txt_cuisine_name);
            cuisineImage = view.findViewById(R.id.img_cuisine);
            selectionBorder = view.findViewById(R.id.view_selection_border);
            layoutTick = view.findViewById(R.id.layout_tick);
        }
    }

    public CuisineAdp(Context mContext, List<CatlistItem> cuisineList, CuisineClickListener listener) {
        this.mContext = mContext;
        this.cuisineList = cuisineList;
        // create a copy to preserve original order
        if (cuisineList != null) {
            this.originalList = new java.util.ArrayList<>(cuisineList);
        } else {
            this.originalList = new java.util.ArrayList<>();
        }
        this.listener = listener;
    }

    @Override
    public MyViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View itemView = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_cuisine, parent, false);
        return new MyViewHolder(itemView);
    }

    @Override
    public void onBindViewHolder(final MyViewHolder holder, int position) {
        CatlistItem cuisine = cuisineList.get(position);
        holder.cuisineName.setText(cuisine.getTitle());
        
        // Load image from API with base URL
        if (cuisine.getCatImg() != null && !cuisine.getCatImg().isEmpty()) {
            Glide.with(mContext)
                    .load(APIClient.baseUrl + "/" + cuisine.getCatImg())
                    .thumbnail(Glide.with(mContext).load(R.drawable.animationbg))
                    .placeholder(R.drawable.pizza)
                    .error(R.drawable.pizza)
                    .into(holder.cuisineImage);
        } else {
            holder.cuisineImage.setImageResource(R.drawable.pizza);
        }

        // Handle selection state
        if (selectedPosition == position) {
            holder.selectionBorder.setVisibility(View.VISIBLE);
            holder.layoutTick.setVisibility(View.VISIBLE);
            holder.cuisineName.setTextColor(mContext.getResources().getColor(R.color.colorPrimary));
        } else {
            holder.selectionBorder.setVisibility(View.GONE);
            holder.layoutTick.setVisibility(View.GONE);
            holder.cuisineName.setTextColor(0xFF666666);
        }

        // Click listener
        holder.itemView.setOnClickListener(v -> {
            int clickedPosition = holder.getAdapterPosition();
            if (clickedPosition == RecyclerView.NO_POSITION) return;

            if (selectedPosition == clickedPosition) {
                // Deselect: restore original ordering
                selectedPosition = -1;
                // restore list to original order
                cuisineList.clear();
                cuisineList.addAll(originalList);
                notifyDataSetChanged();
                if (listener != null) listener.onCuisineDeselected();
            } else {
                // Select new item: move it to first position
                CatlistItem item = cuisineList.remove(clickedPosition);
                cuisineList.add(0, item);
                // update originalList to remain unchanged so we can restore later
                selectedPosition = 0;
                notifyDataSetChanged();
                if (listener != null) listener.onCuisineSelected(item.getId(), item.getTitle(), 0);
            }
        });
    }

    @Override
    public int getItemCount() {
        return cuisineList.size();
    }

    public void clearSelection() {
        int oldPosition = selectedPosition;
        selectedPosition = -1;
        if (oldPosition != -1) {
            notifyItemChanged(oldPosition);
        }
    }

    // Public API to set selection by adapter position
    public void setSelectedPosition(int position) {
        if (position < -1) return;
        // restore to original first
        cuisineList.clear();
        cuisineList.addAll(originalList);
        if (position == -1) {
            selectedPosition = -1;
            notifyDataSetChanged();
            return;
        }
        if (position >= cuisineList.size()) position = cuisineList.size() - 1;
        // move chosen to first
        CatlistItem item = cuisineList.remove(position);
        cuisineList.add(0, item);
        selectedPosition = 0;
        notifyDataSetChanged();
    }

    // Public API to set selection by category id
    public void setSelectedById(String catId) {
        if (catId == null) {
            clearSelection();
            return;
        }
        // Try to find index in original list to keep behavior consistent
        int idx = -1;
        for (int i = 0; i < originalList.size(); i++) {
            CatlistItem item = originalList.get(i);
            if (item != null && catId.equals(item.getId())) {
                idx = i;
                break;
            }
        }
        if (idx == -1) {
            clearSelection();
            return;
        }
        // restore original then move the found item to front
        cuisineList.clear();
        cuisineList.addAll(originalList);
        CatlistItem item = cuisineList.remove(idx);
        cuisineList.add(0, item);
        selectedPosition = 0;
        notifyDataSetChanged();
        return;
    }
}

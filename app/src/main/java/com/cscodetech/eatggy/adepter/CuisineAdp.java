package com.cscodetech.eatggy.adepter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.cscodetech.eatggy.R;
import com.cscodetech.eatggy.model.CatlistItem;

import java.util.List;

public class CuisineAdp extends RecyclerView.Adapter<CuisineAdp.MyViewHolder> {
    private Context mContext;
    private List<CatlistItem> cuisineList;
    private int selectedPosition = -1;
    private CuisineClickListener listener;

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
        
        // Load image from API
        if (cuisine.getCatImg() != null && !cuisine.getCatImg().isEmpty()) {
            Glide.with(mContext)
                    .load(cuisine.getCatImg())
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
                // Deselect if clicking on already selected item
                int oldPosition = selectedPosition;
                selectedPosition = -1;
                notifyItemChanged(oldPosition);
                if (listener != null) {
                    listener.onCuisineDeselected();
                }
            } else {
                // Select new item
                int oldPosition = selectedPosition;
                selectedPosition = clickedPosition;
                if (oldPosition != -1) {
                    notifyItemChanged(oldPosition);
                }
                notifyItemChanged(selectedPosition);
                if (listener != null) {
                    listener.onCuisineSelected(cuisine.getId(), cuisine.getTitle(), clickedPosition);
                }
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
}

package com.cscodetech.eatggy.adepter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import com.cscodetech.eatggy.R;
import com.cscodetech.eatggy.model.CatlistItem;

import java.util.List;

public class CuisineAdp extends RecyclerView.Adapter<CuisineAdp.MyViewHolder> {
    private Context mContext;
    private List<CatlistItem> cuisineList;

    public class MyViewHolder extends RecyclerView.ViewHolder {
        public TextView cuisineName;
        public ImageView cuisineImage;

        public MyViewHolder(View view) {
            super(view);
            cuisineName = view.findViewById(R.id.txt_cuisine_name);
            cuisineImage = view.findViewById(R.id.img_cuisine);
        }
    }

    public CuisineAdp(Context mContext, List<CatlistItem> cuisineList) {
        this.mContext = mContext;
        this.cuisineList = cuisineList;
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
        // Use pizza image for all cuisines
        holder.cuisineImage.setImageResource(R.drawable.pizza);
    }

    @Override
    public int getItemCount() {
        return Math.min(cuisineList.size(), 8); // Show max 8 items (2 rows of 4)
    }
}

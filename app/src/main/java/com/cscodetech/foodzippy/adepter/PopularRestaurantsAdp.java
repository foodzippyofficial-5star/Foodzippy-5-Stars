package com.cscodetech.foodzippy.adepter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.databinding.ItemPopularrestorentBinding; // Generated ViewBinding class
import com.cscodetech.foodzippy.model.RestuarantDataItem;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.utiles.SessionManager;

import java.util.List;

public class PopularRestaurantsAdp extends RecyclerView.Adapter<PopularRestaurantsAdp.MyViewHolder> {
    private Context mContext;
    private List<RestuarantDataItem> categoryList;
    private RecyclerTouchListener listener;
    SessionManager sessionManager;

    public interface RecyclerTouchListener {
        public void onPopularRestaurantsItem(String rid, int position);
    }

    public class MyViewHolder extends RecyclerView.ViewHolder {
        private final ItemPopularrestorentBinding binding; // ViewBinding instance

        public MyViewHolder(ItemPopularrestorentBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }

    public PopularRestaurantsAdp(Context mContext, List<RestuarantDataItem> categoryList, final RecyclerTouchListener listener) {
        this.mContext = mContext;
        this.categoryList = categoryList;
        this.listener = listener;
        sessionManager = new SessionManager(mContext);
    }

    @Override
    public MyViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        ItemPopularrestorentBinding binding = ItemPopularrestorentBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new MyViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(final MyViewHolder holder, int position) {
        RestuarantDataItem item = categoryList.get(position);
        holder.binding.txtTitle.setText(item.getRestTitle());
        holder.binding.txtRating.setText(item.getRestRating());
        holder.binding.txtTime.setText(item.getRestDeliverytime() + " " + mContext.getResources().getString(R.string.mins));
        holder.binding.txtRsdesc.setText(item.getRestSdesc());

        Glide.with(mContext).load(APIClient.baseUrl + "/" + item.getRestImg()).thumbnail(Glide.with(mContext).load(R.drawable.animationbg)).into(holder.binding.imageView);

        holder.binding.lvlItmeclik.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int currentPosition = holder.getAdapterPosition();
                if (currentPosition != RecyclerView.NO_POSITION && listener != null) {
                    RestuarantDataItem clickedItem = categoryList.get(currentPosition);
                    listener.onPopularRestaurantsItem(clickedItem.getRestId(), currentPosition);
                }
            }
        });
    }

    @Override
    public int getItemCount() {
        return categoryList != null ? categoryList.size() : 0;
    }
    
    // Method to update the list and refresh the adapter
    public void updateList(List<RestuarantDataItem> newList) {
        if (newList != null) {
            this.categoryList = newList;
            notifyDataSetChanged();
        }
    }
}
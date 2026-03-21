package com.cscodetech.foodzippy.adepter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.databinding.ItemReviewBinding; // Generated ViewBinding class
import com.cscodetech.foodzippy.model.ReviewDatum;

import java.util.List;

public class ReviewAdp extends RecyclerView.Adapter<ReviewAdp.MyViewHolder> {

    private List<ReviewDatum> reviewData;

    public class MyViewHolder extends RecyclerView.ViewHolder {
        private final ItemReviewBinding binding; // ViewBinding instance

        public MyViewHolder(ItemReviewBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }

    public ReviewAdp(List<ReviewDatum> categoryList) {
        this.reviewData = categoryList;
    }

    @Override
    public MyViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        ItemReviewBinding binding = ItemReviewBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new MyViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(final MyViewHolder holder, int position) {
        ReviewDatum item = reviewData.get(position);
        holder.binding.txtTitle.setText(item.getName() + " Wrote a " + item.getRestReview() + " star review");
        holder.binding.txtReview.setText(item.getRestReview());
        holder.binding.txtSubtitle.setText(item.getReviewTitle());
        holder.binding.txtDesc.setText(item.getOrderItems());
    }

    @Override
    public int getItemCount() {
        return reviewData.size();
    }
}
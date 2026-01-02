package com.cscodetech.eatggy.adepter;

import static com.cscodetech.eatggy.utiles.SessionManager.currency;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.cscodetech.eatggy.R;
import com.cscodetech.eatggy.databinding.ItemRestorentBinding; // Generated ViewBinding class
import com.cscodetech.eatggy.model.RestuarantDataItem;
import com.cscodetech.eatggy.retrofit.APIClient;
import com.cscodetech.eatggy.utiles.SessionManager;

import java.util.List;

public class RestaurantsAdp extends RecyclerView.Adapter<RestaurantsAdp.MyViewHolder> {
    private Context mContext;
    private List<RestuarantDataItem> categoryList;
    private RecyclerTouchListener listener;
    SessionManager sessionManager;

    public interface RecyclerTouchListener {
        public void onRestaurantsItem(String rid, int position);
    }

    public class MyViewHolder extends RecyclerView.ViewHolder {
        private final ItemRestorentBinding binding; // ViewBinding instance

        public MyViewHolder(ItemRestorentBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }

    public RestaurantsAdp(Context mContext, List<RestuarantDataItem> categoryList, final RecyclerTouchListener listener) {
        this.mContext = mContext;
        this.categoryList = categoryList;
        this.listener = listener;
        sessionManager = new SessionManager(mContext);
    }

    @Override
    public MyViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        ItemRestorentBinding binding = ItemRestorentBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new MyViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(final MyViewHolder holder, int position) {
        RestuarantDataItem item = categoryList.get(position);
        holder.binding.txtTitle.setText(item.getRestTitle());
        holder.binding.txtStar.setText(item.getRestRating());
        holder.binding.txtSdesc.setText(item.getRestSdesc());

        holder.binding.txtLocation.setText(item.getRestFullAddress() + " | " + item.getRestDistance());
        holder.binding.txtTime.setText(item.getRestDeliverytime() + " " + mContext.getResources().getString(R.string.mins));
        holder.binding.txtPrice.setText(sessionManager.getStringData(currency) + " " + item.getRestCostfortwo() + " " + mContext.getResources().getString(R.string.fortwo));

        Glide.with(mContext).load(APIClient.baseUrl + "/" + item.getRestImg()).thumbnail(Glide.with(mContext).load(R.drawable.animationbg)).into(holder.binding.imageView);

        holder.binding.lvlItmeclik.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int currentPosition = holder.getAdapterPosition();
                if (currentPosition != RecyclerView.NO_POSITION && listener != null) {
                    RestuarantDataItem clickedItem = categoryList.get(currentPosition);
                    listener.onRestaurantsItem(clickedItem.getRestId(), currentPosition);
                }
            }
        });
        if (item.getCouTitle() != null && !item.getCouTitle().isEmpty()) {
            holder.binding.lvlOfferdata.setVisibility(View.VISIBLE);
            holder.binding.txtOffertitle.setVisibility(View.VISIBLE);
            holder.binding.txtOffers.setText("" + item.getCouSubtitle());
            holder.binding.txtOffertitle.setText("" + item.getCouTitle());
        } else {
            holder.binding.lvlOfferdata.setVisibility(View.GONE);
            holder.binding.txtOffertitle.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return categoryList != null ? categoryList.size() : 0;
    }
}
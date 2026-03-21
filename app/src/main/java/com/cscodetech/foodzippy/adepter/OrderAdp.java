package com.cscodetech.foodzippy.adepter;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.activity.RatesActivity;
import com.cscodetech.foodzippy.databinding.ItemOrderBinding; // Generated ViewBinding class
import com.cscodetech.foodzippy.map.OrderTrackerActivity;
import com.cscodetech.foodzippy.model.OrderHistoryItem;
import com.cscodetech.foodzippy.utiles.SessionManager;

import java.util.List;

public class OrderAdp extends RecyclerView.Adapter<OrderAdp.MyViewHolder> {
    private Context mContext;
    private List<OrderHistoryItem> itemList;
    private RecyclerTouchListener listener;
    SessionManager sessionManager;

    public interface RecyclerTouchListener {
        public void onOrderItem(String oid);
    }

    public class MyViewHolder extends RecyclerView.ViewHolder {
        private final ItemOrderBinding binding; // ViewBinding instance

        public MyViewHolder(ItemOrderBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }

    public OrderAdp(Context mContext, List<OrderHistoryItem> categoryList, final RecyclerTouchListener listener) {
        this.mContext = mContext;
        this.itemList = categoryList;
        this.listener = listener;
        sessionManager = new SessionManager(mContext);
    }

    @Override
    public MyViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        ItemOrderBinding binding = ItemOrderBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new MyViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(final MyViewHolder holder, int position) {
        OrderHistoryItem item = itemList.get(position);
        holder.binding.txtRtitle.setText("" + item.getRestName());
        holder.binding.txtLocation.setText("" + item.getRestLandmark());
        holder.binding.txtTotoal.setText(sessionManager.getStringData(SessionManager.currency) + item.getOrderTotal());
        holder.binding.txtPtitle.setText("" + item.getOrderItems());
        holder.binding.txtDates.setText("" + item.getOrderCompleteDate());
        if (item.getOStatus().equalsIgnoreCase("Pending") || item.getOStatus().equalsIgnoreCase("Processing") || item.getOStatus().equalsIgnoreCase("On Route")) {
            holder.binding.txtTrackorder.setVisibility(View.VISIBLE);
            holder.binding.txtDelivery.setVisibility(View.GONE);
            holder.binding.txtOrderrates.setVisibility(View.GONE);
        } else {
            holder.binding.txtTrackorder.setVisibility(View.GONE);
            holder.binding.txtDelivery.setVisibility(View.VISIBLE);

            holder.binding.txtDtitle.setVisibility(View.VISIBLE);
            holder.binding.txtRrtitle.setVisibility(View.VISIBLE);

            if (item.getRiderRate() == 0) {
                holder.binding.txtOrderrates.setVisibility(View.VISIBLE);
                holder.binding.txtDtitle.setText(R.string.youhavetrate);
            } else {
                holder.binding.txtDrates.setVisibility(View.VISIBLE);
                holder.binding.txtDrates.setText("" + item.getRiderRate() + "    |    " + item.getRiderText());
                holder.binding.txtDtitle.setText(R.string.yourrationg);
            }
            if (item.getRestRate() == 0) {
                holder.binding.txtRrates.setVisibility(View.GONE);
                holder.binding.txtRrtitle.setText(R.string.youhavetratedthis);
            } else {
                holder.binding.txtRrates.setVisibility(View.VISIBLE);
                holder.binding.txtRrates.setText("" + item.getRestRate() + "    |    " + item.getRestText());
                holder.binding.txtRrtitle.setText(R.string.yourfoodrating);
            }
        }

        holder.binding.lvlItemclick.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                listener.onOrderItem(item.getOrderId());
            }
        });
        holder.binding.txtTrackorder.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                mContext.startActivity(new Intent(mContext, OrderTrackerActivity.class).putExtra("oid", item.getOrderId()));
            }
        });
        holder.binding.txtOrderrates.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                mContext.startActivity(new Intent(mContext, RatesActivity.class).putExtra("oid", item.getOrderId()));
            }
        });
    }

    @Override
    public int getItemCount() {
        return itemList.size();
    }
}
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
import com.cscodetech.foodzippy.model.ImportantItem;
import com.cscodetech.foodzippy.retrofit.APIClient;

import java.util.List;

public class ImportantItemsAdapter extends RecyclerView.Adapter<ImportantItemsAdapter.ViewHolder> {

    private final Context context;
    private final List<ImportantItem> items;
    private OnItemClickListener listener;

    public interface OnItemClickListener {
        void onItemClick(ImportantItem item);
    }

    public ImportantItemsAdapter(Context context, List<ImportantItem> items) {
        this.context = context;
        this.items = items;
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_home_offer, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ImportantItem item = items.get(position);

        holder.txtName.setText(item.getItemName());
        holder.txtPrice.setText("₹" + item.getPrice());

        String imageUrl = APIClient.baseUrl + item.getImage();
        Glide.with(context)
                .load(imageUrl)
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .placeholder(R.drawable.ic_offer)
                .error(R.drawable.ic_offer)
                .centerCrop()
                .into(holder.imgItem);

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onItemClick(item);
        });
    }

    @Override
    public int getItemCount() {
        return items != null ? items.size() : 0;
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView imgItem;
        TextView txtName;
        TextView txtPrice;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            imgItem = itemView.findViewById(R.id.img_offer_icon);
            txtName = itemView.findViewById(R.id.txt_discount);
            txtPrice = itemView.findViewById(R.id.txt_price);
        }
    }
}

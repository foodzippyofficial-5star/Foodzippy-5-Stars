package com.cscodetech.eatggy.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cscodetech.eatggy.R;

import java.util.ArrayList;
import java.util.List;

public class ReorderFragment extends Fragment {

    private RecyclerView recyclerView;
    private ReorderAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_reorder, container, false);
        
        recyclerView = view.findViewById(R.id.recycler_reorder);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        
        // Create sample data (at least 2 items)
        List<ReorderItem> items = new ArrayList<>();
        items.add(new ReorderItem("Bakingo", "20-25 mins", "Items at ₹99", "Chocolate Cake", "₹199"));
        items.add(new ReorderItem("Bakingo", "20-25 mins", "Items at ₹99", "Chocolate Cake", "₹199"));
        
        adapter = new ReorderAdapter(items);
        recyclerView.setAdapter(adapter);
        
        // Back button
        view.findViewById(R.id.img_back).setOnClickListener(v -> {
            if (getActivity() != null) {
                getActivity().onBackPressed();
            }
        });
        
        return view;
    }

    // Inner classes for data model and adapter
    static class ReorderItem {
        String restaurant;
        String time;
        String items;
        String itemName;
        String price;

        ReorderItem(String restaurant, String time, String items, String itemName, String price) {
            this.restaurant = restaurant;
            this.time = time;
            this.items = items;
            this.itemName = itemName;
            this.price = price;
        }
    }

    static class ReorderAdapter extends RecyclerView.Adapter<ReorderAdapter.ViewHolder> {
        private List<ReorderItem> items;

        ReorderAdapter(List<ReorderItem> items) {
            this.items = items;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_reorder, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            ReorderItem item = items.get(position);
            holder.txtRestaurant.setText(item.restaurant);
            holder.txtTime.setText("• " + item.time);
            holder.txtItems.setText(item.items);
            holder.txtItemName.setText(item.itemName);
            holder.txtPrice.setText(item.price);
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        static class ViewHolder extends RecyclerView.ViewHolder {
            android.widget.TextView txtRestaurant;
            android.widget.TextView txtTime;
            android.widget.TextView txtItems;
            android.widget.TextView txtItemName;
            android.widget.TextView txtPrice;

            ViewHolder(@NonNull View itemView) {
                super(itemView);
                txtRestaurant = itemView.findViewById(R.id.txt_restaurant);
                txtTime = itemView.findViewById(R.id.txt_time);
                txtItems = itemView.findViewById(R.id.txt_items);
                txtItemName = itemView.findViewById(R.id.txt_item_name);
                txtPrice = itemView.findViewById(R.id.txt_price);
            }
        }
    }
}

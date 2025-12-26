package com.cscodetech.eatggy.activity;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cscodetech.eatggy.R;
import com.cscodetech.eatggy.databinding.ActivityRefundsBinding;
import com.cscodetech.eatggy.databinding.RefundItemBinding;
import com.cscodetech.eatggy.utiles.SessionManager;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class RefundsActivity extends BaseActivity {
    private ActivityRefundsBinding binding;
    private SessionManager sessionManager;
    private List<RefundItem> refundList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRefundsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        sessionManager = new SessionManager(this);

        // Set current date
        SimpleDateFormat dateFormat = new SimpleDateFormat("'Today,' d MMM yyyy", Locale.getDefault());
        binding.txtDate.setText(dateFormat.format(new Date()));

        // Back button
        binding.imgBack.setOnClickListener(v -> finish());

        // Setup RecyclerView
        binding.recyclerRefunds.setLayoutManager(new LinearLayoutManager(this));
        binding.recyclerRefunds.setItemAnimator(new DefaultItemAnimator());

        // Load static refund data
        loadStaticRefunds();
    }

    private void loadStaticRefunds() {
        refundList = new ArrayList<>();
        
        // Create static refund items
        RefundItem refund1 = new RefundItem(
            "Refund for order from food zippy",
            "09:21 PM",
            "+₹383"
        );
        refundList.add(refund1);

        RefundItem refund2 = new RefundItem(
            "Refund for order from food zippy",
            "09:21 PM",
            "+₹383"
        );
        refundList.add(refund2);

        // Set adapter
        if (!refundList.isEmpty()) {
            binding.recyclerRefunds.setVisibility(View.VISIBLE);
            binding.lvlEmpty.setVisibility(View.GONE);
            RefundAdapter adapter = new RefundAdapter(refundList);
            binding.recyclerRefunds.setAdapter(adapter);
        } else {
            binding.recyclerRefunds.setVisibility(View.GONE);
            binding.lvlEmpty.setVisibility(View.VISIBLE);
        }
    }

    // Refund Item Model
    public static class RefundItem {
        private String title;
        private String time;
        private String amount;

        public RefundItem(String title, String time, String amount) {
            this.title = title;
            this.time = time;
            this.amount = amount;
        }

        public String getTitle() { return title; }
        public String getTime() { return time; }
        public String getAmount() { return amount; }
    }

    // Refund Adapter
    public class RefundAdapter extends RecyclerView.Adapter<RefundAdapter.ViewHolder> {
        private final List<RefundItem> items;

        public RefundAdapter(List<RefundItem> items) {
            this.items = items;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            RefundItemBinding binding = RefundItemBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false
            );
            return new ViewHolder(binding);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            RefundItem item = items.get(position);
            holder.binding.txtRefundTitle.setText(item.getTitle());
            holder.binding.txtRefundTime.setText(item.getTime());
            holder.binding.txtRefundAmount.setText(item.getAmount());
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        public class ViewHolder extends RecyclerView.ViewHolder {
            RefundItemBinding binding;

            public ViewHolder(RefundItemBinding binding) {
                super(binding.getRoot());
                this.binding = binding;
            }
        }
    }
}

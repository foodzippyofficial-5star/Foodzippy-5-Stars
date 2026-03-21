package com.cscodetech.foodzippy.adepter;

import android.graphics.Typeface;
import android.os.Build;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.res.ResourcesCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.model.ProfileMenuItem;

import java.util.List;

public class ProfileMenuAdapter extends RecyclerView.Adapter<ProfileMenuAdapter.MenuViewHolder> {

    private List<ProfileMenuItem> menuItems;
    private OnMenuItemClickListener listener;

    public interface OnMenuItemClickListener {
        void onMenuItemClick(ProfileMenuItem item);
    }

    public ProfileMenuAdapter(List<ProfileMenuItem> menuItems, OnMenuItemClickListener listener) {
        this.menuItems = menuItems;
        this.listener = listener;
    }

    @NonNull
    @Override
    public MenuViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_profile_menu, parent, false);
        return new MenuViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MenuViewHolder holder, int position) {
        ProfileMenuItem item = menuItems.get(position);
        
        // Use Glide to load image safely (handles large images properly)
        Glide.with(holder.itemView.getContext())
                .load(item.getIconResId())
                .override(100, 100) // Resize to small icon size
                .centerCrop()
                .into(holder.iconImageView);
        
        holder.titleTextView.setText(item.getTitle());
        
        // Set font weight to regular (400) for "Foodzippy SBI Bank Credit Card" item
        if (item.getTitle().equalsIgnoreCase("Foodzippy SBI Bank Credit Card")) {
            // Load the regular font explicitly
            Typeface regularFont = ResourcesCompat.getFont(holder.itemView.getContext(), R.font.gilroyregular);
            holder.titleTextView.setTypeface(regularFont, Typeface.NORMAL);
            
            // For API 28+, also set font weight explicitly
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                holder.titleTextView.setTypeface(Typeface.create(regularFont, 400, false));
            }
        } else {
            // Keep default styling for other items
            Typeface regularFont = ResourcesCompat.getFont(holder.itemView.getContext(), R.font.gilroyregular);
            holder.titleTextView.setTypeface(regularFont);
        }
        
        // Show divider for all items except the last one
        if (position == menuItems.size() - 1) {
            holder.divider.setVisibility(View.GONE);
        } else {
            holder.divider.setVisibility(View.VISIBLE);
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onMenuItemClick(item);
            }
        });
    }

    @Override
    public int getItemCount() {
        return menuItems.size();
    }

    static class MenuViewHolder extends RecyclerView.ViewHolder {
        ImageView iconImageView;
        TextView titleTextView;
        ImageView chevronImageView;
        View divider;

        public MenuViewHolder(@NonNull View itemView) {
            super(itemView);
            iconImageView = itemView.findViewById(R.id.menu_icon);
            titleTextView = itemView.findViewById(R.id.menu_title);
            chevronImageView = itemView.findViewById(R.id.menu_chevron);
            divider = itemView.findViewById(R.id.menu_divider);
        }
    }
}

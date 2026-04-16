package com.cscodetech.foodzippy.adapter;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.cscodetech.foodzippy.R;

import java.util.List;

public class TimeSlotAdapter extends RecyclerView.Adapter<TimeSlotAdapter.TimeSlotViewHolder> {

    private Context context;
    private List<TimeSlot> timeSlots;
    private int selectedPosition = -1;
    private OnTimeSlotClickListener listener;

    public interface OnTimeSlotClickListener {
        void onTimeSlotClick(TimeSlot timeSlot, int position);
    }

    public TimeSlotAdapter(Context context, List<TimeSlot> timeSlots, OnTimeSlotClickListener listener) {
        this.context = context;
        this.timeSlots = timeSlots;
        this.listener = listener;
    }

    @NonNull
    @Override
    public TimeSlotViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_time_slot, parent, false);
        return new TimeSlotViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TimeSlotViewHolder holder, int position) {
        TimeSlot slot = timeSlots.get(position);
        holder.txtTime.setText(slot.getDisplayTime());
        
        // Show offer text if available
        if (slot.getOfferText() != null && !slot.getOfferText().isEmpty()) {
            holder.txtOffer.setText(slot.getOfferText());
            holder.txtOffer.setVisibility(View.VISIBLE);
        } else {
            holder.txtOffer.setVisibility(View.GONE);
        }

        // If selected slot becomes disabled, clear stale selection.
        if (selectedPosition == position && !slot.isEnabled()) {
            selectedPosition = -1;
        }

        // Update selection and enabled state styling
        if (!slot.isEnabled()) {
            holder.layoutTimeSlot.setBackgroundResource(R.drawable.time_slot_unselected_bg);
            holder.layoutTimeSlot.setAlpha(0.45f);
            holder.txtTime.setTextColor(Color.parseColor("#9E9E9E"));
            holder.txtOffer.setTextColor(Color.parseColor("#BDBDBD"));
            holder.itemView.setEnabled(false);
        } else if (selectedPosition == position) {
            holder.layoutTimeSlot.setBackgroundResource(R.drawable.time_slot_selected_bg);
            holder.layoutTimeSlot.setAlpha(1f);
            holder.txtTime.setTextColor(Color.parseColor("#E23744"));
            holder.txtOffer.setTextColor(Color.parseColor("#1B5E20"));
            holder.itemView.setEnabled(true);
        } else {
            holder.layoutTimeSlot.setBackgroundResource(R.drawable.time_slot_unselected_bg);
            holder.layoutTimeSlot.setAlpha(1f);
            holder.txtTime.setTextColor(Color.parseColor("#333333"));
            holder.txtOffer.setTextColor(Color.parseColor("#1B5E20"));
            holder.itemView.setEnabled(true);
        }

        holder.itemView.setOnClickListener(v -> {
            if (!slot.isEnabled()) {
                Toast.makeText(context, "This time slot is not available now", Toast.LENGTH_SHORT).show();
                return;
            }

            int previousSelected = selectedPosition;
            selectedPosition = holder.getAdapterPosition();
            
            if (previousSelected != -1) {
                notifyItemChanged(previousSelected);
            }
            notifyItemChanged(selectedPosition);
            
            if (listener != null) {
                listener.onTimeSlotClick(slot, selectedPosition);
            }
        });
    }

    @Override
    public int getItemCount() {
        return timeSlots != null ? timeSlots.size() : 0;
    }

    public void updateTimeSlots(List<TimeSlot> newTimeSlots) {
        this.timeSlots = newTimeSlots;
        this.selectedPosition = -1;
        notifyDataSetChanged();
    }

    public int getSelectedPosition() {
        return selectedPosition;
    }

    public TimeSlot getSelectedTimeSlot() {
        if (selectedPosition >= 0 && selectedPosition < timeSlots.size()) {
            return timeSlots.get(selectedPosition);
        }
        return null;
    }

    public void clearSelection() {
        int previousSelected = selectedPosition;
        selectedPosition = -1;
        if (previousSelected != -1) {
            notifyItemChanged(previousSelected);
        }
    }

    public static class TimeSlotViewHolder extends RecyclerView.ViewHolder {
        LinearLayout layoutTimeSlot;
        TextView txtTime;
        TextView txtOffer;

        public TimeSlotViewHolder(@NonNull View itemView) {
            super(itemView);
            layoutTimeSlot = itemView.findViewById(R.id.layout_time_slot);
            txtTime = itemView.findViewById(R.id.txt_time);
            txtOffer = itemView.findViewById(R.id.txt_offer);
        }
    }

    // TimeSlot model class
    public static class TimeSlot {
        private String time24; // 24-hour format like "14:30:00"
        private String displayTime; // 12-hour format like "02:30 PM"
        private String offerText;
        private double perGuestAmount;
        private boolean enabled = true;

        public TimeSlot(String time24, String displayTime, String offerText, double perGuestAmount) {
            this.time24 = time24;
            this.displayTime = displayTime;
            this.offerText = offerText;
            this.perGuestAmount = perGuestAmount;
        }

        public String getTime24() {
            return time24;
        }

        public String getDisplayTime() {
            return displayTime;
        }

        public String getOfferText() {
            return offerText;
        }

        public double getPerGuestAmount() {
            return perGuestAmount;
        }

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }
    }
}

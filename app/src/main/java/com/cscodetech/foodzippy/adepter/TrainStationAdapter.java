package com.cscodetech.foodzippy.adepter;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.model.TrainScheduleResponse;

import java.util.List;
import java.util.Locale;

public class TrainStationAdapter extends RecyclerView.Adapter<TrainStationAdapter.VH> {

    public interface OnStationClickListener {
        void onStationClick(TrainScheduleResponse.RouteStation station);
    }

    private final List<TrainScheduleResponse.RouteStation> stations;
    private final String boardingCode;
    private final String destinationCode;
    private OnStationClickListener clickListener;

    public TrainStationAdapter(List<TrainScheduleResponse.RouteStation> stations,
                               String boardingCode, String destinationCode) {
        this.stations = stations;
        this.boardingCode = boardingCode != null ? boardingCode.toUpperCase() : "";
        this.destinationCode = destinationCode != null ? destinationCode.toUpperCase() : "";
    }

    public void setOnStationClickListener(OnStationClickListener listener) {
        this.clickListener = listener;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_train_station, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {
        TrainScheduleResponse.RouteStation s = stations.get(pos);
        boolean isFirst = pos == 0;
        boolean isLast = pos == stations.size() - 1;
        String code = s.getStationCode() != null ? s.getStationCode().toUpperCase() : "";
        boolean isBoarding = code.equals(boardingCode);
        boolean isDestination = code.equals(destinationCode);
        boolean isHighlighted = isBoarding || isDestination || isFirst || isLast;

        // Station name & style
        h.txtName.setText(s.getStationName());
        h.txtName.setTextColor(isHighlighted ? Color.parseColor("#E23744") : Color.parseColor("#222222"));
        h.txtName.setTypeface(null, isHighlighted ? Typeface.BOLD : (s.isStop() ? Typeface.BOLD : Typeface.NORMAL));
        h.txtName.setAlpha(s.isStop() ? 1f : 0.55f);

        // Code + state
        h.txtCode.setText(code);
        String state = s.getStateName() != null && !s.getStateName().isEmpty() ? s.getStateName() : "";
        h.txtState.setText(state.isEmpty() ? "" : " · " + state);
        h.txtState.setAlpha(s.isStop() ? 1f : 0.55f);
        h.txtCode.setAlpha(s.isStop() ? 1f : 0.55f);

        // Badge
        if (isBoarding) {
            h.txtBadge.setText("BOARDING");
            h.txtBadge.setBackgroundColor(Color.parseColor("#E23744"));
            h.txtBadge.setVisibility(View.VISIBLE);
        } else if (isDestination) {
            h.txtBadge.setText("DESTINATION");
            h.txtBadge.setBackgroundColor(Color.parseColor("#2E7D32"));
            h.txtBadge.setVisibility(View.VISIBLE);
        } else if (isFirst) {
            h.txtBadge.setText("SOURCE");
            h.txtBadge.setBackgroundColor(Color.parseColor("#1565C0"));
            h.txtBadge.setVisibility(View.VISIBLE);
        } else if (isLast) {
            h.txtBadge.setText("TERMINUS");
            h.txtBadge.setBackgroundColor(Color.parseColor("#6A1B9A"));
            h.txtBadge.setVisibility(View.VISIBLE);
        } else {
            h.txtBadge.setVisibility(View.GONE);
        }

        // Timeline dot color
        if (isBoarding) {
            h.dot.setBackgroundColor(Color.parseColor("#E23744"));
        } else if (isDestination) {
            h.dot.setBackgroundColor(Color.parseColor("#2E7D32"));
        } else if (isFirst || isLast) {
            h.dot.setBackgroundColor(Color.parseColor("#1565C0"));
        } else if (s.isStop()) {
            h.dot.setBackgroundColor(Color.parseColor("#888888"));
        } else {
            h.dot.setBackgroundColor(Color.parseColor("#CCCCCC"));
        }

        // Timeline lines
        h.lineTop.setVisibility(isFirst ? View.INVISIBLE : View.VISIBLE);
        h.lineBottom.setVisibility(isLast ? View.INVISIBLE : View.VISIBLE);

        // Click listener — only for stop stations that have lat/lng
        boolean hasLocation = s.getLat() != null && !s.getLat().isEmpty()
                && s.getLng() != null && !s.getLng().isEmpty();
        if (s.isStop() && hasLocation && clickListener != null) {
            h.itemView.setClickable(true);
            h.itemView.setFocusable(true);
            h.itemView.setBackground(getSelectableBackground(h.itemView.getContext()));
            h.itemView.setOnClickListener(v -> clickListener.onStationClick(s));
        } else {
            h.itemView.setClickable(false);
            h.itemView.setBackground(null);
        }

        // Times
        if (isFirst) {
            // Source: only departure
            h.layoutArr.setVisibility(View.GONE);
            h.layoutDep.setVisibility(View.VISIBLE);
            h.txtDep.setText(minsToTime(s.getStdMin() > 0 ? s.getStdMin() : s.getSta()));
            h.layoutHalt.setVisibility(View.GONE);
        } else if (isLast) {
            // Terminus: only arrival
            h.layoutArr.setVisibility(View.VISIBLE);
            h.txtArr.setText(minsToTime(s.getStaMin() > 0 ? s.getStaMin() : s.getSta()));
            h.layoutDep.setVisibility(View.GONE);
            h.layoutHalt.setVisibility(View.GONE);
        } else if (s.isStop()) {
            h.layoutArr.setVisibility(View.VISIBLE);
            h.txtArr.setText(minsToTime(s.getStaMin() > 0 ? s.getStaMin() : s.getSta()));
            h.layoutDep.setVisibility(View.VISIBLE);
            h.txtDep.setText(minsToTime(s.getStdMin()));
            h.layoutHalt.setVisibility(s.getHalt() > 0 ? View.VISIBLE : View.GONE);
            h.txtHalt.setText(s.getHalt() + "m");
        } else {
            // Non-stop: show passing time
            h.layoutArr.setVisibility(View.VISIBLE);
            h.txtArr.setText(minsToTime(s.getStaMin() > 0 ? s.getStaMin() : s.getSta()));
            h.layoutDep.setVisibility(View.GONE);
            h.layoutHalt.setVisibility(View.GONE);
        }

        // Distance
        String dist = s.getDistanceFromSource();
        if (dist != null && !dist.isEmpty() && !dist.equals("0.0")) {
            h.txtDistance.setText(dist + " km");
            h.txtDistance.setVisibility(View.VISIBLE);
        } else {
            h.txtDistance.setVisibility(View.GONE);
        }

        // Platform
        if (s.isStop() && s.getPlatformNumber() > 0) {
            h.txtPlatform.setText("Pf: " + s.getPlatformNumber());
            h.txtPlatform.setVisibility(View.VISIBLE);
        } else {
            h.txtPlatform.setVisibility(View.GONE);
        }

        // Day
        if (s.getDay() > 1) {
            h.txtDay.setText("Day " + s.getDay());
            h.txtDay.setVisibility(View.VISIBLE);
        } else {
            h.txtDay.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() { return stations.size(); }

    private Drawable getSelectableBackground(Context ctx) {
        TypedValue tv = new TypedValue();
        ctx.getTheme().resolveAttribute(android.R.attr.selectableItemBackground, tv, true);
        return ctx.getDrawable(tv.resourceId);
    }

    private String minsToTime(int minutes) {
        if (minutes <= 0) return "--:--";
        int h = (minutes / 60) % 24;
        int m = minutes % 60;
        return String.format(Locale.getDefault(), "%02d:%02d", h, m);
    }

    static class VH extends RecyclerView.ViewHolder {
        View lineTop, dot, lineBottom;
        TextView txtName, txtCode, txtState, txtBadge;
        LinearLayout layoutArr, layoutDep, layoutHalt;
        TextView txtArr, txtDep, txtHalt, txtDistance, txtPlatform, txtDay;

        VH(View v) {
            super(v);
            lineTop = v.findViewById(R.id.line_top);
            dot = v.findViewById(R.id.dot);
            lineBottom = v.findViewById(R.id.line_bottom);
            txtName = v.findViewById(R.id.txt_station_name);
            txtCode = v.findViewById(R.id.txt_station_code);
            txtState = v.findViewById(R.id.txt_state);
            txtBadge = v.findViewById(R.id.txt_badge);
            layoutArr = v.findViewById(R.id.layout_arr);
            layoutDep = v.findViewById(R.id.layout_dep);
            layoutHalt = v.findViewById(R.id.layout_halt);
            txtArr = v.findViewById(R.id.txt_arr_time);
            txtDep = v.findViewById(R.id.txt_dep_time);
            txtHalt = v.findViewById(R.id.txt_halt);
            txtDistance = v.findViewById(R.id.txt_distance);
            txtPlatform = v.findViewById(R.id.txt_platform);
            txtDay = v.findViewById(R.id.txt_day);
        }
    }
}

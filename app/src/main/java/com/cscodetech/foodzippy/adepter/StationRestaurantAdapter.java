package com.cscodetech.foodzippy.adepter;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.activity.RestaurantsActivity;
import com.cscodetech.foodzippy.model.RestuarantDataItem;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.utiles.SessionManager;

import java.util.List;
import java.util.Locale;

public class StationRestaurantAdapter extends RecyclerView.Adapter<StationRestaurantAdapter.VH> {

    private final Context context;
    private final List<RestuarantDataItem> restaurants;
    private final double stationLat;
    private final double stationLng;
    private boolean fromTrainFlow = false;

    public StationRestaurantAdapter(Context context, List<RestuarantDataItem> restaurants,
                                    double stationLat, double stationLng) {
        this.context = context;
        this.restaurants = restaurants;
        this.stationLat = stationLat;
        this.stationLng = stationLng;
    }

    public void setFromTrainFlow(boolean fromTrainFlow) {
        this.fromTrainFlow = fromTrainFlow;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context).inflate(R.layout.item_restorent, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {
        RestuarantDataItem r = restaurants.get(pos);

        h.txtTitle.setText(r.getRestTitle() != null ? r.getRestTitle() : "");
        h.txtSdesc.setText(r.getRestSdesc() != null ? r.getRestSdesc() : "");

        String rating = r.getRestRating() != null ? r.getRestRating() : "0";
        h.txtStar.setText(rating);

        String time = r.getRestDeliverytime() != null ? r.getRestDeliverytime() + " mins" : "";
        h.txtTime.setText(time);

        // Distance from station
        double distKm = distanceKm(stationLat, stationLng, safeParse(r.getRestLats()), safeParse(r.getRestLongs()));
        h.txtLocation.setText(String.format(Locale.getDefault(), "%.1f km from station", distKm));

        // Open/closed color hint
        boolean isOpen = r.getRestIsopen() == 1;
        h.txtTitle.setTextColor(isOpen ? Color.parseColor("#111111") : Color.parseColor("#AAAAAA"));

        // Load image
        String imgUrl = r.getRestImg() != null ? APIClient.baseUrl + "/" + r.getRestImg() : "";
        Glide.with(context)
                .load(imgUrl)
                .placeholder(R.drawable.testimage)
                .error(R.drawable.testimage)
                .centerCrop()
                .into(h.imageView);

        // Open restaurant on click; activate the train order context for this restaurant.
        h.itemContent.setOnClickListener(v -> {
            if (fromTrainFlow) {
                SessionManager sm = new SessionManager(context);
                sm.setBooleanData(SessionManager.trainIsActive, true);
                sm.setStringData(SessionManager.trainRestId, r.getRestId() != null ? r.getRestId() : "");
            }
            Intent intent = new Intent(context, RestaurantsActivity.class);
            intent.putExtra("rid", r.getRestId());
            context.startActivity(intent);
        });

        // Hide offer overlay for simplicity
        if (h.lvlOfferData != null) h.lvlOfferData.setVisibility(View.GONE);
        if (h.imgFavorite != null) h.imgFavorite.setVisibility(View.GONE);
    }

    @Override
    public int getItemCount() { return restaurants.size(); }

    private double safeParse(String val) {
        if (val == null || val.isEmpty()) return 0;
        try { return Double.parseDouble(val); } catch (NumberFormatException e) { return 0; }
    }

    /** Haversine formula — returns distance in km */
    private double distanceKm(double lat1, double lon1, double lat2, double lon2) {
        final double R = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    static class VH extends RecyclerView.ViewHolder {
        ImageView imageView, imgFavorite;
        TextView txtTitle, txtStar, txtTime, txtSdesc, txtLocation;
        View itemContent, lvlOfferData;

        VH(View v) {
            super(v);
            imageView = v.findViewById(R.id.imageView);
            imgFavorite = v.findViewById(R.id.img_favorite);
            txtTitle = v.findViewById(R.id.txt_title);
            txtStar = v.findViewById(R.id.txt_star);
            txtTime = v.findViewById(R.id.txt_time);
            txtSdesc = v.findViewById(R.id.txt_sdesc);
            txtLocation = v.findViewById(R.id.txt_location);
            itemContent = v.findViewById(R.id.lvl_itmeclik);
            lvlOfferData = v.findViewById(R.id.lvl_offerdata);
        }
    }
}

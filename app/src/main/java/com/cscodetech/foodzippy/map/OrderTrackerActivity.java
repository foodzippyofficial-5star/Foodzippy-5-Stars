package com.cscodetech.foodzippy.map;

import static com.google.android.gms.location.LocationServices.getFusedLocationProviderClient;
import static java.lang.Math.*;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.SystemClock;
import android.util.Log;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.Interpolator;
import android.widget.PopupMenu;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.activity.OrderActivity;
import com.cscodetech.foodzippy.databinding.ActivityOrdertrackBinding;
import com.cscodetech.foodzippy.model.Mapinfo;
import com.cscodetech.foodzippy.model.MyAddress;
import com.cscodetech.foodzippy.model.OrderMap;
import com.cscodetech.foodzippy.model.RestResponse;
import com.cscodetech.foodzippy.model.User;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.retrofit.GetResult;
import com.cscodetech.foodzippy.utiles.CustPrograssbar;
import com.cscodetech.foodzippy.utiles.SessionManager;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.maps.CameraUpdate;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.maps.model.Polyline;
import com.google.android.gms.maps.model.PolylineOptions;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import org.json.JSONObject;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;

public class OrderTrackerActivity extends AppCompatActivity implements OnMapReadyCallback, TaskLoadedCallback, GetResult.MyListener {

    private ActivityOrdertrackBinding binding;
    private SessionManager sessionManager;
    private CustPrograssbar custPrograssbar;
    private User user;
    private MyAddress myAddress;
    private String oID;

    private FusedLocationProviderClient fusedLocationProviderClient;
    private GoogleMap mMap;
    private MarkerOptions place1, place2, placePath;
    private Marker marker;
    private Polyline currentPolyline;
    private int progressStatus = 50;
    private final Handler handler = new Handler();
    private Mapinfo latestMapInfo;
    private Mapinfo pendingMapInfo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityOrdertrackBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        custPrograssbar = new CustPrograssbar();
        oID = getIntent().getStringExtra("oid");
        sessionManager = new SessionManager(this);
        user = sessionManager.getUserDetails("");
        myAddress = sessionManager.getAddress();
        fusedLocationProviderClient = getFusedLocationProviderClient(this);

        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager().findFragmentById(R.id.map);
        if (mapFragment != null) mapFragment.getMapAsync(this);

        binding.btnOpenMapPreview.setOnClickListener(v -> showInAppMap());

        getOrdersTrack();

        binding.imgBack.setOnClickListener(v -> finish());

        binding.txtCanceloreder.setOnClickListener(v -> orderCancle());

        binding.btnViewItems.setOnClickListener(v -> {
            startActivity(new Intent(OrderTrackerActivity.this, OrderActivity.class).putExtra("oid", oID));
        });

        binding.imgMore.setOnClickListener(v -> {
            PopupMenu popup = new PopupMenu(this, binding.imgMore);
            popup.getMenuInflater().inflate(R.menu.menupopup, popup.getMenu());
            popup.setOnMenuItemClickListener(item -> {
                startActivity(new Intent(OrderTrackerActivity.this, OrderActivity.class).putExtra("oid", oID));
                return true;
            });
            popup.show();
        });
    }

    private void getOrdersTrack() {
        custPrograssbar.prograssCreate(this);
        JSONObject jsonObject = new JSONObject();
        try {
            jsonObject.put("orderid", oID);
        } catch (Exception e) {
            e.printStackTrace();
        }
        RequestBody body = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
        Call<JsonObject> call = APIClient.getInterface().getOrderMaps(body);
        GetResult getResult = new GetResult();
        getResult.setMyListener(this);
        getResult.callForLogin(call, "1");
    }

    private void orderCancle() {
        custPrograssbar.prograssCreate(this);
        JSONObject jsonObject = new JSONObject();
        try {
            jsonObject.put("uid", user.getId());
            jsonObject.put("order_id", oID);
        } catch (Exception e) {
            e.printStackTrace();
        }
        RequestBody body = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
        Call<JsonObject> call = APIClient.getInterface().orderCancel(body);
        GetResult getResult = new GetResult();
        getResult.setMyListener(this);
        getResult.callForLogin(call, "2");
    }

    @Override
    public void callback(JsonObject result, String callNo) {
        custPrograssbar.closePrograssBar();
        try {
            if (callNo.equalsIgnoreCase("1")) {
                OrderMap orderMap = new Gson().fromJson(result.toString(), OrderMap.class);
                if (orderMap.getResult().equalsIgnoreCase("true")) {
                    Mapinfo mapinfo = orderMap.getMapinfo();
                    latestMapInfo = mapinfo;

                    binding.txtDmobile.setOnClickListener(v -> {
                        Intent intent = new Intent(Intent.ACTION_CALL);
                        intent.setData(Uri.parse("tel:" + mapinfo.getRiderMobile()));
                        startActivity(intent);
                    });

                    binding.txtRmobile.setOnClickListener(v -> {
                        Intent intent = new Intent(Intent.ACTION_CALL);
                        intent.setData(Uri.parse("tel:" + mapinfo.getRestMobile()));
                        startActivity(intent);
                    });

                    if (mapinfo.getOrderArriveSeconds() < 30) {
                        new Thread(() -> {
                            while (progressStatus < 100) {
                                progressStatus += 1;
                                try {
                                    Thread.sleep(1000);
                                } catch (InterruptedException e) {
                                    e.printStackTrace();
                                }
                                handler.post(() -> {
                                    binding.pb.setProgress(progressStatus);
                                    if (progressStatus >= 100) {
                                        binding.txtCanceloreder.setVisibility(View.GONE);
                                        binding.pb.setVisibility(View.GONE);
                                        binding.lvlDeleveryboy.setVisibility(View.VISIBLE);
                                        binding.txtDeliveryboy.setVisibility(View.GONE);
                                    }
                                });
                            }
                        }).start();
                    } else {
                        binding.txtCanceloreder.setVisibility(View.GONE);
                        binding.pb.setVisibility(View.GONE);
                        binding.lvlDeleveryboy.setVisibility(View.VISIBLE);
                        binding.txtDeliveryboy.setVisibility(View.GONE);
                    }

                    // Set order header info
                    binding.txtOrderid.setText("Order #" + mapinfo.getOrderid());
                    binding.txtOrdertime.setText(mapinfo.getArriveTime() + " • " + "Items");
                    
                    // Set restaurant info
                    binding.txtRtitle.setText(mapinfo.getRestName());
                    binding.txtRstatus.setText(mapinfo.getRestMsg());
                    
                    // Set delivery status
                    updateDeliveryStatus(mapinfo);
                    
                    // Calculate and display estimated time
                    int estimatedMins = calculateEstimatedTime(mapinfo);
                    binding.txtEstimatedTime.setText(String.valueOf(estimatedMins));

                    Glide.with(this)
                            .load(APIClient.baseUrl + "/" + mapinfo.getRestImg())
                            .thumbnail(Glide.with(this).load(R.drawable.animationbg))
                            .into(binding.imgRestorent);

                    int step = mapinfo.getOrderStep();
                    if (mMap != null) {
                        handleMapMarkers(mapinfo, step);
                    } else {
                        pendingMapInfo = mapinfo;
                    }
                }
            } else if (callNo.equalsIgnoreCase("2")) {
                RestResponse response = new Gson().fromJson(result.toString(), RestResponse.class);
                if (response.getResult().equalsIgnoreCase("true")) {
                    finish();
                }
            }
        } catch (Exception e) {
            Log.e("Error", "--" + e);
        }
    }

    private void handleMapMarkers(Mapinfo mapinfo, int step) {
        switch (step) {
            case 1:
                handleRestaurantOnly(mapinfo);
                break;
            case 2:
                handleRestaurantAndRider(mapinfo);
                break;
            case 3:
                handleRiderAndCustomer(mapinfo);
                break;
        }
    }

    private void handleRestaurantOnly(Mapinfo mapinfo) {
        // Show restaurant card, hide delivery partner contact
        binding.lvlRestorent.setVisibility(View.VISIBLE);
        binding.txtDmobile.setVisibility(View.GONE);
        binding.imgMessage.setVisibility(View.GONE);
        binding.imgDelivery.setImageResource(R.drawable.ic_delivery_boy_assign);
        
        if (mMap != null && marker != null) {
            animateMarkerToGB(marker, new LatLng(mapinfo.getRestLats(), mapinfo.getRestLongs()), new LatLngInterpolator.Spherical());
        } else {
            place1 = new MarkerOptions()
                    .position(new LatLng(mapinfo.getRestLats(), mapinfo.getRestLongs()))
                    .title(mapinfo.getRestName())
                    .icon(BitmapDescriptorFactory.fromResource(R.drawable.ic_map_pin_restro));

            LatLng coordinate = new LatLng(mapinfo.getRestLats(), mapinfo.getRestLongs());
            mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(coordinate, 17));
            marker = mMap.addMarker(place1);
            marker.showInfoWindow();
        }
    }

    private void handleRestaurantAndRider(Mapinfo mapinfo) {
        placePath = new MarkerOptions().position(new LatLng(mapinfo.getRestLats(), mapinfo.getRestLongs())).title("Path");
        place1 = new MarkerOptions().position(new LatLng(mapinfo.getRestLats(), mapinfo.getRestLongs())).title(mapinfo.getRestName()).icon(BitmapDescriptorFactory.fromResource(R.drawable.ic_map_pin_restro));
        place2 = new MarkerOptions().position(new LatLng(mapinfo.getRiderLats(), mapinfo.getRiderLongs())).title(mapinfo.getRiderName()).icon(BitmapDescriptorFactory.fromResource(R.drawable.ic_map_pin_deliveryboy));

        if (mMap != null) {
            LatLng coordinate = new LatLng(mapinfo.getRestLats(), mapinfo.getRestLongs());
            mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(coordinate, 17));
            marker = mMap.addMarker(place1);
            mMap.addMarker(place2);
            marker.showInfoWindow();
        }

        // Show delivery partner contact icons
        binding.txtDmobile.setVisibility(View.VISIBLE);
        binding.imgMessage.setVisibility(View.VISIBLE);
        
        // Update delivery status text
        binding.txtDstatus.setText(mapinfo.getRiderName() + " is on the way to pick up your order");

        Glide.with(this)
                .load(APIClient.baseUrl + "/" + mapinfo.getRiderImg())
                .placeholder(R.drawable.ic_delivery_boy_assign)
                .circleCrop()
                .into(binding.imgDelivery);
    }

    private void handleRiderAndCustomer(Mapinfo mapinfo) {
        // Hide restaurant card, show delivery partner contact
        binding.lvlRestorent.setVisibility(View.GONE);
        binding.txtDmobile.setVisibility(View.VISIBLE);
        binding.imgMessage.setVisibility(View.VISIBLE);
        
        // Update delivery status - out for delivery
        binding.txtDeliveryStatus.setText("Out for delivery");
        binding.txtDstatus.setText(mapinfo.getRiderName() + " is on the way to deliver your order");

        Glide.with(this)
                .load(APIClient.baseUrl + "/" + mapinfo.getRiderImg())
                .placeholder(R.drawable.ic_delivery_boy_assign)
                .circleCrop()
                .into(binding.imgDelivery);

        if (mMap != null) {
            placePath = new MarkerOptions().position(new LatLng(mapinfo.getRiderLats(), mapinfo.getRiderLongs())).title("Path");
            place1 = new MarkerOptions().position(new LatLng(mapinfo.getRiderLats(), mapinfo.getRiderLongs())).title(mapinfo.getRiderName()).icon(BitmapDescriptorFactory.fromResource(R.drawable.ic_map_pin_deliveryboy));
            place2 = new MarkerOptions().position(new LatLng(mapinfo.getCustAddressLat(), mapinfo.getCustAddressLong())).title(mapinfo.getCustAddressType()).icon(BitmapDescriptorFactory.fromResource(R.drawable.ic_map_pin_current));

            new FetchURL(this).execute(getUrl(placePath.getPosition(), place2.getPosition(), "driving"), "driving");

            LatLng coordinate = new LatLng(mapinfo.getRiderLats(), mapinfo.getRiderLongs());
            mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(coordinate, 17));
            marker = mMap.addMarker(place1);
            mMap.addMarker(place2);
            marker.showInfoWindow();
        }
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        this.mMap = googleMap;
        if (pendingMapInfo != null) {
            handleMapMarkers(pendingMapInfo, pendingMapInfo.getOrderStep());
            pendingMapInfo = null;
        }
    }

    private void showInAppMap() {
        try {
            if (binding.imgMapPreview != null) {
                binding.imgMapPreview.setVisibility(View.GONE);
            }
            if (binding.btnOpenMapPreview != null) {
                binding.btnOpenMapPreview.setVisibility(View.GONE);
            }

            SupportMapFragment mapFragment =
                    (SupportMapFragment) getSupportFragmentManager().findFragmentById(R.id.map);
            if (mapFragment != null && mapFragment.getView() != null) {
                mapFragment.getView().setVisibility(View.VISIBLE);
            }

            // If map and data are already ready, render markers now.
            if (mMap != null && latestMapInfo != null) {
                handleMapMarkers(latestMapInfo, latestMapInfo.getOrderStep());
            }
        } catch (Exception e) {
            Log.e("OrderTrackerActivity", "Unable to show in-app map: " + e.getMessage());
        }
    }

    public static void animateMarkerToGB(final Marker marker, final LatLng finalPosition, final LatLngInterpolator latLngInterpolator) {
        final LatLng startPosition = marker.getPosition();
        final Handler handler = new Handler();
        final long start = SystemClock.uptimeMillis();
        final Interpolator interpolator = new AccelerateDecelerateInterpolator();
        final float durationInMs = 2000;
        handler.post(new Runnable() {
            long elapsed;
            float t;
            float v;

            @Override
            public void run() {
                elapsed = SystemClock.uptimeMillis() - start;
                t = elapsed / durationInMs;
                v = interpolator.getInterpolation(t);
                marker.setPosition(latLngInterpolator.interpolate(v, startPosition, finalPosition));
                if (t < 1) handler.postDelayed(this, 16);
            }
        });
    }

    @Override
    public void onTaskDone(Object... values) {
        if (currentPolyline != null)
            currentPolyline.remove();
        currentPolyline = mMap.addPolyline((PolylineOptions) values[0]);
    }

    public interface LatLngInterpolator {
        LatLng interpolate(float fraction, LatLng a, LatLng b);
        class Spherical implements LatLngInterpolator {
            @Override
            public LatLng interpolate(float fraction, LatLng from, LatLng to) {
                double fromLat = toRadians(from.latitude);
                double fromLng = toRadians(from.longitude);
                double toLat = toRadians(to.latitude);
                double toLng = toRadians(to.longitude);
                double cosFromLat = cos(fromLat);
                double cosToLat = cos(toLat);
                double angle = computeAngleBetween(fromLat, fromLng, toLat, toLng);
                double sinAngle = sin(angle);
                if (sinAngle < 1E-6) return from;
                double a = sin((1 - fraction) * angle) / sinAngle;
                double b = sin(fraction * angle) / sinAngle;
                double x = a * cosFromLat * cos(fromLng) + b * cosToLat * cos(toLng);
                double y = a * cosFromLat * sin(fromLng) + b * cosToLat * sin(toLng);
                double z = a * sin(fromLat) + b * sin(toLat);
                double lat = atan2(z, sqrt(x * x + y * y));
                double lng = atan2(y, x);
                return new LatLng(toDegrees(lat), toDegrees(lng));
            }

            private double computeAngleBetween(double fromLat, double fromLng, double toLat, double toLng) {
                double dLat = fromLat - toLat;
                double dLng = fromLng - toLng;
                return 2 * asin(sqrt(pow(sin(dLat / 2), 2) + cos(fromLat) * cos(toLat) * pow(sin(dLng / 2), 2)));
            }
        }
    }

    private String getUrl(LatLng origin, LatLng dest, String directionMode) {
        String strOrigin = "origin=" + origin.latitude + "," + origin.longitude;
        String strDest = "destination=" + dest.latitude + "," + dest.longitude;
        String mode = "mode=" + directionMode;
        String parameters = strOrigin + "&" + strDest + "&" + mode;
        String output = "json";
        return "https://maps.googleapis.com/maps/api/directions/" + output + "?" + parameters + "&key=" + getString(R.string.api_key);
    }
    
    /**
     * Update delivery status text based on order step
     */
    private void updateDeliveryStatus(Mapinfo mapinfo) {
        int step = mapinfo.getOrderStep();
        
        switch (step) {
            case 1:
                binding.txtDeliveryStatus.setText("Preparing your order");
                binding.txtDstatus.setText(mapinfo.getRestName() + " is preparing your delicious food");
                break;
            case 2:
                binding.txtDeliveryStatus.setText("Order picked up");
                binding.txtDstatus.setText(mapinfo.getRiderName() + " has picked up your order from restaurant");
                break;
            case 3:
                binding.txtDeliveryStatus.setText("Out for delivery");
                binding.txtDstatus.setText(mapinfo.getRiderName() + " is on the way to deliver your order");
                break;
            default:
                binding.txtDeliveryStatus.setText("Order status");
                binding.txtDstatus.setText("Processing your order");
                break;
        }
    }
    
    /**
     * Calculate estimated delivery time in minutes
     */
    private int calculateEstimatedTime(Mapinfo mapinfo) {
        try {
            int arriveSeconds = mapinfo.getOrderArriveSeconds();
            
            if (arriveSeconds > 0) {
                // Convert seconds to minutes and round up
                int minutes = (int) Math.ceil(arriveSeconds / 60.0);
                
                // Ensure minimum 1 minute, maximum 60 minutes for display
                return Math.max(1, Math.min(minutes, 60));
            } else {
                // Default estimated time based on order step
                int step = mapinfo.getOrderStep();
                switch (step) {
                    case 1: return 30; // Preparing
                    case 2: return 15; // Picked up
                    case 3: return 5;  // Out for delivery
                    default: return 20;
                }
            }
        } catch (Exception e) {
            Log.e("OrderTrackerActivity", "Error calculating estimated time: " + e.getMessage());
            return 15; // Default 15 minutes
        }
    }
}

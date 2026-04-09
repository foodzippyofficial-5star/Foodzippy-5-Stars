package com.cscodetech.foodzippy.map;

import android.os.Bundle;
import android.os.Handler;
import android.os.SystemClock;
import android.util.Log;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.Interpolator;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.cscodetech.foodzippy.R;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;

/**
 * Customer-side live tracking screen using raw WebSocket updates.
 */
public class OrderTrackingActivity extends AppCompatActivity implements OnMapReadyCallback, OrderTrackingSocketManager.Listener {

    private static final String TAG = "OrderTrackingActivity";

    // Replace placeholders as needed.
    private static final String ORDER_ID_PLACEHOLDER = "ORDER_ID";
    private static final String CLIENT_ID_PLACEHOLDER = "CLIENT_ID";

    public static final String EXTRA_ORDER_ID = "extra_order_id";
    public static final String EXTRA_CLIENT_ID = "extra_client_id";

    private GoogleMap googleMap;
    private Marker riderMarker;
    private boolean hasMovedCameraOnce = false;

    private String orderId;
    private String clientId;

    private OrderTrackingSocketManager socketManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ordertrack);

        orderId = readOrderId();
        clientId = readClientId();

        socketManager = new OrderTrackingSocketManager(
                OrderTrackingSocketManager.WEBSOCKET_URL,
                this
        );

        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager().findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        } else {
            Log.d(TAG, "Map fragment not found");
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        socketManager.connect();
    }

    @Override
    protected void onStop() {
        // Avoid leaks/background updates while screen is not visible.
        socketManager.disconnect();
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        socketManager.disconnect();
        super.onDestroy();
    }

    @Override
    public void onMapReady(@NonNull GoogleMap map) {
        this.googleMap = map;
        googleMap.getUiSettings().setZoomControlsEnabled(true);
        googleMap.getUiSettings().setMyLocationButtonEnabled(false);
    }

    @Override
    public void onConnected() {
        Log.d(TAG, "SOCKET CONNECTED");
        socketManager.joinRoom(orderId, clientId);
    }

    @Override
    public void onJoined() {
        Log.d(TAG, "JOIN SUCCESS");
    }

    @Override
    public void onLocationUpdate(double lat, double lng, String timestamp) {
        if (googleMap == null) {
            Log.d(TAG, "Map not ready. Skipping update");
            return;
        }

        if (!isValidLatitude(lat) || !isValidLongitude(lng)) {
            Log.d(TAG, "Invalid location. Skipping marker update");
            return;
        }

        LatLng newPosition = new LatLng(lat, lng);

        if (riderMarker == null) {
            riderMarker = googleMap.addMarker(
                    new MarkerOptions()
                            .position(newPosition)
                            .title("Delivery Boy")
            );

            // Move camera only once on first location.
            if (!hasMovedCameraOnce) {
                hasMovedCameraOnce = true;
                googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(newPosition, 16f));
            }
        } else {
            animateMarker(riderMarker, newPosition, 1000L);
        }

        Log.d(TAG, "MAP MARKER UPDATED: " + lat + ", " + lng + " ts=" + timestamp);
    }

    @Override
    public void onError(String message) {
        Log.d(TAG, "Socket error: " + message);
    }

    @Override
    public void onDisconnected() {
        Log.d(TAG, "SOCKET DISCONNECTED");
    }

    /**
     * Smooth marker animation utility.
     */
    public static void animateMarker(@NonNull final Marker marker, @NonNull final LatLng toPosition, long durationMs) {
        final LatLng startPosition = marker.getPosition();
        final long start = SystemClock.uptimeMillis();
        final Interpolator interpolator = new AccelerateDecelerateInterpolator();
        final Handler handler = new Handler();

        handler.post(new Runnable() {
            @Override
            public void run() {
                long elapsed = SystemClock.uptimeMillis() - start;
                float t = Math.min(1f, (float) elapsed / durationMs);
                float v = interpolator.getInterpolation(t);

                double lat = (toPosition.latitude - startPosition.latitude) * v + startPosition.latitude;
                double lng = (toPosition.longitude - startPosition.longitude) * v + startPosition.longitude;
                marker.setPosition(new LatLng(lat, lng));

                if (t < 1f) {
                    handler.postDelayed(this, 16L);
                }
            }
        });
    }

    private String readOrderId() {
        String fromIntent = getIntent() != null ? getIntent().getStringExtra(EXTRA_ORDER_ID) : null;
        if (!isEmpty(fromIntent)) {
            return fromIntent.trim();
        }
        return ORDER_ID_PLACEHOLDER;
    }

    private String readClientId() {
        String fromIntent = getIntent() != null ? getIntent().getStringExtra(EXTRA_CLIENT_ID) : null;
        if (!isEmpty(fromIntent)) {
            return fromIntent.trim();
        }
        return CLIENT_ID_PLACEHOLDER;
    }

    private boolean isValidLatitude(double lat) {
        return !Double.isNaN(lat) && !Double.isInfinite(lat) && lat >= -90d && lat <= 90d;
    }

    private boolean isValidLongitude(double lng) {
        return !Double.isNaN(lng) && !Double.isInfinite(lng) && lng >= -180d && lng <= 180d;
    }

    private boolean isEmpty(String value) {
        return value == null || value.trim().isEmpty();
    }
}

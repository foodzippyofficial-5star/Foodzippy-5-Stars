package com.cscodetech.foodzippy.map;

import static com.google.android.gms.location.LocationServices.getFusedLocationProviderClient;
import static java.lang.Math.*;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.Interpolator;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.appbar.AppBarLayout;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.cscodetech.foodzippy.activity.RestaurantsActivity;

import com.bumptech.glide.Glide;
import com.cscodetech.foodzippy.R;
import com.cscodetech.foodzippy.activity.AgoraCallActivity;
import com.cscodetech.foodzippy.activity.OrderSupportActivity;
import com.cscodetech.foodzippy.call.RealtimeCallManager;
import com.cscodetech.foodzippy.call.VoiceCallPayload;
import com.cscodetech.foodzippy.activity.OrderActivity;
import com.cscodetech.foodzippy.databinding.ActivityOrdertrackBinding;
import com.cscodetech.foodzippy.model.OrderDetail;
import com.cscodetech.foodzippy.model.OrderInfo;
import com.cscodetech.foodzippy.model.OrderItemsItem;
import com.cscodetech.foodzippy.model.Mapinfo;
import com.cscodetech.foodzippy.model.MenuitemDataItem;
import com.cscodetech.foodzippy.model.MyAddress;
import com.cscodetech.foodzippy.model.OrderMap;
import com.cscodetech.foodzippy.model.ProductDataItem;
import com.cscodetech.foodzippy.model.RetorentList;
import com.cscodetech.foodzippy.model.Restorent;
import com.cscodetech.foodzippy.model.RestResponse;
import com.cscodetech.foodzippy.model.Surcharge;
import com.cscodetech.foodzippy.model.User;
import com.cscodetech.foodzippy.retrofit.APIClient;
import com.cscodetech.foodzippy.retrofit.GetResult;
import com.cscodetech.foodzippy.utiles.CustPrograssbar;
import com.cscodetech.foodzippy.utiles.Product;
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
import com.google.android.gms.maps.model.RoundCap;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ServerValue;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;

import org.json.JSONObject;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.TimeZone;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;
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
    private Marker riderMarker;
    private int progressStatus = 50;
    private final Handler handler = new Handler();
    private final Handler socketHandler = new Handler(Looper.getMainLooper());
    private Mapinfo latestMapInfo;
    private Mapinfo pendingMapInfo;
    private CountDownTimer scheduleCountDownTimer;
    private CountDownTimer deliveryEtaCountDownTimer;
    private boolean isOrderCompleted = false;
    private final List<MenuitemDataItem> orderProducts = new ArrayList<>();
    private OrderProductsAdapter orderProductsAdapter;
    private String currentRestaurantId = "";
    private String currentRestaurantName = "";
    private String currentRestaurantAddress = "";
    private String currentRestaurantImage = "";
    private String currentOrderStatus = "";
    private boolean isScheduledOrderFlow = false;
    private boolean isWaitingForScheduledStart = false;
    private boolean hasResolvedScheduleState = false;
    private boolean isLikelyPreorderFlow = false;
    private boolean isFullMapUserVisible = false;
    private long scheduledStartTimeMillis = -1L;
    private int lockedProcessingTimeMinutes = -1; // Lock time when status is "Processing" to prevent flickering
    private long lockedProcessingTimeSystemMs = -1L; // System time when processing time was locked
    private Double liveRiderLat;
    private Double liveRiderLng;
    private OkHttpClient socketClient;
    private WebSocket orderWebSocket;
    private boolean socketManualClose = false;
    private int socketReconnectAttempt = 0;
    private ExoPlayer preorderVideoPlayer;
    private Runnable reconnectRunnable;
    private Runnable acceptedOrderRefreshRunnable;
    private Runnable liveTrackingFallbackRefreshRunnable;
    private Runnable periodicMapInfoRefreshRunnable;
    private Runnable statusPollingRunnable;
    private String socketUrl = "";
    private final List<String> socketUrlCandidates = new ArrayList<>();
    private int socketCandidateIndex = 0;
    private String socketClientId = "";
    private long lastRouteRefreshAtMs = 0L;
    private long lastSocketLocationUpdateAtMs = 0L;
    private static final String WS_TAG = "OrderTrackerWS";
    private static final int WS_MAX_BACKOFF_SECONDS = 30;
    private static final long STATUS_POLLING_INTERVAL_MS = 2000L;
    private static final long LIVE_ROUTE_REFRESH_INTERVAL_MS = 3500L;
    private static final long ACCEPTED_ORDER_REFRESH_INTERVAL_MS = 8000L;
    private static final long LIVE_TRACKING_FALLBACK_REFRESH_INTERVAL_MS = 7000L;
    private static final long PERIODIC_MAP_INFO_REFRESH_INTERVAL_MS = 3 * 60 * 1000L;
    private static final long SOCKET_STALE_THRESHOLD_MS = 12000L;
        private static final String GOOGLE_ROUTES_URL = "https://routes.googleapis.com/directions/v2:computeRoutes";
        private static final String GOOGLE_ROUTES_FIELD_MASK = "routes.duration,routes.staticDuration,routes.distanceMeters,routes.polyline.encodedPolyline";
        private static final String GOOGLE_ROUTES_API_KEY = "AIzaSyC_Atv9XAJhhehbjEvruoQ8TJH3qozKSDw";
        private static final long ROUTES_API_MIN_INTERVAL_MS = 10000L;
        private boolean routesApiCallInFlight = false;
        private String lastRoutesRequestSignature = "";
    private static final String FALLBACK_LAT = "26.9124";
    private static final String FALLBACK_LONG = "75.7873";
    private static final String AGORA_TOKEN_API_URL = APIClient.baseUrl + APIClient.APPEND_URL + "generate_agora_token.php";
    private static final String DEFAULT_AGORA_APP_ID = "972d1793aade4ebe821f915d109e8c8c";
    private static final int PREORDER_VIDEO_MAX_RETRY = 2;
    private static final long PREORDER_VIDEO_RETRY_DELAY_MS = 450L;
    private int preorderVideoRetryCount = 0;
    private Runnable preorderVideoRetryRunnable;
    private static final long MINI_MAP_SNAPSHOT_DELAY_MS = 600L;
    private Runnable miniMapSnapshotRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityOrdertrackBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        custPrograssbar = new CustPrograssbar();
        oID = getIntent().getStringExtra("oid");
        isLikelyPreorderFlow = readPreorderHintFromIntent();
        sessionManager = new SessionManager(this);
        user = sessionManager.getUserDetails("");
        myAddress = sessionManager.getAddress();
        fusedLocationProviderClient = getFusedLocationProviderClient(this);

        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager().findFragmentById(R.id.map);
        if (mapFragment != null) mapFragment.getMapAsync(this);

        binding.btnOpenMapPreview.setOnClickListener(v -> showInAppMap());
        binding.btnOrderSupport.setOnClickListener(v -> openOrderSupport());

        // Fix: Disable NestedScrollView scrolling when interacting with map
        setupMapTouchListener();

        setupOrderProductsRecycler();
        resetUiForLoading();
        setupCollapsingHeaderBehavior();
        setupPreorderWaitingVideo();
        applyInitialMapSurfaceState();

        getOrdersTrack(false);
        getOrderScheduleInfo();
        initSocketComponents();
        fetchAndShowPopupBanner();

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

        binding.btnRateNow.setOnClickListener(v -> openPlayStore());

        binding.cardMiniMap.setOnClickListener(v -> {
            binding.ordertrackScroll.smoothScrollTo(0, 0);
            socketHandler.postDelayed(this::showInAppMap, 300);
        });
    }

    private void openPlayStore() {
        String packageName = getPackageName();
        Uri marketUri = Uri.parse("market://details?id=" + packageName);
        Uri webUri = Uri.parse("https://play.google.com/store/apps/details?id=" + packageName);
        Intent intent = new Intent(Intent.ACTION_VIEW, marketUri);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            startActivity(intent);
        } catch (android.content.ActivityNotFoundException e) {
            startActivity(new Intent(Intent.ACTION_VIEW, webUri));
        }
    }

    private void initSocketComponents() {
        socketClient = new OkHttpClient.Builder().pingInterval(20, TimeUnit.SECONDS).retryOnConnectionFailure(true).build();
        socketClientId = (user != null && !isEmpty(user.getId())) ? "user-" + user.getId().trim() : "user-anonymous";
        socketUrlCandidates.clear();
        socketUrlCandidates.addAll(buildSocketCandidates());
        if (!socketUrlCandidates.isEmpty()) {
            socketUrl = socketUrlCandidates.get(0);
        }
        socketCandidateIndex = 0;
    }

    /**
     * Fix: When touching the map, disable NestedScrollView scrolling
     * so map pan/zoom gestures work correctly instead of scrolling the entire screen
     */
    private void setupMapTouchListener() {
        if (binding == null || binding.mapContainer == null) return;

        binding.mapContainer.setOnTouchListener((v, event) -> {
            // Disable parent scrolling while map is being touched.
            boolean shouldScroll = event.getAction() == android.view.MotionEvent.ACTION_UP 
                    || event.getAction() == android.view.MotionEvent.ACTION_CANCEL;

            binding.getRoot().requestDisallowInterceptTouchEvent(!shouldScroll);

            return false; // Let the event propagate to the map
        });

        // Also attach listener on actual map view because fragment view can consume gestures
        // before container intercept logic kicks in.
        binding.mapContainer.post(this::attachMapViewTouchInterceptor);
    }

    private void setupCollapsingHeaderBehavior() {
        if (binding == null || binding.trackerAppbar == null) {
            return;
        }

        binding.trackerAppbar.addOnOffsetChangedListener(new AppBarLayout.OnOffsetChangedListener() {
            @Override
            public void onOffsetChanged(AppBarLayout appBarLayout, int verticalOffset) {
                int totalRange = appBarLayout.getTotalScrollRange();
                if (totalRange <= 0) {
                    return;
                }

                boolean isCollapsed = Math.abs(verticalOffset) >= (totalRange - dpToPx(12));
                binding.txtOrdertime.setVisibility(isCollapsed ? View.GONE : View.VISIBLE);
            }
        });
    }

    private void setupPreorderWaitingVideo() {
        if (binding == null || binding.videoPreorderWaiting == null) {
            return;
        }

        // Create ExoPlayer if not already created
        if (preorderVideoPlayer == null) {
            preorderVideoPlayer = new ExoPlayer.Builder(this).build();
            preorderVideoPlayer.setRepeatMode(Player.REPEAT_MODE_ALL);
            preorderVideoPlayer.setVolume(0f);
            binding.videoPreorderWaiting.setPlayer(preorderVideoPlayer);

            // Listen for player state changes
            preorderVideoPlayer.addListener(new Player.Listener() {
                @Override
                public void onPlaybackStateChanged(int playbackState) {
                    if (playbackState == Player.STATE_READY) {
                        preorderVideoRetryCount = 0;
                        if (binding.videoPreorderWaiting.getVisibility() == View.VISIBLE
                                && !preorderVideoPlayer.isPlaying()) {
                            preorderVideoPlayer.play();
                        }
                    }
                }

                @Override
                public void onPlayerError(PlaybackException error) {
                    Log.e("OrderTrackerActivity", "Preorder video play failed", error);
                    schedulePreorderVideoRetry();
                }
            });
        }
    }

    private void schedulePreorderVideoRetry() {
        if (binding == null || binding.videoPreorderWaiting == null || preorderVideoPlayer == null) {
            return;
        }

        cancelPreorderVideoRetry();

        if (preorderVideoRetryCount >= PREORDER_VIDEO_MAX_RETRY) {
            Log.e("OrderTrackerActivity", "Preorder video retry exhausted, hiding video");
            hidePreorderWaitingVideo();
            return;
        }

        preorderVideoRetryCount++;
        preorderVideoRetryRunnable = () -> {
            if (binding == null || binding.videoPreorderWaiting == null || preorderVideoPlayer == null) {
                return;
            }

            try {
                String videoUri = "android.resource://" + getPackageName() + "/" + R.raw.ads_video;
                MediaItem mediaItem = MediaItem.fromUri(Uri.parse(videoUri));
                preorderVideoPlayer.setMediaItem(mediaItem);
                preorderVideoPlayer.prepare();
                if (binding.videoPreorderWaiting.getVisibility() != View.VISIBLE) {
                    binding.videoPreorderWaiting.setVisibility(View.VISIBLE);
                }
                preorderVideoPlayer.play();
            } catch (Exception e) {
                Log.e("OrderTrackerActivity", "Preorder video retry failed", e);
                hidePreorderWaitingVideo();
            }
        };

        socketHandler.postDelayed(preorderVideoRetryRunnable, PREORDER_VIDEO_RETRY_DELAY_MS);
    }

    private void cancelPreorderVideoRetry() {
        if (preorderVideoRetryRunnable != null) {
            socketHandler.removeCallbacks(preorderVideoRetryRunnable);
            preorderVideoRetryRunnable = null;
        }
    }

    private boolean readPreorderHintFromIntent() {
        Intent intent = getIntent();
        if (intent == null) {
            return false;
        }

        int preorderInt = intent.getIntExtra("is_preorder", 0);
        int scheduledInt = intent.getIntExtra("is_scheduled", 0);
        boolean preorderBool = intent.getBooleanExtra("is_preorder", false);
        boolean scheduledBool = intent.getBooleanExtra("is_scheduled", false);

        return preorderInt == 1 || scheduledInt == 1 || preorderBool || scheduledBool;
    }

    private void applyInitialMapSurfaceState() {
        // Video always plays in background; user taps mini-map to reveal full map
        showPreorderWaitingVideo();
    }

    private void syncMapSurfaceWithScheduleState() {
        if (isOrderCompleted) {
            isFullMapUserVisible = false;
            showCompletedMapImage();
            pendingMapInfo = null;
            return;
        }

        hideCompletedMapImage();

        // If user tapped mini-map to reveal the full map, keep it visible and just
        // apply any pending marker updates without switching back to the video.
        if (isFullMapUserVisible) {
            if (mMap != null && pendingMapInfo != null) {
                handleMapMarkers(pendingMapInfo, pendingMapInfo.getOrderStep());
                pendingMapInfo = null;
            }
            return;
        }

        // Default: show looping video in the background for all active order states.
        // The full map is revealed only when the user taps the mini-map thumbnail.
        showPreorderWaitingVideo();

        if (mMap != null && pendingMapInfo != null) {
            handleMapMarkers(pendingMapInfo, pendingMapInfo.getOrderStep());
            pendingMapInfo = null;
        }
    }

    private void showPreorderWaitingVideo() {
        if (binding == null || binding.videoPreorderWaiting == null || preorderVideoPlayer == null) {
            return;
        }

        try {
            cancelPreorderVideoRetry();
            String videoUri = "android.resource://" + getPackageName() + "/" + R.raw.ads_video;
            Object taggedUri = binding.videoPreorderWaiting.getTag();
            if (!(taggedUri instanceof String) || !videoUri.equals(taggedUri)) {
                MediaItem mediaItem = MediaItem.fromUri(Uri.parse(videoUri));
                preorderVideoPlayer.setMediaItem(mediaItem);
                preorderVideoPlayer.prepare();
                binding.videoPreorderWaiting.setTag(videoUri);
            }

            binding.videoPreorderWaiting.setVisibility(View.VISIBLE);
            binding.videoPreorderWaiting.requestFocus();

            setMapFragmentVisibility(false);

            if (binding.imgMapPreview != null) {
                binding.imgMapPreview.setVisibility(View.GONE);
            }
            if (binding.btnOpenMapPreview != null) {
                binding.btnOpenMapPreview.setVisibility(View.GONE);
            }

            if (!preorderVideoPlayer.isPlaying()) {
                preorderVideoPlayer.play();
            }
        } catch (Exception e) {
            Log.e("OrderTrackerActivity", "Unable to show preorder video", e);
            hidePreorderWaitingVideo();
        }
    }

    private void hidePreorderWaitingVideo() {
        hidePreorderWaitingVideo(true);
    }

    private void hidePreorderWaitingVideo(boolean showMap) {
        if (binding == null || binding.videoPreorderWaiting == null) {
            return;
        }

        cancelPreorderVideoRetry();

        try {
            if (preorderVideoPlayer != null && preorderVideoPlayer.isPlaying()) {
                preorderVideoPlayer.pause();
            }
            binding.videoPreorderWaiting.setVisibility(View.GONE);
        } catch (Exception e) {
            Log.e("OrderTrackerActivity", "Unable to hide preorder video", e);
        }

        setMapFragmentVisibility(showMap);
    }

    private void setMapFragmentVisibility(boolean showMap) {
        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager().findFragmentById(R.id.map);
        if (mapFragment != null && mapFragment.getView() != null) {
            mapFragment.getView().setVisibility(showMap ? View.VISIBLE : View.GONE);
        }
    }

    private void showCompletedMapImage() {
        if (binding == null) {
            return;
        }

        isFullMapUserVisible = false;
        hidePreorderWaitingVideo(false);
        setMapFragmentVisibility(false);

        if (binding.imgMapPreview != null) {
            binding.imgMapPreview.setImageResource(R.drawable.mannn);
            binding.imgMapPreview.setVisibility(View.VISIBLE);
        }

        if (binding.btnOpenMapPreview != null) {
            binding.btnOpenMapPreview.setVisibility(View.GONE);
        }

        if (binding.imgMiniMap != null) {
            binding.imgMiniMap.setImageResource(R.drawable.mannn);
        }

        updateOrderCompletedBadge();
    }

    private void updateOrderCompletedBadge() {
        if (binding == null) {
            return;
        }

        // Hide time display and show checkmark
        if (binding.txtEstimatedTime != null) {
            binding.txtEstimatedTime.setVisibility(View.GONE);
        }
        if (binding.txtEstimatedTimeLabel != null) {
            binding.txtEstimatedTimeLabel.setVisibility(View.GONE);
        }
        if (binding.imgOrderCompletedTick != null) {
            binding.imgOrderCompletedTick.setVisibility(View.VISIBLE);
        }
    }

    private void hideCompletedMapImage() {
        if (binding == null || binding.imgMapPreview == null) {
            return;
        }
        binding.imgMapPreview.setVisibility(View.GONE);
    }

    private void pausePreorderWaitingVideo() {
        if (preorderVideoPlayer == null) {
            return;
        }

        try {
            if (preorderVideoPlayer.isPlaying()) {
                preorderVideoPlayer.pause();
            }
        } catch (Exception e) {
            Log.e("OrderTrackerActivity", "Unable to pause preorder video", e);
        }
    }

    private void stopPreorderWaitingVideo() {
        cancelPreorderVideoRetry();

        try {
            if (preorderVideoPlayer != null) {
                preorderVideoPlayer.stop();
                preorderVideoPlayer.clearMediaItems();
            }
        } catch (Exception e) {
            Log.e("OrderTrackerActivity", "Unable to stop preorder video", e);
        }
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }

    private void attachMapViewTouchInterceptor() {
        if (binding == null) {
            return;
        }

        SupportMapFragment mapFragment =
                (SupportMapFragment) getSupportFragmentManager().findFragmentById(R.id.map);
        if (mapFragment == null || mapFragment.getView() == null) {
            return;
        }

        mapFragment.getView().setOnTouchListener((v, event) -> {
            int action = event.getActionMasked();
            boolean releaseParentScroll = action == android.view.MotionEvent.ACTION_UP
                    || action == android.view.MotionEvent.ACTION_CANCEL;
            binding.getRoot().requestDisallowInterceptTouchEvent(!releaseParentScroll);
            return false;
        });
    }

    private List<String> buildSocketCandidates() {
        List<String> candidates = new ArrayList<>();
        try {
            Uri apiUri = Uri.parse(APIClient.baseUrl);
            String host = apiUri != null ? apiUri.getHost() : null;
            String scheme = "https".equalsIgnoreCase(apiUri != null ? apiUri.getScheme() : null) ? "wss" : "ws";

            if (!isEmpty(host)) {
                candidates.add(scheme + "://" + host + ":8081");
                candidates.add("ws://" + host + ":8081");
            }

            // Local LAN websocket server candidates
            candidates.add("ws://192.168.1.59:8081");
            candidates.add("wss://192.168.1.59:8081");

            if (isLocalHost(host)) {
                candidates.add("ws://10.0.2.2:8081");
            }

            List<String> unique = new ArrayList<>();
            for (String item : candidates) {
                if (!isEmpty(item) && !unique.contains(item)) {
                    unique.add(item);
                }
            }
            return unique;
        } catch (Exception e) {
            Log.e(WS_TAG, "Unable to build socket candidates", e);
            List<String> fallback = new ArrayList<>();
            fallback.add("ws://192.168.1.59:8081");
            return fallback;
        }
    }

    private boolean isLocalHost(String host) {
        if (isEmpty(host)) {
            return true;
        }
        String h = host.trim().toLowerCase(Locale.US);
        return "localhost".equals(h) || "127.0.0.1".equals(h) || "0.0.0.0".equals(h);
    }

    private String getCurrentSocketUrl() {
        if (socketUrlCandidates.isEmpty()) {
            return socketUrl;
        }
        if (socketCandidateIndex < 0 || socketCandidateIndex >= socketUrlCandidates.size()) {
            socketCandidateIndex = 0;
        }
        return socketUrlCandidates.get(socketCandidateIndex);
    }

    private void connectOrderSocket() {
        String targetSocketUrl = getCurrentSocketUrl();
        if (isEmpty(oID) || isEmpty(targetSocketUrl) || socketClient == null) {
            Log.w(WS_TAG, "SOCKET CONNECT SKIPPED: missing orderId/url/client");
            return;
        }

        socketManualClose = false;
        cancelSocketReconnect();
        socketUrl = targetSocketUrl;
        Log.d(WS_TAG, "SOCKET CONNECT ATTEMPT: url=" + targetSocketUrl + ", order_id=" + oID + ", client_id=" + socketClientId);

        okhttp3.Request request = new okhttp3.Request.Builder().url(targetSocketUrl).build();

        orderWebSocket = socketClient.newWebSocket(request, new WebSocketListener() {
            @Override
            public void onOpen(@NonNull WebSocket webSocket, @NonNull Response response) {
                socketReconnectAttempt = 0;
                Log.d(WS_TAG, "SOCKET CONNECTED: " + targetSocketUrl);
                sendSocketJoin(webSocket);
            }

            @Override
            public void onMessage(@NonNull WebSocket webSocket, @NonNull String text) {
                Log.d(WS_TAG, "RAW MESSAGE RECEIVED: " + text);
                handleSocketMessage(text);
            }

            @Override
            public void onClosed(@NonNull WebSocket webSocket, int code, @NonNull String reason) {
                Log.d(WS_TAG, "SOCKET DISCONNECTED: code=" + code + ", reason=" + reason);
                if (!socketManualClose) {
                    scheduleSocketReconnect();
                }
            }

            @Override
            public void onFailure(@NonNull WebSocket webSocket, @NonNull Throwable t, Response response) {
                Log.e(WS_TAG, "SOCKET DISCONNECTED: " + t.getMessage());
                advanceSocketCandidate();
                if (!socketManualClose) {
                    scheduleSocketReconnect();
                }
            }
        });
    }

    private void advanceSocketCandidate() {
        if (socketUrlCandidates.size() <= 1) {
            return;
        }
        socketCandidateIndex = (socketCandidateIndex + 1) % socketUrlCandidates.size();
        socketUrl = socketUrlCandidates.get(socketCandidateIndex);
    }

    private void sendSocketJoin(WebSocket webSocket) {
        try {
            JSONObject joinPayload = new JSONObject();
            joinPayload.put("type", "join");
            joinPayload.put("order_id", oID);
            joinPayload.put("client_id", socketClientId);
            webSocket.send(joinPayload.toString());
            Log.d(WS_TAG, "JOIN SENT: " + joinPayload);
        } catch (Exception e) {
            Log.e(WS_TAG, "Unable to send join message", e);
        }
    }

    private void handleSocketMessage(String messageText) {
        if (isEmpty(messageText)) {
            return;
        }
        try {
            JSONObject payload = new JSONObject(messageText);
            String type = payload.optString("type", "");
            if ("joined".equalsIgnoreCase(type)) {
                Log.d(WS_TAG, "JOIN SUCCESS: " + payload.toString());
                return;
            }
            if ("connected".equalsIgnoreCase(type)) {
                Log.d(WS_TAG, "SOCKET CONNECTED ACK: " + payload.toString());
                return;
            }
            if ("error".equalsIgnoreCase(type)) {
                Log.e(WS_TAG, "SERVER ERROR: " + payload.toString());
                return;
            }
            if (!"location_update".equalsIgnoreCase(type)) {
                Log.d(WS_TAG, "IGNORE MESSAGE TYPE: " + type);
                return;
            }

            String messageOrderId = payload.optString("order_id", "");
            if (!isEmpty(messageOrderId) && !messageOrderId.equalsIgnoreCase(oID)) {
                Log.w(WS_TAG, "IGNORE LOCATION: order_id mismatch. expected=" + oID + ", got=" + messageOrderId);
                return;
            }

            boolean hasLat = payload.has("lat") || payload.has("latitude");
            boolean hasLng = payload.has("lng") || payload.has("long") || payload.has("longitude");
            if (!hasLat || !hasLng) {
                Log.w(WS_TAG, "INVALID LOCATION UPDATE: lat/lng missing -> " + payload.toString());
                return;
            }

            double lat = readDouble(payload, new String[]{"lat", "latitude"});
            double lng = readDouble(payload, new String[]{"lng", "long", "longitude"});
            if (Double.isNaN(lat) || Double.isNaN(lng)) {
                Log.w(WS_TAG, "INVALID LOCATION UPDATE: lat/lng NaN -> " + payload.toString());
                return;
            }

            Log.d(WS_TAG, "LOCATION UPDATE RECEIVED: lat=" + lat + ", lng=" + lng + ", order_id=" + messageOrderId);
            lastSocketLocationUpdateAtMs = System.currentTimeMillis();

            runOnUiThread(() -> applyLiveRiderLocation(lat, lng));
        } catch (Exception e) {
            Log.e(WS_TAG, "Invalid message: " + messageText, e);
        }
    }

    private double readDouble(JSONObject payload, String[] keys) {
        if (payload == null || keys == null) {
            return Double.NaN;
        }
        for (String key : keys) {
            if (!payload.has(key)) {
                continue;
            }
            try {
                Object value = payload.get(key);
                if (value instanceof Number) {
                    return ((Number) value).doubleValue();
                }
                if (value instanceof String) {
                    return Double.parseDouble(((String) value).trim());
                }
            } catch (Exception ignored) {
            }
        }
        return Double.NaN;
    }

    private void applyLiveRiderLocation(double lat, double lng) {
        liveRiderLat = lat;
        liveRiderLng = lng;
        Log.d(WS_TAG, "MAP MARKER UPDATED: lat=" + lat + ", lng=" + lng);

        if (latestMapInfo == null) {
            return;
        }

        if (latestMapInfo.getOrderStep() < 2) {
            return;
        }

        LatLng newPosition = new LatLng(lat, lng);
        if (mMap != null && riderMarker != null) {
            animateMarkerToGB(riderMarker, newPosition, new LatLngInterpolator.Spherical());
            maybeRefreshLiveRoute(newPosition);
            scheduleMapSnapshot();
            return;
        }

        if (mMap != null) {
            handleMapMarkers(latestMapInfo, latestMapInfo.getOrderStep());
        }
    }

    private void maybeRefreshLiveRoute(LatLng riderPosition) {
        if (latestMapInfo == null || riderPosition == null || mMap == null) {
            return;
        }
        if (latestMapInfo.getOrderStep() < 3) {
            return;
        }
        double custLat = latestMapInfo.getCustAddressLat();
        double custLng = latestMapInfo.getCustAddressLong();
        if (custLat == 0d && custLng == 0d) {
            return;
        }
        // Draw a straight-line placeholder immediately so the line moves with the rider
        drawOrUpdatePolyline(riderPosition, new LatLng(custLat, custLng));
        // Refresh the actual road route via Routes API (throttled internally at 10s)
        requestAndApplyLiveEta(latestMapInfo, false);
    }

    private void scheduleSocketReconnect() {
        if (socketManualClose) {
            return;
        }

        cancelSocketReconnect();

        int cappedAttempt = Math.min(socketReconnectAttempt, 5);
        long baseDelayMs = (long) Math.pow(2, cappedAttempt) * 1000L;
        long delayMs = Math.min(baseDelayMs, WS_MAX_BACKOFF_SECONDS * 1000L);
        long jitterMs = (long) (Math.random() * 400L);
        long finalDelayMs = delayMs + jitterMs;
        socketReconnectAttempt++;
        Log.w(WS_TAG, "RECONNECT ATTEMPT: attempt=" + socketReconnectAttempt + ", delayMs=" + finalDelayMs + ", nextUrl=" + getCurrentSocketUrl());

        reconnectRunnable = this::connectOrderSocket;
        socketHandler.postDelayed(reconnectRunnable, finalDelayMs);
    }

    private void cancelSocketReconnect() {
        if (reconnectRunnable != null) {
            socketHandler.removeCallbacks(reconnectRunnable);
            reconnectRunnable = null;
        }
    }

    private void startAcceptedOrderAutoRefresh() {
        if (acceptedOrderRefreshRunnable != null || isOrderCompleted || !isAcceptedOrder()) {
            return;
        }

        acceptedOrderRefreshRunnable = new Runnable() {
            @Override
            public void run() {
                if (isOrderCompleted || !isAcceptedOrder()) {
                    stopAcceptedOrderAutoRefresh();
                    return;
                }

                // Refresh order APIs silently so accepted state can move to next step quickly.
                getOrdersTrack(false);
                getOrderScheduleInfo();
                socketHandler.postDelayed(this, ACCEPTED_ORDER_REFRESH_INTERVAL_MS);
            }
        };

        socketHandler.postDelayed(acceptedOrderRefreshRunnable, ACCEPTED_ORDER_REFRESH_INTERVAL_MS);
    }

    private void stopAcceptedOrderAutoRefresh() {
        if (acceptedOrderRefreshRunnable != null) {
            socketHandler.removeCallbacks(acceptedOrderRefreshRunnable);
            acceptedOrderRefreshRunnable = null;
        }
    }

    private void startStatusPolling() {
        if (statusPollingRunnable != null || isOrderCompleted) return;
        statusPollingRunnable = new Runnable() {
            @Override
            public void run() {
                if (isOrderCompleted || isFinishing() || isDestroyed()) {
                    stopStatusPolling();
                    return;
                }
                // Both APIs must run: getOrdersTrack gives map/step info,
                // getOrderScheduleInfo gives the actual oStatus ("accepted", "processing", etc.)
                // Without getOrderScheduleInfo, currentOrderStatus never updates after startup.
                getOrdersTrack(false);
                getOrderScheduleInfo();
                socketHandler.postDelayed(this, STATUS_POLLING_INTERVAL_MS);
            }
        };
        socketHandler.postDelayed(statusPollingRunnable, STATUS_POLLING_INTERVAL_MS);
    }

    private void stopStatusPolling() {
        if (statusPollingRunnable != null) {
            socketHandler.removeCallbacks(statusPollingRunnable);
            statusPollingRunnable = null;
        }
    }

    private void startLiveTrackingFallbackRefresh() {
        if (liveTrackingFallbackRefreshRunnable != null || isOrderCompleted) {
            return;
        }

        liveTrackingFallbackRefreshRunnable = new Runnable() {
            @Override
            public void run() {
                if (isOrderCompleted) {
                    stopLiveTrackingFallbackRefresh();
                    return;
                }

                boolean shouldTrack = latestMapInfo != null && latestMapInfo.getOrderStep() >= 2;
                if (shouldTrack) {
                    long now = System.currentTimeMillis();
                    boolean isSocketStale = lastSocketLocationUpdateAtMs <= 0L
                            || (now - lastSocketLocationUpdateAtMs) > SOCKET_STALE_THRESHOLD_MS;
                    if (isSocketStale) {
                        Log.w(WS_TAG, "SOCKET STALE: fallback API refresh for live rider location");
                        getOrdersTrack(false);
                    }
                }

                socketHandler.postDelayed(this, LIVE_TRACKING_FALLBACK_REFRESH_INTERVAL_MS);
            }
        };

        socketHandler.postDelayed(liveTrackingFallbackRefreshRunnable, LIVE_TRACKING_FALLBACK_REFRESH_INTERVAL_MS);
    }

    private void stopLiveTrackingFallbackRefresh() {
        if (liveTrackingFallbackRefreshRunnable != null) {
            socketHandler.removeCallbacks(liveTrackingFallbackRefreshRunnable);
            liveTrackingFallbackRefreshRunnable = null;
        }
    }

    private void startPeriodicMapInfoRefresh() {
        if (periodicMapInfoRefreshRunnable != null || isOrderCompleted) {
            return;
        }

        periodicMapInfoRefreshRunnable = new Runnable() {
            @Override
            public void run() {
                if (isOrderCompleted) {
                    stopPeriodicMapInfoRefresh();
                    return;
                }

                // Call map-info API every 3 minutes only when order is On Route.
                if (isOnRouteOrder()) {
                    getOrdersTrack(false);
                }
                socketHandler.postDelayed(this, PERIODIC_MAP_INFO_REFRESH_INTERVAL_MS);
            }
        };

        socketHandler.postDelayed(periodicMapInfoRefreshRunnable, PERIODIC_MAP_INFO_REFRESH_INTERVAL_MS);
    }

    private void stopPeriodicMapInfoRefresh() {
        if (periodicMapInfoRefreshRunnable != null) {
            socketHandler.removeCallbacks(periodicMapInfoRefreshRunnable);
            periodicMapInfoRefreshRunnable = null;
        }
    }

    private void disconnectOrderSocket() {
        socketManualClose = true;
        cancelSocketReconnect();
        stopAcceptedOrderAutoRefresh();
        socketReconnectAttempt = 0;
        socketCandidateIndex = 0;
        if (orderWebSocket != null) {
            orderWebSocket.close(1000, "screen_closed");
            orderWebSocket = null;
        }
    }

    private void getOrdersTrack() {
        getOrdersTrack(true);
    }

    private void getOrdersTrack(boolean showLoader) {
        if (showLoader) {
            custPrograssbar.prograssCreate(this);
        }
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

    private void callDeliveryPartner(Mapinfo mapinfo) {
        if (mapinfo == null) {
            return;
        }

        String phoneNumber = digitsOnly(mapinfo.getRiderMobile());
        if (isEmpty(phoneNumber)) {
            phoneNumber = digitsOnly(resolveRiderReceiverId(mapinfo));
        }

        if (isEmpty(phoneNumber)) {
            return;
        }

        Uri phoneUri = Uri.parse("tel:" + phoneNumber);
        Intent callIntent;
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE)
                == PackageManager.PERMISSION_GRANTED) {
            callIntent = new Intent(Intent.ACTION_CALL, phoneUri);
        } else {
            // Fallback keeps flow error-free when runtime permission is missing.
            callIntent = new Intent(Intent.ACTION_DIAL, phoneUri);
        }

        if (callIntent.resolveActivity(getPackageManager()) != null) {
            startActivity(callIntent);
        }
    }

    private void startVoiceCallToDelivery(Mapinfo mapinfo) {
        if (mapinfo == null) {
            return;
        }

        if (user == null || isEmpty(user.getId())) {
            return;
        }

        String riderReceiverId = resolveRiderReceiverId(mapinfo);
        if (isEmpty(riderReceiverId)) {
            return;
        }

        String orderIdPart = !isEmpty(mapinfo.getOrderid()) ? mapinfo.getOrderid() : oID;
        String callerId = user.getId().trim();
        String callId = "order_" + sanitizeId(orderIdPart) + "_" + sanitizeId(callerId) + "_" + System.currentTimeMillis();
        String channelName = callId;
        int callerUid = parsePositiveInt(callerId, 0);
        if (callerUid <= 0) {
            callerUid = (int) (System.currentTimeMillis() % 100000L) + 1;
        }

        binding.txtDmobile.setEnabled(false);
        requestOutgoingCallTokenAndSignal(mapinfo, riderReceiverId, callId, channelName, callerUid);
    }

    private void requestOutgoingCallTokenAndSignal(Mapinfo mapinfo, String riderReceiverId, String callId, String channelName, int callerUid) {
        try {
            JSONObject tokenBody = new JSONObject();
            tokenBody.put("channel_name", channelName);
            tokenBody.put("uid", callerUid);

            RequestBody requestBody = RequestBody.create(
                    MediaType.parse("application/json"),
                    tokenBody.toString()
            );

            Request request = new Request.Builder()
                    .url(AGORA_TOKEN_API_URL)
                    .addHeader("Content-Type", "application/json")
                    .post(requestBody)
                    .build();

            OkHttpClient client = socketClient != null
                    ? socketClient
                    : new OkHttpClient.Builder().retryOnConnectionFailure(true).build();

            client.newCall(request).enqueue(new okhttp3.Callback() {
                @Override
                public void onFailure(@NonNull okhttp3.Call call, @NonNull IOException e) {
                    runOnUiThread(() -> {
                        binding.txtDmobile.setEnabled(true);
                    });
                    Log.e("OrderTrackerActivity", "Token API failed", e);
                }

                @Override
                public void onResponse(@NonNull okhttp3.Call call, @NonNull Response response) throws IOException {
                    String responseBody = response.body() != null ? response.body().string() : "";
                    if (!response.isSuccessful()) {
                        runOnUiThread(() -> {
                            binding.txtDmobile.setEnabled(true);
                        });
                        Log.e("OrderTrackerActivity", "Token API HTTP " + response.code() + ": " + responseBody);
                        return;
                    }

                    try {
                        JSONObject tokenResponse = new JSONObject(responseBody);
                        boolean ok = "true".equalsIgnoreCase(tokenResponse.optString("Result"))
                                || "200".equalsIgnoreCase(tokenResponse.optString("ResponseCode"));

                        if (!ok) {
                            runOnUiThread(() -> {
                                binding.txtDmobile.setEnabled(true);
                            });
                            return;
                        }

                        String token = tokenResponse.optString("token", "");
                        String appId = tokenResponse.optString("app_id", DEFAULT_AGORA_APP_ID);
                        String finalChannelName = tokenResponse.optString("channel_name", channelName);
                        if (isEmpty(token) || isEmpty(finalChannelName)) {
                            runOnUiThread(() -> {
                                binding.txtDmobile.setEnabled(true);
                            });
                            return;
                        }

                        VoiceCallPayload payload = new VoiceCallPayload();
                        payload.setCallId(callId);
                        payload.setOrderId(!isEmpty(mapinfo.getOrderid()) ? mapinfo.getOrderid() : oID);
                        payload.setChannelName(finalChannelName);
                        payload.setToken(token);
                        payload.setAppId(appId);
                        payload.setUid(callerUid);
                        payload.setCallType("audio");
                        payload.setStatus("ringing");
                        payload.setCallerRole("customer");
                        payload.setCallerId(user.getId());
                        payload.setCallerName(!isEmpty(user.getName()) ? user.getName() : "Customer");
                        payload.setReceiverRole("delivery_boy");
                        payload.setReceiverId(riderReceiverId);
                        payload.setSource("customer_app_android");

                        writeOutgoingCallSignalAndLaunch(payload, riderReceiverId);
                    } catch (Exception e) {
                        runOnUiThread(() -> {
                            binding.txtDmobile.setEnabled(true);
                        });
                        Log.e("OrderTrackerActivity", "Token response parse failed", e);
                    }
                }
            });
        } catch (Exception e) {
            binding.txtDmobile.setEnabled(true);
            Log.e("OrderTrackerActivity", "Failed to prepare outgoing call", e);
        }
    }

    private void writeOutgoingCallSignalAndLaunch(VoiceCallPayload payload, String riderReceiverId) {
        String customerId = user != null ? user.getId() : "";
        String signalPath = "voice_call_signaling/delivery_boy_" + riderReceiverId + "/incoming/" + payload.getCallId();
        DatabaseReference callRef = FirebaseDatabase
                .getInstance(RealtimeCallManager.RTDB_URL)
                .getReference("voice_call_signaling")
                .child("delivery_boy_" + riderReceiverId)
                .child("incoming")
                .child(payload.getCallId());

        Map<String, Object> callData = new HashMap<>();
        callData.put("call_id", payload.getCallId());
        callData.put("order_id", payload.getOrderId());
        callData.put("channel_name", payload.getChannelName());
        callData.put("token", payload.getToken());
        callData.put("app_id", payload.getAppId());
        callData.put("uid", payload.getUid());
        callData.put("call_type", payload.getCallType());
        callData.put("status", "ringing");
        callData.put("caller_role", "customer");
        callData.put("caller_id", customerId);
        callData.put("caller_name", payload.getCallerName());
        callData.put("receiver_role", "delivery_boy");
        callData.put("receiver_id", riderReceiverId);
        callData.put("source", "customer_app_android");
        callData.put("created_at", ServerValue.TIMESTAMP);
        callData.put("updated_at", ServerValue.TIMESTAMP);

        callRef.updateChildren(callData)
                .addOnSuccessListener(unused -> runOnUiThread(() -> {
                    binding.txtDmobile.setEnabled(true);
                    Intent intent = AgoraCallActivity.createOutgoingIntent(OrderTrackerActivity.this, payload, signalPath);
                    startActivity(intent);
                }))
                .addOnFailureListener(e -> runOnUiThread(() -> {
                    binding.txtDmobile.setEnabled(true);
                    Log.e("OrderTrackerActivity", "Failed to write outgoing call node", e);
                }));
    }

    private String resolveRiderReceiverId(Mapinfo mapinfo) {
        if (mapinfo == null) {
            return "";
        }

        if (!isEmpty(mapinfo.getRiderId())) {
            return mapinfo.getRiderId().trim();
        }

        String mobileDigits = digitsOnly(mapinfo.getRiderMobile());
        if (!isEmpty(mobileDigits)) {
            return mobileDigits;
        }

        return "";
    }

    private String sanitizeId(String value) {
        if (isEmpty(value)) {
            return "0";
        }
        return value.trim().replaceAll("[^A-Za-z0-9_-]", "_");
    }

    private String digitsOnly(String value) {
        if (isEmpty(value)) {
            return "";
        }
        String digits = value.replaceAll("[^0-9]", "");
        return digits.trim();
    }



    private void setupOrderProductsRecycler() {
        orderProductsAdapter = new OrderProductsAdapter(orderProducts);
        LinearLayoutManager layoutManager = new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false);
        binding.recyclerOrderProducts.setLayoutManager(layoutManager);
        binding.recyclerOrderProducts.setAdapter(orderProductsAdapter);
    }

    private void resetUiForLoading() {
        clearScheduleEtaPlaceholderState();
        binding.txtOrderid.setText("");
        binding.txtOrdertime.setText("");
        binding.txtDeliveryStatus.setText("Loading order details...");
        binding.txtArrivingTime.setText("Arriving in -- mins");
        binding.txtDstatus.setText("");
        binding.txtRtitle.setText("");
        binding.txtRstatus.setText("");
        binding.imgRestorent.setImageResource(R.drawable.restaurent_image);
        binding.txtEstimatedTime.setText("--");
        binding.lvlRestorent.setVisibility(View.GONE);
        bindOrderProducts(null);
        resetTrackerOrderDetailsUi();
    }

    private void resetTrackerOrderDetailsUi() {
        binding.cardTrackerOrderDetails.setVisibility(View.GONE);
        binding.cardTrackerPaymentMethod.setVisibility(View.GONE);
        binding.lvlTrackerCompletdate.setVisibility(View.GONE);
        binding.lvlTrackerDeliverytips.setVisibility(View.GONE);
        binding.lvlTrackerStorecharge.setVisibility(View.GONE);
        binding.lvlTrackerTaxandcharge.setVisibility(View.GONE);
        binding.lvlTrackerDiscount.setVisibility(View.GONE);
        binding.lvlTrackerRazorpayDiscount.setVisibility(View.GONE);
        binding.lvlTrackerWallet.setVisibility(View.GONE);
        binding.cardTrackerAdditionalCharges.setVisibility(View.GONE);
        binding.cardTrackerDiscountsSection.setVisibility(View.GONE);
        binding.lvlTrackerYouSaved.setVisibility(View.GONE);
        binding.lvlTrackerItemlist.removeAllViews();
        binding.lvlTrackerSurchargeContainer.removeAllViews();
        binding.viewTrackerSurchargeDivider.setVisibility(View.GONE);
        binding.lvlTrackerSurchargeContainer.setVisibility(View.GONE);
        binding.txtTrackerTotalPaidAmount.setText("");
        binding.txtTrackerSubtotalValue.setText("");
        binding.txtTrackerYouSavedAmount.setText("");
    }

    private void getOrderScheduleInfo() {
        hasResolvedScheduleState = false;
        JSONObject jsonObject = new JSONObject();
        try {
            jsonObject.put("orderid", oID);
        } catch (Exception e) {
            e.printStackTrace();
            return;
        }

        RequestBody body = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
        Call<JsonObject> call = APIClient.getInterface().getOrderDetalis(body);
        call.enqueue(new retrofit2.Callback<JsonObject>() {
            @Override
            public void onResponse(Call<JsonObject> call, retrofit2.Response<JsonObject> response) {
                if (!response.isSuccessful() || response.body() == null) {
                    clearScheduleEtaPlaceholderState();
                    hideScheduleCountdownViews();
                    hasResolvedScheduleState = true;
                    syncMapSurfaceWithScheduleState();
                    return;
                }

                try {
                    OrderDetail orderDetail = new Gson().fromJson(response.body(), OrderDetail.class);
                    if (orderDetail != null && "true".equalsIgnoreCase(orderDetail.getResult()) && orderDetail.getOrderInfo() != null) {
                      OrderInfo orderInfo = orderDetail.getOrderInfo();
                      isLikelyPreorderFlow = isLikelyPreorderFlow || orderInfo.getIsPreorder() == 1 || orderInfo.getIsScheduled() == 1;
                        updateScheduleEtaPlaceholderState(orderInfo);

                        applyTrackerOrderDetails(orderDetail);
                        applyOrderInfoStatusAndTimer(orderInfo);
                        currentOrderStatus = orderInfo.getOStatus();

                        if (latestMapInfo != null && !isOrderCompleted) {
                            updateDeliveryStatus(latestMapInfo);
                        }

                        // Load restaurant image from OrderInfo
                        String restImg = orderInfo.getRestImg();
                        if (!isEmpty(restImg)) {
                            Glide.with(OrderTrackerActivity.this)
                                    .load(buildImageUrl(restImg)).placeholder(R.drawable.restaurent_image).error(R.drawable.restaurent_image).into(binding.imgRestorent);
                        }

                        String ridFromOrder = orderInfo.getRid();
                        if (!isEmpty(ridFromOrder)) {
                            currentRestaurantId = ridFromOrder;
                        }

                        if (!isEmpty(currentRestaurantId)) {
                            fetchRestaurantProducts(currentRestaurantId);
                        } else {
                            fetchRestaurantIdByName(orderInfo.getRestName());
                        }

                        if (orderInfo.getIsScheduled() == 1) {
                            startScheduleCountdown(
                                    orderInfo.getScheduleDisplayDate(),
                                    orderInfo.getScheduleDisplayTime(),
                                    orderInfo.getScheduleDate(),
                                    orderInfo.getScheduleTime()
                            );
                        } else {
                            clearScheduleEtaPlaceholderState();
                            hideScheduleCountdownViews();
                        }

                        hasResolvedScheduleState = true;
                        syncMapSurfaceWithScheduleState();
                    } else {
                        clearScheduleEtaPlaceholderState();
                        hideScheduleCountdownViews();
                        hasResolvedScheduleState = true;
                        syncMapSurfaceWithScheduleState();
                    }
                } catch (Exception e) {
                    Log.e("OrderTrackerActivity", "Unable to parse schedule info: " + e.getMessage());
                    clearScheduleEtaPlaceholderState();
                    hideScheduleCountdownViews();
                    hasResolvedScheduleState = true;
                    syncMapSurfaceWithScheduleState();
                }
            }

            @Override
            public void onFailure(Call<JsonObject> call, Throwable t) {
                clearScheduleEtaPlaceholderState();
                hideScheduleCountdownViews();
                hasResolvedScheduleState = true;
                syncMapSurfaceWithScheduleState();
            }
        });
    }

    private void applyTrackerOrderDetails(OrderDetail orderDetail) {
        if (orderDetail == null || orderDetail.getOrderInfo() == null) {
            resetTrackerOrderDetailsUi();
            return;
        }

        OrderInfo orderInfo = orderDetail.getOrderInfo();
        binding.cardTrackerOrderDetails.setVisibility(View.VISIBLE);

        String currencySymbol = sessionManager != null
                ? sessionManager.getStringData(SessionManager.currency)
                : "";
        if (isEmpty(currencySymbol)) {
            currencySymbol = "₹";
        }

        binding.txtTrackerOrderid.setText(getString(R.string.orderid) + safe(orderInfo.getOrderId()));
        binding.txtTrackerRestName.setText(firstNonEmpty(orderInfo.getRestName(), currentRestaurantName));
        binding.txtTrackerRestAddress.setText(firstNonEmpty(orderInfo.getRestAddress(), currentRestaurantAddress));
        binding.txtTrackerCustomerType.setText(firstNonEmpty(orderInfo.getAddressType(), "Current Location"));
        binding.txtTrackerCustomerAddress.setText(safe(orderInfo.getCustAddress()));

        if (!isEmpty(orderInfo.getOStatus()) && "completed".equalsIgnoreCase(orderInfo.getOStatus().trim())) {
            binding.lvlTrackerCompletdate.setVisibility(View.VISIBLE);
            binding.txtTrackerDeliveryboy.setText(safe(orderInfo.getRiderName()));
            binding.txtTrackerCompletdate.setText(safe(orderInfo.getOrderCompleteDate()));
        } else {
            binding.lvlTrackerCompletdate.setVisibility(View.GONE);
        }

        setTrackerOrderItems(binding.lvlTrackerItemlist, orderInfo.getOrderItems(), currencySymbol);

        binding.txtTrackerItemtotal.setText(currencySymbol + valueOrZero(orderInfo.getSubtotal()));

        double deliveryAmt = parseAmountDouble(orderInfo.getDeliveryCharge());
        if (deliveryAmt == 0) {
            binding.txtTrackerDcharge.setText("FREE");
            binding.txtTrackerDcharge.setTextColor(ContextCompat.getColor(this, R.color.green));
        } else {
            binding.txtTrackerDcharge.setText("+" + currencySymbol + valueOrZero(orderInfo.getDeliveryCharge()));
            binding.txtTrackerDcharge.setTextColor(ContextCompat.getColor(this, R.color.black1));
        }

        bindOptionalAmount(binding.lvlTrackerDeliverytips, binding.txtTrackerDtips, orderInfo.getRiderTip(), currencySymbol, "");
        bindOptionalAmount(binding.lvlTrackerStorecharge, binding.txtTrackerStorecharge, orderInfo.getRestCharge(), currencySymbol, "+");
        bindOptionalAmount(binding.lvlTrackerTaxandcharge, binding.txtTrackerTaxcharge, orderInfo.getTax(), currencySymbol, "+");
        bindSurchargeList(orderInfo.getSurchargeList(), orderInfo.getTotalSurcharge(), currencySymbol);

        double subtotal = parseAmountDouble(orderInfo.getSubtotal())
                + deliveryAmt
                + parseAmountDouble(orderInfo.getRiderTip())
                + parseAmountDouble(orderInfo.getRestCharge())
                + parseAmountDouble(orderInfo.getTax())
                + parseAmountDouble(orderInfo.getTotalSurcharge());
        binding.txtTrackerSubtotalValue.setText(currencySymbol + String.format(java.util.Locale.US, "%.0f", subtotal));

        boolean hasAnyDiscount = parseAmountDouble(orderInfo.getCouAmt()) > 0
                || parseAmountDouble(orderInfo.getRazorpayDiscountAmount()) > 0
                || parseAmountDouble(orderInfo.getWallAmt()) > 0;
        binding.cardTrackerDiscountsSection.setVisibility(hasAnyDiscount ? View.VISIBLE : View.GONE);

        bindOptionalAmount(binding.lvlTrackerDiscount, binding.txtTrackerDiscount, orderInfo.getCouAmt(), currencySymbol, "-");
        bindOptionalAmount(binding.lvlTrackerRazorpayDiscount, binding.txtTrackerRazorpayDiscount, orderInfo.getRazorpayDiscountAmount(), currencySymbol, "-");
        bindOptionalAmount(binding.lvlTrackerWallet, binding.txtTrackerWallet, orderInfo.getWallAmt(), currencySymbol, "-");

        double savings = parseAmountDouble(orderInfo.getCouAmt())
                + parseAmountDouble(orderInfo.getRazorpayDiscountAmount())
                + parseAmountDouble(orderInfo.getWallAmt());
        if (savings > 0) {
            binding.lvlTrackerYouSaved.setVisibility(View.VISIBLE);
            binding.txtTrackerYouSavedAmount.setText(currencySymbol + String.format(java.util.Locale.US, "%.2f", savings));
        } else {
            binding.lvlTrackerYouSaved.setVisibility(View.GONE);
        }

        String paymentMethod = safe(orderInfo.getPMethodName());
        binding.txtTrackerTotalPaidAmount.setText(currencySymbol + valueOrZero(orderInfo.getOrderTotal()));
        if (!isEmpty(paymentMethod)) {
            binding.txtTrackerPmethod.setText(getString(R.string.paid_using, paymentMethod));
            binding.cardTrackerPaymentMethod.setVisibility(View.VISIBLE);
        } else {
            binding.txtTrackerPmethod.setText("");
            binding.cardTrackerPaymentMethod.setVisibility(View.GONE);
        }
        binding.txtTrackerTopay.setText(currencySymbol + valueOrZero(orderInfo.getOrderTotal()));
    }

    private double parseAmountDouble(String s) {
        if (isEmpty(s)) return 0d;
        try { return Double.parseDouble(s.trim()); }
        catch (Exception e) { return 0d; }
    }

    private void bindOptionalAmount(View container, TextView valueView, String amount, String currencySymbol, String sign) {
        if (isZeroAmount(amount)) {
            container.setVisibility(View.GONE);
            return;
        }

        container.setVisibility(View.VISIBLE);
        valueView.setText(sign + currencySymbol + amount.trim());
    }

    private void bindSurchargeList(List<Surcharge> surchargeList, String totalSurcharge, String currencySymbol) {
        binding.lvlTrackerSurchargeContainer.removeAllViews();
        binding.viewTrackerSurchargeDivider.setVisibility(View.GONE);
        binding.lvlTrackerSurchargeContainer.setVisibility(View.GONE);

        boolean hasRows = false;
        float density = getResources().getDisplayMetrics().density;
        int px8 = (int) (8 * density);
        int px10 = (int) (10 * density);
        int px3 = (int) (3 * density);

        if (surchargeList != null && !surchargeList.isEmpty()) {
            for (Surcharge surcharge : surchargeList) {
                if (surcharge == null) {
                    continue;
                }
                String amount = surcharge.getAmount();
                if (isEmpty(amount)) {
                    continue;
                }
                String title = safe(surcharge.getTitle());
                addSurchargeRow(title, amount, currencySymbol, px8, px3, px10);
                hasRows = true;
            }
        }

        if (!hasRows && !isZeroAmount(totalSurcharge)) {
            addSurchargeRow(getString(R.string.surcharge), totalSurcharge, currencySymbol, px8, px3, px10);
            hasRows = true;
        }

        if (hasRows) {
            binding.viewTrackerSurchargeDivider.setVisibility(View.VISIBLE);
            binding.lvlTrackerSurchargeContainer.setVisibility(View.VISIBLE);
            binding.cardTrackerAdditionalCharges.setVisibility(View.VISIBLE);
        } else {
            binding.cardTrackerAdditionalCharges.setVisibility(View.GONE);
        }
    }

    private void addSurchargeRow(String title, String amount, String currencySymbol, int paddingStart, int paddingTop, int paddingEnd) {
        LinearLayout row = new LinearLayout(this);
        row.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(paddingStart, paddingTop, paddingEnd, paddingTop);

        TextView titleView = new TextView(this);
        titleView.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        titleView.setText(isEmpty(title) ? getString(R.string.surcharge) : title);
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        titleView.setTextColor(ContextCompat.getColor(this, R.color.black1));

        TextView amountView = new TextView(this);
        amountView.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        amountView.setText(formatCurrencyAmount(currencySymbol, amount));
        amountView.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        amountView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        amountView.setTextColor(ContextCompat.getColor(this, R.color.black1));

        row.addView(titleView);
        row.addView(amountView);
        binding.lvlTrackerSurchargeContainer.addView(row);
    }

    private String formatCurrencyAmount(String currencySymbol, String amount) {
        String normalized = valueOrZero(amount);
        try {
            double value = Double.parseDouble(normalized);
            return currencySymbol + String.format(Locale.US, "%.2f", value);
        } catch (Exception ignored) {
            return currencySymbol + normalized;
        }
    }

    private boolean isZeroAmount(String value) {
        if (isEmpty(value)) {
            return true;
        }

        String normalized = value.trim();
        try {
            return Math.abs(Double.parseDouble(normalized)) < 0.000001d;
        } catch (Exception ignored) {
            return "0".equals(normalized) || "0.0".equals(normalized) || "0.00".equals(normalized);
        }
    }

    private String valueOrZero(String value) {
        if (isEmpty(value)) {
            return "0";
        }
        return value.trim();
    }

    private String safe(String value) {
        return isEmpty(value) ? "" : value.trim();
    }

    private String firstNonEmpty(String primary, String fallback) {
        if (!isEmpty(primary)) {
            return primary.trim();
        }
        return safe(fallback);
    }

    private void setTrackerOrderItems(ViewGroup container, List<OrderItemsItem> items, String currencySymbol) {
        container.removeAllViews();
        if (items == null || items.isEmpty()) {
            return;
        }

        LayoutInflater inflater = LayoutInflater.from(this);
        for (OrderItemsItem item : items) {
            View view = inflater.inflate(R.layout.item_orderitem, container, false);
            TextView txtTitle = view.findViewById(R.id.txt_title);
            TextView txtExtra = view.findViewById(R.id.txt_pextra);
            TextView txtPrice = view.findViewById(R.id.txt_price);

            String itemType = item != null ? item.getIsVeg() : null;
            if ("0".equals(itemType)) {
                txtTitle.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_nonveg, 0, 0, 0);
            } else if ("1".equals(itemType) || "2".equals(itemType)) {
                txtTitle.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_veg, 0, 0, 0);
            }

            txtTitle.setText(item != null ? safe(item.getItemName()) : "");

            String addon = item != null ? safe(item.getItemAddon()) : "";
            if (isEmpty(addon)) {
                txtExtra.setVisibility(View.GONE);
            } else {
                txtExtra.setVisibility(View.VISIBLE);
                txtExtra.setText(addon);
            }

            int total = item != null ? item.getItemTotal() : 0;
            txtPrice.setText(currencySymbol + total);
            container.addView(view);
        }
    }

    private void fetchRestaurantIdByName(String restName) {
        if (isEmpty(restName)) {
            bindOrderProducts(null);
            return;
        }

        JSONObject jsonObject = new JSONObject();
        try {
            jsonObject.put("uid", user != null && user.getId() != null ? user.getId() : "0");
            jsonObject.put("keyword", restName);
            jsonObject.put("lats", myAddress != null && myAddress.getLatMap() != null ? myAddress.getLatMap() : "0");
            jsonObject.put("longs", myAddress != null && myAddress.getLongMap() != null ? myAddress.getLongMap() : "0");
        } catch (Exception e) {
            bindOrderProducts(null);
            return;
        }

        RequestBody body = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
        Call<JsonObject> call = APIClient.getInterface().getSearchRestorent(body);
        call.enqueue(new retrofit2.Callback<JsonObject>() {
            @Override
            public void onResponse(Call<JsonObject> call, retrofit2.Response<JsonObject> response) {
                if (!response.isSuccessful() || response.body() == null) {
                    bindOrderProducts(null);
                    return;
                }
                try {
                    RetorentList list = new Gson().fromJson(response.body(), RetorentList.class);
                    if (list != null && "true".equalsIgnoreCase(list.getResult())
                            && list.getRestuarantData() != null && !list.getRestuarantData().isEmpty()) {
                        currentRestaurantId = list.getRestuarantData().get(0).getRestId();
                        fetchRestaurantProducts(currentRestaurantId);
                    } else {
                        bindOrderProducts(null);
                    }
                } catch (Exception e) {
                    bindOrderProducts(null);
                }
            }

            @Override
            public void onFailure(Call<JsonObject> call, Throwable t) {
                bindOrderProducts(null);
            }
        });
    }

    private void fetchRestaurantProducts(String rid) {
        if (isEmpty(rid)) {
            bindOrderProducts(null);
            return;
        }

        JSONObject jsonObject = new JSONObject();
        try {
            jsonObject.put("uid", user != null && user.getId() != null ? user.getId() : "0");
            jsonObject.put("rid", rid.trim());
            jsonObject.put("fid", "0");
            jsonObject.put("lats", getRequestLat());
            jsonObject.put("longs", getRequestLong());
        } catch (Exception e) {
            bindOrderProducts(null);
            return;
        }

        RequestBody body = RequestBody.create(MediaType.parse("application/json"), jsonObject.toString());
        Call<JsonObject> call = APIClient.getInterface().getRestorent(body);
        call.enqueue(new retrofit2.Callback<JsonObject>() {
            @Override
            public void onResponse(Call<JsonObject> call, retrofit2.Response<JsonObject> response) {
                if (!response.isSuccessful() || response.body() == null) {
                    bindOrderProducts(null);
                    return;
                }
                try {
                    Restorent restorent = new Gson().fromJson(response.body(), Restorent.class);
                    if (restorent == null || !"true".equalsIgnoreCase(restorent.getResult()) || restorent.getResultData() == null) {
                        bindOrderProducts(null);
                        return;
                    }

                    if (restorent.getResultData().getRestuarantData() != null && !restorent.getResultData().getRestuarantData().isEmpty()) {
                        currentRestaurantId = restorent.getResultData().getRestuarantData().get(0).getRestId();
                        currentRestaurantName = restorent.getResultData().getRestuarantData().get(0).getRestTitle();
                        currentRestaurantAddress = restorent.getResultData().getRestuarantData().get(0).getRestFullAddress();
                        currentRestaurantImage = restorent.getResultData().getRestuarantData().get(0).getRestImg();
                    }

                    List<MenuitemDataItem> allItems = new ArrayList<>();
                    List<ProductDataItem> categories = restorent.getResultData().getProductData();
                    if (categories != null) {
                        for (ProductDataItem category : categories) {
                            if (category != null && category.getMenuitemData() != null) {
                                allItems.addAll(category.getMenuitemData());
                            }
                        }
                    }

                    if (allItems.isEmpty()) {
                        bindOrderProducts(null);
                        return;
                    }

                    if (allItems.size() > 12) {
                        allItems = new ArrayList<>(allItems.subList(0, 12));
                    }
                    bindOrderProducts(allItems);
                } catch (Exception e) {
                    Log.e("OrderTrackerActivity", "Product parse failed: " + e.getMessage());
                    bindOrderProducts(null);
                }
            }

            @Override
            public void onFailure(Call<JsonObject> call, Throwable t) {
                bindOrderProducts(null);
            }
        });
    }

    private void bindOrderProducts(List<MenuitemDataItem> items) {
        orderProducts.clear();
        if (items != null) {
            orderProducts.addAll(items);
        }
        orderProductsAdapter.notifyDataSetChanged();

        boolean hasItems = !orderProducts.isEmpty();
        binding.txtProductsTitle.setVisibility(hasItems ? View.VISIBLE : View.GONE);
        binding.txtProductsSubtitle.setVisibility(hasItems ? View.VISIBLE : View.GONE);
        binding.recyclerOrderProducts.setVisibility(hasItems ? View.VISIBLE : View.GONE);
    }

    private String getRequestLat() {
        String userLat = myAddress != null ? myAddress.getLatMap() : null;
        if (!isEmpty(userLat) && !"0".equals(userLat.trim()) && !"0.0".equals(userLat.trim())) {
            return userLat.trim();
        }
        if (latestMapInfo != null && latestMapInfo.getRestLats() != 0d) {
            return String.valueOf(latestMapInfo.getRestLats());
        }
        return FALLBACK_LAT;
    }

    private String getRequestLong() {
        String userLong = myAddress != null ? myAddress.getLongMap() : null;
        if (!isEmpty(userLong) && !"0".equals(userLong.trim()) && !"0.0".equals(userLong.trim())) {
            return userLong.trim();
        }
        if (latestMapInfo != null && latestMapInfo.getRestLongs() != 0d) {
            return String.valueOf(latestMapInfo.getRestLongs());
        }
        return FALLBACK_LONG;
    }

    @Override
    public void callback(JsonObject result, String callNo) {
        custPrograssbar.closePrograssBar();
        try {
            if (callNo.equalsIgnoreCase("1")) {
                OrderMap orderMap = new Gson().fromJson(result.toString(), OrderMap.class);
                if (orderMap.getResult().equalsIgnoreCase("true")) {
                    Mapinfo mapinfo = orderMap.getMapinfo();
                    if (looksCompletedFromMapInfo(mapinfo)) {
                        isOrderCompleted = true;
                    }
                    latestMapInfo = mapinfo;
                    if (!isEmpty(mapinfo.getRid())) {
                        currentRestaurantId = mapinfo.getRid();
                    }
                    if (!isEmpty(mapinfo.getRestName())) {
                        currentRestaurantName = mapinfo.getRestName();
                    }
                    if (!isEmpty(mapinfo.getRestImg())) {
                        currentRestaurantImage = mapinfo.getRestImg();
                    }

                    // Infer accepted state from map messages when status hasn't moved to a later step yet
                    if (looksAcceptedFromMapInfo(mapinfo) && !isOnRouteOrder() && !isOrderCompleted) {
                        currentOrderStatus = "accepted";
                    }

                    // Align status with live tracking step so On Route polling can start reliably.
                    if (mapinfo.getOrderStep() >= 3 && !isOrderCompleted) {
                        currentOrderStatus = "on route";
                    }

                    if (isAcceptedOrder()) {
                        startAcceptedOrderAutoRefresh();
                    } else {
                        stopAcceptedOrderAutoRefresh();
                    }

                    if (!isOrderCompleted && mapinfo.getOrderStep() >= 2) {
                        startLiveTrackingFallbackRefresh();
                    } else {
                        stopLiveTrackingFallbackRefresh();
                    }

                    if (orderProducts.isEmpty()) {
                        loadProductsFromMapInfo(mapinfo);
                    }

                    binding.txtDmobile.setOnClickListener(v -> callDeliveryPartner(mapinfo));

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

                    // Set top header as restaurant name and order id/meta
                    String headerRestaurantName = firstNonEmpty(mapinfo.getRestName(), "Restaurant");
                    String orderId = safe(mapinfo.getOrderid()).trim();
                    String headerMeta = isEmpty(orderId) ? "Order details" : "Order #" + orderId;
                    if (!isEmpty(mapinfo.getArriveTime())) {
                        headerMeta = headerMeta + " • " + mapinfo.getArriveTime();
                    }
                    binding.txtOrderid.setText(headerRestaurantName);
                    binding.txtOrdertime.setText(headerMeta);
                    
                    // Set restaurant info
                    binding.txtRtitle.setText(mapinfo.getRestName());
                    binding.txtRstatus.setText(mapinfo.getRestMsg());
                    
                    // Set delivery status
                    if (isOrderCompleted) {
                        renderCompletedState();
                    } else {
                        updateDeliveryStatus(mapinfo);
                    }
                    
                    // Calculate and display estimated time only for non-accepted orders
                    if (shouldUseScheduleEtaPlaceholder()) {
                        stopDeliveryEtaCountdown();
                        binding.txtEstimatedTime.setText("--");
                    } else if (!isOrderCompleted && !isAcceptedOrder()) {
                        int estimatedMins = calculateEstimatedTime(mapinfo);
                        binding.txtEstimatedTime.setText(String.valueOf(estimatedMins));
                        requestAndApplyLiveEta(mapinfo, false);
                    } else if (isAcceptedOrder()) {
                        binding.txtEstimatedTime.setText("--");
                    }

                    String imageToShow = !isEmpty(mapinfo.getRestImg())
                            ? mapinfo.getRestImg()
                            : currentRestaurantImage;
                    if (!isEmpty(imageToShow)) {
                        Glide.with(this)
                                .load(buildImageUrl(imageToShow))
                                .placeholder(R.drawable.restaurent_image)
                                .error(R.drawable.restaurent_image)
                                .thumbnail(Glide.with(this).load(R.drawable.animationbg))
                                .into(binding.imgRestorent);
                    }

                    syncMapSurfaceWithScheduleState();

                    if (isOrderCompleted) {
                        pendingMapInfo = null;
                    } else {
                        int step = mapinfo.getOrderStep();
                        if (shouldUseScheduleEtaPlaceholder()) {
                            pendingMapInfo = mapinfo;
                        } else if (mMap != null) {
                            handleMapMarkers(mapinfo, step);
                        } else {
                            pendingMapInfo = mapinfo;
                        }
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

    private void loadProductsFromMapInfo(Mapinfo mapinfo) {
        if (mapinfo == null) {
            return;
        }

        String rid = mapinfo.getRid();
        if (!isEmpty(rid)) {
            currentRestaurantId = rid;
            fetchRestaurantProducts(rid);
            return;
        }

        if (!isEmpty(currentRestaurantId)) {
            fetchRestaurantProducts(currentRestaurantId);
            return;
        }

        if (!isEmpty(mapinfo.getRestName())) {
            fetchRestaurantIdByName(mapinfo.getRestName());
        } else {
            bindOrderProducts(null);
        }
    }

    private void handleMapMarkers(Mapinfo mapinfo, int step) {
        if (mMap != null) {
            mMap.clear();
            marker = null;
            riderMarker = null;
            currentPolyline = null;
        }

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

        scheduleMapSnapshot();
    }

    private void handleRestaurantOnly(Mapinfo mapinfo) {
        // Show restaurant card, hide delivery partner contact
        binding.lvlRestorent.setVisibility(View.VISIBLE);
        binding.txtDmobile.setVisibility(View.GONE);
        
        if (mMap != null && marker != null) {
            animateMarkerToGB(marker, new LatLng(mapinfo.getRestLats(), mapinfo.getRestLongs()), new LatLngInterpolator.Spherical());
        } else {
            place1 = new MarkerOptions().position(new LatLng(mapinfo.getRestLats(), mapinfo.getRestLongs())).title(mapinfo.getRestName()).icon(BitmapDescriptorFactory.fromResource(R.drawable.ic_map_pin_restro));

            LatLng coordinate = new LatLng(mapinfo.getRestLats(), mapinfo.getRestLongs());
            mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(coordinate, 17));
            marker = mMap.addMarker(place1);
            marker.showInfoWindow();
        }
    }

    private void handleRestaurantAndRider(Mapinfo mapinfo) {
        placePath = new MarkerOptions().position(new LatLng(mapinfo.getRestLats(), mapinfo.getRestLongs())).title("Path");
        place1 = new MarkerOptions().position(new LatLng(mapinfo.getRestLats(), mapinfo.getRestLongs())).title(mapinfo.getRestName()).icon(BitmapDescriptorFactory.fromResource(R.drawable.ic_map_pin_restro));
        place2 = new MarkerOptions().position(new LatLng(getEffectiveRiderLat(mapinfo), getEffectiveRiderLng(mapinfo))).title(mapinfo.getRiderName()).icon(BitmapDescriptorFactory.fromResource(R.drawable.ic_map_pin_deliveryboy));

        if (mMap != null) {
            LatLng coordinate = new LatLng(mapinfo.getRestLats(), mapinfo.getRestLongs());
            mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(coordinate, 17));
            marker = mMap.addMarker(place1);
            riderMarker = mMap.addMarker(place2);
            marker.showInfoWindow();
        }

        // Show/hide contact icons based on processing state
        updateDeliveryContactUi(2);
        
        // Update delivery status text
        if (!isOrderCompleted) {
            if (isProcessingOrder()) {
                binding.txtDeliveryStatus.setText("Processing your order");
                binding.txtDstatus.setText("Delivery accept your order soon your order received.");
            } else {
                binding.txtDstatus.setText(mapinfo.getRiderName() + " is on the way to pick up your order");
            }
        }

    }

    private void handleRiderAndCustomer(Mapinfo mapinfo) {
        // Hide restaurant card, show delivery partner contact
        binding.lvlRestorent.setVisibility(View.GONE);
        updateDeliveryContactUi(3);
        
        // Update delivery status - out for delivery
        if (!isOrderCompleted) {
            binding.txtDeliveryStatus.setText("Out for delivery");
            binding.txtDstatus.setText("updating location..");
            requestAndApplyLiveEta(mapinfo, true);
        }

        if (mMap != null) {
            double riderLat = getEffectiveRiderLat(mapinfo);
            double riderLng = getEffectiveRiderLng(mapinfo);
            placePath = new MarkerOptions().position(new LatLng(riderLat, riderLng)).title("Path");
            place1 = new MarkerOptions().position(new LatLng(riderLat, riderLng)).title(mapinfo.getRiderName()).icon(BitmapDescriptorFactory.fromResource(R.drawable.ic_map_pin_deliveryboy));
            place2 = new MarkerOptions().position(new LatLng(mapinfo.getCustAddressLat(), mapinfo.getCustAddressLong())).title(mapinfo.getCustAddressType()).icon(BitmapDescriptorFactory.fromResource(R.drawable.ic_map_pin_current));

            LatLng coordinate = new LatLng(riderLat, riderLng);
            mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(coordinate, 17));
            riderMarker = mMap.addMarker(place1);
            mMap.addMarker(place2);
            riderMarker.showInfoWindow();
            // Draw a direct line immediately as a placeholder; the Routes API call at the
            // top of handleRiderAndCustomer will replace it with the actual road route.
            drawOrUpdatePolyline(new LatLng(riderLat, riderLng),
                    new LatLng(mapinfo.getCustAddressLat(), mapinfo.getCustAddressLong()));
        }
    }

    private double getEffectiveRiderLat(Mapinfo mapinfo) {
        if (liveRiderLat != null) {
            return liveRiderLat;
        }
        if (mapinfo == null) {
            return 0d;
        }

        double currentLat = mapinfo.getRiderCurrentLats();
        if (isValidLatitude(currentLat)) {
            return currentLat;
        }

        return mapinfo.getRiderLats();
    }

    private double getEffectiveRiderLng(Mapinfo mapinfo) {
        if (liveRiderLng != null) {
            return liveRiderLng;
        }
        if (mapinfo == null) {
            return 0d;
        }

        double currentLng = mapinfo.getRiderCurrentLongs();
        if (isValidLongitude(currentLng)) {
            return currentLng;
        }

        return mapinfo.getRiderLongs();
    }

    private boolean isValidLatitude(double value) {
        return !Double.isNaN(value) && !Double.isInfinite(value) && value >= -90d && value <= 90d && Math.abs(value) > 0.000001d;
    }

    private boolean isValidLongitude(double value) {
        return !Double.isNaN(value) && !Double.isInfinite(value) && value >= -180d && value <= 180d && Math.abs(value) > 0.000001d;
    }

    private String buildImageUrl(String imagePath) {
        if (isEmpty(imagePath)) {
            return null;
        }

        String trimmed = imagePath.trim();
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            return trimmed;
        }

        if (trimmed.startsWith("/")) {
            return APIClient.baseUrl + trimmed;
        }

        return APIClient.baseUrl + "/" + trimmed;
    }

    private boolean isProcessingOrder() {
        return !isEmpty(currentOrderStatus) && "processing".equalsIgnoreCase(currentOrderStatus.trim());
    }

    private boolean isAcceptedOrder() {
        return !isEmpty(currentOrderStatus) && "accepted".equalsIgnoreCase(currentOrderStatus.trim());
    }

    private boolean isOnRouteOrder() {
        return !isEmpty(currentOrderStatus) && "on route".equalsIgnoreCase(currentOrderStatus.trim());
    }

    private void updateScheduleEtaPlaceholderState(OrderInfo orderInfo) {
        if (orderInfo == null || orderInfo.getIsScheduled() != 1) {
            clearScheduleEtaPlaceholderState();
            return;
        }

        isScheduledOrderFlow = true;
        isLikelyPreorderFlow = true;
        scheduledStartTimeMillis = parseScheduleDateTime(
                orderInfo.getScheduleDisplayDate(),
                orderInfo.getScheduleDisplayTime(),
                orderInfo.getScheduleDate(),
                orderInfo.getScheduleTime()
        );

        if (scheduledStartTimeMillis <= 0L) {
            String normalizedStatus = safe(orderInfo.getOStatus()).toLowerCase(Locale.US);
            boolean alreadyRunning = normalizedStatus.contains("on route")
                    || normalizedStatus.contains("completed")
                    || normalizedStatus.contains("delivered");
            isWaitingForScheduledStart = !alreadyRunning;
            return;
        }

        long serverNowMillis = parseScheduleDateTime(null, null, orderInfo.getCurrentServerTime(), null);
        if (serverNowMillis <= 0L) {
            serverNowMillis = System.currentTimeMillis();
        }

        isWaitingForScheduledStart = serverNowMillis < scheduledStartTimeMillis;
    }

    private void clearScheduleEtaPlaceholderState() {
        isScheduledOrderFlow = false;
        isWaitingForScheduledStart = false;
        scheduledStartTimeMillis = -1L;
    }

    private boolean shouldUseScheduleEtaPlaceholder() {
        return isScheduledOrderFlow && isWaitingForScheduledStart;
    }

    private void updateDeliveryContactUi(int step) {
        // Show loader only when status is "accepted", not when "processing"
        boolean showFetchingLoader = isAcceptedOrder();

        if (showFetchingLoader) {
            binding.txtDmobile.setVisibility(View.GONE);
            binding.progressFetchingRider.setVisibility(View.VISIBLE);
            return;
        }

        binding.progressFetchingRider.setVisibility(View.GONE);
        boolean showCallOption = step == 3
                && !isOrderCompleted
                && !isProcessingOrder()
                && !isAcceptedOrder()
                && !shouldUseScheduleEtaPlaceholder();
        binding.txtDmobile.setVisibility(showCallOption ? View.VISIBLE : View.GONE);
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        this.mMap = googleMap;
        googleMap.setOnCameraMoveStartedListener(reason -> {
            if (binding != null) {
                binding.getRoot().requestDisallowInterceptTouchEvent(true);
            }
        });
        googleMap.setOnCameraIdleListener(() -> {
            if (binding != null) {
                binding.getRoot().requestDisallowInterceptTouchEvent(false);
            }
        });
        googleMap.setOnMapClickListener(latLng -> showFullScreenMap());
        attachMapViewTouchInterceptor();
        syncMapSurfaceWithScheduleState();
        if (pendingMapInfo != null && hasResolvedScheduleState && !shouldUseScheduleEtaPlaceholder() && !isOrderCompleted) {
            handleMapMarkers(pendingMapInfo, pendingMapInfo.getOrderStep());
            pendingMapInfo = null;
        }
        scheduleMapSnapshot();
    }

    private void showInAppMap() {
        try {
            if (isOrderCompleted) {
                showCompletedMapImage();
                return;
            }
            if (isAcceptedOrder()) return;

            // Mark that the user explicitly opened the full map so that subsequent
            // syncMapSurfaceWithScheduleState() calls don't switch back to video.
            isFullMapUserVisible = true;

            if (binding.imgMapPreview != null) {
                binding.imgMapPreview.setVisibility(View.GONE);
            }
            if (binding.btnOpenMapPreview != null) {
                binding.btnOpenMapPreview.setVisibility(View.GONE);
            }

            // Pause and hide the looping video
            cancelPreorderVideoRetry();
            try {
                if (preorderVideoPlayer != null && preorderVideoPlayer.isPlaying()) {
                    preorderVideoPlayer.pause();
                }
                if (binding.videoPreorderWaiting != null) {
                    binding.videoPreorderWaiting.setVisibility(View.GONE);
                }
            } catch (Exception ignored) { }

            // Reveal the full Google Map in the background area
            SupportMapFragment mapFragment =
                    (SupportMapFragment) getSupportFragmentManager().findFragmentById(R.id.map);
            if (mapFragment != null && mapFragment.getView() != null) {
                mapFragment.getView().setVisibility(View.VISIBLE);
            }
            attachMapViewTouchInterceptor();

            if (mMap != null && latestMapInfo != null) {
                handleMapMarkers(latestMapInfo, latestMapInfo.getOrderStep());
            } else {
                // Map visible but no data yet — still schedule snapshot so mini-map updates
                scheduleMapSnapshot();
            }
        } catch (Exception e) {
            Log.e("OrderTrackerActivity", "Unable to show in-app map: " + e.getMessage());
        }
    }

    private void showFullScreenMap() {
        if (latestMapInfo == null || isAcceptedOrder()) return;

        double restLat = latestMapInfo.getRestLats();
        double restLng = latestMapInfo.getRestLongs();
        double userLat;
        double userLng;
        try {
            userLat = Double.parseDouble(getRequestLat());
            userLng = Double.parseDouble(getRequestLong());
        } catch (Exception e) {
            userLat = restLat;
            userLng = restLng;
        }

        LatLng restLatLng = new LatLng(restLat, restLng);
        LatLng userLatLng = new LatLng(userLat, userLng);

        android.app.Dialog dialog = new android.app.Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_full_map, null);
        dialog.setContentView(dialogView);
        dialog.getWindow().setWindowAnimations(R.style.MapExpandAnimation);

        com.google.android.gms.maps.MapView mapView = dialogView.findViewById(R.id.full_map_view);
        mapView.onCreate(null);
        mapView.onResume();

        mapView.getMapAsync(googleMap -> {
            googleMap.getUiSettings().setZoomControlsEnabled(true);
            googleMap.getUiSettings().setMyLocationButtonEnabled(false);
            googleMap.getUiSettings().setCompassEnabled(true);

            googleMap.addMarker(new MarkerOptions()
                    .position(restLatLng)
                    .title(latestMapInfo.getRestName() != null ? latestMapInfo.getRestName() : "Restaurant")
                    .icon(BitmapDescriptorFactory.fromResource(R.drawable.ic_map_pin_restro)));

            googleMap.addMarker(new MarkerOptions()
                    .position(userLatLng)
                    .title("Your Location")
                    .icon(BitmapDescriptorFactory.fromResource(R.drawable.ic_map_pin_current)));

            List<com.google.android.gms.maps.model.PatternItem> pattern = Arrays.asList(
                    new com.google.android.gms.maps.model.Dash(40f),
                    new com.google.android.gms.maps.model.Gap(25f)
            );
            googleMap.addPolyline(new PolylineOptions()
                    .addAll(computeCurvePoints(restLatLng, userLatLng, 60))
                    .color(Color.parseColor("#E23744"))
                    .width(6f)
                    .pattern(pattern));

            com.google.android.gms.maps.model.LatLngBounds.Builder boundsBuilder =
                    new com.google.android.gms.maps.model.LatLngBounds.Builder()
                            .include(restLatLng)
                            .include(userLatLng);
            googleMap.animateCamera(CameraUpdateFactory.newLatLngBounds(boundsBuilder.build(), 160));
        });

        dialogView.findViewById(R.id.btn_close_full_map).setOnClickListener(v -> {
            try { mapView.onPause(); mapView.onDestroy(); } catch (Exception ignored) {}
            dialog.dismiss();
        });
        dialog.setOnDismissListener(d -> {
            try { mapView.onPause(); mapView.onDestroy(); } catch (Exception ignored) {}
        });

        dialog.show();
    }

    private List<LatLng> computeCurvePoints(LatLng from, LatLng to, int numPoints) {
        List<LatLng> points = new ArrayList<>();
        double midLat = (from.latitude + to.latitude) / 2;
        double midLng = (from.longitude + to.longitude) / 2;
        double dlat = to.latitude - from.latitude;
        double dlng = to.longitude - from.longitude;
        double curvature = 0.18;
        double ctrlLat = midLat - dlng * curvature;
        double ctrlLng = midLng + dlat * curvature;
        for (int i = 0; i <= numPoints; i++) {
            double t = (double) i / numPoints;
            double lat = (1 - t) * (1 - t) * from.latitude + 2 * (1 - t) * t * ctrlLat + t * t * to.latitude;
            double lng = (1 - t) * (1 - t) * from.longitude + 2 * (1 - t) * t * ctrlLng + t * t * to.longitude;
            points.add(new LatLng(lat, lng));
        }
        return points;
    }

    private void openOrderSupport() {
        Intent intent = new Intent(this, OrderSupportActivity.class);
        intent.putExtra("orderId", oID);
        intent.putExtra("restaurantName", currentRestaurantName);
        intent.putExtra("deliveryStatus", currentOrderStatus);
        startActivity(intent);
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
        if (mMap == null) return;
        if (currentPolyline != null) {
            currentPolyline.remove();
            currentPolyline = null;
        }
        PolylineOptions routeOptions = (PolylineOptions) values[0];
        routeOptions.width(12f)
                .color(Color.parseColor("#4285F4"))
                .startCap(new RoundCap())
                .endCap(new RoundCap());
        currentPolyline = mMap.addPolyline(routeOptions);
    }

    private void drawOrUpdatePolyline(LatLng rider, LatLng customer) {
        if (mMap == null || rider == null || customer == null) return;
        if (currentPolyline != null) {
            currentPolyline.remove();
            currentPolyline = null;
        }
        currentPolyline = mMap.addPolyline(new PolylineOptions()
                .add(rider, customer)
                .width(12f)
                .color(Color.parseColor("#4285F4"))
                .geodesic(true)
                .startCap(new RoundCap())
                .endCap(new RoundCap()));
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
        if (isOrderCompleted) {
            renderCompletedState();
            return;
        }

        if (isAcceptedOrder()) {
            binding.txtDeliveryStatus.setText("Assigning Delivery Boy");
            binding.txtDstatus.setText("We are assigning your order to a delivery boy, please wait a moment...");
            binding.txtDstatus.setTypeface(binding.txtDstatus.getTypeface(), Typeface.NORMAL);
            binding.txtEstimatedTime.setText("--");
            binding.cardMiniMap.setVisibility(View.GONE);
            updateDeliveryContactUi(1);
            return;
        }
        binding.cardMiniMap.setVisibility(View.VISIBLE);

        binding.txtDstatus.setTypeface(Typeface.DEFAULT, Typeface.NORMAL);

        int step = mapinfo.getOrderStep();
        
        switch (step) {
            case 1:
                binding.txtDeliveryStatus.setText("Preparing your order");
                binding.txtDstatus.setText(mapinfo.getRestName() + " is preparing your delicious food");
                updateDeliveryContactUi(1);
                break;
            case 2:
                if (isProcessingOrder()) {
                    binding.txtDeliveryStatus.setText("Processing your order");
                    binding.txtDstatus.setText("Delivery accept your order soon your order received.");
                } else {
                    binding.txtDeliveryStatus.setText("Order picked up");
                    binding.txtDstatus.setText(mapinfo.getRiderName() + " has picked up your order from restaurant");
                }
                updateDeliveryContactUi(2);
                break;
            case 3:
                binding.txtDeliveryStatus.setText("Out for delivery");
                binding.txtDstatus.setText("updating location..");
                updateDeliveryContactUi(3);
                requestAndApplyLiveEta(mapinfo, true);
                break;
            default:
                binding.txtDeliveryStatus.setText("Order status");
                binding.txtDstatus.setText("Processing your order");
                updateDeliveryContactUi(0);
                break;
        }
    }
    
    /**
     * Calculate estimated delivery time in minutes
     * When order is "Processing", lock the time to prevent flickering on refresh
     */
    private int calculateEstimatedTime(Mapinfo mapinfo) {
        try {
            int step = mapinfo.getOrderStep();
            
            // If Processing status with locked time, return countdown from lock point
            if (isProcessingOrder() && step == 2) {
                if (lockedProcessingTimeMinutes > 0 && lockedProcessingTimeSystemMs > 0) {
                    // Calculate elapsed seconds since lock
                    long elapsedMs = System.currentTimeMillis() - lockedProcessingTimeSystemMs;
                    long elapsedSeconds = elapsedMs / 1000;
                    
                    // Calculate remaining time (locked time - elapsed seconds/60, minimum 1)
                    int remainingMinutes = Math.max(1, lockedProcessingTimeMinutes - (int)(elapsedSeconds / 60));
                    return remainingMinutes;
                }
            } else {
                // Clear lock when status changes from Processing
                lockedProcessingTimeMinutes = -1;
                lockedProcessingTimeSystemMs = -1L;
            }
            
            int arriveSeconds = mapinfo.getOrderArriveSeconds();
            int calculatedMinutes;
            
            if (arriveSeconds > 0) {
                // Convert seconds to minutes and round up
                calculatedMinutes = (int) Math.ceil(arriveSeconds / 60.0);
                
                // Ensure minimum 1 minute, maximum 60 minutes for display
                calculatedMinutes = Math.max(1, Math.min(calculatedMinutes, 60));
            } else {
                // Default estimated time based on order step
                switch (step) {
                    case 1: calculatedMinutes = 30; break; // Preparing
                    case 2: calculatedMinutes = 15; break; // Picked up / Processing
                    case 3: calculatedMinutes = 5; break;  // Out for delivery
                    default: calculatedMinutes = 20;
                }
            }
            
            // Lock the time when entering Processing status for the first time
            if (isProcessingOrder() && step == 2 && lockedProcessingTimeMinutes < 0) {
                lockedProcessingTimeMinutes = calculatedMinutes;
                lockedProcessingTimeSystemMs = System.currentTimeMillis();
                Log.d("OrderTracker", "LOCKED PROCESSING TIME: " + calculatedMinutes + " minutes");
            }
            
            return calculatedMinutes;
        } catch (Exception e) {
            Log.e("OrderTrackerActivity", "Error calculating estimated time: " + e.getMessage());
            return 15; // Default 15 minutes
        }
    }

    private void applyOrderInfoStatusAndTimer(OrderInfo orderInfo) {
        if (orderInfo == null) {
            return;
        }

        updateScheduleEtaPlaceholderState(orderInfo);

        String orderStatus = orderInfo.getOStatus();
        if (!isEmpty(orderStatus) && "completed".equalsIgnoreCase(orderStatus.trim())) {
            isOrderCompleted = true;
            stopAcceptedOrderAutoRefresh();
            renderCompletedState();
            return;
        }

        if (!isEmpty(orderStatus) && "accepted".equalsIgnoreCase(orderStatus.trim())) {
            stopDeliveryEtaCountdown();
            binding.txtEstimatedTime.setText("--");
            updateArrivingTimeText(-1L);
            startAcceptedOrderAutoRefresh();
            return;
        }

        stopAcceptedOrderAutoRefresh();

        if (isOrderCompleted) {
            stopDeliveryEtaCountdown();
            return;
        }

        if (shouldUseScheduleEtaPlaceholder()) {
            stopDeliveryEtaCountdown();
            binding.txtEstimatedTime.setText("--");
            updateArrivingTimeText(-1L);
            return;
        }

        startDeliveryEtaCountdown(
                orderInfo.getOrderEndTime(),
                orderInfo.getCurrentServerTime(),
                orderInfo.getEstimatedDeliveryTime()
        );
    }

    private void startDeliveryEtaCountdown(String orderEndTime, String currentServerTime, String estimatedDeliveryTime) {
        if (isOrderCompleted) {
            return;
        }

        if (shouldUseScheduleEtaPlaceholder()) {
            stopDeliveryEtaCountdown();
            binding.txtEstimatedTime.setText("--");
            return;
        }

        stopDeliveryEtaCountdown();

        long endMillis = parseScheduleDateTime(null, null, orderEndTime, null);
        long serverNowMillis = parseScheduleDateTime(null, null, currentServerTime, null);
        if (serverNowMillis <= 0L) {
            serverNowMillis = System.currentTimeMillis();
        }

        if (endMillis <= 0L) {
            int fallbackMins = parsePositiveInt(estimatedDeliveryTime, 0);
            if (fallbackMins > 0) {
                endMillis = serverNowMillis + (fallbackMins * 60_000L);
            }
        }

        if (endMillis <= 0L) {
            return;
        }

        long remainingMillis = Math.max(0L, endMillis - serverNowMillis);
        updateEtaBadge(remainingMillis);

        if (remainingMillis <= 0L) {
            return;
        }

        deliveryEtaCountDownTimer = new CountDownTimer(remainingMillis, 1000L) {
            @Override
            public void onTick(long millisUntilFinished) {
                updateEtaBadge(millisUntilFinished);
            }

            @Override
            public void onFinish() {
                updateEtaBadge(0L);
            }
        }.start();
    }

    private void updateEtaBadge(long remainingMillis) {
        if (shouldUseScheduleEtaPlaceholder()) {
            binding.txtEstimatedTime.setText("--");
            updateArrivingTimeText(-1L);
            return;
        }
        int remainingMinutes = (int) Math.ceil(Math.max(0L, remainingMillis) / 60000.0);
        binding.txtEstimatedTime.setText(String.valueOf(Math.max(0, remainingMinutes)));
        updateArrivingTimeText(remainingMillis);
    }

    private int parsePositiveInt(String value, int fallback) {
        if (isEmpty(value)) {
            return fallback;
        }
        try {
            int parsed = Integer.parseInt(value.trim());
            return Math.max(parsed, fallback);
        } catch (Exception ignored) {
            return fallback;
        }
    }

    private void renderCompletedState() {
        stopStatusPolling();
        stopDeliveryEtaCountdown();
        lockedProcessingTimeMinutes = -1;
        lockedProcessingTimeSystemMs = -1L;
        binding.txtDeliveryStatus.setText("Order Completed");
        binding.txtArrivingTime.setText("Order Delivered!");
        binding.txtDstatus.setText("Your order has been completed successfully");
        binding.txtEstimatedTime.setText("0");
        binding.txtDmobile.setVisibility(View.GONE);
        binding.progressFetchingRider.setVisibility(View.GONE);
        binding.txtCanceloreder.setVisibility(View.GONE);
        binding.pb.setVisibility(View.GONE);
        showCompletedMapImage();
    }

    private boolean looksCompletedFromMapInfo(Mapinfo mapinfo) {
        if (mapinfo == null) {
            return false;
        }

        String restMsg = mapinfo.getRestMsg() != null ? mapinfo.getRestMsg().toLowerCase(Locale.US) : "";
        String riderMsg = mapinfo.getRiderMsg() != null ? mapinfo.getRiderMsg().toLowerCase(Locale.US) : "";

        if (restMsg.contains("completed") || riderMsg.contains("completed")
                || restMsg.contains("delivered") || riderMsg.contains("delivered")) {
            return true;
        }

        return mapinfo.getOrderStep() <= 0 && mapinfo.getOrderArriveSeconds() <= 0;
    }

    private boolean looksAcceptedFromMapInfo(Mapinfo mapinfo) {
        if (mapinfo == null) {
            return false;
        }

        String restMsg = mapinfo.getRestMsg() != null ? mapinfo.getRestMsg().toLowerCase(Locale.US) : "";
        String riderMsg = mapinfo.getRiderMsg() != null ? mapinfo.getRiderMsg().toLowerCase(Locale.US) : "";

        return restMsg.contains("accepted") || riderMsg.contains("accepted")
                || restMsg.contains("fetching delivery boy") || riderMsg.contains("fetching delivery boy");
    }

    private void startScheduleCountdown(String displayDate, String displayTime, String rawDate, String rawTime) {
        stopScheduleCountdown();
        long targetTimeMillis = parseScheduleDateTime(displayDate, displayTime, rawDate, rawTime);
        if (targetTimeMillis <= 0L) {
            // Keep fallback waiting state from updateScheduleEtaPlaceholderState when parsing fails.
            hideScheduleCountdownViews();
            syncMapSurfaceWithScheduleState();
            return;
        }

        isScheduledOrderFlow = true;
        scheduledStartTimeMillis = targetTimeMillis;

        long remaining = targetTimeMillis - System.currentTimeMillis();
        if (remaining <= 0L) {
            isWaitingForScheduledStart = false;
            showScheduleCountdown("Scheduled time reached");
            syncMapSurfaceWithScheduleState();
            return;
        }

        isWaitingForScheduledStart = true;
        syncMapSurfaceWithScheduleState();

        scheduleCountDownTimer = new CountDownTimer(remaining, 1000L) {
            @Override
            public void onTick(long millisUntilFinished) {
                isWaitingForScheduledStart = millisUntilFinished > 0L;
                String value = "Starts in " + formatRemaining(millisUntilFinished);
                showScheduleCountdown(value);
            }

            @Override
            public void onFinish() {
                isWaitingForScheduledStart = false;
                showScheduleCountdown("Scheduled time reached");
                syncMapSurfaceWithScheduleState();
                if (!isOrderCompleted && !isAcceptedOrder() && latestMapInfo != null) {
                    int estimatedMins = calculateEstimatedTime(latestMapInfo);
                    binding.txtEstimatedTime.setText(String.valueOf(estimatedMins));
                    requestAndApplyLiveEta(latestMapInfo, true);
                }
            }
        }.start();
    }

    private void showScheduleCountdown(String value) {
        binding.scheduleCountdownCard.setVisibility(View.VISIBLE);
        binding.txtScheduleCountdownMap.setVisibility(View.VISIBLE);
        binding.txtScheduleCountdownMap.setText(value);
    }

    private void hideScheduleCountdownViews() {
        binding.scheduleCountdownCard.setVisibility(View.GONE);
        binding.txtScheduleCountdownMap.setVisibility(View.GONE);
    }

    private void stopScheduleCountdown() {
        if (scheduleCountDownTimer != null) {
            scheduleCountDownTimer.cancel();
            scheduleCountDownTimer = null;
        }
    }

    private void stopDeliveryEtaCountdown() {
        if (deliveryEtaCountDownTimer != null) {
            deliveryEtaCountDownTimer.cancel();
            deliveryEtaCountDownTimer = null;
        }
    }

    private String formatRemaining(long millis) {
        long totalSeconds = Math.max(0, millis / 1000L);
        long hours = totalSeconds / 3600L;
        long minutes = (totalSeconds % 3600L) / 60L;
        long seconds = totalSeconds % 60L;
        return String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, seconds);
    }

    private long parseScheduleDateTime(String displayDate, String displayTime, String rawDate, String rawTime) {
        List<String> candidates = new ArrayList<>();

        if (!isEmpty(displayDate) && !isEmpty(displayTime)) {
            candidates.add(displayDate.trim() + " " + displayTime.trim());
        }
        if (!isEmpty(rawDate) && !isEmpty(rawTime)) {
            candidates.add(rawDate.trim() + " " + rawTime.trim());
        }
        if (!isEmpty(rawDate)) {
            candidates.add(rawDate.trim());
        }
        if (!isEmpty(rawTime)) {
            candidates.add(rawTime.trim());
        }

        String[] patterns = new String[] {
                "EEE, d MMM yyyy hh:mm a",
                "EEE, d MMM yy hh:mm a",
                "d MMM yyyy hh:mm a",
                "d MMM yy hh:mm a",
                "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
                "yyyy-MM-dd'T'HH:mm:ssXXX",
                "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
                "yyyy-MM-dd'T'HH:mm:ss'Z'",
                "yyyy-MM-dd'T'HH:mm:ss",
                "yyyy-MM-dd'T'HH:mm",
                "yyyy-MM-dd HH:mm:ss",
                "yyyy-MM-dd HH:mm",
                "yyyy-MM-dd hh:mm a",
                "dd-MM-yyyy HH:mm:ss",
                "dd-MM-yyyy HH:mm",
                "dd-MM-yyyy hh:mm a",
                "dd/MM/yyyy HH:mm:ss",
                "dd/MM/yyyy HH:mm",
                "dd/MM/yyyy hh:mm a"
        };

        for (String candidate : candidates) {
            if (isEmpty(candidate)) continue;
            String cleaned = stripOrdinalSuffix(candidate);

            if (cleaned.matches("^\\d{10,13}$")) {
                try {
                    long epoch = Long.parseLong(cleaned);
                    if (cleaned.length() == 10) {
                        epoch = epoch * 1000L;
                    }
                    if (epoch > 0L) {
                        return epoch;
                    }
                } catch (Exception ignored) {
                }
            }

            for (String pattern : patterns) {
                try {
                    SimpleDateFormat sdf = new SimpleDateFormat(pattern, Locale.ENGLISH);
                    sdf.setLenient(true);
                    sdf.setTimeZone(TimeZone.getDefault());
                    Date parsedDate = sdf.parse(cleaned);
                    if (parsedDate != null) {
                        long time = parsedDate.getTime();
                        if (time > 0L) {
                            return time;
                        }
                    }
                } catch (Exception ignored) {
                }
            }
        }
        return -1L;
    }

    private String stripOrdinalSuffix(String input) {
        if (input == null) return "";
        return input.replaceAll("(?i)(\\d+)(st|nd|rd|th)", "$1");
    }

    private boolean isEmpty(String value) {
        return value == null || value.trim().isEmpty();
    }

    private class OrderProductsAdapter extends RecyclerView.Adapter<OrderProductsAdapter.ProductViewHolder> {
        private final List<MenuitemDataItem> items;

        OrderProductsAdapter(List<MenuitemDataItem> items) {
            this.items = items;
        }

        @NonNull
        @Override
        public ProductViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_order_tracker_product, parent, false);
            return new ProductViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ProductViewHolder holder, int position) {
            MenuitemDataItem item = items.get(position);
            String title = item.getTitle() != null ? item.getTitle().trim() : "Item";
            holder.txtProductName.setText(isEmpty(title) ? "Item" : title);
            holder.txtProductPrice.setText(sessionManager.getStringData(SessionManager.currency) + (int) item.getPrice());
            String unit = item.getCdesc() != null ? item.getCdesc().trim() : "";
            if (isEmpty(unit)) {
                holder.txtProductUnit.setText("Best Seller");
            } else {
                holder.txtProductUnit.setText(unit.length() > 14 ? unit.substring(0, 14) + "..." : unit);
            }

            String imagePath = item.getItemImg() != null ? item.getItemImg().trim() : null;
            if (!isEmpty(imagePath)) {
                String fullUrl = imagePath.startsWith("http") ? imagePath : APIClient.baseUrl + "/" + imagePath;
                Glide.with(OrderTrackerActivity.this)
                        .load(fullUrl)
                        .placeholder(R.drawable.animationbg)
                        .error(R.drawable.animationbg)
                        .into(holder.imgProduct);
            } else {
                holder.imgProduct.setImageResource(R.drawable.food_icon);
            }

            if (item.getIsVeg() == 0) {
                holder.imgProductType.setImageResource(R.drawable.ic_nonveg);
            } else {
                holder.imgProductType.setImageResource(R.drawable.ic_veg);
            }

            item.setRid(currentRestaurantId);
            item.setRtitel(currentRestaurantName);
            item.setRlocation(currentRestaurantAddress);
            item.setRimage(currentRestaurantImage);

            holder.btnPlus.setOnClickListener(v -> Product.bottonProductDetails(OrderTrackerActivity.this, item));
        }

        @Override
        public int getItemCount() {
            return items != null ? items.size() : 0;
        }

        class ProductViewHolder extends RecyclerView.ViewHolder {
            ImageView imgProduct;
            ImageView imgProductType;
            TextView btnPlus;
            TextView txtProductUnit;
            TextView txtProductName;
            TextView txtProductPrice;

            ProductViewHolder(@NonNull View itemView) {
                super(itemView);
                imgProduct = itemView.findViewById(R.id.img_product);
                imgProductType = itemView.findViewById(R.id.img_product_type);
                btnPlus = itemView.findViewById(R.id.txt_plus);
                txtProductUnit = itemView.findViewById(R.id.txt_product_unit);
                txtProductName = itemView.findViewById(R.id.txt_product_name);
                txtProductPrice = itemView.findViewById(R.id.txt_product_price);
            }
        }
    }

    private void scheduleMapSnapshot() {
        if (miniMapSnapshotRunnable != null) {
            socketHandler.removeCallbacks(miniMapSnapshotRunnable);
        }
        miniMapSnapshotRunnable = () -> {
            if (mMap == null || binding == null || binding.imgMiniMap == null) return;
            // Guard: snapshot fails with IllegalArgumentException when map view is GONE (0x0 dims)
            SupportMapFragment mapFrag = (SupportMapFragment) getSupportFragmentManager().findFragmentById(R.id.map);
            if (mapFrag == null || mapFrag.getView() == null) return;
            View mapView = mapFrag.getView();
            if (mapView.getVisibility() != View.VISIBLE
                    || mapView.getWidth() <= 0
                    || mapView.getHeight() <= 0) return;
            try {
                mMap.snapshot(bitmap -> {
                    if (bitmap != null && binding != null && binding.imgMiniMap != null) {
                        binding.imgMiniMap.setImageBitmap(bitmap);
                    }
                });
            } catch (Exception e) {
                Log.e("OrderTrackerActivity", "Mini-map snapshot failed: " + e.getMessage());
            }
        };
        socketHandler.postDelayed(miniMapSnapshotRunnable, MINI_MAP_SNAPSHOT_DELAY_MS);
    }

    private void updateArrivingTimeText(long remainingMillis) {
        if (binding == null || binding.txtArrivingTime == null) return;
        if (isOrderCompleted) {
            binding.txtArrivingTime.setText("Order Delivered!");
            return;
        }
        if (shouldUseScheduleEtaPlaceholder()) {
            binding.txtArrivingTime.setText("Scheduled delivery");
            return;
        }
        if (isAcceptedOrder()) {
            binding.txtArrivingTime.setText("Assigning delivery boy...");
            return;
        }
        if (remainingMillis < 0) {
            binding.txtArrivingTime.setText("Arriving soon");
            return;
        }
        int mins = (int) Math.ceil(Math.max(0L, remainingMillis) / 60000.0);
        if (mins <= 0) {
            binding.txtArrivingTime.setText("Arriving now");
            return;
        }
        binding.txtArrivingTime.setText("Waiting for Vendor Acceptance");
    }

    private void fetchAndShowPopupBanner() {
        socketHandler.postDelayed(() -> {
            if (isFinishing() || isDestroyed()) return;
            Call<JsonObject> call = APIClient.getInterface().getPopupBanners();
            call.enqueue(new retrofit2.Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, retrofit2.Response<JsonObject> response) {
                    if (!response.isSuccessful() || response.body() == null) return;
                    try {
                        JsonObject json = response.body();
                        String code = json.has("ResponseCode") ? json.get("ResponseCode").getAsString() : "";
                        if (!"200".equals(code)) return;
                        JsonArray banners = json.getAsJsonArray("PopUpBannerData");
                        if (banners == null || banners.size() == 0) return;
                        JsonObject banner = banners.get(0).getAsJsonObject();
                        String bannerImg = banner.has("banner_img") && !banner.get("banner_img").isJsonNull()
                                ? banner.get("banner_img").getAsString() : "";
                        String bannerType = banner.has("banner_type") && !banner.get("banner_type").isJsonNull()
                                ? banner.get("banner_type").getAsString() : "";
                        int restId = banner.has("rest_id") && !banner.get("rest_id").isJsonNull()
                                ? banner.get("rest_id").getAsInt() : 0;
                        if (isEmpty(bannerImg)) return;
                        String imageUrl = buildImageUrl(bannerImg);
                        runOnUiThread(() -> showPopupBannerSheet(imageUrl, bannerType, restId));
                    } catch (Exception e) {
                        Log.e("OrderTrackerActivity", "Popup banner parse failed", e);
                    }
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    Log.e("OrderTrackerActivity", "Popup banner fetch failed", t);
                }
            });
        }, 1500L);
    }

    private void showPopupBannerSheet(String imageUrl, String bannerType, int restId) {
        if (isFinishing() || isDestroyed()) return;

        BottomSheetDialog sheet = new BottomSheetDialog(this);
        View sheetView = LayoutInflater.from(this).inflate(R.layout.bottom_sheet_popup_banner, null);
        sheet.setContentView(sheetView);
        sheet.setCancelable(true);
        sheet.setCanceledOnTouchOutside(true);

        ImageView imgBanner = sheetView.findViewById(R.id.img_popup_banner);
        ImageView btnClose = sheetView.findViewById(R.id.btn_close_popup);
        View bannerContainer = sheetView.findViewById(R.id.frame_banner_container);

        imgBanner.setAlpha(0f);
        imgBanner.setScaleX(0.92f);
        imgBanner.setScaleY(0.92f);
        btnClose.setAlpha(0f);

        // Clip banner image to the rounded top-corner shape
        if (bannerContainer != null) {
            bannerContainer.setClipToOutline(true);
        }

        Glide.with(this)
                .load(imageUrl)
                .centerCrop()
                .placeholder(R.drawable.restaurent_image)
                .error(R.drawable.restaurent_image)
                .into(imgBanner);

        imgBanner.setOnClickListener(v -> {
            sheet.dismiss();
            if ("link_to_restaurant".equalsIgnoreCase(bannerType) && restId > 0) {
                startActivity(new Intent(OrderTrackerActivity.this, RestaurantsActivity.class)
                        .putExtra("rid", String.valueOf(restId)));
            }
        });

        btnClose.setOnClickListener(v -> sheet.dismiss());

        // Total height = half screen + close button area (44dp button + 10dp gap below it)
        int closeBtnAreaPx = dpToPx(54);
        int totalSheetHeight = (getResources().getDisplayMetrics().heightPixels / 2) + closeBtnAreaPx;

        sheet.setOnShowListener(dialog -> {
            android.widget.FrameLayout bottomSheet = sheet.findViewById(
                    com.google.android.material.R.id.design_bottom_sheet);
            if (bottomSheet != null) {
                bottomSheet.getLayoutParams().height = totalSheetHeight;
                bottomSheet.requestLayout();
                // Outer container is transparent — rounded corners are on the inner banner frame
                bottomSheet.setBackgroundColor(android.graphics.Color.TRANSPARENT);
                BottomSheetBehavior<android.widget.FrameLayout> behavior =
                        BottomSheetBehavior.from(bottomSheet);
                behavior.setSkipCollapsed(true);
                behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
            }
            imgBanner.animate()
                    .alpha(1f).scaleX(1f).scaleY(1f)
                    .setDuration(350)
                    .setInterpolator(new android.view.animation.DecelerateInterpolator())
                    .start();
            btnClose.animate()
                    .alpha(1f)
                    .setDuration(250)
                    .setStartDelay(200)
                    .start();
        });

        sheet.show();
    }

    @Override
    protected void onDestroy() {
        disconnectOrderSocket();
        if (socketClient != null) {
            socketClient.dispatcher().executorService().shutdown();
        }
        stopPreorderWaitingVideo();
        if (preorderVideoPlayer != null) {
            preorderVideoPlayer.release();
            preorderVideoPlayer = null;
        }
        if (miniMapSnapshotRunnable != null) {
            socketHandler.removeCallbacks(miniMapSnapshotRunnable);
            miniMapSnapshotRunnable = null;
        }
        stopAcceptedOrderAutoRefresh();
        stopLiveTrackingFallbackRefresh();
        stopPeriodicMapInfoRefresh();
        stopStatusPolling();
        stopScheduleCountdown();
        stopDeliveryEtaCountdown();
        super.onDestroy();
    }

    @Override
    protected void onStart() {
        super.onStart();
        connectOrderSocket();
        startLiveTrackingFallbackRefresh();
        startPeriodicMapInfoRefresh();
        startStatusPolling();
        if (isAcceptedOrder()) {
            startAcceptedOrderAutoRefresh();
        }
        syncMapSurfaceWithScheduleState();
    }

    @Override
    protected void onStop() {
        stopAcceptedOrderAutoRefresh();
        stopLiveTrackingFallbackRefresh();
        stopPeriodicMapInfoRefresh();
        stopStatusPolling();
        pausePreorderWaitingVideo();
        disconnectOrderSocket();
        super.onStop();
    }

    private void requestAndApplyLiveEta(Mapinfo mapinfo, boolean force) {
        if (mapinfo == null || isOrderCompleted || isAcceptedOrder() || shouldUseScheduleEtaPlaceholder()) {
            if (shouldUseScheduleEtaPlaceholder()) {
                binding.txtEstimatedTime.setText("--");
                updateArrivingTimeText(-1L);
            }
            return;
        }

        double originLat = getEffectiveRiderLat(mapinfo);
        double originLng = getEffectiveRiderLng(mapinfo);
        double destinationLat = mapinfo.getCustAddressLat();
        double destinationLng = mapinfo.getCustAddressLong();

        if (!isValidLatitude(originLat) || !isValidLongitude(originLng)
                || !isValidLatitude(destinationLat) || !isValidLongitude(destinationLng)) {
            return;
        }

        long now = System.currentTimeMillis();
        String signature = String.format(Locale.US, "%.6f,%.6f->%.6f,%.6f", originLat, originLng, destinationLat, destinationLng);

        if (routesApiCallInFlight) {
            return;
        }

        if (!force) {
            if (signature.equals(lastRoutesRequestSignature) && (now - lastRouteRefreshAtMs) < ROUTES_API_MIN_INTERVAL_MS) {
                return;
            }
        }

        fetchRoutesEtaInMinutes(originLat, originLng, destinationLat, destinationLng, signature);
    }

    private void fetchRoutesEtaInMinutes(
            double originLat,
            double originLng,
            double destinationLat,
            double destinationLng,
            String requestSignature
    ) {
        try {
            JsonObject bodyJson = new JsonObject();

            JsonObject origin = new JsonObject();
            JsonObject originLocation = new JsonObject();
            JsonObject originLatLng = new JsonObject();
            originLatLng.addProperty("latitude", originLat);
            originLatLng.addProperty("longitude", originLng);
            originLocation.add("latLng", originLatLng);
            origin.add("location", originLocation);
            bodyJson.add("origin", origin);

            JsonObject destination = new JsonObject();
            JsonObject destinationLocation = new JsonObject();
            JsonObject destinationLatLng = new JsonObject();
            destinationLatLng.addProperty("latitude", destinationLat);
            destinationLatLng.addProperty("longitude", destinationLng);
            destinationLocation.add("latLng", destinationLatLng);
            destination.add("location", destinationLocation);
            bodyJson.add("destination", destination);

            bodyJson.addProperty("travelMode", "DRIVE");
            bodyJson.addProperty("routingPreference", "TRAFFIC_AWARE");
            bodyJson.addProperty("computeAlternativeRoutes", false);

            JsonObject routeModifiers = new JsonObject();
            routeModifiers.addProperty("avoidTolls", false);
            routeModifiers.addProperty("avoidHighways", false);
            routeModifiers.addProperty("avoidFerries", false);
            bodyJson.add("routeModifiers", routeModifiers);

            bodyJson.addProperty("languageCode", "en-US");
            bodyJson.addProperty("units", "METRIC");

            RequestBody requestBody = RequestBody.create(
                    bodyJson.toString(),
                    MediaType.parse("application/json")
            );

            okhttp3.Request request = new okhttp3.Request.Builder()
                    .url(GOOGLE_ROUTES_URL)
                    .addHeader("X-Goog-Api-Key", GOOGLE_ROUTES_API_KEY)
                    .addHeader("X-Goog-FieldMask", GOOGLE_ROUTES_FIELD_MASK)
                    .post(requestBody)
                    .build();

            routesApiCallInFlight = true;
            lastRouteRefreshAtMs = System.currentTimeMillis();
            lastRoutesRequestSignature = requestSignature;

            OkHttpClient client = socketClient != null ? socketClient : new OkHttpClient.Builder().build();
            client.newCall(request).enqueue(new okhttp3.Callback() {
                @Override
                public void onFailure(@NonNull okhttp3.Call call, @NonNull java.io.IOException e) {
                    routesApiCallInFlight = false;
                    Log.e("OrderTrackerActivity", "Routes API failed: " + e.getMessage());
                }

                @Override
                public void onResponse(@NonNull okhttp3.Call call, @NonNull Response response) {
                    routesApiCallInFlight = false;
                    if (!response.isSuccessful()) {
                        Log.e("OrderTrackerActivity", "Routes API HTTP " + response.code());
                        response.close();
                        return;
                    }

                    String responseBody = null;
                    try {
                        if (response.body() != null) {
                            responseBody = response.body().string();
                        }
                    } catch (Exception e) {
                        Log.e("OrderTrackerActivity", "Routes body read failed: " + e.getMessage());
                    } finally {
                        response.close();
                    }

                    if (isEmpty(responseBody)) {
                        return;
                    }

                    try {
                        JsonObject responseJson = new Gson().fromJson(responseBody, JsonObject.class);

                        // Draw the actual road-based route polyline from the API response
                        String encodedPolyline = extractEncodedPolyline(responseJson);
                        if (!isEmpty(encodedPolyline)) {
                            drawRouteFromEncodedPolyline(encodedPolyline);
                        }

                        int etaMinutes = extractEtaMinutes(responseJson);
                        if (etaMinutes < 0) {
                            return;
                        }

                        runOnUiThread(() -> {
                            if (!isOrderCompleted && !isAcceptedOrder() && !shouldUseScheduleEtaPlaceholder()) {
                                binding.txtEstimatedTime.setText(String.valueOf(etaMinutes));
                                updateArrivingTimeText((long) etaMinutes * 60_000L);
                            }
                        });
                    } catch (Exception e) {
                        Log.e("OrderTrackerActivity", "Routes parse failed: " + e.getMessage());
                    }
                }
            });
        } catch (Exception e) {
            routesApiCallInFlight = false;
            Log.e("OrderTrackerActivity", "Routes request build failed: " + e.getMessage());
        }
    }

    private String extractEncodedPolyline(JsonObject responseJson) {
        if (responseJson == null || !responseJson.has("routes")) return null;
        JsonArray routes = responseJson.getAsJsonArray("routes");
        if (routes == null || routes.size() == 0) return null;
        JsonObject routeObj = routes.get(0).getAsJsonObject();
        if (!routeObj.has("polyline")) return null;
        JsonObject polylineObj = routeObj.getAsJsonObject("polyline");
        if (!polylineObj.has("encodedPolyline")) return null;
        return polylineObj.get("encodedPolyline").getAsString();
    }

    private List<LatLng> decodeEncodedPolyline(String encoded) {
        List<LatLng> poly = new ArrayList<>();
        int index = 0, len = encoded.length();
        int lat = 0, lng = 0;
        while (index < len) {
            int b, shift = 0, result = 0;
            do {
                b = encoded.charAt(index++) - 63;
                result |= (b & 0x1f) << shift;
                shift += 5;
            } while (b >= 0x20);
            lat += ((result & 1) != 0 ? ~(result >> 1) : (result >> 1));
            shift = 0;
            result = 0;
            do {
                b = encoded.charAt(index++) - 63;
                result |= (b & 0x1f) << shift;
                shift += 5;
            } while (b >= 0x20);
            lng += ((result & 1) != 0 ? ~(result >> 1) : (result >> 1));
            poly.add(new LatLng(lat / 1E5, lng / 1E5));
        }
        return poly;
    }

    private void drawRouteFromEncodedPolyline(String encodedPolyline) {
        if (isEmpty(encodedPolyline)) return;
        List<LatLng> points = decodeEncodedPolyline(encodedPolyline);
        if (points.isEmpty()) return;
        runOnUiThread(() -> {
            if (mMap == null) return;
            if (currentPolyline != null) {
                currentPolyline.remove();
                currentPolyline = null;
            }
            currentPolyline = mMap.addPolyline(new PolylineOptions()
                    .addAll(points)
                    .width(12f)
                    .color(Color.parseColor("#4285F4"))
                    .startCap(new RoundCap())
                    .endCap(new RoundCap()));
        });
    }

    private int extractEtaMinutes(JsonObject responseJson) {
        if (responseJson == null || !responseJson.has("routes")) {
            return -1;
        }

        JsonArray routes = responseJson.getAsJsonArray("routes");
        if (routes == null || routes.size() == 0) {
            return -1;
        }

        JsonElement firstRoute = routes.get(0);
        if (firstRoute == null || !firstRoute.isJsonObject()) {
            return -1;
        }

        JsonObject routeObject = firstRoute.getAsJsonObject();
        String durationRaw = routeObject.has("duration") ? routeObject.get("duration").getAsString() : null;
        long seconds = parseDurationSeconds(durationRaw);
        if (seconds < 0L) {
            return -1;
        }

        return (int) Math.max(1L, (long) Math.ceil(seconds / 60.0));
    }

    private long parseDurationSeconds(String durationRaw) {
        if (isEmpty(durationRaw)) {
            return -1L;
        }

        String value = durationRaw.trim().toLowerCase(Locale.US);
        if (!value.endsWith("s")) {
            return -1L;
        }

        String numeric = value.substring(0, value.length() - 1).trim();
        try {
            double seconds = Double.parseDouble(numeric);
            if (seconds < 0d) {
                return -1L;
            }
            return (long) Math.ceil(seconds);
        } catch (Exception ignored) {
            return -1L;
        }
    }

}

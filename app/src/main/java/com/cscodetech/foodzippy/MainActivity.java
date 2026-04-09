package com.cscodetech.foodzippy;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.cscodetech.foodzippy.activity.DeepLinkAddressActivity;
import com.cscodetech.foodzippy.activity.RequestAddressShareActivity;
import com.cscodetech.foodzippy.fcm.FcmTokenHelper;
import com.google.firebase.dynamiclinks.FirebaseDynamicLinks;
import com.google.firebase.FirebaseApp;

public class MainActivity extends AppCompatActivity {

    private static final String DEEP_LINK_TAG = "DEEP_LINK";
    private static final String APP_LINK_SCHEME_HTTPS = "https";
    private static final String APP_LINK_SCHEME_HTTP = "http";
    private static final String APP_LINK_HOST = "zippy.truebasket.in";
    private static final String FIREBASE_HOSTING_HOST = "foodzippy-java-2025.web.app";
    private static final String APP_LINK_PATH = "/location";
    private static final String LEGACY_SCHEME = "myapp";
    private static final String LEGACY_HOST = "location";
    private static final String MODE_REQUEST_ADDRESS = "request_address";
    private TextView txtDeepLinkData;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        txtDeepLinkData = findViewById(R.id.txtDeepLinkData);

        handleDynamicLink(getIntent());

        FirebaseApp app = FirebaseApp.initializeApp(this);

        if (app == null) {
            Log.e("FIREBASE", "NOT INITIALIZED");
        } else {
            Log.d("FIREBASE", "INITIALIZED");
        }

        FcmTokenHelper.getToken(this, new FcmTokenHelper.TokenCallback() {
            @Override
            public void onTokenSuccess(@androidx.annotation.NonNull String token) {
                Log.d("FCM_TOKEN", token);
            }

            @Override
            public void onTokenFailure(Exception exception) {
                Log.e("FCM_ERROR", "Error aa gaya", exception);
            }
        });
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleDynamicLink(intent);
    }

    private void handleDynamicLink(Intent intent) {
        if (intent == null) {
            return;
        }

        FirebaseDynamicLinks.getInstance()
                .getDynamicLink(intent)
                .addOnSuccessListener(this, pendingDynamicLinkData -> {
                    if (pendingDynamicLinkData != null && pendingDynamicLinkData.getLink() != null) {
                        Uri dynamicDeepLink = pendingDynamicLinkData.getLink();
                        Log.d(DEEP_LINK_TAG, "Dynamic deep link received: " + dynamicDeepLink);
                        handleDeepLinkUri(dynamicDeepLink);
                    } else {
                        handleDeepLinkUri(intent.getData());
                    }
                })
                .addOnFailureListener(this, e -> {
                    Log.e(DEEP_LINK_TAG, "Failed to read dynamic link", e);
                    handleDeepLinkUri(intent.getData());
                });
    }

    private void handleDeepLinkUri(Uri deepLinkData) {
        if (deepLinkData == null) {
            return;
        }

        Uri resolvedDeepLink = resolveDeepLinkUri(deepLinkData);
        if (resolvedDeepLink == null) {
            Log.d(DEEP_LINK_TAG, "Ignoring unsupported deep link: " + deepLinkData);
            return;
        }

        String latParam = resolvedDeepLink.getQueryParameter("lat");
        String lngParam = resolvedDeepLink.getQueryParameter("lng");
        String addressParam = resolvedDeepLink.getQueryParameter("address");
        String modeParam = resolvedDeepLink.getQueryParameter("mode");
        String fromParam = resolvedDeepLink.getQueryParameter("from");

        if (MODE_REQUEST_ADDRESS.equalsIgnoreCase(modeParam)) {
            Intent locationIntent = new Intent(this,RequestAddressShareActivity.class);
            if (fromParam != null && !fromParam.trim().isEmpty()) {
                locationIntent.putExtra("from_user_id", fromParam.trim());
            }
            startActivity(locationIntent);
            finish();
            return;
        }

        Double lat = parseDoubleSafely(latParam);
        Double lng = parseDoubleSafely(lngParam);

        String parsedData = "lat=" + (lat != null ? lat : "NA")
                + ", lng=" + (lng != null ? lng : "NA")
                + ", address=" + (addressParam != null ? addressParam : "NA");

        Log.d(DEEP_LINK_TAG, parsedData);

        if (txtDeepLinkData != null) {
            txtDeepLinkData.setText(parsedData);
        }

        if (lat != null && lng != null) {
            Intent deepLinkAddressIntent = new Intent(this, DeepLinkAddressActivity.class);
            deepLinkAddressIntent.putExtra("lat", lat);
            deepLinkAddressIntent.putExtra("long", lng);
            if (addressParam != null && !addressParam.trim().isEmpty()) {
                deepLinkAddressIntent.putExtra("deep_link_address", addressParam.trim());
            }
            startActivity(deepLinkAddressIntent);
            finish();
        }
    }

    private Uri resolveDeepLinkUri(Uri uri) {
        if (uri == null) {
            return null;
        }

        String scheme = uri.getScheme();
        String host = uri.getHost();
        String path = uri.getPath();

        if (LEGACY_SCHEME.equalsIgnoreCase(scheme) && LEGACY_HOST.equalsIgnoreCase(host)) {
            return uri;
        }

        boolean httpOrHttps = APP_LINK_SCHEME_HTTPS.equalsIgnoreCase(scheme)
                || APP_LINK_SCHEME_HTTP.equalsIgnoreCase(scheme);
        boolean matchesHost = APP_LINK_HOST.equalsIgnoreCase(host)
            || FIREBASE_HOSTING_HOST.equalsIgnoreCase(host);
        boolean matchesPath = path != null && APP_LINK_PATH.equalsIgnoreCase(path);
        if (httpOrHttps && matchesHost && matchesPath) {
            return uri;
        }

        String nestedLink = uri.getQueryParameter("link");
        if (nestedLink != null && !nestedLink.trim().isEmpty()) {
            Uri nestedUri = Uri.parse(nestedLink.trim());
            if (nestedUri != null) {
                return resolveDeepLinkUri(nestedUri);
            }
        }

        return null;
    }

    private Double parseDoubleSafely(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        try {
            return Double.parseDouble(value.trim());
        } catch (NumberFormatException e) {
            Log.e(DEEP_LINK_TAG, "Invalid number: " + value, e);
            return null;
        }
    }
}
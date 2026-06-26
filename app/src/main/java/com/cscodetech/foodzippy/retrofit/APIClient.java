package com.cscodetech.foodzippy.retrofit;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

import java.util.concurrent.TimeUnit;

public class APIClient {
    private static volatile Retrofit retrofit = null;
    private static volatile UserService userService = null;
    private static volatile OkHttpClient httpClient = null;
    // http://192.168.1.59:8080/web.foodzippy.co/ --> Local API
    // https://zippy.truebasket.in/ --> Live API
    public static String baseUrl = "https://zippy.truebasket.in/";
    public static final String APPEND_URL = "eapi/";

    public static UserService getInterface() {
        if (userService != null) {
            return userService;
        }

        synchronized (APIClient.class) {
            if (userService == null) {
                HttpLoggingInterceptor interceptor = new HttpLoggingInterceptor();
                interceptor.setLevel(HttpLoggingInterceptor.Level.BODY);

                httpClient = new OkHttpClient.Builder()
                        .addInterceptor(interceptor)
                        .retryOnConnectionFailure(true)
                        .connectTimeout(30, TimeUnit.SECONDS).readTimeout(45, TimeUnit.SECONDS).writeTimeout(45, TimeUnit.SECONDS).callTimeout(60, TimeUnit.SECONDS).build();

                // Create Gson with lenient parsing to handle malformed JSON.
                Gson gson = new GsonBuilder().setLenient().create();

                retrofit = new Retrofit.Builder().baseUrl(baseUrl).addConverterFactory(GsonConverterFactory.create(gson)).client(httpClient).build();
                userService = retrofit.create(UserService.class);
            }
        }

        return userService;
    }

    /**
     * Returns a clean OkHttpClient for WebSocket connections.
     * Does NOT share interceptors (logging interceptor interferes with WS upgrade responses).
     * Uses system SSL — same trust store that makes HTTPS API calls work on this device.
     */
    public static OkHttpClient getWebSocketClient() {
        return new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(0, TimeUnit.MILLISECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .retryOnConnectionFailure(false)
                .build();
    }
}

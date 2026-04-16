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
    // http://192.168.1.59:8080/web.foodzippy.co/ --> Local API
    // http://zippy.truebasket.in/ --> Live API
    public static String baseUrl = "http://zippy.truebasket.in/";
    public static final String APPEND_URL = "eapi/";

    public static UserService getInterface() {
        if (userService != null) {
            return userService;
        }

        synchronized (APIClient.class) {
            if (userService == null) {
                HttpLoggingInterceptor interceptor = new HttpLoggingInterceptor();
                interceptor.setLevel(HttpLoggingInterceptor.Level.BODY);

                OkHttpClient client = new OkHttpClient.Builder()
                        .addInterceptor(interceptor)
                        .retryOnConnectionFailure(true)
                        .connectTimeout(30, TimeUnit.SECONDS)
                        .readTimeout(45, TimeUnit.SECONDS)
                        .writeTimeout(45, TimeUnit.SECONDS).callTimeout(60, TimeUnit.SECONDS).build();

                // Create Gson with lenient parsing to handle malformed JSON.
                Gson gson = new GsonBuilder().setLenient().create();

                retrofit = new Retrofit.Builder().baseUrl(baseUrl).addConverterFactory(GsonConverterFactory.create(gson)).client(client).build();
                userService = retrofit.create(UserService.class);
            }
        }

        return userService;
    }
}

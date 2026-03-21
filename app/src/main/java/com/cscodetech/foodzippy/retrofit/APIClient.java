package com.cscodetech.foodzippy.retrofit;


import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor; 
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class APIClient {
    static Retrofit retrofit = null;
    // http://192.168.1.59:8080/web.foodzippy.co/ --> Local API
    // http://zippy.truebasket.in/ --> Live API
    public static String baseUrl = "http://192.168.1.59:8080/web.foodzippy.co/";
    public static final String APPEND_URL = "eapi/";
    public static UserService getInterface() {
        HttpLoggingInterceptor interceptor = new HttpLoggingInterceptor();
        interceptor.setLevel(HttpLoggingInterceptor.Level.BODY);
        OkHttpClient client = new OkHttpClient.Builder().addInterceptor(interceptor).build();
        
        // Create Gson with lenient parsing to handle malformed JSON
        Gson gson = new GsonBuilder().setLenient().create();
        
        retrofit = new Retrofit.Builder().baseUrl(baseUrl).addConverterFactory(GsonConverterFactory.create(gson)).client(client).build();
        return retrofit.create(UserService.class);
    }
}

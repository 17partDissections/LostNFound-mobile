package com.q17pd.lostfound.api;

import java.util.concurrent.TimeUnit;

import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class ApiClient {
    public static final String BASE_URL = "https://api.1566lostnfound.ru/";
    public static final String API_KEY = "263203ed8aa80fba36a8167801d49f829b1807b65801dac80ead847fa7cef462";
    private static ApiService service;
    public static synchronized ApiService get() {
        if (service == null) {
            Interceptor keyInterceptor = chain -> chain.proceed(
                    chain.request().newBuilder()
                            .header("X-API-Key", API_KEY)
                            .build());
            OkHttpClient client = new OkHttpClient.Builder()
                    .addInterceptor(keyInterceptor)
                    .connectTimeout(15, TimeUnit.SECONDS)
                    .readTimeout(60, TimeUnit.SECONDS)
                    .writeTimeout(60, TimeUnit.SECONDS)
                    .build();
            service = new Retrofit.Builder()
                    .baseUrl(BASE_URL)
                    .client(client)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build()
                    .create(ApiService.class);
        }
        return service;
    }
}
package com.edward00501.ecoresiduos.api;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public final class RetrofitClient {
    private static final OkHttpClient CLIENTE = new OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .callTimeout(30, TimeUnit.SECONDS)
            .build();

    private RetrofitClient() {
    }

    /** @param servidor la dirección base, que termina en «/» */
    public static ApiService para(String servidor) {
        return new Retrofit.Builder()
                .baseUrl(servidor)
                .client(CLIENTE)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(ApiService.class);
    }
}

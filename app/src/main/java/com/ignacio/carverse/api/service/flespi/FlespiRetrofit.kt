package com.ignacio.carverse.api.service.flespi

import com.ignacio.carverse.api.common.flespi.Constants
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object FlespiRetrofit {
    private const val FLESPI_TOKEN = "FlespiToken dzfUdr5wArRZuszDN7QZTaseDGHFjlQ9uEBYRgo7jsVhmhQo5mENGeOssHWzm1l4"

    fun build(): Retrofit {
        val client = OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain ->
                val req = chain.request().newBuilder()
                    .addHeader("Authorization", "$FLESPI_TOKEN")
                    .addHeader("Content-Type", "application/json")
                    .build()
                chain.proceed(req)
            }).build()

        return Retrofit.Builder()
            .baseUrl(Constants.BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }
}
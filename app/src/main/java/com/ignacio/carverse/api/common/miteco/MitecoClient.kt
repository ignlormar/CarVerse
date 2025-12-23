package com.ignacio.carverse.api.common.miteco

import android.content.Context
import okhttp3.Cache
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object MitecoClient {

    private const val ONLINE_MAX_AGE_SECONDS = 6 * 60 *60
    private const val OFFLINE_MAX_STALE_SECONDS = 7 * 24 * 60 * 60

    @Volatile private var retrofit: Retrofit? = null

    fun retrofit(context: Context): Retrofit {
        return retrofit ?: synchronized(this) {
            retrofit ?: buildRetrofit(context.applicationContext).also { retrofit = it }
        }
    }

    private fun buildRetrofit(context: Context): Retrofit {
        val cacheSize = 10L * 1024L * 1024L
        val cache = Cache(context.cacheDir, cacheSize)

        val onlineCacheInterceptor = Interceptor { chain ->
            val response = chain.proceed(chain.request())

            response.newBuilder()
                .removeHeader("Pragma")
                .removeHeader("Cache-Control")
                .header("Cache-Control", "public, max-age=$ONLINE_MAX_AGE_SECONDS")
                .build()
        }

        val offlineCacheInterceptor = Interceptor { chain ->
            var request = chain.request()
            if (!NetworkUtils.hasNetwork(context)) {
                request = request.newBuilder()
                    .removeHeader("Pragma")
                    .removeHeader("Cache-Control")
                    .header("Cache-Control", "public, only-if-cached, max-stale=$OFFLINE_MAX_STALE_SECONDS")
                    .build()
            }
            chain.proceed(request)
        }

        val okHttp = OkHttpClient.Builder()
            .cache(cache)
            .addInterceptor(offlineCacheInterceptor)
            .addNetworkInterceptor(onlineCacheInterceptor)
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()

        return Retrofit.Builder()
            .baseUrl(Constants.BASE_URL)
            .client(okHttp)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }
}
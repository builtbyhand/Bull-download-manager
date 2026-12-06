package com.mizan.bulldm.core.network

import android.os.Build
import com.mizan.bulldm.BuildConfig
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HttpClientFactory @Inject constructor() {
    val defaultUserAgent: String =
        "BullDM/${BuildConfig.VERSION_NAME} (Android ${Build.VERSION.RELEASE}; ${Build.MODEL})"

    fun create(): OkHttpClient {
        val dispatcher = Dispatcher().apply {
            maxRequests = 128
            maxRequestsPerHost = 32
        }

        return OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .callTimeout(0, TimeUnit.MILLISECONDS)
            .followRedirects(true)
            .followSslRedirects(false)
            .retryOnConnectionFailure(true)
            .connectionPool(ConnectionPool(64, 5, TimeUnit.MINUTES))
            .dispatcher(dispatcher)
            .addInterceptor { chain ->
                val original = chain.request()
                val builder = original.newBuilder()
                if (original.header("User-Agent") == null) {
                    builder.header("User-Agent", defaultUserAgent)
                }
                if (original.header("Accept-Encoding") == null) {
                    builder.header("Accept-Encoding", "identity")
                }
                chain.proceed(builder.build())
            }
            .build()
    }
}

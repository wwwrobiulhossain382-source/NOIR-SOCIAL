package com.example.data.network

import android.util.Log
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.IOException
import java.util.concurrent.TimeUnit
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

class RateLimitBackoffInterceptor(
    private val maxRetries: Int = 2
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        var attempt = 0
        var response: Response? = null
        var lastException: IOException? = null

        while (attempt <= maxRetries) {
            try {
                response?.close()
                response = chain.proceed(request)
                if (response.code != 429 && response.code < 500) {
                    return response
                }
                if (attempt == maxRetries) {
                    return response
                }
                val retryAfterSec = response.header("Retry-After")?.toLongOrNull()
                val delayMs = retryAfterSec?.times(1000L)?.coerceAtMost(8000L)
                    ?: (600L * (1 shl attempt))
                Thread.sleep(delayMs)
            } catch (e: IOException) {
                lastException = e
                if (attempt == maxRetries) throw e
                Thread.sleep(500L * (1 shl attempt))
            } catch (e: InterruptedException) {
                Thread.currentThread().interrupt()
                throw IOException("Network retry interrupted", e)
            }
            attempt++
        }
        return response ?: throw (lastException ?: IOException("Unknown network failure"))
    }
}

object NetworkClientFactory {
    private const val TAG = "NoirHttp"

    val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    val okHttpClient: OkHttpClient by lazy {
        val logger = HttpLoggingInterceptor { message ->
            Log.d(TAG, message)
        }.apply {
            level = HttpLoggingInterceptor.Level.BASIC
            redactHeader("Authorization")
            redactHeader("Cookie")
            redactHeader("X-Noir-Token")
        }

        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .addInterceptor(RateLimitBackoffInterceptor())
            .addInterceptor(logger)
            .build()
    }

    fun isValidHttpsBaseUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        return trimmed.startsWith("https://") && trimmed.length > 10 && !trimmed.contains(" ")
    }

    fun createTikTokApi(): TikTokApiService {
        return Retrofit.Builder()
            .baseUrl("https://open.tiktokapis.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(TikTokApiService::class.java)
    }

    fun createInstagramApi(): InstagramGraphApiService {
        return Retrofit.Builder()
            .baseUrl("https://graph.instagram.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(InstagramGraphApiService::class.java)
    }

    fun createBackendApi(baseUrl: String): NoirBackendApiService? {
        if (!isValidHttpsBaseUrl(baseUrl)) return null
        val normalized = baseUrl.trim().trimEnd('/') + "/"
        return Retrofit.Builder()
            .baseUrl(normalized)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(NoirBackendApiService::class.java)
    }
}

package com.example.data.api

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {

    private var currentBaseUrl = "http://10.0.2.2:5000/"
    private var serviceInstance: PathPaceApiService? = null

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .addInterceptor(loggingInterceptor)
        .build()

    fun getService(): PathPaceApiService {
        return serviceInstance ?: synchronized(this) {
            val instance = buildRetrofit().create(PathPaceApiService::class.java)
            serviceInstance = instance
            instance
        }
    }

    fun updateBaseUrl(newHost: String) {
        val sanitizedHost = newHost.trim()
        val finalUrl = when {
            sanitizedHost.isEmpty() -> "http://10.0.2.2:5000/"
            !sanitizedHost.startsWith("http://") && !sanitizedHost.startsWith("https://") -> "http://$sanitizedHost/"
            !sanitizedHost.endsWith("/") -> "$sanitizedHost/"
            else -> sanitizedHost
        }

        if (currentBaseUrl != finalUrl) {
            currentBaseUrl = finalUrl
            synchronized(this) {
                serviceInstance = buildRetrofit().create(PathPaceApiService::class.java)
            }
        }
    }

    fun getBaseUrl(): String = currentBaseUrl

    private fun buildRetrofit(): Retrofit {
        return Retrofit.Builder()
            .baseUrl(currentBaseUrl)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
    }
}

package com.miapp.tiendanova.network

import com.miapp.TiendaNova.BuildConfig
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitProvider {

    private fun okHttpClient(withAuth: Boolean): OkHttpClient {
        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BODY else HttpLoggingInterceptor.Level.NONE
        }

        val builder = OkHttpClient.Builder()
            .addInterceptor(logging)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)

        if (withAuth) {
            builder.addInterceptor(TokenInterceptor())
        }

        return builder.build()
    }

    private fun retrofit(baseUrl: String, withAuth: Boolean): Retrofit {
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient(withAuth))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    val authApi: AuthApi by lazy {
        // Usamos cliente con auth para que /auth/me incluya el token
        retrofit(BuildConfig.AUTH_BASE_URL, withAuth = true).create(AuthApi::class.java)
    }

    val storeApi: StoreApi by lazy {
        retrofit(BuildConfig.STORE_BASE_URL, withAuth = true).create(StoreApi::class.java)
    }
}
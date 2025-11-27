package com.miapp.tiendanova.network

import com.google.gson.JsonObject
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PATCH
import retrofit2.http.DELETE
import retrofit2.http.Path
import com.google.gson.JsonArray
import okhttp3.ResponseBody

interface AuthApi {
    // Login
    @POST("auth/login")
    suspend fun login(@Body body: MutableMap<String, Any>): JsonObject
    
    // Register
    @POST("auth/signup")
    suspend fun signup(@Body body: MutableMap<String, Any>): JsonObject


    @GET("auth/me")
    suspend fun getUserProfile(): JsonObject

    @PATCH("auth/update_profile")
    suspend fun updateProfile(@Body body: MutableMap<String, Any>): JsonObject

    @GET("user")
    suspend fun listUsers(): JsonArray

    // Admin endpoints (Requieren configuración en Xano)
    
    @PATCH("user/{user_id}")
    suspend fun editUser(@Path("user_id") id: Int, @Body body: MutableMap<String, Any>): Response<JsonObject>

    @DELETE("user/{user_id}")
    suspend fun deleteUser(@Path("user_id") id: Int): Response<ResponseBody>
}

package com.miapp.tiendanova.network

import com.google.gson.JsonObject
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface AuthApi {
    // Login: cuerpo genérico para adaptarnos al backend
    @POST("auth/login")
    suspend fun login(@Body body: MutableMap<String, Any>): Response<JsonObject>
    
    // Obtener información del usuario autenticado
    @GET("auth/me")
    suspend fun getUserProfile(): Response<JsonObject>
}
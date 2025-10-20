package com.miapp.tiendanova.network

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface StoreApi {
    // Listar productos
    @GET("product")
    suspend fun listProducts(): Response<JsonArray>

    // Agregar producto (respuesta genérica por ahora)
    @POST("product")
    suspend fun addProduct(@Body body: MutableMap<String, Any>): Response<ResponseBody>
}
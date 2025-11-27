package com.miapp.tiendanova.network

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import okhttp3.MultipartBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PATCH
import retrofit2.http.Part
import retrofit2.http.Path

interface StoreApi {
    // Listar productos
    @GET("product")
    suspend fun listProducts(): Response<JsonArray>

    // Agregar producto
    @POST("product")
    suspend fun addProduct(@Body body: MutableMap<String, Any>): Response<ResponseBody>

    // Editar producto
    @PATCH("product/{id}")
    suspend fun editProduct(@Path("id") id: Int, @Body body: MutableMap<String, Any>): Response<ResponseBody>

    // Eliminar producto
    @DELETE("product/{id}")
    suspend fun deleteProduct(@Path("id") id: Int): Response<ResponseBody>

    // Solicitar pago carrito
    @POST("order")
    suspend fun createOrder(@Body body: MutableMap<String, Any>): Response<JsonObject>

    // Listar ordenes (Admin)
    @GET("order")
    suspend fun listOrders(): Response<JsonArray>

    // Editar orden (Aceptar/Rechazar)
    @PATCH("order/{id}")
    suspend fun editOrder(@Path("id") id: Int, @Body body: MutableMap<String, Any>): Response<JsonObject>

    // Subir imagen (Cambiado a JsonElement para soportar respuestas que sean Array u Objeto)
    @Multipart
    @POST("upload/image")
    suspend fun uploadImage(@Part file: MultipartBody.Part): Response<JsonElement>

    @Multipart
    @POST("upload/image")
    suspend fun uploadImages(@Part files: List<MultipartBody.Part>): Response<JsonElement>
}

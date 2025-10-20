package com.miapp.tiendanova.data

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.miapp.tiendanova.network.RetrofitProvider
import com.miapp.tiendanova.network.StoreApi
import kotlinx.coroutines.delay

class StoreRepository(
    private val api: StoreApi = RetrofitProvider.storeApi
) {
    suspend fun listProducts(): Result<List<JsonObject>> {
        return try {
            var response = api.listProducts()
            // Manejo básico de rate limit: si retorna 429, respetar Retry-After y reintentar una vez
            if (response.code() == 429) {
                val retryAfterHeader = response.headers()["Retry-After"]
                val retryMs = (((retryAfterHeader?.toLongOrNull() ?: 2L)) * 1000L).coerceAtMost(10_000L)
                delay(retryMs)
                response = api.listProducts()
            }
            if (response.isSuccessful) {
                val arr: JsonArray? = response.body()
                val list = arr?.mapNotNull { it.asJsonObject } ?: emptyList()
                Result.success(list)
            } else {
                Result.failure(Exception("Error listando productos: ${response.code()} ${response.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Versión anterior (compatibilidad): una sola imagen
    suspend fun addProduct(name: String, price: Double, stock: Int, brand: String, category: String, description: String, imageUri: String?): Result<Unit> {
        val list = imageUri?.let { listOf(it) } ?: emptyList()
        return addProductMulti(name, price, stock, brand, category, description, list)
    }

    // Nueva versión: múltiples imágenes
    suspend fun addProductMulti(
        name: String,
        price: Double,
        stock: Int,
        brand: String,
        category: String,
        description: String,
        images: List<String> = emptyList()
    ): Result<Unit> {
        return try {
            val body = mutableMapOf<String, Any>(
                "name" to name,
                "price" to price,
                "stock" to stock,
                "brand" to brand,
                "category" to category,
                "description" to description,
                "images" to images
            )
            // Mantener compatibilidad: enviar también primer imageUri
            images.firstOrNull()?.let { body["imageUri"] = it }
            val response = api.addProduct(body)
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Error agregando producto: ${response.code()} ${response.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
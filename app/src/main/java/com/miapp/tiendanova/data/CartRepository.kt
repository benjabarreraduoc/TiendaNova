package com.miapp.tiendanova.data

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.google.gson.JsonObject
import com.miapp.tiendanova.network.RetrofitProvider

object CartRepository {
    private val _cartItems = MutableLiveData<List<JsonObject>>(emptyList())
    val cartItems: LiveData<List<JsonObject>> = _cartItems

    private val currentList = mutableListOf<JsonObject>()

    fun addToCart(product: JsonObject) {
        currentList.add(product)
        _cartItems.value = currentList.toList()
    }

    fun removeFromCart(product: JsonObject) {
        currentList.remove(product)
        _cartItems.value = currentList.toList()
    }

    fun clearCart() {
        currentList.clear()
        _cartItems.value = emptyList()
    }

    suspend fun payCart(): Result<Unit> {
        if (currentList.isEmpty()) return Result.failure(Exception("Carrito vacío"))
        
        // Calcular total y extraer IDs
        var total = 0.0
        val productIds = mutableListOf<Int>()
        
        currentList.forEach { obj ->
            val price = obj.get("price")?.asDouble ?: 0.0
            val id = obj.get("id")?.asInt ?: 0
            total += price
            if (id != 0) productIds.add(id)
        }

        val params = mutableMapOf<String, Any>(
            "total" to total,
            "items" to productIds,
            "status" to "pending"
        )

        return try {
            val response = RetrofitProvider.storeApi.createOrder(params)
            if (response.isSuccessful) {
                clearCart()
                Result.success(Unit)
            } else {
                Result.failure(Exception("Error pagando: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
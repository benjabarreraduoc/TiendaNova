package com.miapp.tiendanova.data

import com.google.gson.JsonObject
import com.google.gson.JsonArray
import com.miapp.tiendanova.network.RetrofitProvider
import com.miapp.tiendanova.network.AuthApi

class UserRepository(
    private val api: AuthApi = RetrofitProvider.authApi,
) {
    suspend fun getUserProfile(): Result<JsonObject> {
        return try {
            val json = api.getUserProfile()
            saveUserLocally(json)
            Result.success(json)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateProfile(userData: Map<String, Any>): Result<Unit> {
        return try {
            val json = api.updateProfile(userData.toMutableMap())
            saveUserLocally(json)
            Result.success(Unit)
        } catch (e: Exception) {
            // Si falla, al menos persistimos lo enviado
            userData["name"]?.let { Prefs.saveUserName(it as String) }
            userData["email"]?.let { Prefs.saveUserEmail(it as String) }
            Result.failure(e)
        }
    }

    private fun saveUserLocally(json: JsonObject) {
        val name = json.get("name")?.asString
            ?: json.get("user")?.asJsonObject?.get("name")?.asString
            ?: json.get("username")?.asString
            ?: json.get("firstName")?.asString
            ?: run {
                val first = json.get("first_name")?.asString
                    ?: json.get("user")?.asJsonObject?.get("first_name")?.asString
                val last = json.get("last_name")?.asString
                    ?: json.get("user")?.asJsonObject?.get("last_name")?.asString
                listOfNotNull(first, last).joinToString(" ").ifBlank { null }
            }
        
        val email = json.get("email")?.asString
            ?: json.get("user")?.asJsonObject?.get("email")?.asString

        // Guardar rol también para actualizar permisos sin reloguear
        val role = json.get("role")?.asString
            ?: json.get("user")?.asJsonObject?.get("role")?.asString
        
        // ID y estado del usuario
        val id = json.get("id")?.asInt
            ?: json.get("user")?.asJsonObject?.get("id")?.asInt
        val status = json.get("status")?.asString
            ?: json.get("user")?.asJsonObject?.get("status")?.asString
        
        if (!name.isNullOrBlank()) {
            Prefs.saveUserName(name)
        }
        if (!email.isNullOrBlank()) {
            Prefs.saveUserEmail(email)
        }
        if (!role.isNullOrBlank()) {
            Prefs.saveUserRole(role)
        }
        id?.let { Prefs.saveUserId(it) }
        status?.let { Prefs.saveUserStatus(it) }

        // Guardar campos adicionales en Prefs
        json.get("first_name")?.asString?.let { Prefs.putString("user_first_name", it) }
        json.get("last_name")?.asString?.let { Prefs.putString("user_last_name", it) }
        json.get("phone")?.asString?.let { Prefs.putString("user_phone", it) }
        json.get("shipping_address")?.asString?.let { Prefs.putString("user_shipping_address", it) }
    }

    suspend fun listUsers(): Result<List<JsonObject>> {
        return try {
            val arr: JsonArray = api.listUsers()
            val list = arr.mapNotNull { it.asJsonObject }
            Result.success(list)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

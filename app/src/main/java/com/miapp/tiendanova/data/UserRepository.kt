package com.miapp.tiendanova.data

import com.google.gson.JsonObject
import com.miapp.tiendanova.network.RetrofitProvider
import com.miapp.tiendanova.network.AuthApi

class UserRepository(
    private val api: AuthApi = RetrofitProvider.authApi
) {
    suspend fun getUserProfile(): Result<JsonObject> {
        return try {
            val response = api.getUserProfile()
            if (response.isSuccessful) {
                val json: JsonObject? = response.body()
                if (json != null) {
                    // Guardar la información del usuario en Prefs
                    val name = json.get("name")?.asString
                        ?: json.get("user")?.asJsonObject?.get("name")?.asString
                        ?: json.get("username")?.asString
                        ?: json.get("firstName")?.asString
                        ?: run {
                            // Combinar first_name + last_name si existen
                            val first = json.get("first_name")?.asString
                                ?: json.get("user")?.asJsonObject?.get("first_name")?.asString
                            val last = json.get("last_name")?.asString
                                ?: json.get("user")?.asJsonObject?.get("last_name")?.asString
                            listOfNotNull(first, last).joinToString(" ").ifBlank { null }
                        }
                    
                    val email = json.get("email")?.asString
                        ?: json.get("user")?.asJsonObject?.get("email")?.asString
                    
                    if (!name.isNullOrBlank()) {
                        Prefs.saveUserName(name)
                    }
                    if (!email.isNullOrBlank()) {
                        Prefs.saveUserEmail(email)
                    }
                    
                    Result.success(json)
                } else {
                    Result.failure(IllegalStateException("Respuesta vacía del servidor"))
                }
            } else {
                Result.failure(Exception("Error obteniendo perfil: ${response.code()} ${response.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
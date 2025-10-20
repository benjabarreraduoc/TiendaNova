package com.miapp.tiendanova.data

import com.google.gson.JsonObject
import com.miapp.tiendanova.network.RetrofitProvider
import com.miapp.tiendanova.network.AuthApi

class AuthRepository(
    private val api: AuthApi = RetrofitProvider.authApi
) {
    suspend fun login(email: String, password: String): Result<String> {
        return try {
            val body = hashMapOf<String, Any>(
                "email" to email,
                "password" to password
            )
            val response = api.login(body)
            if (response.isSuccessful) {
                val json: JsonObject? = response.body()
                val token = json?.get("token")?.asString
                    ?: json?.get("authToken")?.asString
                    ?: json?.get("access_token")?.asString

                if (token != null && token.isNotBlank()) {
                    Prefs.saveToken(token)
                    // guarda email siempre; intenta obtener nombre si viene
                    Prefs.saveUserEmail(email)
                    val parsedName = json?.get("name")?.asString
                        ?: json?.get("user")?.asJsonObject?.get("name")?.asString
                        ?: json?.get("username")?.asString
                    if (!parsedName.isNullOrBlank()) {
                        Prefs.saveUserName(parsedName)
                    }
                    Result.success(token)
                } else {
                    Result.failure(IllegalStateException("Token no encontrado en la respuesta"))
                }
            } else {
                Result.failure(Exception("Login fallido: ${response.code()} ${response.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
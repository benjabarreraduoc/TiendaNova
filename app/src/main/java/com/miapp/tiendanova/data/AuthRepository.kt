package com.miapp.tiendanova.data

import com.google.gson.JsonObject
import com.miapp.tiendanova.network.RetrofitProvider
import com.miapp.tiendanova.network.AuthApi
import retrofit2.Response

class AuthRepository(
    private val api: AuthApi = RetrofitProvider.authApi
) {
    suspend fun login(email: String, password: String): Result<String> {
        return try {
            val body = hashMapOf<String, Any>(
                "email" to email,
                "password" to password
            )
            val json: JsonObject = api.login(body)
            val token = json.get("token")?.asString
                ?: json.get("authToken")?.asString
                ?: json.get("access_token")?.asString

                if (token != null && token.isNotBlank()) {
                    Prefs.saveToken(token)
                    Prefs.saveUserEmail(email)
                    val parsedName = json.get("name")?.asString
                        ?: json.get("user")?.asJsonObject?.get("name")?.asString
                        ?: json.get("username")?.asString
                    if (!parsedName.isNullOrBlank()) {
                        Prefs.saveUserName(parsedName)
                    }
                    
                    val role = json.get("role")?.asString
                        ?: json.get("user")?.asJsonObject?.get("role")?.asString
                    
                    if (!role.isNullOrBlank()) {
                        Prefs.saveUserRole(role)
                    } else {
                        Prefs.saveUserRole("user") 
                    }

                    Result.success(token)
                } else {
                    Result.failure(IllegalStateException("Token no encontrado en la respuesta"))
                }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun signup(
        name: String,
        email: String,
        password: String,
        lastName: String,
        shippingAddress: String,
        phone: String
    ): Result<String> {
        return try {
            // Intentar enviar teléfono como número si es posible
            val phoneVal: Any = phone.toLongOrNull() ?: phone
            
            val body = hashMapOf<String, Any>(
                "name" to name,
                "email" to email,
                "password" to password,
                "last_name" to lastName,
                "shipping_address" to shippingAddress, 
                "phone" to phoneVal,
                "role" to "user" 
            )
            
            val json: JsonObject = api.signup(body)
            val token = json.get("token")?.asString
                ?: json.get("authToken")?.asString
                ?: json.get("access_token")?.asString

                if (token != null && token.isNotBlank()) {
                    Prefs.saveToken(token)
                    Prefs.saveUserEmail(email)
                    Prefs.saveUserName(name)
                    Prefs.saveUserRole("user")
                    Result.success(token)
                } else {
                    Result.failure(IllegalStateException("Registro exitoso pero sin token"))
                }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

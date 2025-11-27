package com.miapp.tiendanova.data

import android.content.ContentResolver
import android.net.Uri
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.miapp.tiendanova.network.RetrofitProvider
import com.miapp.tiendanova.network.StoreApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import android.util.Log
import com.google.gson.Gson
import java.io.File
import java.io.FileOutputStream

class StoreRepository(
    private val api: StoreApi = RetrofitProvider.storeApi
) {
    suspend fun listProducts(): Result<List<JsonObject>> {
        return try {
            var response = api.listProducts()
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

    // Subida de imagen a Xano - Retorna el objeto completo (Metadata)
    suspend fun uploadImage(contentResolver: ContentResolver, uri: Uri): JsonObject? {
        return withContext(Dispatchers.IO) {
            try {
                val inputStream = contentResolver.openInputStream(uri) ?: return@withContext null
                val tempFile = File.createTempFile("upload", ".jpg")
                val outputStream = FileOutputStream(tempFile)
                inputStream.copyTo(outputStream)
                inputStream.close()
                outputStream.close()

                val reqFile = tempFile.asRequestBody("image/*".toMediaTypeOrNull())
                val body = MultipartBody.Part.createFormData("content", tempFile.name, reqFile)

                val response = api.uploadImage(body)
                tempFile.delete()

                if (response.isSuccessful) {
                    val jsonElement: JsonElement? = response.body()
                    if (jsonElement != null) {
                        if (jsonElement.isJsonObject) {
                            return@withContext jsonElement.asJsonObject
                        } else if (jsonElement.isJsonArray) {
                            val arr = jsonElement.asJsonArray
                            if (arr.size() > 0 && arr[0].isJsonObject) {
                                return@withContext arr[0].asJsonObject
                            }
                        }
                    }
                    null
                } else {
                    null
                }
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
        }
    }

    suspend fun uploadImages(contentResolver: ContentResolver, uris: List<Uri>): List<JsonObject> {
        return withContext(Dispatchers.IO) {
            val parts = mutableListOf<MultipartBody.Part>()
            val tmpFiles = mutableListOf<File>()
            try {
                for (u in uris) {
                    val inputStream = contentResolver.openInputStream(u) ?: continue
                    val tempFile = File.createTempFile("upload", ".jpg")
                    val outputStream = FileOutputStream(tempFile)
                    inputStream.copyTo(outputStream)
                    inputStream.close()
                    outputStream.close()
                    tmpFiles.add(tempFile)

                    val reqFile = tempFile.asRequestBody("image/*".toMediaTypeOrNull())
                    parts.add(MultipartBody.Part.createFormData("content", tempFile.name, reqFile))
                }

                val resp = api.uploadImages(parts)
                tmpFiles.forEach { it.delete() }

                if (!resp.isSuccessful) return@withContext emptyList<JsonObject>()
                val el: JsonElement? = resp.body()
                if (el == null) return@withContext emptyList<JsonObject>()
                if (el.isJsonArray) {
                    return@withContext el.asJsonArray.mapNotNull { if (it.isJsonObject) it.asJsonObject else null }
                }
                if (el.isJsonObject) {
                    // Algunos stacks devuelven un único objeto si se sube solo uno
                    return@withContext listOf(el.asJsonObject)
                }
                emptyList()
            } catch (e: Exception) {
                tmpFiles.forEach { runCatching { it.delete() } }
                emptyList()
            }
        }
    }

    suspend fun addProductMulti(
        name: String,
        price: Double,
        stock: Int,
        brand: String,
        category: String,
        description: String,
        images: List<String> = emptyList(), 
        contentResolver: ContentResolver? = null 
    ): Result<Unit> {
        return try {
            // Usamos Any para guardar String (URLs existentes) o JsonObject (Nuevas imagenes metadatos)
            val finalImages = mutableListOf<Any>()
            
            // Variable para guardar una URL principal compatible con campos de texto
            var mainImageUri: String? = null

            if (contentResolver != null) {
                val localUris = images.filter { it.startsWith("content://") }.map { Uri.parse(it) }
                val uploadedList = if (localUris.isNotEmpty()) uploadImages(contentResolver, localUris) else emptyList()
                if (uploadedList.isNotEmpty()) {
                    finalImages.addAll(uploadedList)
                }

                if (mainImageUri == null) {
                    val firstUploaded = uploadedList.firstOrNull()
                    mainImageUri = firstUploaded?.get("url")?.asString ?: firstUploaded?.get("path")?.asString
                    if (mainImageUri?.startsWith("http") == false) {
                        mainImageUri = "https://x8ki-letl-twmt.n7.xano.io" + (mainImageUri ?: "")
                    }
                }
            } else {
                mainImageUri = images.firstOrNull()
            }

            val body = mutableMapOf<String, Any>(
                "name" to name,
                "price" to price,
                "stock" to stock,
                "brand" to brand,
                "category" to category,
                "description" to description,
            )
            if (finalImages.isNotEmpty()) {
                body["image"] = finalImages
            }
            try { Log.d("StoreRepository", "addProduct imagesCount=" + finalImages.size) } catch (_: Exception) {}
            mainImageUri?.let { body["imageUri"] = it }
            
            val response = api.addProduct(body)
            try { Log.d("StoreRepository", "addProduct body=" + Gson().toJson(body)) } catch (_: Exception) {}
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Error agregando producto: ${response.code()} ${response.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun editProduct(
        id: Int,
        name: String,
        price: Double,
        stock: Int,
        brand: String,
        category: String,
        description: String,
        images: List<String> = emptyList(),
        contentResolver: ContentResolver? = null
    ): Result<Unit> {
        return try {
            val finalImages = mutableListOf<Any>()
            var mainImageUri: String? = null

            if (contentResolver != null) {
                val localUris = images.filter { it.startsWith("content://") }.map { Uri.parse(it) }
                val uploadedList = if (localUris.isNotEmpty()) uploadImages(contentResolver, localUris) else emptyList()
                if (uploadedList.isNotEmpty()) {
                    finalImages.addAll(uploadedList)
                }

                if (mainImageUri == null) {
                    val firstUploaded = uploadedList.firstOrNull()
                    mainImageUri = firstUploaded?.get("url")?.asString ?: firstUploaded?.get("path")?.asString
                    if (mainImageUri?.startsWith("http") == false) {
                        mainImageUri = "https://x8ki-letl-twmt.n7.xano.io" + (mainImageUri ?: "")
                    }
                }
            } else {
                mainImageUri = images.firstOrNull()
            }

            val body = mutableMapOf<String, Any>(
                "name" to name,
                "price" to price,
                "stock" to stock,
                "brand" to brand,
                "category" to category,
                "description" to description,
            )
            if (finalImages.isNotEmpty()) {
                body["image"] = finalImages
            }
            try { Log.d("StoreRepository", "editProduct imagesCount=" + finalImages.size) } catch (_: Exception) {}
            mainImageUri?.let { body["imageUri"] = it }

            val response = api.editProduct(id, body)
            try { Log.d("StoreRepository", "editProduct body=" + Gson().toJson(body)) } catch (_: Exception) {}
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Error editando producto: ${response.code()} ${response.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun addProduct(name: String, price: Double, stock: Int, brand: String, category: String, description: String, imageUri: String?): Result<Unit> {
         return addProductMulti(name, price, stock, brand, category, description, if (imageUri != null) listOf(imageUri) else emptyList())
    }

    suspend fun deleteProduct(id: Int): Result<Unit> {
        return try {
            val response = api.deleteProduct(id)
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Error eliminando producto: ${response.code()} ${response.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

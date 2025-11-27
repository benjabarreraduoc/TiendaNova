package com.miapp.tiendanova.ui.main

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.miapp.TiendaNova.databinding.ItemCartProductBinding
import java.net.URI
import coil.load
import android.util.Log

class CartAdapter(
    private val onDeleteClick: (JsonObject) -> Unit,
    private val onItemClick: (JsonObject) -> Unit
) : RecyclerView.Adapter<CartViewHolder>() {
    private val items = mutableListOf<JsonObject>()

    fun submitList(list: List<JsonObject>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CartViewHolder {
        val binding = ItemCartProductBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return CartViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CartViewHolder, position: Int) {
        holder.bind(items[position], onDeleteClick, onItemClick)
    }

    override fun getItemCount(): Int = items.size
}

class CartViewHolder(private val binding: ItemCartProductBinding) : RecyclerView.ViewHolder(binding.root) {
    fun bind(obj: JsonObject, onDeleteClick: (JsonObject) -> Unit, onItemClick: (JsonObject) -> Unit) {
        val name = obj.get("name")?.asString
            ?: obj.get("title")?.asString
            ?: obj.get("nombre")?.asString
            ?: "(sin nombre)"
        binding.name.text = name

        val price = obj.get("price")?.takeUnless { it.isJsonNull }?.asString ?: "0"
        binding.price.text = "Precio: $price"

        val imageUrl = normalizeUrl(extractImageUrl(obj))
        try { Log.d("CartAdapter", "imageUrl=" + (imageUrl ?: "null")) } catch (_: Exception) {}
        if (imageUrl != null) {
            binding.image.load(imageUrl) {
                crossfade(true)
                placeholder(android.R.drawable.ic_menu_gallery)
                error(android.R.drawable.ic_menu_report_image)
            }
        } else {
            binding.image.setImageResource(android.R.drawable.ic_menu_gallery)
        }

        binding.btnDelete.setOnClickListener {
            onDeleteClick(obj)
        }

        binding.root.setOnClickListener {
            onItemClick(obj)
        }
    }

    private fun JsonElement?.asStringOrNull(): String? {
        val el = this ?: return null
        return if (el.isJsonPrimitive && el.asJsonPrimitive.isString) el.asString else null
    }

    private fun extractImageUrl(obj: JsonObject): String? {
        // 1) Preferir arreglo images[]
        obj.get("images")?.let { el ->
            if (el.isJsonArray) {
                val arr = el.asJsonArray
                if (arr.size() > 0) {
                    val first = arr.get(0)
                    if (first.isJsonPrimitive && first.asJsonPrimitive.isString) {
                        val s = first.asString
                        if (s.isNotBlank()) return s
                    } else if (first.isJsonObject) {
                        val fo = first.asJsonObject
                        listOf("url", "src", "image", "image_url", "imageUrl").forEach { k ->
                            fo.get(k).asStringOrNull()?.let { v -> if (v.isNotBlank()) return v }
                        }
                    }
                }
            } else if (el.isJsonPrimitive && el.asJsonPrimitive.isString) {
                val s = el.asString
                if (s.isNotBlank()) return s
            }
        }
        // 2) Campos directos
        val directKeys = listOf("imageUri", "image", "image_url", "imageUrl", "thumbnail", "thumbnail_url", "thumbnailUrl")
        directKeys.forEach { key ->
            obj.get(key).asStringOrNull()?.let { if (it.isNotBlank()) return it }
        }
        // 3) Objetos anidados
        val nestedCandidates = listOf("photo", "media", "picture")
        nestedCandidates.forEach { key ->
            val nested = obj.get(key)
            if (nested != null && nested.isJsonObject) {
                val nestedObj = nested.asJsonObject
                val nestedKeys = listOf("url", "image", "src")
                nestedKeys.forEach { nk ->
                    nestedObj.get(nk).asStringOrNull()?.let { url -> if (url.isNotBlank()) return url }
                }
            }
        }
        return null
    }

    private fun normalizeUrl(s: String?): String? {
        if (s.isNullOrBlank()) return null
        if (s.startsWith("http")) return s
        return try {
            val base = com.miapp.TiendaNova.BuildConfig.STORE_BASE_URL
            val uri = URI(base)
            val path = if (s.startsWith("/")) s else "/" + s
            uri.scheme + "://" + uri.host + path
        } catch (e: Exception) {
            val path = if (s.startsWith("/")) s else "/" + s
            "https://x8ki-letl-twmt.n7.xano.io" + path
        }
    }
}

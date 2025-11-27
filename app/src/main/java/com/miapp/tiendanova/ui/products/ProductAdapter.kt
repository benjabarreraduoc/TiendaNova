package com.miapp.tiendanova.ui.products


import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.miapp.TiendaNova.databinding.ItemProductBinding
import coil.load

class ProductAdapter(private val onItemClick: (JsonObject) -> Unit = {}) : RecyclerView.Adapter<ProductViewHolder>() {
    private val items = mutableListOf<JsonObject>()

    fun submitList(list: List<JsonObject>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProductViewHolder {
        val binding = ItemProductBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ProductViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ProductViewHolder, position: Int) {
        holder.bind(items[position])
        holder.itemView.setOnClickListener { onItemClick(items[position]) }
    }

    override fun getItemCount(): Int = items.size
}

class ProductViewHolder(private val binding: ItemProductBinding) : RecyclerView.ViewHolder(binding.root) {
    fun bind(obj: JsonObject) {
        val name = obj.get("name")?.asString
            ?: obj.get("title")?.asString
            ?: obj.get("nombre")?.asString
            ?: "(sin nombre)"
        binding.name.text = name

        val price = obj.get("price")?.takeUnless { it.isJsonNull }?.asString
        val stock = obj.get("stock")?.takeUnless { it.isJsonNull }?.asString
        val subtitle = buildString {
            price?.let { append("Precio: ").append(it) }
            stock?.let {
                if (length > 0) append(" • ")
                append("Stock: ").append(it)
            }
        }.ifBlank { obj.toString() }
        binding.subtitle.text = subtitle

        // Carga de imagen robusta (soporta strings y campos anidados comunes)
        val imageUrl = extractImageUrl(obj)
        if (imageUrl != null) {
            binding.image.load(imageUrl) {
                crossfade(true)
                placeholder(android.R.drawable.ic_menu_gallery)
                error(android.R.drawable.ic_menu_report_image)
            }
        } else {
            binding.image.setImageResource(android.R.drawable.ic_menu_gallery)
        }
    }

    private fun JsonElement?.asStringOrNull(): String? {
        val el = this ?: return null
        return if (el.isJsonPrimitive && el.asJsonPrimitive.isString) el.asString else null
    }

    private fun extractImageUrl(obj: JsonObject): String? {
        // 1) Preferir arreglo images[] o image[]
        val arrCandidate = obj.get("images") ?: obj.get("image")
        arrCandidate?.let { el ->
            if (el.isJsonArray) {
                val arr = el.asJsonArray
                // admitir strings o objetos con campo url/src
                if (arr.size() > 0) {
                    val first = arr.get(0)
                    if (first.isJsonPrimitive && first.asJsonPrimitive.isString) {
                        val s = first.asString
                        if (s.isNotBlank()) return s
                    } else if (first.isJsonObject) {
                        val fo = first.asJsonObject
                        listOf("url", "src", "image", "image_url", "imageUrl", "path").forEach { k ->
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
        val directKeys = listOf("image", "image_url", "imageUrl", "thumbnail", "thumbnail_url", "thumbnailUrl")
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
}

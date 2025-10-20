package com.miapp.tiendanova.ui.products

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.miapp.TiendaNova.databinding.FragmentProductDetailBinding
import coil.load
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.PagerSnapHelper
import androidx.recyclerview.widget.RecyclerView
import com.miapp.tiendanova.ui.components.ImageCarouselAdapter

class ProductDetailFragment : Fragment() {
    private var _binding: FragmentProductDetailBinding? = null
    private val binding get() = _binding!!
    private lateinit var carouselAdapter: ImageCarouselAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProductDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        // Configurar carrusel
        carouselAdapter = ImageCarouselAdapter()
        binding.imagesCarousel.apply {
            layoutManager = LinearLayoutManager(requireContext(), RecyclerView.HORIZONTAL, false)
            adapter = carouselAdapter
        }
        PagerSnapHelper().attachToRecyclerView(binding.imagesCarousel)

        val jsonStr = arguments?.getString(ARG_JSON)
        if (jsonStr.isNullOrBlank()) {
            bindEmpty()
            return
        }
        val obj = try {
            JsonParser().parse(jsonStr).asJsonObject
        } catch (e: Exception) {
            null
        }
        if (obj == null) {
            bindEmpty()
            return
        }
        bindProduct(obj, jsonStr)
    }

    private fun bindEmpty() {
        binding.textName.text = "Sin datos"
        binding.textPrice.text = "-"
        binding.textStock.text = "-"
        binding.textBrand.text = "-"
        binding.textCategory.text = "-"
        binding.textDescription.text = "-"
        carouselAdapter.submitList(listOf(""))
    }

    private fun bindProduct(obj: JsonObject, rawJson: String) {
        binding.textName.text = obj.get("name")?.takeUnless { it.isJsonNull }?.asString ?: "(sin nombre)"
        binding.textPrice.text = obj.get("price")?.takeUnless { it.isJsonNull }?.asString ?: "-"
        binding.textStock.text = obj.get("stock")?.takeUnless { it.isJsonNull }?.asString ?: "-"
        binding.textBrand.text = obj.get("brand")?.takeUnless { it.isJsonNull }?.asString ?: "-"
        binding.textCategory.text = obj.get("category")?.takeUnless { it.isJsonNull }?.asString ?: "-"
        binding.textDescription.text = obj.get("description")?.takeUnless { it.isJsonNull }?.asString ?: "-"

        // Cargar imágenes del producto (soporta strings, arrays y campos anidados comunes)
        val imageUrls = extractImageUrls(obj)
        if (imageUrls.isNotEmpty()) {
            carouselAdapter.submitList(imageUrls)
        } else {
            carouselAdapter.submitList(listOf(""))
        }
    }

    private fun JsonElement?.asStringOrNull(): String? {
        val el = this ?: return null
        return if (el.isJsonPrimitive && el.asJsonPrimitive.isString) el.asString else null
    }

    private fun extractImageUrls(obj: JsonObject): List<String> {
        val urls = mutableListOf<String>()
        // Arrays comunes: images, pictures, photos
        val arrayKeys = listOf("images", "pictures", "photos")
        for (key in arrayKeys) {
            val el = obj.get(key)
            if (el != null && el.isJsonArray) {
                el.asJsonArray.forEach { item ->
                    when {
                        item.isJsonPrimitive && item.asJsonPrimitive.isString -> urls.add(item.asString)
                        item.isJsonObject -> {
                            val o = item.asJsonObject
                            val candidate = listOf("url", "uri", "src", "href")
                                .asSequence()
                                .mapNotNull { k -> o.get(k).asStringOrNull() }
                                .firstOrNull()
                            if (!candidate.isNullOrBlank()) urls.add(candidate)
                        }
                    }
                }
            }
        }
        // Campos de nivel superior
        val topLevel = sequenceOf(
            obj.get("imageUri").asStringOrNull(),
            obj.get("image").asStringOrNull(),
            obj.get("image_url").asStringOrNull(),
            obj.get("thumbnail").asStringOrNull(),
            obj.get("imagen").asStringOrNull(),
            obj.get("photo").asStringOrNull(),
            obj.get("picture").asStringOrNull(),
            obj.get("img").asStringOrNull()
        ).filterNotNull().filter { it.isNotBlank() }.toList()
        urls.addAll(topLevel)

        // Objetos anidados comunes
        val nestedParents = listOf("image", "imageUri", "thumbnail", "photo", "picture", "img")
        val nestedKeys = listOf("url", "uri", "src", "href")
        for (parent in nestedParents) {
            val nested = obj.get(parent)
            if (nested != null && nested.isJsonObject) {
                val nestedObj = nested.asJsonObject
                val candidate = nestedKeys.asSequence()
                    .map { key -> nestedObj.get(key).asStringOrNull() }
                    .firstOrNull { !it.isNullOrBlank() }
                if (!candidate.isNullOrBlank()) urls.add(candidate!!)
            }
        }
        return urls.distinct()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val ARG_JSON = "product_json"
        fun newInstance(json: String): ProductDetailFragment {
            val f = ProductDetailFragment()
            f.arguments = Bundle().apply { putString(ARG_JSON, json) }
            return f
        }
    }
}